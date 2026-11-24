package io.github.heliokii.campustrackr.data

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.LongBuffer
import kotlin.math.sqrt

const val EMBEDDING_DIMENSIONS = 384

fun itemText(item: Item): String = if (item.description.isEmpty()) item.name else "${item.name}. ${item.description}"

fun meanPool(hidden: FloatArray, tokens: Int, dim: Int = EMBEDDING_DIMENSIONS): FloatArray {
    val out = FloatArray(dim)
    for (t in 0 until tokens) {
        val base = t * dim
        for (d in 0 until dim) {
            out[d] += hidden[base + d]
        }
    }
    var norm = 0.0
    for (d in 0 until dim) {
        out[d] /= tokens.toFloat()
        norm += out[d] * out[d]
    }
    val mag = sqrt(norm).toFloat()
    if (mag > 0f) {
        for (d in 0 until dim) {
            out[d] /= mag
        }
    }
    return out
}

interface Embedder {
    suspend fun embed(text: String): FloatArray
}

data class StoredVector(val text: String, val vector: FloatArray)

interface VectorStore {
    suspend fun load(): Map<String, StoredVector>
    suspend fun save(id: String, text: String, vector: FloatArray)
}

class OnnxEmbedder private constructor(
    private val tokenizer: WordPiece,
    private val env: OrtEnvironment,
    private val session: OrtSession,
) : Embedder {

    override suspend fun embed(text: String): FloatArray = withContext(Dispatchers.Default) {
        val ids = tokenizer.encode(text)
        val n = ids.size
        val shape = longArrayOf(1L, n.toLong())
        val inputIds = LongArray(n) { ids[it].toLong() }
        val attentionMask = LongArray(n) { 1L }
        val tokenTypeIds = LongArray(n) { 0L }

        val tIds = OnnxTensor.createTensor(env, LongBuffer.wrap(inputIds), shape)
        val tMask = OnnxTensor.createTensor(env, LongBuffer.wrap(attentionMask), shape)
        val tTypes = OnnxTensor.createTensor(env, LongBuffer.wrap(tokenTypeIds), shape)

        try {
            val inputs = mapOf("input_ids" to tIds, "attention_mask" to tMask, "token_type_ids" to tTypes)
            session.run(inputs).use { outputs ->
                val tensor = outputs.get("last_hidden_state").orElseThrow() as OnnxTensor
                val buf = tensor.floatBuffer
                val flat = FloatArray(buf.remaining())
                buf.get(flat)
                meanPool(flat, n)
            }
        } finally {
            tIds.close()
            tMask.close()
            tTypes.close()
        }
    }

    companion object {
        private const val MODEL_ASSET = "models/all-MiniLM-L6-v2-qint8.onnx"
        private const val VOCAB_ASSET = "models/vocab.txt"

        suspend fun load(context: Context): OnnxEmbedder = withContext(Dispatchers.IO) {
            val vocab = context.assets.open(VOCAB_ASSET).bufferedReader().use { it.readText() }
            val modelBytes = context.assets.open(MODEL_ASSET).use { it.readBytes() }
            val env = OrtEnvironment.getEnvironment()
            val session = env.createSession(modelBytes, OrtSession.SessionOptions())
            OnnxEmbedder(WordPiece.parse(vocab), env, session)
        }
    }
}

class SqliteVectorStore(context: Context) : VectorStore {
    private val helper = object : SQLiteOpenHelper(context.applicationContext, "vectors-minilm-l6-v2-qint8.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE vectors (item_id TEXT PRIMARY KEY, text TEXT NOT NULL, vector BLOB NOT NULL)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    override suspend fun load(): Map<String, StoredVector> = withContext(Dispatchers.IO) {
        val out = mutableMapOf<String, StoredVector>()
        helper.readableDatabase.rawQuery("SELECT item_id, text, vector FROM vectors", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val text = c.getString(1)
                val blob = c.getBlob(2)
                val floats = FloatArray(blob.size / 4)
                ByteBuffer.wrap(blob).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(floats)
                out[id] = StoredVector(text, floats)
            }
        }
        out
    }

    override suspend fun save(id: String, text: String, vector: FloatArray) = withContext(Dispatchers.IO) {
        val buf = ByteBuffer.allocate(vector.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        buf.asFloatBuffer().put(vector)
        val values = ContentValues().apply {
            put("item_id", id)
            put("text", text)
            put("vector", buf.array())
        }
        helper.writableDatabase.insertWithOnConflict("vectors", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        Unit
    }
}

enum class SemanticState { OFF, LOADING, READY, UNAVAILABLE }

class SemanticSearch(
    private val embedderFactory: suspend () -> Embedder,
    private val storeFactory: suspend () -> VectorStore,
    private val itemsProvider: suspend () -> List<Item>,
) {
    private val _state = MutableStateFlow(SemanticState.OFF)
    val state: StateFlow<SemanticState> = _state.asStateFlow()

    private val _vectors = MutableStateFlow<Map<String, FloatArray>>(emptyMap())
    val vectors: StateFlow<Map<String, FloatArray>> = _vectors.asStateFlow()

    private var model: Embedder? = null
    private var saved: VectorStore? = null
    private var known = mutableMapOf<String, StoredVector>()
    private val warmMutex = Mutex()
    private val indexMutex = Mutex()
    private var warmed = false

    val ready: Boolean get() = _state.value == SemanticState.READY

    fun warmUpAsync(scope: CoroutineScope) {
        scope.launch { warmUp() }
    }

    suspend fun warmUp() {
        warmMutex.withLock {
            if (warmed) return
            warmed = true
            _state.value = SemanticState.LOADING
            try {
                val loadedModel = embedderFactory()
                val loadedStore = storeFactory()
                model = loadedModel
                saved = loadedStore
                known = loadedStore.load().toMutableMap()
                _state.value = SemanticState.READY
                index(itemsProvider())
            } catch (_: Throwable) {
                _state.value = SemanticState.UNAVAILABLE
            }
        }
    }

    suspend fun index(list: List<Item>) {
        indexMutex.withLock {
            val m = model ?: return
            val s = saved ?: return
            val current = _vectors.value.toMutableMap()
            var fresh = 0
            for (item in list) {
                val text = itemText(item)
                val cached = known[item.id]
                if (cached != null && cached.text == text) {
                    current[item.id] = cached.vector
                    continue
                }
                runCatching {
                    val v = m.embed(text)
                    current[item.id] = v
                    known[item.id] = StoredVector(text, v)
                    s.save(item.id, text, v)
                    fresh++
                }
                if (fresh > 0 && fresh % 10 == 0) {
                    _vectors.value = current.toMap()
                }
            }
            _vectors.value = current.toMap()
        }
    }

    suspend fun embedQuery(query: String): FloatArray? {
        val m = model ?: return null
        val trimmed = query.trim()
        if (!ready || trimmed.isEmpty()) return null
        return runCatching { m.embed(trimmed) }.getOrNull()
    }
}

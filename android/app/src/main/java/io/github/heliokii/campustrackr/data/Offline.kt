package io.github.heliokii.campustrackr.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.Instant

data class SavedCatalog(
    val savedAt: Instant,
    val rowsJson: String,
)

data class QueuedReport(
    val userId: String,
    val id: String,
    val rowJson: String,
    val photos: List<ByteArray>,
)

interface OfflineStore {
    suspend fun loadCatalog(): SavedCatalog?
    suspend fun saveCatalog(rowsJson: String, at: Instant)
    suspend fun queued(userId: String): List<QueuedReport>
    suspend fun add(report: QueuedReport)
    suspend fun remove(id: String)
}

class SqliteOfflineStore(context: Context) : OfflineStore {
    private val helper = object : SQLiteOpenHelper(context.applicationContext, "offline.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE catalog (id INTEGER PRIMARY KEY, saved_at INTEGER NOT NULL, rows TEXT NOT NULL)")
            db.execSQL("CREATE TABLE reports (id TEXT PRIMARY KEY, user_id TEXT NOT NULL, created_at INTEGER NOT NULL, row TEXT NOT NULL)")
            // One photo per row keeps every row far under Android's 2 MB CursorWindow limit.
            db.execSQL(
                "CREATE TABLE report_photos (report_id TEXT NOT NULL, position INTEGER NOT NULL, bytes BLOB NOT NULL, PRIMARY KEY (report_id, position))"
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    override suspend fun loadCatalog(): SavedCatalog? = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery("SELECT saved_at, rows FROM catalog WHERE id = 1", null).use { c ->
            if (!c.moveToFirst()) return@withContext null
            SavedCatalog(
                savedAt = Instant.ofEpochMilli(c.getLong(0)),
                rowsJson = c.getString(1),
            )
        }
    }

    override suspend fun saveCatalog(rowsJson: String, at: Instant) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", 1)
            put("saved_at", at.toEpochMilli())
            put("rows", rowsJson)
        }
        helper.writableDatabase.insertWithOnConflict("catalog", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        Unit
    }

    override suspend fun queued(userId: String): List<QueuedReport> = withContext(Dispatchers.IO) {
        val db = helper.readableDatabase
        val out = mutableListOf<QueuedReport>()
        db.rawQuery("SELECT id, row FROM reports WHERE user_id = ? ORDER BY created_at", arrayOf(userId)).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val rowJson = c.getString(1)
                val photos = mutableListOf<ByteArray>()
                db.rawQuery(
                    "SELECT bytes FROM report_photos WHERE report_id = ? ORDER BY position",
                    arrayOf(id)
                ).use { pc ->
                    while (pc.moveToNext()) {
                        photos.add(pc.getBlob(0))
                    }
                }
                out.add(QueuedReport(userId = userId, id = id, rowJson = rowJson, photos = photos))
            }
        }
        out
    }

    override suspend fun add(report: QueuedReport) = withContext(Dispatchers.IO) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val reportValues = ContentValues().apply {
                put("id", report.id)
                put("user_id", report.userId)
                put("created_at", System.currentTimeMillis())
                put("row", report.rowJson)
            }
            db.insertOrThrow("reports", null, reportValues)
            report.photos.forEachIndexed { index, bytes ->
                val photoValues = ContentValues().apply {
                    put("report_id", report.id)
                    put("position", index)
                    put("bytes", bytes)
                }
                db.insertOrThrow("report_photos", null, photoValues)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("report_photos", "report_id = ?", arrayOf(id))
            db.delete("reports", "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

class ConnectivityMonitor(context: Context) {
    private val _offline = MutableStateFlow(false)
    val offline: StateFlow<Boolean> = _offline.asStateFlow()

    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun setOffline(value: Boolean) {
        _offline.value = value
    }

    fun start(onBackOnline: () -> Unit) {
        val active = cm.activeNetwork
        val caps = active?.let { cm.getNetworkCapabilities(it) }
        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!connected) _offline.value = true

        cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (_offline.value) onBackOnline()
            }

            override fun onLost(network: Network) {
                val nowActive = cm.activeNetwork
                val nowCaps = nowActive?.let { cm.getNetworkCapabilities(it) }
                val hasNet = nowCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                if (!hasNet) _offline.value = true
            }
        })
    }

    companion object {
        fun offlineText(savedAt: Instant?, now: Instant = Instant.now(), demo: Boolean = Backend.isDemo): String {
            if (demo) return "Searching the sample reports on this phone."
            if (savedAt == null) return "Nothing saved on this phone yet. Reports load once you're back online."
            val today = Format.formatDay(savedAt) == Format.formatDay(now)
            val stamp = if (today) Format.formatTime(savedAt) else Format.formatWhen(savedAt)
            return "Searching items saved on this phone, last updated $stamp."
        }
    }
}

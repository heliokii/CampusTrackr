// Search by meaning, on the phone (A8). all-MiniLM-L6-v2 through ONNX Runtime turns a report and a query into
// 384 numbers each; reports whose numbers point the same way mean similar things, even with no word in common
// ("water bottle" finds "vacuum tumbler"). Report vectors are kept in SQLite, so each report is read by the model
// once. The model loads after the first frame, never on the start-up path, and everything works without it:
// search falls back to keywords alone.
import 'dart:io' show Platform;
import 'dart:math' as math;
import 'dart:typed_data';

import 'package:flutter/services.dart' show rootBundle;
import 'package:flutter_onnxruntime/flutter_onnxruntime.dart';
import 'package:material_ui/material_ui.dart';
import 'package:sqflite/sqflite.dart';

import 'items.dart';
import 'wordpiece.dart';

/// Vector size of all-MiniLM-L6-v2.
const dimensions = 384;

/// What the model reads for a report: its name, then its description.
String itemText(Item item) => item.description.isEmpty ? item.name : '${item.name}. ${item.description}';

/// sentence-transformers' pooling for this model: the mean of the token vectors, scaled to length 1.
Float32List meanPool(List<double> hidden, int tokens, {int dim = dimensions}) {
  final out = Float32List(dim);
  for (var t = 0; t < tokens; t++) {
    for (var d = 0; d < dim; d++) {
      out[d] += hidden[t * dim + d];
    }
  }
  var norm = 0.0;
  for (var d = 0; d < dim; d++) {
    out[d] /= tokens;
    norm += out[d] * out[d];
  }
  norm = math.sqrt(norm);
  if (norm > 0) {
    for (var d = 0; d < dim; d++) {
      out[d] /= norm;
    }
  }
  return out;
}

/// Turns text into a vector. The ONNX model on the phone; a stand-in in tests.
abstract interface class Embedder {
  Future<Float32List> embed(String text);
}

/// Where report vectors are kept between launches.
abstract interface class VectorStore {
  /// Every stored vector, with the exact text it was made from.
  Future<Map<String, ({String text, Float32List vector})>> load();
  Future<void> save(String id, String text, Float32List vector);
}

class OnnxEmbedder implements Embedder {
  OnnxEmbedder._(this._tokenizer, this._session);

  static const model = 'assets/models/all-MiniLM-L6-v2-qint8.onnx';

  static Future<OnnxEmbedder> load() async {
    final vocab = await rootBundle.loadString('assets/models/vocab.txt');
    final session = await OnnxRuntime().createSessionFromAsset(model);
    return OnnxEmbedder._(WordPiece.parse(vocab), session);
  }

  final WordPiece _tokenizer;
  final OrtSession _session;

  @override
  Future<Float32List> embed(String text) async {
    final ids = _tokenizer.encode(text);
    final n = ids.length;
    final inputs = {
      'input_ids': await OrtValue.fromList(Int64List.fromList(ids), [1, n]),
      'attention_mask': await OrtValue.fromList(Int64List.fromList(List.filled(n, 1)), [1, n]),
      'token_type_ids': await OrtValue.fromList(Int64List(n), [1, n]),
    };
    final outputs = await _session.run(inputs);
    try {
      final hidden = await outputs['last_hidden_state']!.asFlattenedList();
      return meanPool([for (final x in hidden) (x as num).toDouble()], n);
    } finally {
      for (final v in [...inputs.values, ...outputs.values]) {
        await v.dispose();
      }
    }
  }
}

class SqliteVectorStore implements VectorStore {
  SqliteVectorStore._(this._db);

  // the model is in the file name: another model starts a fresh file instead of mixing vectors
  static Future<SqliteVectorStore> open() async => SqliteVectorStore._(
    await openDatabase(
      '${await getDatabasesPath()}/vectors-minilm-l6-v2-qint8.db',
      version: 1,
      onCreate: (db, _) => db.execute('create table vectors (item_id text primary key, text text not null, vector blob not null)'),
    ),
  );

  final Database _db;

  @override
  Future<Map<String, ({String text, Float32List vector})>> load() async => {
    for (final r in await _db.query('vectors'))
      r['item_id'] as String: (
        text: r['text'] as String,
        vector: Float32List.sublistView(Uint8List.fromList(r['vector'] as List<int>)),
      ),
  };

  @override
  Future<void> save(String id, String text, Float32List vector) => _db.insert('vectors', {
    'item_id': id,
    'text': text,
    'vector': vector.buffer.asUint8List(vector.offsetInBytes, vector.lengthInBytes),
  }, conflictAlgorithm: ConflictAlgorithm.replace);
}

enum SemanticState { off, loading, ready, unavailable }

/// The model, the stored vectors, and the reports' vectors in memory. Screens listen for new vectors.
class SemanticSearch extends ChangeNotifier {
  SemanticSearch({Future<Embedder> Function()? embedder, Future<VectorStore> Function()? store, this.items = listItems})
    : _embedder = embedder ?? OnnxEmbedder.load,
      _store = store ?? SqliteVectorStore.open;

  final Future<Embedder> Function() _embedder;
  final Future<VectorStore> Function() _store;

  /// Where the reports to index come from.
  final Future<List<Item>> Function() items;

  var state = SemanticState.off;
  Embedder? _model;
  VectorStore? _saved;
  Map<String, ({String text, Float32List vector})> _known = {};

  /// Report id to vector, for the reports read so far.
  final vectors = <String, Float32List>{};

  Future<void>? _warming;
  Future<void> _indexing = Future.value();

  bool get ready => state == SemanticState.ready;

  /// Loads the model and the stored vectors once, then reads the open reports. Safe to call often.
  Future<void> warmUp() => _warming ??= _warmUp();

  Future<void> _warmUp() async {
    state = SemanticState.loading;
    try {
      final (model, saved) = await (_embedder(), _store()).wait;
      _model = model;
      _saved = saved;
      _known = await saved.load();
      state = SemanticState.ready;
      notifyListeners();
      await index(await items());
    } catch (e) {
      // keyword search still works; nothing the user typed is lost
      state = SemanticState.unavailable;
      debugPrint('semantic search off: ${e is ParallelWaitError ? e.errors : e}');
      notifyListeners();
    }
  }

  /// Reads reports the model hasn't seen, or whose words changed, one at a time so the screen stays smooth.
  Future<void> index(List<Item> list) => _indexing = _indexing.then((_) => _index(list));

  Future<void> _index(List<Item> list) async {
    final model = _model, saved = _saved;
    if (model == null || saved == null) return;
    var fresh = 0;
    for (final item in list) {
      final text = itemText(item);
      final known = _known[item.id];
      if (known != null && known.text == text) {
        vectors[item.id] = known.vector;
        continue;
      }
      try {
        final v = await model.embed(text);
        vectors[item.id] = v;
        _known[item.id] = (text: text, vector: v);
        await saved.save(item.id, text, v);
      } catch (e) {
        debugPrint('semantic index ${item.id}: $e');
      }
      // results improve as reports are read, ten at a time
      if (++fresh % 10 == 0) notifyListeners();
    }
    notifyListeners();
  }

  /// The query's vector, or null while the model isn't ready.
  Future<Float32List?> embedQuery(String query) async {
    final model = _model;
    if (!ready || model == null || query.trim().isEmpty) return null;
    try {
      return await model.embed(query.trim());
    } catch (e) {
      debugPrint('semantic query: $e');
      return null;
    }
  }
}

/// The app's one search model. Off under `flutter test`, where native plugins don't run (tests use stand-ins).
final semantic = SemanticSearch();

final semanticOn = !Platform.environment.containsKey('FLUTTER_TEST');

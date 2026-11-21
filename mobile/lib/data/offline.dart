// Offline (A9). The last list of open reports and the reports waiting to be sent are kept in SQLite on the phone,
// so Browse and search work in airplane mode and a report filed in a dead zone goes out once the phone is back online.
// Search vectors live in their own file (semantic.dart).
import 'dart:convert';

import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter/foundation.dart';
import 'package:sqflite/sqflite.dart';
import 'package:supabase_flutter/supabase_flutter.dart' show PostgrestException;

import 'format.dart';
import 'supabase.dart';

/// True while the phone has no network, or the last request got no answer (Browse then shows the saved reports).
/// A load that reaches the server sets it back to false.
final offline = ValueNotifier(false);

/// The request never got an answer from the server (no network, too slow, a Wi-Fi sign-in page), as opposed to the
/// server saying no. The same rule as auth.dart: no status code means the network failed.
bool isOfflineError(Object e) => e is! PostgrestException;

/// A report filed without a connection, waiting on this phone: its insert row (with the id) and its photos.
typedef QueuedReport = ({String userId, Map<String, dynamic> row, List<Uint8List> photos});

/// What the phone keeps for offline use. SQLite on the phone; a stand-in in tests.
abstract interface class OfflineStore {
  /// The last list of open reports from the server, as rows, and when it came.
  Future<({DateTime savedAt, List<Map<String, dynamic>> rows})?> loadCatalog();
  Future<void> saveCatalog(List<Map<String, dynamic>> rows, DateTime at);

  /// One account's waiting reports, oldest first.
  Future<List<QueuedReport>> queued(String userId);
  Future<void> add(QueuedReport report);
  Future<void> remove(String id);
}

class SqliteOfflineStore implements OfflineStore {
  SqliteOfflineStore._(this._db);

  static Future<SqliteOfflineStore> open() async => SqliteOfflineStore._(
    await openDatabase(
      '${await getDatabasesPath()}/offline.db',
      version: 1,
      onCreate: (db, _) async {
        await db.execute('create table catalog (id integer primary key, saved_at integer not null, rows text not null)');
        await db.execute('create table reports (id text primary key, user_id text not null, created_at integer not null, row text not null)');
        // one photo per row keeps every row far under Android's 2 MB cursor window
        await db.execute(
          'create table report_photos (report_id text not null, position integer not null, bytes blob not null, primary key (report_id, position))',
        );
      },
    ),
  );

  final Database _db;

  @override
  Future<({DateTime savedAt, List<Map<String, dynamic>> rows})?> loadCatalog() async {
    final r = (await _db.query('catalog', where: 'id = 1')).firstOrNull;
    if (r == null) return null;
    return (
      savedAt: DateTime.fromMillisecondsSinceEpoch(r['saved_at'] as int),
      rows: (jsonDecode(r['rows'] as String) as List).cast<Map<String, dynamic>>(),
    );
  }

  @override
  Future<void> saveCatalog(List<Map<String, dynamic>> rows, DateTime at) => _db.insert('catalog', {
    'id': 1,
    'saved_at': at.millisecondsSinceEpoch,
    'rows': jsonEncode(rows),
  }, conflictAlgorithm: ConflictAlgorithm.replace);

  @override
  Future<List<QueuedReport>> queued(String userId) async => [
    for (final r in await _db.query('reports', where: 'user_id = ?', whereArgs: [userId], orderBy: 'created_at'))
      (
        userId: userId,
        row: jsonDecode(r['row'] as String) as Map<String, dynamic>,
        photos: [
          for (final p in await _db.query('report_photos', where: 'report_id = ?', whereArgs: [r['id']], orderBy: 'position'))
            p['bytes'] as Uint8List,
        ],
      ),
  ];

  @override
  Future<void> add(QueuedReport report) => _db.transaction((tx) async {
    final id = report.row['id'] as String;
    await tx.insert('reports', {
      'id': id,
      'user_id': report.userId,
      'created_at': DateTime.now().millisecondsSinceEpoch,
      'row': jsonEncode(report.row),
    });
    for (final (i, bytes) in report.photos.indexed) {
      await tx.insert('report_photos', {'report_id': id, 'position': i, 'bytes': bytes});
    }
  });

  @override
  Future<void> remove(String id) => _db.transaction((tx) async {
    await tx.delete('report_photos', where: 'report_id = ?', whereArgs: [id]);
    await tx.delete('reports', where: 'id = ?', whereArgs: [id]);
  });
}

Future<OfflineStore>? _store;

/// The phone's store, opened on first use.
Future<OfflineStore> localStore() => _store ??= SqliteOfflineStore.open();

/// Follows the phone's network. Losing it marks the app offline; getting it back while offline calls [onBack]
/// (load the reports again). Wi-Fi without internet still counts as a network: the first request that gets no answer
/// marks the app offline instead.
void watchConnection({required VoidCallback onBack}) {
  void update(List<ConnectivityResult> results) {
    if (results.every((r) => r == ConnectivityResult.none)) {
      offline.value = true;
    } else if (offline.value) {
      onBack();
    }
  }

  final connectivity = Connectivity();
  connectivity.onConnectivityChanged.listen(update, onError: (Object e) => debugPrint('connectivity: $e'));
  connectivity.checkConnectivity().then(update, onError: (Object e) => debugPrint('connectivity: $e'));
}

/// The offline banner's words on Browse: what search runs on, and how fresh it is.
String offlineText(DateTime? savedAt, {DateTime? now, bool demo = isDemo}) {
  if (demo) return 'Searching the sample reports on this phone.';
  if (savedAt == null) return "Nothing saved on this phone yet. Reports load once you're back online.";
  final today = formatDay(savedAt) == formatDay(now ?? DateTime.now());
  return 'Searching items saved on this phone, last updated ${today ? formatTime(savedAt) : formatWhen(savedAt)}.';
}

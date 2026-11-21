import 'dart:async';
import 'dart:io';
import 'dart:typed_data';

import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/data/offline.dart';
import 'package:campustrackr/data/report.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:supabase_flutter/supabase_flutter.dart' show PostgrestException;

class _Memory implements OfflineStore {
  ({DateTime savedAt, List<Map<String, dynamic>> rows})? catalog;
  final reports = <QueuedReport>[];

  @override
  Future<({DateTime savedAt, List<Map<String, dynamic>> rows})?> loadCatalog() async => catalog;

  @override
  Future<void> saveCatalog(List<Map<String, dynamic>> rows, DateTime at) async => catalog = (savedAt: at, rows: rows);

  @override
  Future<List<QueuedReport>> queued(String userId) async => [
    for (final r in reports)
      if (r.userId == userId) r,
  ];

  @override
  Future<void> add(QueuedReport report) async => reports.add(report);

  @override
  Future<void> remove(String id) async => reports.removeWhere((r) => r.row['id'] == id);
}

Map<String, dynamic> _row(String id, [String name = 'Sample item: green water bottle']) => {
  'id': id,
  'report_type': 'found',
  'item_name': name,
  'category_id': 'bottles',
  'description': '',
  'building_id': 'cics',
  'floor': 3,
  'happened_at': '2026-11-20T01:00:00Z',
  'status': 'active',
  'created_at': '2026-11-20T01:30:00Z',
};

QueuedReport _queued(String user, String id) => (userId: user, row: _row(id), photos: [Uint8List(3)]);

void main() {
  late _Memory store;
  Future<OfflineStore> local() async => store;

  setUp(() {
    store = _Memory();
    offline.value = false;
    queuedReports.value = 0;
    itemsLoadedAt = null;
  });

  group('the saved list of reports', () {
    test('a load that reaches the server keeps a copy and marks the app online', () async {
      offline.value = true;
      final items = await loadOpenItems(() async => [_row('a')], store: local);
      await pumpEventQueue(); // the copy is saved in the background
      expect(items.single.id, 'a');
      expect(offline.value, isFalse);
      expect(itemsLoadedAt, isNotNull);
      expect(store.catalog!.rows.single['id'], 'a');
    });

    test('with no answer, the copy comes back with its time, and the app is offline', () async {
      final saved = DateTime.utc(2026, 11, 20, 1, 42);
      store.catalog = (savedAt: saved, rows: [_row('a'), _row('b')]);
      for (final error in [const SocketException('Failed host lookup'), TimeoutException('slow')]) {
        offline.value = false;
        final items = await loadOpenItems(() => Future.error(error), store: local);
        expect([for (final it in items) it.id], ['a', 'b']);
        expect(offline.value, isTrue);
        expect(itemsLoadedAt, saved);
      }
    });

    test('a refusal from the server is an error, and so is no answer with nothing saved', () async {
      store.catalog = (savedAt: DateTime.now(), rows: [_row('a')]);
      await expectLater(
        loadOpenItems(() => Future.error(const PostgrestException(message: 'permission denied', code: '42501')), store: local),
        throwsA(isA<PostgrestException>()),
      );
      expect(offline.value, isFalse);

      store.catalog = null;
      await expectLater(
        loadOpenItems(() => Future.error(const SocketException('Failed host lookup')), store: local),
        throwsA(isA<SocketException>()),
      );
    });
  });

  group('reports waiting on the phone', () {
    final sent = <String>[];
    Future<Object?> send(Map<String, dynamic> row, List<Uint8List> photos) async {
      final id = row['id'] as String;
      if (id == 'refused') throw const PostgrestException(message: 'new row violates check constraint', code: '23514');
      if (id == 'dead-zone') throw const SocketException('Network is unreachable');
      sent.add(id);
      return null;
    }

    setUp(sent.clear);

    test('a kept report is counted', () async {
      await queueReport(_row('a'), [Uint8List(3)], user: 'ana', store: local);
      expect(store.reports.single.userId, 'ana');
      expect(queuedReports.value, 1);
    });

    test("only the account's own reports go, and a refused one stays while the rest go on", () async {
      store.reports.addAll([_queued('ana', 'a'), _queued('ana', 'refused'), _queued('ben', 'c'), _queued('ana', 'b')]);
      expect(await sendQueued(user: 'ana', store: local, send: send), 2);
      expect(sent, ['a', 'b']);
      expect([for (final r in store.reports) r.row['id']], ['refused', 'c']);
      expect(queuedReports.value, 1);
      expect(offline.value, isFalse);
    });

    test('no answer stops the run and keeps the rest for next time', () async {
      store.reports.addAll([_queued('ana', 'a'), _queued('ana', 'dead-zone'), _queued('ana', 'b')]);
      expect(await sendQueued(user: 'ana', store: local, send: send), 1);
      expect([for (final r in store.reports) r.row['id']], ['dead-zone', 'b']);
      expect(queuedReports.value, 2);
      expect(offline.value, isTrue);
    });

    test('nobody signed in sends nothing', () async {
      store.reports.add(_queued('ana', 'a'));
      expect(await sendQueued(store: local, send: send), 0);
      expect(sent, isEmpty);
      expect(queuedReports.value, 0);
    });
  });

  test('each report gets its own random id (UUID version 4)', () {
    final ids = {for (var i = 0; i < 200; i++) newId()};
    expect(ids, hasLength(200));
    expect(ids.every(RegExp(r'^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$').hasMatch), isTrue);
  });

  test('no answer is told apart from a refusal', () {
    expect(isOfflineError(const SocketException('Failed host lookup')), isTrue);
    expect(isOfflineError(TimeoutException('slow')), isTrue);
    expect(isOfflineError(const PostgrestException(message: 'JWT expired', code: 'PGRST301')), isFalse);
  });

  test('the banner says how fresh the saved reports are', () {
    final now = DateTime.utc(2026, 11, 21, 5);
    expect(offlineText(DateTime.utc(2026, 11, 21, 1, 42), now: now, demo: false), 'Searching items saved on this phone, last updated 9:42 AM.');
    expect(
      offlineText(DateTime.utc(2026, 11, 20, 1, 42), now: now, demo: false),
      'Searching items saved on this phone, last updated Nov 20, 9:42 AM.',
    );
    expect(offlineText(null, demo: false), "Nothing saved on this phone yet. Reports load once you're back online.");
    expect(offlineText(null, demo: true), 'Searching the sample reports on this phone.');
  });
}

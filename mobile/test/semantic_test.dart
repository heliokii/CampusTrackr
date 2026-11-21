import 'dart:math' as math;
import 'dart:typed_data';

import 'package:campustrackr/data/demo_items.dart';
import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/data/places.dart';
import 'package:campustrackr/data/search.dart';
import 'package:campustrackr/data/semantic.dart';
import 'package:campustrackr/widgets/ui/match_reason.dart';
import 'package:flutter_test/flutter_test.dart';

// A vector at a chosen cosine from the "query" axis: a stand-in for what the model would say.
Float32List _at(double cos) {
  final v = Float32List(dimensions);
  v[0] = cos;
  v[1] = math.sqrt(1 - cos * cos);
  return v;
}

final _query = _at(1);
Item _demo(String name) => demoItems.firstWhere((i) => i.name == name);

class _FakeModel implements Embedder {
  final read = <String>[];

  @override
  Future<Float32List> embed(String text) async {
    read.add(text);
    return _at(text.contains('tumbler') ? .36 : .1);
  }
}

class _MemoryStore implements VectorStore {
  final rows = <String, ({String text, Float32List vector})>{};

  @override
  Future<Map<String, ({String text, Float32List vector})>> load() async => Map.of(rows);

  @override
  Future<void> save(String id, String text, Float32List vector) async => rows[id] = (text: text, vector: vector);
}

Item _renamed(Item it, String description) => Item(
  id: it.id,
  lost: it.lost,
  name: it.name,
  categoryId: it.categoryId,
  description: description,
  buildingId: it.buildingId,
  floor: it.floor,
  happenedAt: it.happenedAt,
  createdAt: it.createdAt,
  status: it.status,
);

void main() {
  setUpAll(() async {
    TestWidgetsFlutterBinding.ensureInitialized();
    if (buildings.isEmpty) await loadPlaces();
  });

  test('pooling averages the tokens and scales the result to length 1', () {
    final v = meanPool([1, 0, 0, 0, 1, 0], 2, dim: 3);
    expect(v[0], closeTo(math.sqrt1_2, 1e-6));
    expect(v[1], closeTo(math.sqrt1_2, 1e-6));
    expect(v[2], 0);
    expect(cosine(_at(.36), _query), closeTo(.36, 1e-6));
  });

  test('the model reads the name, then the description', () {
    expect(itemText(_demo('Vacuum tumbler, black')), startsWith('Vacuum tumbler, black. Matte black 500 ml tumbler'));
  });

  test('BM25 ranks reports sharing rarer words higher, and only those sharing a word', () {
    final ranked = rankByWords('black tumbler', demoItems);
    expect(ranked.first, _demo('Vacuum tumbler, black').id);
    expect(ranked, isNot(contains(_demo('Keys on an orange tag keychain').id)));
    expect(rankByWords('the of', demoItems), isEmpty); // stop words only
  });

  test('RRF adds up ranks across rankings', () {
    final fused = rrf([
      ['a', 'b'],
      ['b', 'c'],
    ]);
    expect(fused['b'], closeTo(1 / 62 + 1 / 61, 1e-12));
    expect(fused['b']! > fused['a']! && fused['a']! > fused['c']!, isTrue);
  });

  test('a query names buildings by abbreviation or full name, never "building" alone', () {
    expect(buildingsNamed('umbrella at CICS'), {'cics'});
    expect(buildingsNamed('left in the student service center'), {'ssc'});
    expect(buildingsNamed('gym bleachers'), {'gym'});
    expect(buildingsNamed('building 07'), isEmpty);
    expect(buildingsNamed('student id'), isEmpty);
  });

  test('"water bottle" finds the vacuum tumbler by meaning, and only once the model has read it', () {
    final vectors = {
      _demo('Green water bottle').id: _at(.68),
      _demo('Vacuum tumbler, black').id: _at(.36),
      _demo('Black backpack').id: _at(.26), // below the threshold
    };
    final hits = searchItems(demoItems, q: 'water bottle', meaning: _query, vectors: vectors);
    expect([for (final h in hits) h.item.name], ['Green water bottle', 'Vacuum tumbler, black']);
    expect(hits[0].kind, MatchKind.words);
    expect(hits[0].matched, ['water', 'bottle']);
    expect(hits[1].kind, MatchKind.meaning);
    expect(hits[1].matched, isEmpty);

    final words = searchItems(demoItems, q: 'water bottle');
    expect([for (final h in words) h.item.name], ['Green water bottle']);
  });

  test('a named building brings in its reports, after the ones that share words', () {
    final hits = searchItems(demoItems, q: 'umbrella cics');
    expect(hits.first.item.name, 'Black umbrella with wooden handle');
    expect(hits.first.kind, MatchKind.words);
    final rest = hits.skip(1).toList();
    expect(rest, isNotEmpty);
    expect(rest.every((h) => h.item.buildingId == 'cics' && h.kind == MatchKind.building), isTrue);
  });

  test('each reason says itself in words', () {
    expect(MatchReason.text(['tumbler'], MatchKind.words, 'CEAFA'), 'Exact word · tumbler');
    expect(MatchReason.text(['black', 'tumbler'], MatchKind.none, ''), 'Exact words · black, tumbler');
    expect(MatchReason.text(const [], MatchKind.meaning, 'CEAFA'), 'Same meaning');
    expect(MatchReason.text(const [], MatchKind.building, 'CICS'), 'Same building · CICS');
    expect(MatchReason.text(const [], MatchKind.none, ''), isNull);
  });

  test('the model reads each report once; a changed report is read again', () async {
    final store = _MemoryStore();
    final first = _FakeModel();
    final a = SemanticSearch(embedder: () async => first, store: () async => store, items: () async => demoItems);
    await a.warmUp();
    expect(a.ready, isTrue);
    expect(a.vectors, hasLength(demoItems.length));
    expect(first.read, hasLength(demoItems.length));
    expect(store.rows, hasLength(demoItems.length));

    // a restart: vectors come back from the store, and only the edited report is read
    final edited = [for (final it in demoItems) it.name == 'Black backpack' ? _renamed(it, 'Black backpack, now with a red keychain.') : it];
    final second = _FakeModel();
    final b = SemanticSearch(embedder: () async => second, store: () async => store, items: () async => edited);
    await b.warmUp();
    expect(second.read, ['Black backpack. Black backpack, now with a red keychain.']);
    expect(b.vectors, hasLength(demoItems.length));
    expect(await b.embedQuery('vacuum tumbler'), isNotNull);
    expect(await b.embedQuery('   '), isNull);
  });

  test('without the model, search goes on with keywords', () async {
    final s = SemanticSearch(embedder: () async => throw StateError('no ONNX Runtime here'), store: () async => _MemoryStore());
    await s.warmUp();
    expect(s.state, SemanticState.unavailable);
    expect(await s.embedQuery('water bottle'), isNull);
    expect(searchItems(demoItems, q: 'water bottle', vectors: s.vectors), isNotEmpty);
  });
}

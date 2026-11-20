import 'package:campustrackr/data/demo_items.dart';
import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/data/search.dart';
import 'package:flutter_test/flutter_test.dart';

Item item(
  String id,
  String name, {
  bool lost = false,
  String category = 'other',
  String building = 'cics',
  int floor = 1,
  int hoursAgo = 1,
}) => Item(
  id: id,
  lost: lost,
  name: name,
  categoryId: category,
  description: '',
  buildingId: building,
  floor: floor,
  happenedAt: DateTime.utc(2026, 11, 20).subtract(Duration(hours: hoursAgo + 1)),
  createdAt: DateTime.utc(2026, 11, 20).subtract(Duration(hours: hoursAgo)),
  status: ItemStatus.active,
);

List<String> ids(List<Hit> hits) => [for (final h in hits) h.item.id];

void main() {
  // the web app's utils.test.mjs cases (git tag web-m2)
  test('tokenize lowercases, drops stopwords and repeats, and folds plurals', () {
    expect(tokenize('Lost my BLACK Tumblers near the black lobby!'), ['black', 'tumbler', 'lobby']);
    expect(tokenize('glasses boxes keys bus batteries watches cases'), [
      'glass',
      'box',
      'key',
      'bus',
      'battery',
      'watch',
      'case',
    ]);
    expect(tokenize('glass campus iris'), ['glass', 'campus', 'iris']);
  });

  test('accents fold, so typed and plain letters meet', () {
    expect(tokenize('Café Niño'), ['cafe', 'nino']);
    expect(tokenize('Café'), ['cafe']); // decomposed accent
    expect(matchWords('nino', 'Niño keychain'), ['nino']);
  });

  test('matchWords returns the query words as typed', () {
    expect(matchWords('CICS keys', 'Key ring found at the CICS lobby'), ['cics', 'keys']);
    expect(matchWords('the', 'the lobby'), isEmpty);
  });

  test('findKeywordMatches ranks by the share of query words found', () {
    final items = [item('1', 'Black tumbler'), item('2', 'Black umbrella'), item('3', 'Red pen')];
    final hits = findKeywordMatches('black umbrella', items);
    expect([for (final h in hits) h.item.id], ['2', '1']);
    expect(hits.first.score, 1);
    expect(findKeywordMatches('the of', items), isEmpty);
  });

  test('equal scores keep the newest report first', () {
    final items = [item('old', 'Black tumbler', hoursAgo: 9), item('new', 'Black umbrella', hoursAgo: 1)];
    expect(ids(searchItems(items, q: 'black')), ['new', 'old']);
  });

  test('searchItems filters by kind, category, building and floor', () {
    final items = [
      item('a', 'Tumbler', category: 'bottles', building: 'cics', floor: 3),
      item('b', 'Tumbler', lost: true, category: 'bottles', building: 'cics', floor: 3),
      item('c', 'Tumbler', category: 'bottles', building: 'ceafa', floor: 3),
      item('d', 'Tumbler', category: 'keys', building: 'cics', floor: 2),
    ];
    expect(ids(searchItems(items, lost: false, building: 'cics', floor: 3)), ['a']);
    expect(ids(searchItems(items, lost: true)), ['b']);
    expect(ids(searchItems(items, category: 'keys')), ['d']);
    expect(searchItems(items).length, 4);
  });

  test('the sample tumbler is found by "tumbler", and Found + CICS + 3F is the lunch box', () {
    final tumbler = searchItems(demoItems, q: 'tumbler');
    expect([for (final h in tumbler) h.item.name], ['Vacuum tumbler, black']);
    expect(tumbler.single.matched, ['tumbler']);
    expect(
      [for (final h in searchItems(demoItems, lost: false, building: 'cics', floor: 3)) h.item.name],
      ['Blue lunch box with stickers'],
    );
  });

  test('possibleMatches looks at the other kind of report, same category first, at most 3', () {
    final lost = item('lost', 'Black water bottle', lost: true, category: 'bottles');
    final pool = [
      lost,
      item('f1', 'Black umbrella', category: 'accessories'),
      item('f2', 'Water bottle, black', category: 'bottles'),
      item('f3', 'Black cap', category: 'clothing'),
      item('f4', 'Black bag', category: 'bags'),
      item('l2', 'Black water bottle', lost: true, category: 'bottles'), // same kind: never a match
      item('f5', 'Red pen', category: 'school-supplies'), // no shared word
    ];
    final hits = possibleMatches(lost, pool);
    expect(hits.length, 3);
    expect(hits.first.item.id, 'f2');
    expect(ids(hits), isNot(contains('l2')));
    expect(ids(hits), isNot(contains('f5')));
  });
}

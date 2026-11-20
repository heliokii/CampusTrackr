import 'dart:io';

import 'package:campustrackr/data/places.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  final list = parseBuildings(File('assets/data/batstateu-alangilan.geojson').readAsStringSync());

  test('the campus has 17 buildings, named ones first', () {
    expect(list.length, 17);
    expect(list.take(5).every((b) => b.named), isTrue);
    expect(list.skip(5).every((b) => !b.named), isTrue);
    expect(list[5].name, 'Building 01');
  });

  test('buildings keep their floors and list labels', () {
    final cics = list.firstWhere((b) => b.id == 'cics');
    expect(cics.levels, 5);
    expect(cics.label, 'CICS Building (CICS)');
    expect(list.firstWhere((b) => b.id == 'bldg-01').label, 'Building 01');
  });

  test('categories come from the shared list, with Other as the fallback label', () {
    categories = parseCategories(File('assets/data/categories.json').readAsStringSync());
    expect(categories.length, 12);
    expect(categoryLabel('bottles'), isNot('Other'));
    expect(categoryLabel('nope'), 'Other');
  });
}

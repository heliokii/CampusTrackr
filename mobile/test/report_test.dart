import 'dart:io';

import 'package:campustrackr/data/places.dart';
import 'package:campustrackr/data/report.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  setUpAll(() => buildings = parseBuildings(File('assets/data/batstateu-alangilan.geojson').readAsStringSync()));

  ReportDraft complete() => ReportDraft()
    ..lost = true
    ..name = 'Black umbrella'
    ..categoryId = 'accessories'
    ..buildingId = 'cics'
    ..floor = 3;

  test('a complete draft passes every step', () {
    for (final step in [1, 2, 3, 4]) {
      expect(validateStep(complete(), step), isEmpty, reason: 'step $step');
    }
  });

  test('step 1 needs lost or found', () {
    expect(validateStep(ReportDraft(), 1).keys, ['type']);
  });

  test('step 2 needs a name of 2 to 120 characters and a category', () {
    expect(validateStep(ReportDraft()..name = ' a ', 2).keys, unorderedEquals(['name', 'category']));
    expect(validateStep(complete()..name = 'x' * 121, 2)['name'], 'Keep the name under 120 characters.');
    expect(validateStep(complete()..description = 'x' * 2001, 2).keys, ['description']);
  });

  test('step 3 needs a building and, in a building with floors, a floor that exists', () {
    expect(validateStep(complete()..buildingId = null, 3).keys, ['building']);
    expect(validateStep(complete()..floor = null, 3).keys, ['floor']);
    expect(validateStep(complete()..floor = 9, 3).keys, ['floor']); // CICS has 5 floors
    final gym = complete()
      ..buildingId = 'gym'
      ..floor = null;
    expect(validateStep(gym, 3), isEmpty, reason: 'a one-floor building needs no floor');
    expect(gym.floorToSave, 1);
  });

  test('the time cannot be in the future', () {
    final now = DateTime(2026, 11, 20, 12);
    expect(validateStep(complete()..happenedAt = now.add(const Duration(hours: 1)), 3, now: now).keys, ['when']);
    expect(validateStep(complete()..happenedAt = now.add(const Duration(seconds: 30)), 3, now: now), isEmpty);
  });

  test('step 4 checks everything at once', () {
    expect(validateStep(ReportDraft(), 4).keys, unorderedEquals(['type', 'name', 'category', 'building']));
  });

  test('a draft is pristine until something is entered', () {
    expect(ReportDraft().pristine, isTrue);
    expect((ReportDraft()..name = 'Keys').pristine, isFalse);
    expect((ReportDraft()..lost = false).pristine, isFalse);
  });
}

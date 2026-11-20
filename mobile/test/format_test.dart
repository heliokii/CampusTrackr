import 'package:campustrackr/data/format.dart';
import 'package:campustrackr/data/places.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('ordinal handles teens and hundreds', () {
    expect(
      [1, 2, 3, 4, 11, 12, 13, 21, 22, 23, 101, 111, 112, 113].map(ordinal),
      ['1st', '2nd', '3rd', '4th', '11th', '12th', '13th', '21st', '22nd', '23rd', '101st', '111th', '112th', '113th'],
    );
  });

  test('times show in Manila (UTC+8) whatever the phone zone', () {
    expect(formatWhen(DateTime.utc(2026, 11, 20, 7, 42)), 'Nov 20, 3:42 PM');
    expect(formatWhen(DateTime.utc(2026, 11, 19, 16, 5)), 'Nov 20, 12:05 AM'); // crosses midnight
    expect(formatTime(DateTime.utc(2026, 1, 1, 4)), '12:00 PM');
  });

  test('relative time reads like the web (numeric: auto)', () {
    final now = DateTime.utc(2026, 11, 20, 12);
    String ago(Duration d) => relativeTime(now.subtract(d), now: now);
    expect(ago(Duration.zero), 'now');
    expect(ago(const Duration(seconds: 30)), '30 seconds ago');
    expect(ago(const Duration(minutes: 1)), '1 minute ago');
    expect(ago(const Duration(hours: 2)), '2 hours ago');
    expect(ago(const Duration(hours: 30)), 'yesterday');
    expect(ago(const Duration(days: 3)), '3 days ago');
    expect(ago(const Duration(days: 8)), 'last week');
    expect(ago(const Duration(days: 40)), 'last month');
    expect(ago(const Duration(days: 800)), '2 years ago');
    expect(relativeTime(now.add(const Duration(hours: 3)), now: now), 'in 3 hours');
  });

  test('places read short on cards and in words for sentences', () {
    const cics = Building(id: 'cics', name: 'CICS Building', abbr: 'CICS', levels: 5, named: true);
    const b7 = Building(id: 'bldg-07', name: 'Building 07', abbr: '', levels: 1, named: false);
    expect(placeShort(cics, 3), 'CICS · 3F');
    expect(placeShort(b7, 1), 'Building 07 · 1F');
    expect(placeLong(cics, 3), 'CICS Building, 3rd floor');
    expect(placeLong(b7, 1), 'Building 07');
  });
}

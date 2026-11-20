import 'dart:io';

import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/data/places.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  setUpAll(() => buildings = parseBuildings(File('assets/data/batstateu-alangilan.geojson').readAsStringSync()));

  final row = {
    'id': '3f1c',
    'report_type': 'found',
    'item_name': 'Vacuum tumbler, black',
    'category_id': 'bottles',
    'description': null,
    'building_id': 'ceafa',
    'floor': 1,
    'happened_at': '2026-11-20T01:00:00+00:00',
    'created_at': '2026-11-20T02:00:00+00:00',
    'status': 'pending_claim',
    'item_photos': [
      {'path': '3f1c/1.webp', 'position': 1},
      {'path': '3f1c/0.webp', 'position': 0},
    ],
  };

  test('fromRow maps a Supabase row, with photos in position order', () {
    final it = Item.fromRow(row, photoUrl: (p) => 'https://cdn/$p');
    expect(it.lost, isFalse);
    expect(it.description, '');
    expect(it.status, ItemStatus.pendingClaim);
    expect(it.open, isTrue);
    expect(it.createdAt, DateTime.utc(2026, 11, 20, 2));
    expect(it.photos, ['https://cdn/3f1c/0.webp', 'https://cdn/3f1c/1.webp']);
  });

  test('status text and Return Path step follow the item status', () {
    final found = Item.fromRow({...row, 'status': 'active'}, photoUrl: (p) => p);
    final lost = Item.fromRow({...row, 'status': 'active', 'report_type': 'lost'}, photoUrl: (p) => p);
    expect(statusText(found), 'Waiting for its owner');
    expect(statusText(lost), 'Still missing');
    expect(statusText(Item.fromRow(row, photoUrl: (p) => p)), 'Claim pending');
    expect([for (final s in ItemStatus.values) returnStep(s)], [1, 2, 4, 1]);
  });

  test('share text names the item and place, never the reporter', () {
    final it = Item.fromRow(row, photoUrl: (p) => p);
    expect(shareText(it), 'Found: Vacuum tumbler, black, at CEAFA · 1F. Is it yours? Search for it on CampusTrackr.');
    expect(
      shareText(Item.fromRow({...row, 'report_type': 'lost'}, photoUrl: (p) => p)),
      startsWith('Lost: Vacuum tumbler, black, around CEAFA · 1F.'),
    );
    expect(shareText(it), isNot(contains('verified student')));
  });
}

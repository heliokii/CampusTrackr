import 'dart:typed_data';

import 'package:campustrackr/data/claims.dart';
import 'package:campustrackr/data/demo_items.dart';
import 'package:campustrackr/data/desk.dart';
import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/screens/desk_screen.dart';
import 'package:campustrackr/widgets/form/field.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

import 'app_test.dart' show meetsAccessibilityGuidelines;
import 'screen_host.dart';

Item _demo(String name) => demoItems.firstWhere((i) => i.name == name);

Claim _claim(Item item, ClaimStatus status, {int hoursAgo = 1}) => Claim(
  id: 'claim-${item.id}-${status.name}',
  itemId: item.id,
  proof: 'A sticker of a cat under the lid',
  status: status,
  createdAt: DateTime.now().subtract(Duration(hours: hoursAgo)),
);

final _tumbler = _demo('Vacuum tumbler, black');
final _umbrella = _demo('Black umbrella with wooden handle');
final _bottle = _demo('Green water bottle');

final _desk = (
  staff: true,
  items: [
    DeskItem(item: _tumbler, shelf: 'A-01', loggedAt: DateTime.now()),
    DeskItem(item: _umbrella, shelf: 'B-04', loggedAt: DateTime.now(), claims: [_claim(_umbrella, ClaimStatus.pending)]),
    DeskItem(item: _bottle, shelf: 'C-02', loggedAt: DateTime.now(), claims: [_claim(_bottle, ClaimStatus.approved)]),
    DeskItem(
      item: _demo('Blue lunch box with stickers'),
      shelf: 'C-03',
      loggedAt: DateTime.now(),
      releasedAt: DateTime.utc(2026, 11, 21, 2, 5),
      releasedByMe: true,
    ),
  ],
);

Future<void> _pumpDesk(
  WidgetTester tester, {
  Future<Desk> Function()? load,
  Future<void> Function(String)? release,
  Future<({String id, int failedPhotos})> Function(Map<String, dynamic>, List<Uint8List>, String)? log,
  Brightness brightness = Brightness.light,
  double textScale = 1,
}) => pumpAlone(
  tester,
  DeskScreen(
    load: load ?? () async => _desk,
    release: release ?? (_) async {},
    log: log ?? (row, _, _) async => (id: row['id'] as String, failedPhotos: 0),
  ),
  brightness: brightness,
  textScale: textScale,
);

void main() {
  test('where an item stands at the desk', () {
    expect(_desk.items.map((d) => d.status), [DeskStatus.onShelf, DeskStatus.onShelf, DeskStatus.toRelease, DeskStatus.released]);
    final reopened = DeskItem(
      item: _umbrella,
      shelf: 'B-04',
      loggedAt: DateTime.now(),
      claims: [_claim(_umbrella, ClaimStatus.rejected)],
    );
    expect(reopened.status, DeskStatus.onShelf); // a rejected claim puts it back on the shelf
  });

  test('a desk row reads its item, newest claim first, and who released it', () {
    final d = DeskItem.fromRow({
      'shelf': 'B-04',
      'logged_at': '2026-11-20T01:00:00Z',
      'released_at': '2026-11-21T02:05:00Z',
      'released_by': 'dee',
      'items': {
        'id': 'i1',
        'report_type': 'found',
        'item_name': 'Sample item: blue umbrella',
        'category_id': 'accessories',
        'description': '',
        'building_id': 'cics',
        'floor': 2,
        'happened_at': '2026-11-20T00:30:00Z',
        'status': 'resolved',
        'created_at': '2026-11-20T01:00:00Z',
        'claims': [
          {'id': 'old', 'item_id': 'i1', 'proof': 'An older claim, rejected', 'status': 'rejected', 'created_at': '2026-11-20T02:00:00Z'},
          {'id': 'new', 'item_id': 'i1', 'proof': 'A crack near the tip', 'status': 'approved', 'created_at': '2026-11-20T05:00:00Z'},
        ],
      },
    }, me: 'dee');
    expect(d.item.name, 'Sample item: blue umbrella');
    expect(d.latest!.id, 'new');
    expect(d.releasedByMe, isTrue);
    expect(d.status, DeskStatus.released);
  });

  test('a shelf label is needed, and short', () {
    expect(validateShelf('  '), 'Add where it is kept, like "B-04" or "Box 3".');
    expect(validateShelf('x' * 41), 'Keep it under 40 characters.');
    expect(validateShelf('B-04'), isNull);
  });

  testWidgets('the shelves, a claim to check, a release and its record', (tester) async {
    final released = <String>[];
    var loads = 0;
    await _pumpDesk(
      tester,
      load: () async {
        loads++;
        return _desk;
      },
      release: (id) async => released.add(id),
    );
    expect(find.text('03'), findsOneWidget); // three items not yet released
    expect(find.text('SHELF A-01'), findsOneWidget);
    expect(find.text('CLAIM TO CHECK'), findsOneWidget);
    expect(find.text('A sticker of a cat under the lid'), findsOneWidget);
    expect(find.text('Approve claim'), findsOneWidget);

    await tapVisible(tester, find.text('To release'));
    expect(find.text('Green water bottle'), findsOneWidget);
    expect(find.text('Black umbrella with wooden handle'), findsNothing);
    await tapVisible(tester, find.text('Release to owner'));
    expect(find.text('Release Green water bottle?'), findsOneWidget);
    await tapVisible(tester, find.text('Release item'));
    expect(released, [_bottle.id]);
    expect(find.text('Released. This report is now closed.'), findsOneWidget);
    expect(loads, 2); // the list loads again after the release

    await tapVisible(tester, find.text('Released'));
    expect(find.text('Released Nov 21, 10:05 AM by you.'), findsOneWidget);
  });

  testWidgets('anyone but desk staff is told the page is not for them', (tester) async {
    await _pumpDesk(tester, load: () async => (staff: false, items: const <DeskItem>[]));
    expect(find.text('This page is for the security desk.'), findsOneWidget);
    expect(find.text('Log a surrendered item'), findsNothing);
  });

  testWidgets('a failed load says what to do', (tester) async {
    await _pumpDesk(tester, load: () => Future.error(StateError('offline')));
    expect(find.text("Couldn't load the desk."), findsOneWidget);
    expect(find.text('Try again'), findsOneWidget);
  });

  testWidgets('an item handed in is logged with its shelf, and trying again keeps its id', (tester) async {
    final logged = <(String, String, String)>[];
    var fail = true;
    await _pumpDesk(
      tester,
      log: (row, _, shelf) async {
        logged.add((row['id'] as String, row['item_name'] as String, shelf));
        if (fail) throw StateError('no answer');
        return (id: row['id'] as String, failedPhotos: 0);
      },
    );
    await tapVisible(tester, find.text('Log a surrendered item'));
    expect(find.text('Log a surrendered item'), findsWidgets);
    await tapVisible(tester, find.text('Log item'));
    expect(find.text('Name the item in a few words, like "black umbrella".'), findsOneWidget);
    expect(find.text('Pick the closest category.'), findsOneWidget);
    expect(find.text('Pick the building.'), findsOneWidget);
    expect(find.text('Add where it is kept, like "B-04" or "Box 3".'), findsOneWidget);
    expect(logged, isEmpty);

    await tester.enterText(find.byType(TextField).first, 'Blue umbrella');
    await tapVisible(tester, find.text('Accessories'));
    await tapVisible(tester, find.text('Choose a building'));
    await tapVisible(tester, find.text('CICS Building (CICS)'));
    await tapVisible(tester, find.text('2F'));
    await tester.enterText(find.descendant(of: find.widgetWithText(Field, 'Shelf or box'), matching: find.byType(TextField)), 'B-04');
    await tapVisible(tester, find.text('Log item'));
    expect(find.text("Couldn't log the item. Check your connection and try again."), findsOneWidget);

    fail = false;
    await tapVisible(tester, find.text('Log item'));
    expect(logged, hasLength(2));
    expect(logged.first.$1, logged.last.$1); // the same report, filed once
    expect(logged.last.$2, 'Blue umbrella');
    expect(logged.last.$3, 'B-04');
    expect(find.text('Logged on shelf B-04.'), findsOneWidget);
    expect(find.text('Security desk'), findsWidgets); // back at the desk
  });

  for (final brightness in Brightness.values) {
    testWidgets('the desk and its intake form pass the accessibility guidelines (${brightness.name})', (tester) async {
      final semantics = tester.ensureSemantics();
      await _pumpDesk(tester, brightness: brightness);
      await meetsAccessibilityGuidelines(tester);
      await tapVisible(tester, find.text('To release'));
      await tapVisible(tester, find.text('Release to owner'));
      await meetsAccessibilityGuidelines(tester); // the release sheet
      await tapVisible(tester, find.text('Cancel'));
      await tapVisible(tester, find.text('Log a surrendered item'));
      await meetsAccessibilityGuidelines(tester);
      semantics.dispose();
    });
  }

  testWidgets('the desk lays out at 200% text size', (tester) async {
    await _pumpDesk(tester, textScale: 2);
    expect(tester.takeException(), isNull);
    await tapVisible(tester, find.text('To release'));
    expect(tester.takeException(), isNull);
    await tapVisible(tester, find.text('Log a surrendered item'));
    expect(tester.takeException(), isNull);
  });
}

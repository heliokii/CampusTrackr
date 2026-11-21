import 'package:campustrackr/data/claims.dart';
import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/data/notifications.dart';
import 'package:campustrackr/screens/claim_sheet.dart';
import 'package:campustrackr/screens/dashboard_screen.dart';
import 'package:campustrackr/widgets/common/notification_bell.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

import 'app_test.dart' show meetsAccessibilityGuidelines;
import 'screen_host.dart';

final _now = DateTime.now().toUtc();

Item _item(String id, String name, {ItemStatus status = ItemStatus.active}) => Item(
  id: id,
  lost: false,
  name: name,
  categoryId: 'bottles',
  description: '',
  buildingId: 'ceafa',
  floor: 1,
  happenedAt: _now.subtract(const Duration(hours: 3)),
  createdAt: _now.subtract(const Duration(hours: 2)),
  status: status,
);

final _tumbler = _item('i1', 'Vacuum tumbler, black', status: ItemStatus.pendingClaim);
final _wallet = _item('i2', 'Brown leather wallet');

final Dashboard _sample = (
  received: [
    Claim(id: 'c1', itemId: 'i1', proof: 'A scratch shaped like a 7 under the base', status: ClaimStatus.pending, createdAt: _now, item: _tumbler),
  ],
  mine: [
    Claim(
      id: 'c2',
      itemId: 'i2',
      proof: 'Two library cards inside',
      status: ClaimStatus.rejected,
      rejectReason: 'The cards inside are different.',
      createdAt: _now,
      item: _wallet,
    ),
  ],
  reports: [_tumbler],
);

void main() {
  testWidgets('the Claims tab shows claims to decide, my claims and my reports', (tester) async {
    await pumpAlone(tester, DashboardScreen(load: () async => _sample));
    expect(find.text('Claims and reports'), findsWidgets);
    expect(find.text('WAITING FOR YOU'), findsOneWidget);
    expect(find.text('THEIR PROOF'), findsOneWidget);
    expect(find.text('A scratch shaped like a 7 under the base'), findsOneWidget);

    await tapVisible(tester, find.text('Reject'));
    expect(find.text('Reject this claim?'), findsOneWidget);
    expect(find.text('Reason (optional)'), findsOneWidget);
    await tapVisible(tester, find.text('Cancel'));
    expect(find.text('Reject this claim?'), findsNothing);

    await tapVisible(tester, find.text('Approve claim'));
    expect(find.text('Approve this claim?'), findsOneWidget);
    expect(find.text('Reason (optional)'), findsNothing);
    await tapVisible(tester, find.text('Cancel'));

    await tapVisible(tester, find.text('My claims'));
    expect(find.text('Not approved. The finder said: "The cards inside are different."'), findsOneWidget);
    await tapVisible(tester, find.text('My reports'));
    expect(find.text('Vacuum tumbler, black'), findsOneWidget);
  });

  testWidgets('an approved claim leads to its chat, on both sides', (tester) async {
    final approved = Claim(id: 'c3', itemId: 'i1', proof: 'A cat sticker on the lid', status: ClaimStatus.approved, createdAt: _now, item: _tumbler);
    await pumpAlone(tester, DashboardScreen(load: () async => (received: [approved], mine: [approved], reports: <Item>[])));
    expect(find.text('You approved this claim. Plan the handover in a private chat.'), findsOneWidget);
    expect(find.text('Open chat'), findsOneWidget);
    await tapVisible(tester, find.text('My claims'));
    expect(find.text('Approved. A private chat is open to plan the handover.'), findsOneWidget);
    expect(find.text('Open chat'), findsOneWidget);
  });

  testWidgets('empty and failed loads say what to do next', (tester) async {
    await pumpAlone(tester, DashboardScreen(load: () async => (received: <Claim>[], mine: <Claim>[], reports: <Item>[])));
    expect(find.text('No claims on your reports yet.'), findsOneWidget);
    await tapVisible(tester, find.text('My reports'));
    expect(find.text('Report an item'), findsOneWidget);

    await pumpAlone(tester, DashboardScreen(load: () async => throw StateError('offline')));
    expect(find.text("Couldn't load your claims."), findsOneWidget);
  });

  testWidgets('a claim needs a detail before it is sent', (tester) async {
    await pumpAlone(
      tester,
      Builder(
        builder: (context) => Scaffold(
          body: Center(child: TextButton(onPressed: () => showClaimSheet(context, _wallet), child: const Text('Open'))),
        ),
      ),
    );
    await tapVisible(tester, find.text('Open'));
    expect(find.text('Is this yours?'), findsOneWidget);
    expect(find.text('The finder sees your proof. Your contact details stay hidden.'), findsOneWidget);
    await tapVisible(tester, find.text('Send claim'));
    expect(find.text("Add a detail that isn't in the photo, like a mark or a sticker."), findsOneWidget);
    await tapVisible(tester, find.text('Cancel'));
    expect(find.text('Is this yours?'), findsNothing);
  });

  testWidgets('the bell counts unread notifications and lists them with a New mark', (tester) async {
    final notifications = await pumpAlone(tester, Scaffold(appBar: AppBar(actions: const [NotificationBell()])));
    notifications.debugShow([
      AppNotification(id: 'n1', kind: NotificationKind.claimReceived, itemId: 'i1', itemName: 'Vacuum tumbler, black', createdAt: _now),
      AppNotification(id: 'n2', kind: NotificationKind.claimRejected, itemId: 'i2', itemName: 'Brown leather wallet', createdAt: _now),
      AppNotification(id: 'n3', kind: NotificationKind.claimApproved, itemId: 'i3', itemName: 'Keys', createdAt: _now, read: true),
    ]);
    await tester.pump();
    expect(find.byTooltip('Notifications, 2 new'), findsOneWidget);
    expect(find.text('2'), findsOneWidget);

    await tester.tap(find.byTooltip('Notifications, 2 new'));
    await tester.pumpAndSettle();
    expect(find.text('Someone claimed Vacuum tumbler, black. Check their proof.'), findsOneWidget);
    expect(find.text('NEW'), findsNWidgets(2)); // marked read on opening, but still marked while the list is open
    expect(notifications.unread, 0);
  });

  for (final brightness in Brightness.values) {
    testWidgets('the Claims tab and the claim sheet pass the accessibility guidelines (${brightness.name})', (tester) async {
      final semantics = tester.ensureSemantics();
      await pumpAlone(tester, DashboardScreen(load: () async => _sample), brightness: brightness);
      await meetsAccessibilityGuidelines(tester);
      await tapVisible(tester, find.text('Reject'));
      await meetsAccessibilityGuidelines(tester);
      semantics.dispose();
    });
  }

  testWidgets('the Claims tab lays out at 200% text size', (tester) async {
    await pumpAlone(tester, DashboardScreen(load: () async => _sample), textScale: 2);
    expect(tester.takeException(), isNull);
    await tapVisible(tester, find.text('My claims'));
    expect(tester.takeException(), isNull);
  });
}

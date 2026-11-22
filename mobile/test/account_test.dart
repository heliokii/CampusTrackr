import 'package:campustrackr/data/account.dart';
import 'package:campustrackr/data/claims.dart';
import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/data/settings.dart';
import 'package:campustrackr/screens/account_screen.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:supabase_flutter/supabase_flutter.dart' show FunctionException;

import 'app_test.dart' show meetsAccessibilityGuidelines, openApp;
import 'screen_host.dart';

final _now = DateTime.now().toUtc();

Item _item(String id, ItemStatus status) => Item(
  id: id,
  lost: false,
  name: 'Sample item $id',
  categoryId: 'bottles',
  description: '',
  buildingId: 'cics',
  floor: 3,
  happenedAt: _now,
  createdAt: _now,
  status: status,
);

const Account _ana = (name: 'Ana Reyes', email: 'ana@example.edu', avatarPath: null, reports: 3, returned: 1, claims: 2, staff: false);

AccountScreen _account({Future<Account> Function()? load, Future<void> Function()? delete}) => AccountScreen(
  load: load ?? () async => _ana,
  upload: (_) async => 'me/avatar.webp',
  photoUrl: (_) async => throw StateError('no network'),
  delete: delete ?? () async {},
);

void main() {
  testWidgets('deleting the account asks first, then deletes it and leaves', (tester) async {
    var deleted = 0;
    await pumpAlone(tester, _account(delete: () async => deleted++));
    await tapVisible(tester, find.text('Delete account'));
    expect(find.text('Delete your account?'), findsOneWidget);
    await tapVisible(tester, find.text('Cancel'));
    expect(deleted, 0);

    await tapVisible(tester, find.text('Delete account'));
    await tapVisible(tester, find.text('Delete my account'));
    expect(deleted, 1);
    expect(find.text('Your account and everything in it were deleted.'), findsOneWidget);
  });

  testWidgets('a desk account is sent to the security office, and staff get the desk', (tester) async {
    await pumpAlone(
      tester,
      _account(
        load: () async => (name: 'Dee', email: 'dee@example.edu', avatarPath: null, reports: 0, returned: 0, claims: 0, staff: true),
        delete: () => Future.error(const FunctionException(status: 409)),
      ),
    );
    expect(find.text('Open the security desk'), findsOneWidget);
    await tapVisible(tester, find.text('Delete account'));
    await tapVisible(tester, find.text('Delete my account'));
    expect(find.text('Desk accounts are removed by the campus security office. Ask them to close this one.'), findsOneWidget);
  });

  setUp(() => SharedPreferences.setMockInitialValues({}));
  tearDown(() {
    themeMode.value = ThemeMode.system;
    seenHome = false;
  });

  test('the theme choice and the welcome survive a restart', () async {
    await loadSettings();
    expect(themeMode.value, ThemeMode.system);
    expect(seenHome, isFalse);
    await setThemeMode(ThemeMode.dark);
    await markHomeSeen();
    // a restart: what was in memory is gone, what was saved comes back
    themeMode.value = ThemeMode.system;
    seenHome = false;
    await loadSettings();
    expect(themeMode.value, ThemeMode.dark);
    expect(seenHome, isTrue);
  });

  test('an unknown saved theme falls back to the phone', () async {
    SharedPreferences.setMockInitialValues({'theme': 'sepia'});
    await loadSettings();
    expect(themeMode.value, ThemeMode.system);
  });

  test('initials come from the first two words of the name', () {
    expect(initials('Ana Reyes'), 'AR');
    expect(initials('  ana  maria reyes '), 'AM');
    expect(initials('Ben'), 'B');
    expect(initials(''), '');
  });

  test('items returned counts both ways home: my reports returned, and what I got back', () {
    final Dashboard d = (
      received: const [],
      mine: [
        Claim(id: 'c1', itemId: 'a', proof: 'x', status: ClaimStatus.approved, createdAt: _now, item: _item('a', ItemStatus.resolved)),
        Claim(id: 'c2', itemId: 'b', proof: 'x', status: ClaimStatus.approved, createdAt: _now, item: _item('b', ItemStatus.pendingClaim)),
        Claim(id: 'c3', itemId: 'c', proof: 'x', status: ClaimStatus.rejected, createdAt: _now, item: _item('c', ItemStatus.resolved)),
      ],
      reports: [_item('d', ItemStatus.resolved), _item('e', ItemStatus.active)],
    );
    expect(returnedCount(d), 2);
  });

  testWidgets('Account shows the profile, the counts and the theme setting', (tester) async {
    await pumpAlone(tester, _account());
    expect(find.text('Ana Reyes'), findsOneWidget);
    expect(find.text('ana@example.edu'), findsOneWidget);
    expect(find.text('AR'), findsOneWidget); // no photo yet: initials
    expect(find.bySemanticsLabel('3 reports filed'), findsOneWidget);
    expect(find.bySemanticsLabel('1 items returned'), findsOneWidget);
    expect(find.text('02'), findsOneWidget);

    await tapVisible(tester, find.text('Dark'));
    expect(themeMode.value, ThemeMode.dark);
    expect((await SharedPreferences.getInstance()).getString('theme'), 'dark');
  });

  testWidgets('a failed load says what to do next', (tester) async {
    await pumpAlone(tester, _account(load: () async => throw StateError('offline')));
    expect(find.text("Couldn't load your account."), findsOneWidget);
    expect(find.text('Theme'), findsOneWidget); // the theme setting works without the network
  });

  for (final brightness in Brightness.values) {
    testWidgets('Account and Home pass the accessibility guidelines (${brightness.name})', (tester) async {
      final semantics = tester.ensureSemantics();
      await pumpAlone(tester, _account(), brightness: brightness);
      await meetsAccessibilityGuidelines(tester);
      await tapVisible(tester, find.text('Delete account'));
      await meetsAccessibilityGuidelines(tester); // the delete sheet
      await tapVisible(tester, find.text('Cancel'));
      await openApp(tester, '/home', brightness: brightness);
      await meetsAccessibilityGuidelines(tester);
      semantics.dispose();
    });
  }

  testWidgets('Account and Home lay out at 200% text size', (tester) async {
    await pumpAlone(tester, _account(), textScale: 2);
    expect(tester.takeException(), isNull);
    await openApp(tester, '/home', textScale: 2);
    expect(tester.takeException(), isNull);
  });

  testWidgets('Home sends the owner to search and remembers it was seen', (tester) async {
    await openApp(tester, '/home');
    expect(find.bySemanticsLabel('CampusTrackr'), findsOneWidget);
    expect(find.text('How it gets back'), findsOneWidget);
    await tapVisible(tester, find.text('I lost something'));
    expect(find.text('Lost and found'), findsOneWidget);
    expect(seenHome, isTrue);
  });

  testWidgets('Home sends the finder to report, signing in first', (tester) async {
    await openApp(tester, '/home');
    await tapVisible(tester, find.text('I found something'));
    expect(find.text('Sign in to claim and report'), findsWidgets);
  });
}

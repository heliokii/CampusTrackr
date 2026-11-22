// Renders the app's screens to PNGs with the real fonts and icons, on sample data, at 360 dp in light and dark:
// for design reviews without a phone, and as a start for store screenshots. Not part of `flutter test`; from mobile/:
//   flutter test tool/screens_test.dart          → build/screens/<screen>-<theme>.png
// The campus map is drawn without its 3D canvas (a platform view, which tests can't render).
import 'dart:io';
import 'dart:ui' as ui;

import 'package:campustrackr/data/campus_map.dart';
import 'package:campustrackr/data/chat.dart';
import 'package:campustrackr/data/claims.dart';
import 'package:campustrackr/data/demo_items.dart';
import 'package:campustrackr/data/desk.dart';
import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/screens/account_screen.dart';
import 'package:campustrackr/screens/chat_screen.dart';
import 'package:campustrackr/screens/dashboard_screen.dart';
import 'package:campustrackr/screens/desk_screen.dart';
import 'package:campustrackr/screens/map_screen.dart';
import 'package:campustrackr/screens/report_screen.dart';
import 'package:campustrackr/screens/thread_screen.dart';
import 'package:flutter/rendering.dart' show OffsetLayer;
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';

import '../test/app_test.dart' show openApp;
import '../test/screen_host.dart';

Future<void> _fonts() async {
  for (final (family, file) in [
    ('Archivo', 'assets/fonts/Archivo.ttf'),
    ('IBM Plex Mono', 'assets/fonts/IBMPlexMono-Medium.ttf'),
    ('packages/lucide_icons_flutter/Lucide', 'packages/lucide_icons_flutter/assets/lucide.ttf'),
  ]) {
    await (FontLoader(family)..addFont(rootBundle.load(file))).load();
  }
}

Future<void> _shot(WidgetTester tester, String name) async {
  await tester.pumpAndSettle();
  final view = tester.binding.renderViews.first;
  await tester.runAsync(() async {
    final layer = view.debugLayer! as OffsetLayer;
    // the view layer already scales to physical pixels
    final image = await layer.toImage(view.paintBounds);
    final png = await image.toByteData(format: ui.ImageByteFormat.png);
    File('build/screens/$name.png')
      ..createSync(recursive: true)
      ..writeAsBytesSync(png!.buffer.asUint8List());
  });
}

Item _demo(String name) => demoItems.firstWhere((i) => i.name == name);
final _now = DateTime.now();

Claim _claim(Item item, ClaimStatus status) => Claim(
  id: 'claim-${item.id}',
  itemId: item.id,
  proof: 'There is a small cat sticker under the lid, and a dent near the base.',
  status: status,
  createdAt: _now.subtract(const Duration(hours: 2)),
  item: item,
);

void main() {
  setUpAll(() async {
    TestWidgetsFlutterBinding.ensureInitialized();
    await _fonts();
  });

  // long screens in full, light only
  testWidgets('long screens', (tester) async {
    for (final (name, path) in [('item-found', '/item/sample-01'), ('home', '/home')]) {
      await openApp(tester, path);
      tester.view.physicalSize = const Size(720, 3400);
      await _shot(tester, '$name-long');
    }
    await pumpAlone(
      tester,
      AccountScreen(
        load: () async => (name: 'Ana Reyes', email: 'ana.reyes@g.batstate-u.edu.ph', avatarPath: null, reports: 3, returned: 1, claims: 2, staff: false),
        upload: (_) async => '',
        photoUrl: (_) async => throw StateError('no photo'),
        delete: () async {},
      ),
    );
    tester.view.physicalSize = const Size(720, 2400);
    await _shot(tester, 'account-long');
    await pumpAlone(tester, const ReportScreen(type: 'found', name: 'Black umbrella', building: 'cics', floor: '3'));
    tester.view.physicalSize = const Size(720, 3400);
    await tester.tap(find.text('Accessories'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Next'));
    await tester.pumpAndSettle();
    await _shot(tester, 'report-3-long');
    await tester.tap(find.text('Next'));
    await _shot(tester, 'report-4-long');
  });

  for (final brightness in Brightness.values) {
    final t = brightness.name;

    testWidgets('screens in $t', (tester) async {
      tester.view.physicalSize = const Size(720, 1600);
      for (final (name, path) in [
        ('browse', '/'),
        ('home', '/home'),
        ('item-found', '/item/sample-01'),
        ('item-lost', '/item/sample-10'),
        ('auth', '/auth'),
        ('forgot', '/forgot-password'),
        ('not-found', '/no-such-page'),
      ]) {
        await openApp(tester, path, brightness: brightness);
        tester.view.physicalSize = const Size(720, 1600);
        await _shot(tester, '$name-$t');
      }

      final campus = await tester.runAsync(loadCampus);
      await pumpAlone(tester, MapScreen(showMap: false, load: () async => campus!, loadItems: () async => demoItems), brightness: brightness);
      tester.view.physicalSize = const Size(720, 1600);
      await _shot(tester, 'map-$t');

      await pumpAlone(tester, const ReportScreen(), brightness: brightness);
      tester.view.physicalSize = const Size(720, 1600);
      await _shot(tester, 'report-1-$t');
      await pumpAlone(tester, const ReportScreen(type: 'found', name: 'Black umbrella', building: 'cics', floor: '3'), brightness: brightness);
      tester.view.physicalSize = const Size(720, 1600);
      await _shot(tester, 'report-2-$t');

      final tumbler = _demo('Vacuum tumbler, black');
      final bottle = _demo('Green water bottle');
      final umbrella = _demo('Black umbrella with wooden handle');
      await pumpAlone(
        tester,
        DashboardScreen(
          load: () async => (
            received: [_claim(tumbler, ClaimStatus.pending), _claim(bottle, ClaimStatus.approved)],
            mine: [_claim(umbrella, ClaimStatus.pending)],
            reports: [tumbler, bottle],
          ),
        ),
        brightness: brightness,
      );
      tester.view.physicalSize = const Size(720, 1600);
      await _shot(tester, 'claims-$t');

      final chat = Conversation(
        claimId: 'c1',
        finder: true,
        createdAt: _now.subtract(const Duration(hours: 3)),
        item: bottle,
        messages: [
          ChatMessage(id: 'm3', body: 'Great, see you at 4.', mine: false, createdAt: _now.subtract(const Duration(minutes: 5))),
          ChatMessage(id: 'm2', body: 'Can we meet at the Library guard desk at 4 PM?', mine: true, createdAt: _now.subtract(const Duration(minutes: 9))),
          ChatMessage(id: 'm1', body: 'Hi, thanks for approving. When can I pick it up?', mine: false, createdAt: _now.subtract(const Duration(minutes: 20))),
        ],
      );
      await pumpAlone(tester, ChatScreen(load: () async => [chat]), brightness: brightness);
      tester.view.physicalSize = const Size(720, 1600);
      await _shot(tester, 'chats-$t');
      await pumpAlone(
        tester,
        ThreadScreen(
          id: 'c1',
          load: (_) async => chat,
          send: (_, body) async => ChatMessage(id: 'x', body: body, mine: true, createdAt: _now),
          listen: (_, _) => () {},
          markReturned: (_) async {},
        ),
        brightness: brightness,
      );
      tester.view.physicalSize = const Size(720, 1600);
      await _shot(tester, 'thread-$t');

      await pumpAlone(
        tester,
        AccountScreen(
          load: () async => (name: 'Ana Reyes', email: 'ana.reyes@g.batstate-u.edu.ph', avatarPath: null, reports: 3, returned: 1, claims: 2, staff: true),
          upload: (_) async => '',
          photoUrl: (_) async => throw StateError('no photo'),
          delete: () async {},
        ),
        brightness: brightness,
      );
      tester.view.physicalSize = const Size(720, 1600);
      await _shot(tester, 'account-$t');

      await pumpAlone(
        tester,
        DeskScreen(
          load: () async => (
            staff: true,
            items: [
              DeskItem(item: tumbler, shelf: 'A-01', loggedAt: _now.subtract(const Duration(hours: 5)), claims: [_claim(tumbler, ClaimStatus.pending)]),
              DeskItem(item: umbrella, shelf: 'B-04', loggedAt: _now.subtract(const Duration(days: 1))),
            ],
          ),
        ),
        brightness: brightness,
      );
      tester.view.physicalSize = const Size(720, 1600);
      await _shot(tester, 'desk-$t');
    });
  }
}

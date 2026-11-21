import 'dart:io';

import 'package:campustrackr/data/auth.dart';
import 'package:campustrackr/data/campus_map.dart';
import 'package:campustrackr/data/demo_items.dart';
import 'package:campustrackr/data/notifications.dart';
import 'package:campustrackr/data/places.dart';
import 'package:campustrackr/screens/map_screen.dart';
import 'package:campustrackr/theme/tokens.dart';
import 'package:campustrackr/widgets/common/auth_scope.dart';
import 'package:campustrackr/widgets/common/notifications_scope.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'app_test.dart' show meetsAccessibilityGuidelines;
import 'screen_host.dart' show tapVisible;

// tests run from mobile/, next to the bundled copy of the campus map
final _geojson = File('assets/data/batstateu-alangilan.geojson').readAsStringSync();
final _campus = parseCampus(_geojson);

List<Map<String, dynamic>> _slabs(Map<String, dynamic> fc) => (fc['features'] as List).cast<Map<String, dynamic>>();
Map<String, dynamic> _slab(Map<String, dynamic> fc, String id) => _slabs(fc).firstWhere((f) => f['id'] == id);
int _levels(String id) => _campus.buildings.firstWhere((b) => b['properties']['id'] == id)['properties']['levels'] as int;

/// The map screen without its map (platform views don't draw in tests), with routes for where its actions lead.
Future<void> _pumpMap(WidgetTester tester, {Brightness brightness = Brightness.light, double textScale = 1}) async {
  tester.view.physicalSize = const Size(720, 1560);
  tester.view.devicePixelRatio = 2;
  tester.platformDispatcher.platformBrightnessTestValue = brightness;
  tester.platformDispatcher.textScaleFactorTestValue = textScale;
  addTearDown(tester.view.reset);
  addTearDown(tester.platformDispatcher.clearAllTestValues);
  if (buildings.isEmpty) await tester.runAsync(loadPlaces);
  final auth = AuthController();
  final notifications = NotificationsController(auth);
  addTearDown(notifications.dispose);
  Widget page(String text) => Scaffold(body: Center(child: Text(text)));
  final router = GoRouter(
    routes: [
      GoRoute(path: '/', builder: (_, _) => MapScreen(showMap: false, load: () async => _campus, loadItems: () async => demoItems)),
      GoRoute(path: '/browse', builder: (_, state) => page('Browse ${state.uri.query}')),
      GoRoute(path: '/auth', builder: (_, state) => page('Sign in ${state.uri.queryParameters['next']}')),
    ],
  );
  await tester.pumpWidget(
    AuthScope(
      auth: auth,
      child: NotificationsScope(
        notifications: notifications,
        child: MaterialApp.router(theme: buildTheme(Brightness.light), darkTheme: buildTheme(Brightness.dark), routerConfig: router),
      ),
    ),
  );
  await tester.pumpAndSettle();
}

void main() {
  test('the campus has its outline, roads and 17 buildings', () {
    expect(_campus.outline['properties']['kind'], 'campus');
    expect((_campus.roads['features'] as List), isNotEmpty);
    expect(_campus.buildings, hasLength(17));
    final b = _campus.bounds;
    expect(b.sw.$1, lessThan(b.ne.$1));
    expect(b.sw.$2, lessThan(b.ne.$2));
    expect(b.sw.$1, closeTo(13.78, .01));
    expect(b.sw.$2, closeTo(121.07, .01));
    final cics = _campus.center('cics')!;
    expect(cics.$1, closeTo(13.7837, .001));
    expect(cics.$2, closeTo(121.0741, .001));
    expect(_campus.center('nowhere'), isNull);
  });

  test('every floor of every building is one slab, stacked with a gap', () {
    final fc = floorSlabs(_campus);
    final total = _campus.buildings.fold<int>(0, (n, b) => n + (b['properties']['levels'] as int));
    expect(_slabs(fc), hasLength(total));
    expect({for (final f in _slabs(fc)) f['id']}, hasLength(total)); // ids are unique, for taps
    final second = _slab(fc, 'cics-2')['properties'] as Map;
    expect(second['bid'], 'cics');
    expect(second['floor'], 2);
    expect(second['base'], 3.5);
    expect(second['top'], closeTo(6.4, 1e-9)); // 7 m less the gap
    final gym = _campus.buildings.firstWhere((b) => b['properties']['id'] == 'gym')['properties'] as Map;
    expect(_slab(fc, 'gym-1')['properties']['top'], gym['floor_h']); // one floor: no gap
  });

  test('picking a floor colors it orange and hides the floors above it', () {
    final fc = floorSlabs(_campus, selected: 'cics', floor: 3);
    expect(_slabs(fc).where((f) => f['properties']['bid'] == 'cics'), hasLength(3));
    expect(_slab(fc, 'cics-3')['properties']['color'], hex(mapPicked));
    expect(_slab(fc, 'cics-1')['properties']['color'], hex(mapSelected));
    // a whole building, no floor picked
    final all = floorSlabs(_campus, selected: 'cics');
    expect(_slabs(all).where((f) => f['properties']['bid'] == 'cics'), hasLength(_levels('cics')));
    expect(_slab(all, 'cics-5')['properties']['color'], hex(mapSelected));
  });

  test('busy buildings warm their top floor, short of the selection color', () {
    final plain = floorSlabs(_campus);
    final hot = floorSlabs(_campus, counts: {'cics': {3: 2}, 'gym': {1: 1}});
    final top = 'cics-${_levels('cics')}';
    expect(_slab(hot, top)['properties']['color'], isNot(_slab(plain, top)['properties']['color']));
    expect(_slab(hot, top)['properties']['color'], isNot(hex(mapSelected)));
    expect(_slab(hot, 'gym-1')['properties']['color'], isNot(_slab(plain, 'gym-1')['properties']['color']));
    expect(_slab(hot, 'cics-1')['properties']['color'], _slab(plain, 'cics-1')['properties']['color']);
    expect(_slab(hot, 'ceafa-1')['properties']['color'], _slab(plain, 'ceafa-1')['properties']['color']);
  });

  test('counts take open reports only, per building and floor', () {
    final counts = openCounts(demoItems);
    expect(counts['cics']?[3], 1); // the sample lunch box
    expect(totalOf(counts['cics']), demoItems.where((i) => i.buildingId == 'cics' && i.open).length);
    expect(totalOf(null), 0);
    expect(hex(const Color(0xFF0F1B2D)), '#0F1B2D');
  });

  testWidgets('the building list leads to a building, its floors, and its items', (tester) async {
    await _pumpMap(tester);
    expect(find.text('Campus map'), findsOneWidget);
    expect(find.text('17 BUILDINGS · BATSTATEU ALANGILAN'), findsOneWidget);
    expect(find.textContaining('© OpenStreetMap contributors (ODbL)'), findsWidgets);

    await tapVisible(tester, find.bySemanticsLabel(RegExp(r'^CICS Building \(CICS\)\. 5 floors')));
    expect(find.text('CICS Building'), findsOneWidget);
    expect(find.text('5 floors. Pick one to see it from above.'), findsOneWidget);
    await tapVisible(tester, find.text('3F'));
    expect(find.text('3rd floor of 5.'), findsOneWidget);
    expect(find.text('1 open report on the 3rd floor.'), findsOneWidget);
    await tapVisible(tester, find.text('5F'));
    expect(find.text('Nothing found on the 5th floor yet.'), findsOneWidget);

    await tapVisible(tester, find.text('View items here'));
    expect(find.text('Browse building=cics&floor=5'), findsOneWidget);
  });

  testWidgets('Report here carries the place, signing in first', (tester) async {
    await _pumpMap(tester);
    await tapVisible(tester, find.bySemanticsLabel(RegExp(r'^Sparta Gymnasium')));
    expect(find.text('One floor.'), findsOneWidget);
    await tapVisible(tester, find.text('Report here'));
    expect(find.text('Sign in /report?building=gym&floor=1'), findsOneWidget);
  });

  testWidgets('as a picker, the map hands back the place once a floor is picked', (tester) async {
    await _pumpMap(tester);
    Object? picked = 'nothing yet';
    final context = tester.element(find.text('Campus map'));
    Navigator.of(context)
        .push(MaterialPageRoute<Place>(builder: (_) => MapScreen(pick: true, showMap: false, load: () async => _campus, loadItems: () async => demoItems)))
        .then((p) => picked = p);
    await tester.pumpAndSettle();
    expect(find.text('Where was it?'), findsOneWidget);
    await tapVisible(tester, find.bySemanticsLabel(RegExp(r'^CICS Building \(CICS\)')));
    expect(find.text('All floors'), findsNothing); // a report sits on one floor
    expect(find.text('Pick a floor first.'), findsOneWidget);
    await tapVisible(tester, find.text('2F'));
    await tapVisible(tester, find.text('Use this place'));
    expect(picked, (buildingId: 'cics', floor: 2));
  });

  for (final brightness in Brightness.values) {
    testWidgets('the map panel passes the accessibility guidelines (${brightness.name})', (tester) async {
      final semantics = tester.ensureSemantics();
      await _pumpMap(tester, brightness: brightness);
      await meetsAccessibilityGuidelines(tester);
      await tapVisible(tester, find.bySemanticsLabel(RegExp(r'^CICS Building \(CICS\)')));
      await meetsAccessibilityGuidelines(tester);
      semantics.dispose();
    });
  }

  testWidgets('the map panel lays out at 200% text size', (tester) async {
    await _pumpMap(tester, textScale: 2);
    expect(tester.takeException(), isNull);
    // rows grow with the text, so the second building is built only once it scrolls near
    final cics = find.bySemanticsLabel(RegExp(r'^CICS Building \(CICS\)'));
    await tester.scrollUntilVisible(cics, 200, scrollable: find.byType(Scrollable).last);
    await tapVisible(tester, cics);
    expect(find.text('CICS Building'), findsOneWidget);
    expect(tester.takeException(), isNull);
  });
}

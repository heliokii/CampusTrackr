import 'dart:io';
import 'dart:typed_data';

import 'package:campustrackr/data/auth.dart';
import 'package:campustrackr/data/offline.dart';
import 'package:campustrackr/data/places.dart';
import 'package:campustrackr/data/report.dart';
import 'package:campustrackr/screens/report_screen.dart';
import 'package:supabase_flutter/supabase_flutter.dart' show PostgrestException;
import 'package:campustrackr/theme/tokens.dart';
import 'package:campustrackr/widgets/common/auth_scope.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'app_test.dart' show meetsAccessibilityGuidelines;

// The report form needs an account, which demo mode doesn't have, so it is pumped on its own on a 360dp phone.
Future<void> pumpReport(
  WidgetTester tester, {
  String? type,
  String? name,
  String? building,
  String? floor,
  Brightness brightness = Brightness.light,
  double textScale = 1,
  Future<({String id, int failedPhotos})> Function(Map<String, dynamic>, List<Uint8List>)? send,
  Future<void> Function(Map<String, dynamic>, List<Uint8List>)? keep,
}) async {
  tester.view.physicalSize = const Size(720, 1560);
  tester.view.devicePixelRatio = 2;
  tester.platformDispatcher.platformBrightnessTestValue = brightness;
  tester.platformDispatcher.textScaleFactorTestValue = textScale;
  addTearDown(tester.view.reset);
  addTearDown(tester.platformDispatcher.clearAllTestValues);
  if (buildings.isEmpty) await tester.runAsync(loadPlaces);
  final router = GoRouter(
    routes: [
      GoRoute(
        path: '/',
        builder: (_, _) => ReportScreen(
          type: type,
          name: name,
          building: building,
          floor: floor,
          send: send ?? (_, _) => throw StateError('not sent in tests'),
          keep: keep ?? (_, _) async {},
        ),
      ),
    ],
  );
  await tester.pumpWidget(
    AuthScope(
      auth: AuthController(),
      child: MaterialApp.router(theme: buildTheme(Brightness.light), darkTheme: buildTheme(Brightness.dark), routerConfig: router),
    ),
  );
  await tester.pumpAndSettle();
}

Future<void> tap(WidgetTester tester, Finder finder) async {
  await tester.ensureVisible(finder);
  await tester.pumpAndSettle();
  await tester.tap(finder);
  await tester.pumpAndSettle();
}

void main() {
  testWidgets('a lost report goes through four steps, checking each, and back keeps every value', (tester) async {
    await pumpReport(tester);
    expect(find.text('Lost or found?'), findsWidgets);
    expect(find.text('01 / 04'), findsOneWidget);

    await tap(tester, find.text('I lost something'));
    expect(find.text('What did you lose?'), findsWidgets);
    await tap(tester, find.text('Next'));
    expect(find.text('Name the item in a few words, like "black umbrella".'), findsOneWidget);
    expect(find.text('Pick the closest category.'), findsOneWidget);

    await tester.enterText(find.byType(TextField).first, 'Black umbrella');
    await tap(tester, find.text('Accessories'));
    await tap(tester, find.text('Next'));
    expect(find.text('Where did you lose it?'), findsWidgets);

    await tap(tester, find.text('Next'));
    expect(find.text('Pick the building.'), findsOneWidget);
    await tap(tester, find.text('Choose a building'));
    await tap(tester, find.text('CICS Building (CICS)'));
    expect(find.text('All floors'), findsNothing); // a report sits on one floor
    await tap(tester, find.text('Next'));
    expect(find.text('Pick the floor.'), findsOneWidget);
    await tap(tester, find.text('3F'));
    await tap(tester, find.text('Next'));

    expect(find.text('Check your report'), findsWidgets);
    expect(find.text('04 / 04'), findsOneWidget);
    expect(find.text('Black umbrella'), findsOneWidget);
    expect(find.text('CICS Building, 3rd floor'), findsOneWidget);
    expect(find.text('Submit report'), findsOneWidget);

    await tap(tester, find.byTooltip('Back'));
    expect(find.text('CICS Building (CICS)'), findsOneWidget);
    await tap(tester, find.byTooltip('Back'));
    expect(find.widgetWithText(TextField, 'Black umbrella'), findsOneWidget);
  });

  testWidgets("the map's Report here fills in the place and still asks lost or found", (tester) async {
    await pumpReport(tester, building: 'cics', floor: '3');
    expect(find.text('Lost or found?'), findsWidgets);
    await tap(tester, find.text('I found something'));
    await tester.enterText(find.byType(TextField).first, 'Black umbrella');
    await tap(tester, find.text('Accessories'));
    await tap(tester, find.text('Next'));
    expect(find.text('CICS Building (CICS)'), findsOneWidget);
    expect(find.text('Pick on the map'), findsOneWidget);
    await tap(tester, find.text('Next'));
    expect(find.text('CICS Building, 3rd floor'), findsOneWidget);
  });

  testWidgets('a link from an empty search fills in the kind and the name', (tester) async {
    await pumpReport(tester, type: 'found', name: 'Blue tumbler');
    expect(find.text('What did you find?'), findsWidgets);
    expect(find.widgetWithText(TextField, 'Blue tumbler'), findsOneWidget);
    expect(find.textContaining('Leave out one detail only the owner would know.'), findsOneWidget);
  });

  group('submit', () {
    tearDown(() {
      offline.value = false;
      queuedReports.value = 0;
    });

    // a found umbrella at CICS 3F, filled in up to the review step
    Future<void> review(
      WidgetTester tester, {
      required Future<({String id, int failedPhotos})> Function(Map<String, dynamic>, List<Uint8List>) send,
      Future<void> Function(Map<String, dynamic>, List<Uint8List>)? keep,
    }) async {
      await pumpReport(tester, type: 'found', name: 'Black umbrella', building: 'cics', floor: '3', send: send, keep: keep);
      await tap(tester, find.text('Accessories'));
      await tap(tester, find.text('Next'));
      await tap(tester, find.text('Next'));
      expect(find.text('Check your report'), findsWidgets);
    }

    testWidgets('with no answer from the server, the report waits on the phone', (tester) async {
      final kept = <Map<String, dynamic>>[];
      await review(
        tester,
        send: (_, _) => throw const SocketException('Failed host lookup'),
        keep: (row, _) async {
          kept.add(row);
          queuedReports.value++;
        },
      );
      await tap(tester, find.text('Submit report'));

      expect(kept.single, containsPair('item_name', 'Black umbrella'));
      expect(kept.single['id'], matches(RegExp(r'^[0-9a-f-]{36}$')));
      expect(find.text("Saved on this phone. It sends when you're back online."), findsOneWidget);
      expect(find.text('Lost or found?'), findsWidgets); // a fresh form
      expect(find.text('1 report waiting to send'), findsOneWidget);
      expect(find.text("Your report saves on this phone and sends when you're back online."), findsOneWidget);
    });

    testWidgets('a refusal from the server keeps the form and says so', (tester) async {
      var kept = false;
      await review(
        tester,
        send: (_, _) => throw const PostgrestException(message: 'new row violates check constraint', code: '23514'),
        keep: (_, _) async => kept = true,
      );
      await tap(tester, find.text('Submit report'));

      expect(kept, isFalse);
      expect(find.text("Couldn't send your report. Check your connection and try again."), findsOneWidget);
      expect(find.text('Check your report'), findsWidgets);
    });
  });

  for (final brightness in Brightness.values) {
    testWidgets('every step passes the accessibility guidelines (${brightness.name})', (tester) async {
      final semantics = tester.ensureSemantics();
      await pumpReport(tester, brightness: brightness, building: 'cics', floor: '3');
      await meetsAccessibilityGuidelines(tester);
      await tap(tester, find.text('I found something'));
      await meetsAccessibilityGuidelines(tester);
      await tester.enterText(find.byType(TextField).first, 'Black umbrella');
      await tap(tester, find.text('Accessories'));
      await tap(tester, find.text('Next'));
      expect(find.text('Where did you find it?'), findsWidgets);
      await meetsAccessibilityGuidelines(tester);
      await tap(tester, find.text('Next'));
      expect(find.text('Check your report'), findsWidgets);
      await meetsAccessibilityGuidelines(tester);
      semantics.dispose();
    });
  }

  testWidgets('every step lays out at 200% text size', (tester) async {
    await pumpReport(tester, type: 'lost', name: 'Keys', textScale: 2);
    await tap(tester, find.widgetWithText(OutlinedButton, 'Keys')); // the category chip, not the name field
    await tap(tester, find.text('Next'));
    expect(tester.takeException(), isNull);
    await tap(tester, find.text('Choose a building'));
    // the sheet's list is lazy too
    await tester.scrollUntilVisible(find.text('Sparta Gymnasium (GYM)'), 200, scrollable: find.byType(Scrollable).last);
    await tap(tester, find.text('Sparta Gymnasium (GYM)'));
    await tap(tester, find.text('Next'));
    expect(find.text('Check your report'), findsWidgets);
    expect(tester.takeException(), isNull);
  });
}

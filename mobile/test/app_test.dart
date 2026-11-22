import 'package:campustrackr/app.dart';
import 'package:campustrackr/data/auth.dart';
import 'package:campustrackr/data/places.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

/// Opens the app (demo mode: no Supabase keys in tests) on a 360dp phone.
Future<void> openApp(WidgetTester tester, String location, {Brightness brightness = Brightness.light, double textScale = 1}) async {
  tester.view.physicalSize = const Size(720, 1560);
  tester.view.devicePixelRatio = 2;
  tester.platformDispatcher.platformBrightnessTestValue = brightness;
  tester.platformDispatcher.textScaleFactorTestValue = textScale;
  addTearDown(tester.view.reset);
  addTearDown(tester.platformDispatcher.clearAllTestValues);
  if (buildings.isEmpty) await tester.runAsync(loadPlaces);
  final auth = AuthController();
  await tester.pumpWidget(CampusTrackrApp(auth: auth, router: createRouter(auth: auth, initialLocation: location)));
  await tester.pumpAndSettle();
}

Future<void> meetsAccessibilityGuidelines(WidgetTester tester) async {
  await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
  await expectLater(tester, meetsGuideline(iOSTapTargetGuideline));
  await expectLater(tester, meetsGuideline(labeledTapTargetGuideline));
  await expectLater(tester, meetsGuideline(textContrastGuideline));
}

void main() {
  for (final brightness in Brightness.values) {
    group('${brightness.name} theme on a 360dp phone', () {
      testWidgets('home has the header, one page title and follows the phone theme', (tester) async {
        final semantics = tester.ensureSemantics();
        await openApp(tester, '/', brightness: brightness);
        expect(find.bySemanticsLabel('CampusTrackr home'), findsOneWidget);
        expect(find.text('Lost and found'), findsOneWidget);
        expect(Theme.of(tester.element(find.text('Lost and found'))).brightness, brightness);
        await meetsAccessibilityGuidelines(tester);
        semantics.dispose();
      });

      testWidgets('unknown links show the 404, which leads back to browse', (tester) async {
        final semantics = tester.ensureSemantics();
        await openApp(tester, '/no-such-page', brightness: brightness);
        // one spoken title: the compact copy in the bar is hidden from screen readers
        expect(find.bySemanticsLabel('This page went missing'), findsOneWidget);
        expect(find.bySemanticsLabel('Error 404'), findsOneWidget);
        await meetsAccessibilityGuidelines(tester);

        await tester.tap(find.text('Back to browse'));
        await tester.pumpAndSettle();
        expect(find.text('Lost and found'), findsOneWidget);
        semantics.dispose();
      });

      for (final location in ['/auth', '/forgot-password', '/item/sample-01', '/item/sample-10', '/item/sample-05']) {
        testWidgets('$location passes the accessibility guidelines', (tester) async {
          final semantics = tester.ensureSemantics();
          await openApp(tester, location, brightness: brightness);
          await meetsAccessibilityGuidelines(tester);
          semantics.dispose();
        });
      }
    });
  }

  testWidgets('Sign in in the header opens the sign-in screen, and back returns home', (tester) async {
    await openApp(tester, '/');
    await tester.tap(find.widgetWithText(OutlinedButton, 'Sign in'));
    await tester.pumpAndSettle();
    expect(find.text('Sign in to claim and report'), findsWidgets);

    await tester.tap(find.byTooltip('Back'));
    await tester.pumpAndSettle();
    expect(find.text('Lost and found'), findsOneWidget);
  });

  testWidgets('the bottom bar sends guests to sign in before reporting, and Browse stays where it was', (tester) async {
    final semantics = tester.ensureSemantics();
    await openApp(tester, '/');
    expect(tester.getSemantics(find.bySemanticsLabel('Browse')), isSemantics(isButton: true, isSelected: true));
    await tester.tap(find.bySemanticsLabel('Report'));
    await tester.pumpAndSettle();
    expect(find.text('Sign in to claim and report'), findsWidgets);
    await tester.tap(find.byTooltip('Back'));
    await tester.pumpAndSettle();
    expect(find.text('Lost and found'), findsOneWidget);
    semantics.dispose();
  });

  testWidgets('guests tapping Claims or Chat, or opening their links, sign in first', (tester) async {
    for (final tab in ['Claims', 'Chat']) {
      await openApp(tester, '/');
      await tester.tap(find.bySemanticsLabel(tab));
      await tester.pumpAndSettle();
      expect(find.text('Sign in to claim and report'), findsWidgets);
    }
    for (final link in ['/manage-dashboard', '/chat', '/chat/some-claim', '/desk']) {
      await openApp(tester, link);
      expect(find.text('Sign in to claim and report'), findsWidgets);
    }
  });

  testWidgets('a link straight to /report signs in first, and the wordmark leads home', (tester) async {
    await openApp(tester, '/report');
    expect(find.text('Sign in to claim and report'), findsWidgets);
    await tester.tap(find.bySemanticsLabel('CampusTrackr home'));
    await tester.pumpAndSettle();
    expect(find.text('Lost and found'), findsOneWidget);
  });

  testWidgets('the large title collapses into the bar when it scrolls away', (tester) async {
    await openApp(tester, '/');
    await tester.tap(find.widgetWithText(OutlinedButton, 'Sign in'));
    await tester.pumpAndSettle();
    double barTitleOpacity() => tester
        .widget<AnimatedOpacity>(find.ancestor(of: find.text('Sign in to claim and report').first, matching: find.byType(AnimatedOpacity)))
        .opacity;
    expect(barTitleOpacity(), 0);
    await tester.drag(find.byType(CustomScrollView), const Offset(0, -300));
    await tester.pumpAndSettle();
    expect(barTitleOpacity(), 1);
  });

  for (final location in ['/', '/auth', '/forgot-password', '/no-such-page', '/item/sample-01', '/item/sample-10']) {
    testWidgets('$location lays out at 200% text size', (tester) async {
      await openApp(tester, location, textScale: 2);
      expect(tester.takeException(), isNull);
    });
  }
}

import 'package:campustrackr/app.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

void main() {
  for (final brightness in Brightness.values) {
    group('${brightness.name} theme on a 360dp phone', () {
      Future<void> open(WidgetTester tester, String location) async {
        tester.view.physicalSize = const Size(720, 1560);
        tester.view.devicePixelRatio = 2;
        tester.platformDispatcher.platformBrightnessTestValue = brightness;
        addTearDown(tester.view.reset);
        addTearDown(tester.platformDispatcher.clearPlatformBrightnessTestValue);
        await tester.pumpWidget(CampusTrackrApp(router: createRouter(initialLocation: location)));
        await tester.pumpAndSettle();
      }

      Future<void> meetsAccessibilityGuidelines(WidgetTester tester) async {
        await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
        await expectLater(tester, meetsGuideline(iOSTapTargetGuideline));
        await expectLater(tester, meetsGuideline(labeledTapTargetGuideline));
        await expectLater(tester, meetsGuideline(textContrastGuideline));
      }

      testWidgets('home has the header, one page title and follows the phone theme', (tester) async {
        final semantics = tester.ensureSemantics();
        await open(tester, '/');
        expect(find.bySemanticsLabel('CampusTrackr home'), findsOneWidget);
        expect(find.text('Lost and found'), findsOneWidget);
        expect(Theme.of(tester.element(find.text('Lost and found'))).brightness, brightness);
        await meetsAccessibilityGuidelines(tester);
        semantics.dispose();
      });

      testWidgets('unknown links show the 404, which leads back to browse', (tester) async {
        final semantics = tester.ensureSemantics();
        await open(tester, '/no-such-page');
        expect(find.text('This page went missing'), findsOneWidget);
        expect(find.bySemanticsLabel('Error 404'), findsOneWidget);
        await meetsAccessibilityGuidelines(tester);

        await tester.tap(find.text('Back to browse'));
        await tester.pumpAndSettle();
        expect(find.text('Lost and found'), findsOneWidget);
        semantics.dispose();
      });
    });
  }
}

import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

import 'app_test.dart';

// Results are a lazy list: scroll until the card is built and on screen.
Future<void> scrollTo(WidgetTester tester, Finder finder) =>
    tester.scrollUntilVisible(finder, 200, scrollable: find.byType(Scrollable).first);

Future<void> tapVisible(WidgetTester tester, Finder finder) async {
  await tester.ensureVisible(finder);
  await tester.pumpAndSettle();
  await tester.tap(finder);
  await tester.pumpAndSettle();
}

Future<void> pickBuilding(WidgetTester tester, String label) async {
  await tester.tap(find.text('Building'));
  await tester.pumpAndSettle();
  await tester.tap(find.text(label));
  await tester.pumpAndSettle();
}

void main() {
  testWidgets('a search for "tumbler" finds the sample tumbler and says why', (tester) async {
    await openApp(tester, '/');
    expect(find.text('13 reports'), findsOneWidget);
    await tester.enterText(find.byType(TextField), 'tumbler');
    await tester.pumpAndSettle();
    expect(find.text('1 report'), findsOneWidget);
    await scrollTo(tester, find.text('Vacuum tumbler, black'));
    expect(find.text('Vacuum tumbler, black'), findsOneWidget);
    expect(find.text('EXACT WORD · TUMBLER'), findsOneWidget);

    await tester.tap(find.byTooltip('Clear search'));
    await tester.pumpAndSettle();
    expect(find.text('13 reports'), findsOneWidget);
  });

  testWidgets('Found + CICS + 3F is the lunch box, and the filters survive a visit to it', (tester) async {
    await openApp(tester, '/');
    await tester.tap(find.text('Found'));
    await tester.pumpAndSettle();
    await pickBuilding(tester, 'CICS Building (CICS)');
    await tapVisible(tester, find.text('3F'));
    expect(find.text('1 report'), findsOneWidget);

    await scrollTo(tester, find.text('Blue lunch box with stickers'));
    await tapVisible(tester, find.text('Blue lunch box with stickers'));
    expect(find.bySemanticsLabel('Blue lunch box with stickers'), findsWidgets);
    await tester.tap(find.byTooltip('Back'));
    await tester.pumpAndSettle();

    expect(find.text('1 report'), findsOneWidget);
    expect(find.text('CICS Building (CICS)'), findsOneWidget);
    await tapVisible(tester, find.text('Clear filters'));
    expect(find.text('13 reports'), findsOneWidget);
    expect(find.text('3F'), findsNothing); // the floor picker leaves with the building
  });

  testWidgets('a link from the map opens Browse on that building and floor', (tester) async {
    await openApp(tester, '/browse?building=cics&floor=3');
    await scrollTo(tester, find.text('Blue lunch box with stickers'));
    expect(find.text('Vacuum tumbler, black'), findsNothing);
    expect(find.text('Clear filters'), findsOneWidget);

    await openApp(tester, '/browse?building=nowhere&floor=99'); // an unknown place is ignored
    expect(find.text('Clear filters'), findsNothing);
  });

  testWidgets('a search with no results offers a next step', (tester) async {
    await openApp(tester, '/');
    await tester.enterText(find.byType(TextField), 'saxophone');
    await tester.pumpAndSettle();
    expect(find.text('0 reports'), findsOneWidget);
    await scrollTo(tester, find.text('Nothing matches yet.'));
    expect(find.text('Report it lost'), findsOneWidget);
  });

  testWidgets('pull to refresh reloads the reports', (tester) async {
    await openApp(tester, '/');
    await tester.fling(find.text('Lost and found').first, const Offset(0, 400), 1000);
    await tester.pump();
    await tester.pump(const Duration(seconds: 1));
    await tester.pumpAndSettle();
    expect(find.text('13 reports'), findsOneWidget);
  });

  for (final brightness in Brightness.values) {
    testWidgets('the building sheet passes the accessibility guidelines (${brightness.name})', (tester) async {
      final semantics = tester.ensureSemantics();
      await openApp(tester, '/', brightness: brightness);
      await tester.tap(find.text('Building'));
      await tester.pumpAndSettle();
      expect(tester.getSemantics(find.text('All buildings')), isSemantics(isButton: true, isSelected: true, isInMutuallyExclusiveGroup: true));
      await meetsAccessibilityGuidelines(tester);
      semantics.dispose();
    });
  }
}

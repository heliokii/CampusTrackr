import 'package:campustrackr/widgets/ui/return_path.dart';
import 'package:flutter_test/flutter_test.dart';

import 'app_test.dart';

void main() {
  testWidgets('a found item shows its tag, Return Path and description, and guests sign in to claim', (tester) async {
    await openApp(tester, '/item/sample-01');
    expect(find.text('Vacuum tumbler, black'), findsWidgets);
    expect(find.text('Bottles and containers'), findsOneWidget);
    expect(find.text('Albert Einstein Building, 1st floor'), findsOneWidget);
    expect(find.text('Waiting for its owner'), findsOneWidget);
    expect(find.text('On its way back'), findsOneWidget);
    expect(find.byType(ReturnPath), findsOneWidget);
    expect(find.text('REPORTED BY A VERIFIED STUDENT'), findsOneWidget);
    expect(find.byTooltip('Share'), findsOneWidget);

    await tester.ensureVisible(find.text('Sign in to claim'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Sign in to claim'));
    await tester.pumpAndSettle();
    expect(find.text('Sign in to claim and report'), findsWidgets);
  });

  testWidgets('an unknown report says it went missing', (tester) async {
    await openApp(tester, '/item/no-such-report');
    expect(find.text('This report went missing'), findsWidgets);
  });

  testWidgets('a lost report asks finders to come forward and shows possible matches', (tester) async {
    await openApp(tester, '/item/sample-10'); // Green water bottle
    expect(find.text('Found something like this?'), findsOneWidget);
    expect(find.text('Sign in to claim'), findsNothing);
    expect(find.text('On its way back'), findsNothing);
    expect(find.text('Possible matches'), findsOneWidget);
    // the same category comes first: the lunch box shares "stickers"
    expect(find.text('Blue lunch box with stickers'), findsOneWidget);
  });

  testWidgets('a claimed item says so and its Return Path is on Claimed', (tester) async {
    final semantics = tester.ensureSemantics();
    await openApp(tester, '/item/sample-05');
    expect(find.text('Someone has claimed this item.'), findsOneWidget);
    expect(find.text('Sparta Gymnasium'), findsOneWidget);
    expect(find.bySemanticsLabel('Claimed, current step'), findsOneWidget);
    semantics.dispose();
  });
}

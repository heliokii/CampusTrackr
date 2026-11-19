import 'package:campustrackr/theme/tokens.dart';
import 'package:campustrackr/widgets/ui/floor_picker.dart';
import 'package:campustrackr/widgets/ui/found_tag.dart';
import 'package:campustrackr/widgets/ui/match_reason.dart';
import 'package:campustrackr/widgets/ui/return_path.dart';
import 'package:campustrackr/widgets/ui/segmented.dart';
import 'package:campustrackr/widgets/ui/status_tag.dart';
import 'package:campustrackr/widgets/ui/ticket.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

Widget host(Widget child, {Brightness brightness = Brightness.light, double width = 360}) => MaterialApp(
  theme: buildTheme(brightness),
  home: Scaffold(
    body: Center(child: SizedBox(width: width, child: child)),
  ),
);

double top(WidgetTester tester, String text) => tester.getTopLeft(find.text(text)).dy;

void main() {
  testWidgets('floor picker lists the top floor first, names floors in words and toggles', (tester) async {
    final semantics = tester.ensureSemantics();
    final changes = <int?>[];
    await tester.pumpWidget(host(FloorPicker(levels: 3, value: 2, counts: const {3: 2}, onChanged: changes.add)));

    expect(top(tester, '3F'), lessThan(top(tester, '2F')));
    expect(top(tester, '2F'), lessThan(top(tester, '1F')));
    expect(top(tester, '1F'), lessThan(top(tester, 'All floors')));
    expect(find.bySemanticsLabel('3rd floor, 2 reports'), findsOneWidget);
    expect(tester.getSemantics(find.bySemanticsLabel('2nd floor')), isSemantics(isButton: true, isSelected: true));
    expect(tester.getSemantics(find.bySemanticsLabel('1st floor')), isSemantics(isButton: true, isSelected: false));

    await tester.tap(find.text('2F')); // picked floor again: back to all floors
    await tester.tap(find.text('1F'));
    await tester.tap(find.text('All floors'));
    expect(changes, [null, 1, null]);
    semantics.dispose();
  });

  testWidgets('a one-floor building has no All floors button', (tester) async {
    await tester.pumpWidget(host(FloorPicker(levels: 1, value: null, onChanged: (_) {})));
    expect(find.text('All floors'), findsNothing);
  });

  testWidgets('return path says each step in words, vertical on phones and in a row on wide screens', (tester) async {
    final semantics = tester.ensureSemantics();
    await tester.pumpWidget(host(const ReturnPath(step: 2)));
    for (final label in ['Reported, done', 'Claimed, current step', 'Approved, not yet', 'Returned, not yet']) {
      expect(find.bySemanticsLabel(label), findsOneWidget);
    }
    expect(top(tester, 'Reported'), lessThan(top(tester, 'Claimed')));

    await tester.pumpWidget(host(const ReturnPath(step: 4), width: 760));
    expect(top(tester, 'Reported'), top(tester, 'Returned'));
    expect(find.bySemanticsLabel('Returned, current step'), findsOneWidget);
    semantics.dispose();
  });

  testWidgets('match reason names the matched words and hides when there are none', (tester) async {
    await tester.pumpWidget(host(const MatchReason(words: ['black', 'tumbler'])));
    expect(find.text('EXACT WORDS · BLACK, TUMBLER'), findsOneWidget);
    await tester.pumpWidget(host(const MatchReason(words: ['tumbler'])));
    expect(find.text('EXACT WORD · TUMBLER'), findsOneWidget);
    await tester.pumpWidget(host(const MatchReason(words: [])));
    expect(find.byType(Text), findsNothing);
  });

  testWidgets('segmented control switches tabs and marks the selected one', (tester) async {
    final semantics = tester.ensureSemantics();
    final picked = <int>[];
    await tester.pumpWidget(host(Segmented(labels: const ['Sign in', 'Create account'], value: 0, onChanged: picked.add)));
    expect(tester.getSemantics(find.text('Sign in')), isSemantics(isSelected: true));
    expect(tester.getSemantics(find.text('Create account')), isSemantics(isSelected: false));
    await tester.tap(find.text('Sign in')); // already selected: nothing happens
    await tester.tap(find.text('Create account'));
    expect(picked, [1]);
    semantics.dispose();
  });

  testWidgets('ticket reads its label and count, not the mark', (tester) async {
    final semantics = tester.ensureSemantics();
    await tester.pumpWidget(host(const Ticket(mark: Text('?'), label: 'Open reports', count: '13')));
    expect(find.bySemanticsLabel(RegExp(r'^Open reports\n13$')), findsOneWidget);
    expect(find.bySemanticsLabel(RegExp(r'\?')), findsNothing);
    semantics.dispose();
  });

  for (final brightness in Brightness.values) {
    testWidgets('every signature widget lays out at 360dp in ${brightness.name}', (tester) async {
      await tester.pumpWidget(
        host(
          brightness: brightness,
          SingleChildScrollView(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              spacing: 16,
              children: [
                const Ticket(mark: Text('?'), label: 'Found · CICS · 3F', count: '2 hours ago'),
                const FoundTag(rows: [('Category', 'Bottles and containers'), ('Where', 'Albert Einstein Building, 1st floor')]),
                const FoundTag(lost: true, rows: [('Status', 'Waiting for its owner')]),
                const Row(spacing: 8, children: [StatusTag(lost: false), StatusTag(lost: true)]),
                FloorPicker(levels: 4, value: 3, onChanged: (_) {}),
                const ReturnPath(step: 3),
                const MatchReason(words: ['tumbler']),
              ],
            ),
          ),
        ),
      );
      expect(tester.takeException(), isNull);
      expect(find.text('FOUND'), findsOneWidget);
      expect(find.text('LOST'), findsOneWidget);
    });
  }
}

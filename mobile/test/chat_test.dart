import 'package:campustrackr/data/chat.dart';
import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/screens/chat_screen.dart';
import 'package:campustrackr/screens/thread_screen.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

import 'app_test.dart' show meetsAccessibilityGuidelines;
import 'screen_host.dart';

final _now = DateTime.now().toUtc();

Item _tumbler({ItemStatus status = ItemStatus.pendingClaim}) => Item(
  id: 'i1',
  lost: false,
  name: 'Vacuum tumbler, black',
  categoryId: 'bottles',
  description: '',
  buildingId: 'ceafa',
  floor: 1,
  happenedAt: _now.subtract(const Duration(days: 1)),
  createdAt: _now.subtract(const Duration(days: 1)),
  status: status,
);

ChatMessage _msg(String id, String body, {bool mine = false, int minutesAgo = 0}) =>
    ChatMessage(id: id, body: body, mine: mine, createdAt: _now.subtract(Duration(minutes: minutesAgo)));

Conversation _chat({bool finder = false, ItemStatus status = ItemStatus.pendingClaim, List<ChatMessage> messages = const []}) =>
    Conversation(claimId: 'c1', finder: finder, createdAt: _now.subtract(const Duration(hours: 1)), item: _tumbler(status: status), messages: messages);

final _messages = [_msg('m2', 'Sure, see you at 3 PM.', mine: true, minutesAgo: 5), _msg('m1', 'Hi, can we meet at the CICS lobby?', minutesAgo: 10)];

/// A thread on stand-ins: [chat] is read on every load, so a test can change it between loads.
ThreadScreen _thread(
  Conversation? Function() chat, {
  List<String>? sent,
  List<String>? returned,
  void Function(void Function(ChatMessage))? onListen,
}) => ThreadScreen(
  id: 'c1',
  load: (_) async => chat(),
  send: (_, body) async {
    sent?.add(body);
    return ChatMessage(id: 'sent-${sent?.length}', body: body.trim(), mine: true, createdAt: DateTime.now().toUtc());
  },
  listen: (_, onMessage) {
    onListen?.call(onMessage);
    return () {};
  },
  markReturned: (id) async => returned?.add(id),
);

void main() {
  test('a chat row knows who is who and lists messages newest first', () {
    final row = {
      'claim_id': 'c1',
      'finder_id': 'ana',
      'created_at': '2026-11-20T01:00:00Z',
      'items': null,
      'messages': [
        {'id': 'm1', 'body': 'Hi', 'sender_id': 'ben', 'created_at': '2026-11-20T02:00:00Z'},
        {'id': 'm2', 'body': 'Hello', 'sender_id': 'ana', 'created_at': '2026-11-20T03:00:00Z'},
      ],
    };
    final ana = Conversation.fromRow(row, me: 'ana');
    expect(ana.finder, isTrue);
    expect(ana.other, 'The owner');
    expect([for (final m in ana.messages) m.id], ['m2', 'm1']);
    expect(ana.last!.mine, isTrue);
    expect(ana.lastActive, DateTime.parse('2026-11-20T03:00:00Z'));

    final ben = Conversation.fromRow(row, me: 'ben');
    expect(ben.finder, isFalse);
    expect(ben.other, 'The finder');
    expect(ben.last!.mine, isFalse);
  });

  test('a chat with no messages is as recent as its opening', () {
    final chat = Conversation(claimId: 'c1', finder: false, createdAt: _now);
    expect(chat.last, isNull);
    expect(chat.lastActive, _now);
  });

  test('messages need words, and not too many', () {
    expect(validateMessage(''), 'Write a message first.');
    expect(validateMessage('   '), 'Write a message first.');
    expect(validateMessage('a' * 2001), 'Keep it under 2,000 characters.');
    expect(validateMessage(' See you at 3 '), isNull);
  });

  test('a message joins the thread once, in time order', () {
    final thread = [_msg('m2', 'Two', minutesAgo: 5), _msg('m1', 'One', minutesAgo: 10)];
    final newer = mergeMessage(thread, _msg('m3', 'Three'));
    expect([for (final m in newer) m.id], ['m3', 'm2', 'm1']);
    final late = mergeMessage(thread, _msg('m0', 'Zero', minutesAgo: 20));
    expect([for (final m in late) m.id], ['m2', 'm1', 'm0']);
    expect(identical(mergeMessage(thread, _msg('m2', 'Two again')), thread), isTrue);
  });

  test('a meeting point becomes a question', () {
    expect(meetingText('CICS lobby'), 'Can we meet at the CICS lobby?');
    expect(meetingPoints, contains('Library guard desk'));
  });

  testWidgets('the owner reads and sends, and a chip only fills the message', (tester) async {
    final sent = <String>[];
    late void Function(ChatMessage) incoming;
    await pumpAlone(tester, _thread(() => _chat(messages: _messages), sent: sent, onListen: (f) => incoming = f));
    expect(find.text('Vacuum tumbler, black'), findsOneWidget);
    expect(find.text('STEP 03 / 04 · APPROVED'), findsOneWidget);
    expect(find.text('Hi, can we meet at the CICS lobby?'), findsOneWidget);
    expect(find.text('Mark as returned'), findsNothing); // the finder confirms the handover, not the owner

    await tapVisible(tester, find.text('Library guard desk'));
    expect(find.text('Can we meet at the Library guard desk?'), findsOneWidget);
    expect(sent, isEmpty);

    await tester.enterText(find.byType(TextField), 'I can be there at 3');
    await tester.pump();
    await tester.tap(find.byTooltip('Send'));
    await tester.pumpAndSettle();
    expect(sent, ['I can be there at 3']);
    expect(find.text('I can be there at 3'), findsOneWidget);

    incoming(_msg('m9', 'Great, see you'));
    await tester.pump();
    expect(find.text('Great, see you'), findsOneWidget);
  });

  testWidgets('the finder marks the item returned, and the thread says so', (tester) async {
    final returned = <String>[];
    var chat = _chat(finder: true, messages: _messages);
    await pumpAlone(tester, _thread(() => chat, returned: returned));

    await tapVisible(tester, find.text('Mark as returned'));
    expect(find.text('Mark as returned?'), findsOneWidget);
    await tapVisible(tester, find.text('Cancel'));
    expect(returned, isEmpty);

    await tapVisible(tester, find.text('Mark as returned'));
    chat = _chat(finder: true, status: ItemStatus.resolved, messages: _messages);
    await tapVisible(tester, find.widgetWithText(FilledButton, 'Mark as returned'));
    expect(returned, ['i1']);
    expect(find.text('STEP 04 / 04 · RETURNED'), findsOneWidget);
    expect(find.text('Returned. This report is now closed.'), findsWidgets); // the thread note and the toast
    expect(find.widgetWithText(OutlinedButton, 'Mark as returned'), findsNothing);
  });

  testWidgets('a chat that is not yours, or missing, says so', (tester) async {
    await pumpAlone(tester, _thread(() => null));
    expect(find.text('This chat went missing'), findsWidgets);
  });

  testWidgets('the chat list shows each handover and its last message', (tester) async {
    await pumpAlone(
      tester,
      ChatScreen(
        load: () async => [
          _chat(messages: [_messages.first]),
          Conversation(claimId: 'c2', finder: true, createdAt: _now, item: _tumbler(status: ItemStatus.resolved)),
        ],
      ),
    );
    expect(find.text('Chats'), findsWidgets);
    expect(find.text('HANDOVERS TO PLAN'), findsOneWidget);
    expect(find.text('01'), findsOneWidget);
    expect(find.text('You: Sure, see you at 3 PM.'), findsOneWidget);
    expect(find.text('No messages yet. Say hello and pick a place to meet.'), findsOneWidget);
  });

  testWidgets('no chats, or a failed load, say what happens next', (tester) async {
    await pumpAlone(tester, ChatScreen(load: () async => const <Conversation>[]));
    expect(find.text('No chats yet.'), findsOneWidget);
    await pumpAlone(tester, ChatScreen(load: () async => throw StateError('offline')));
    expect(find.text("Couldn't load your chats."), findsOneWidget);
  });

  for (final brightness in Brightness.values) {
    testWidgets('the chat list and thread pass the accessibility guidelines (${brightness.name})', (tester) async {
      final semantics = tester.ensureSemantics();
      await pumpAlone(tester, ChatScreen(load: () async => [_chat(messages: _messages)]), brightness: brightness);
      await meetsAccessibilityGuidelines(tester);
      await pumpAlone(tester, _thread(() => _chat(finder: true, messages: _messages)), brightness: brightness);
      await meetsAccessibilityGuidelines(tester);
      semantics.dispose();
    });
  }

  testWidgets('the chat list and thread lay out at 200% text size', (tester) async {
    await pumpAlone(tester, ChatScreen(load: () async => [_chat(messages: _messages)]), textScale: 2);
    expect(tester.takeException(), isNull);
    await pumpAlone(tester, _thread(() => _chat(finder: true, messages: _messages)), textScale: 2);
    expect(tester.takeException(), isNull);
  });
}

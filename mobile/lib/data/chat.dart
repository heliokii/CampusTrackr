// Handover chats: one opens when a finder approves a claim (0005_chat.sql), for those two people only.
// Neither ever sees the other's name or contact details: on screen they are "the finder" and "the owner".
import 'package:flutter/foundation.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'items.dart';
import 'supabase.dart';

class ChatMessage {
  const ChatMessage({required this.id, required this.body, required this.mine, required this.createdAt});

  final String id, body;

  /// Sent by the signed-in person.
  final bool mine;
  final DateTime createdAt;

  factory ChatMessage.fromRow(Map<String, dynamic> r, {required String me}) => ChatMessage(
    id: r['id'] as String,
    body: r['body'] as String,
    mine: r['sender_id'] == me,
    createdAt: DateTime.parse(r['created_at'] as String),
  );
}

class Conversation {
  const Conversation({required this.claimId, required this.finder, required this.createdAt, this.item, this.messages = const []});

  /// The approved claim this chat belongs to, which is also the chat's id (`/chat/<claim id>`).
  final String claimId;

  /// The signed-in person reported the item, so they are the one who marks it returned.
  final bool finder;
  final DateTime createdAt;

  /// The item handed over; null only if it is no longer visible.
  final Item? item;

  /// Newest first. The chat list loads only the last one.
  final List<ChatMessage> messages;

  ChatMessage? get last => messages.firstOrNull;
  DateTime get lastActive => last?.createdAt ?? createdAt;

  /// What the other person is called on screen.
  String get other => finder ? 'The owner' : 'The finder';

  factory Conversation.fromRow(Map<String, dynamic> r, {required String me}) {
    final item = r['items'] as Map<String, dynamic>?;
    final messages = [
      for (final m in (r['messages'] as List<dynamic>? ?? const []).cast<Map<String, dynamic>>()) ChatMessage.fromRow(m, me: me),
    ]..sort((a, b) => b.createdAt.compareTo(a.createdAt));
    return Conversation(
      claimId: r['claim_id'] as String,
      finder: r['finder_id'] == me,
      createdAt: DateTime.parse(r['created_at'] as String),
      item: item == null ? null : Item.fromRow(item),
      messages: messages,
    );
  }
}

const _conversationColumns = 'claim_id, finder_id, created_at, items($itemColumns), messages(id, body, sender_id, created_at)';
const _messageColumns = 'id, body, sender_id, created_at';

/// Meeting points suggested in every chat (proposed): busy, staffed places on campus.
const meetingPoints = ['Library guard desk', 'CICS lobby', 'Student Service Center'];

String meetingText(String place) => 'Can we meet at the $place?';

/// The error for a message, or null when it can be sent.
String? validateMessage(String body) {
  final text = body.trim();
  if (text.isEmpty) return 'Write a message first.';
  if (text.length > 2000) return 'Keep it under 2,000 characters.';
  return null;
}

/// Adds [m] to a thread (newest first) unless it is already there: your own messages come back through Realtime too.
List<ChatMessage> mergeMessage(List<ChatMessage> thread, ChatMessage m) =>
    thread.any((x) => x.id == m.id) ? thread : ([m, ...thread]..sort((a, b) => b.createdAt.compareTo(a.createdAt)));

/// Every chat the signed-in person is in, most recently active first, each with its last message.
Future<List<Conversation>> loadConversations() async {
  final me = supabase.auth.currentUser!.id;
  final rows = await supabase
      .from('conversations')
      .select(_conversationColumns)
      .order('created_at', referencedTable: 'messages', ascending: false)
      .limit(1, referencedTable: 'messages');
  return [for (final r in rows) Conversation.fromRow(r, me: me)]..sort((a, b) => b.lastActive.compareTo(a.lastActive));
}

/// One chat with its latest 200 messages. Null when it doesn't exist or isn't this person's.
Future<Conversation?> loadThread(String claimId) async {
  final me = supabase.auth.currentUser!.id;
  try {
    final row = await supabase
        .from('conversations')
        .select(_conversationColumns)
        .eq('claim_id', claimId)
        .order('created_at', referencedTable: 'messages', ascending: false)
        .limit(200, referencedTable: 'messages')
        .maybeSingle();
    return row == null ? null : Conversation.fromRow(row, me: me);
  } on PostgrestException catch (e) {
    if (e.code == '22P02') return null; // an id that isn't a uuid is simply not found
    rethrow;
  }
}

Future<ChatMessage> sendMessage(String claimId, String body) async {
  final row = await supabase.from('messages').insert({'conversation_id': claimId, 'body': body.trim()}).select(_messageColumns).single();
  return ChatMessage.fromRow(row, me: supabase.auth.currentUser!.id);
}

/// Calls [onMessage] for every new message in the chat, until the returned function is called.
VoidCallback listenToThread(String claimId, void Function(ChatMessage) onMessage) {
  final me = supabase.auth.currentUser!.id;
  final channel = supabase
      .channel('messages:$claimId')
      .onPostgresChanges(
        event: PostgresChangeEvent.insert,
        schema: 'public',
        table: 'messages',
        filter: PostgresChangeFilter(type: PostgresChangeFilterType.eq, column: 'conversation_id', value: claimId),
        callback: (payload) => onMessage(ChatMessage.fromRow(payload.newRecord, me: me)),
      )
      .subscribe();
  return channel.unsubscribe;
}

/// The finder confirms the handover: the report closes (resolved) and leaves Browse.
Future<void> markItemReturned(String itemId) async {
  final changed = await supabase.from('items').update({'status': 'resolved'}).eq('id', itemId).select('id');
  // a policy that doesn't match updates nothing and says nothing
  if (changed.isEmpty) throw StateError('item $itemId was not updated');
}

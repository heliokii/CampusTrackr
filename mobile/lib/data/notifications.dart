// In-app notifications: written by the claim triggers (0004_claims.sql), read here, kept fresh with Realtime.
// Rows hold no text; the words are made here so nothing personal is stored twice.
import 'package:flutter/foundation.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'auth.dart';
import 'supabase.dart';

enum NotificationKind { claimReceived, claimApproved, claimRejected }

class AppNotification {
  const AppNotification({
    required this.id,
    required this.kind,
    required this.itemId,
    required this.createdAt,
    this.itemName,
    this.read = false,
  });

  final String id, itemId;
  final NotificationKind kind;

  /// Null once the report is closed and no longer visible to this person.
  final String? itemName;
  final bool read;
  final DateTime createdAt;

  factory AppNotification.fromRow(Map<String, dynamic> r) => AppNotification(
    id: r['id'] as String,
    kind: switch (r['kind']) {
      'claim_approved' => NotificationKind.claimApproved,
      'claim_rejected' => NotificationKind.claimRejected,
      _ => NotificationKind.claimReceived,
    },
    itemId: r['item_id'] as String,
    itemName: (r['items'] as Map<String, dynamic>?)?['item_name'] as String?,
    read: r['read_at'] != null,
    createdAt: DateTime.parse(r['created_at'] as String),
  );

  AppNotification get asRead => AppNotification(id: id, kind: kind, itemId: itemId, itemName: itemName, read: true, createdAt: createdAt);
}

/// What the bell says. Never names the other person: a claimant and a finder stay "someone" to each other.
String notificationText(AppNotification n) {
  final name = n.itemName ?? 'a report';
  return switch (n.kind) {
    NotificationKind.claimReceived => 'Someone claimed $name. Check their proof.',
    NotificationKind.claimApproved => 'Your claim on $name was approved.',
    NotificationKind.claimRejected => "Your claim on $name wasn't approved.",
  };
}

/// The signed-in person's notifications, newest first. Follows sign-in and sign-out; does nothing in demo mode.
class NotificationsController extends ChangeNotifier {
  NotificationsController(this.auth) {
    auth.addListener(_follow);
    _follow();
  }

  final AuthController auth;
  var items = const <AppNotification>[];
  String? _user;
  RealtimeChannel? _channel;

  int get unread => items.where((n) => !n.read).length;

  void _follow() {
    final user = isDemo || !auth.signedIn ? null : supabase.auth.currentUser?.id;
    if (user == _user) return;
    _user = user;
    _channel?.unsubscribe();
    _channel = null;
    items = const [];
    notifyListeners();
    if (user == null) return;
    load();
    _channel = supabase
        .channel('notifications:$user')
        .onPostgresChanges(
          event: PostgresChangeEvent.insert,
          schema: 'public',
          table: 'notifications',
          filter: PostgresChangeFilter(type: PostgresChangeFilterType.eq, column: 'user_id', value: user),
          callback: (_) => load(),
        )
        .subscribe();
  }

  Future<void> load() async {
    try {
      final rows = await supabase
          .from('notifications')
          .select('id, kind, item_id, read_at, created_at, items(item_name)')
          .order('created_at', ascending: false)
          .limit(50);
      items = rows.map(AppNotification.fromRow).toList();
      notifyListeners();
    } catch (e) {
      // the bell is a hint, not the record: the dashboard still shows everything, and the next change reloads
      debugPrint('notifications: $e');
    }
  }

  /// Opening the list reads everything in it.
  Future<void> markAllRead() async {
    if (unread == 0) return;
    items = [for (final n in items) n.asRead];
    notifyListeners();
    try {
      await supabase.from('notifications').update({'read_at': DateTime.now().toUtc().toIso8601String()}).isFilter('read_at', null);
    } catch (e) {
      debugPrint('notifications: $e');
    }
  }

  @visibleForTesting
  void debugShow(List<AppNotification> list) {
    items = list;
    notifyListeners();
  }

  @override
  void dispose() {
    auth.removeListener(_follow);
    _channel?.unsubscribe();
    super.dispose();
  }
}

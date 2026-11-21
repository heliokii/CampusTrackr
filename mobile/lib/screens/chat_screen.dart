import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/chat.dart';
import '../data/format.dart';
import '../data/items.dart';
import '../data/notifications.dart';
import '../theme/tokens.dart';
import '../widgets/common/account_button.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/item_photo.dart';
import '../widgets/common/note.dart';
import '../widgets/common/notification_bell.dart';
import '../widgets/common/notifications_scope.dart';
import '../widgets/common/press_scale.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/ui/stamp.dart';
import '../widgets/ui/ticket.dart';

/// `/chat` (the Chat tab): one private chat per approved claim, to plan the handover.
class ChatScreen extends StatefulWidget {
  const ChatScreen({super.key, this.load = loadConversations});

  /// Where the data comes from (tests pass sample data).
  final Future<List<Conversation>> Function() load;

  @override
  State<ChatScreen> createState() => _ChatScreenState();
}

class _ChatScreenState extends State<ChatScreen> {
  late Future<List<Conversation>> _data = widget.load();
  NotificationsController? _notifications;
  String? _latest;

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final n = NotificationsScope.read(context);
    if (n != _notifications) {
      _notifications?.removeListener(_onNotice);
      _notifications = n..addListener(_onNotice);
      _latest = n.items.firstOrNull?.id;
    }
  }

  @override
  void dispose() {
    _notifications?.removeListener(_onNotice);
    super.dispose();
  }

  // an approval opens a chat, and it comes with a notification
  void _onNotice() {
    final latest = _notifications?.items.firstOrNull?.id;
    if (latest != null && latest != _latest) {
      _latest = latest;
      _refresh();
    }
  }

  Future<void> _refresh() async {
    final next = widget.load();
    setState(() {
      _data = next;
    });
    try {
      await next;
    } catch (_) {
      // the error state says what happened; the spinner just stops
    }
  }

  // the list shows each chat's last message, so it is out of date after a visit
  Future<void> _open(Conversation chat) async {
    await context.push('/chat/${chat.claimId}');
    if (mounted) _refresh();
  }

  @override
  Widget build(BuildContext context) {
    return FutureBuilder(
      future: _data,
      builder: (context, snap) {
        final chats = snap.data;
        final open = chats?.where((c) => c.item?.status != ItemStatus.resolved).length;
        return AppScaffold(
          root: true,
          title: 'Chats',
          kicker: open == null || open == 0
              ? null
              : Ticket(mark: const Icon(LucideIcons.messagesSquare), label: 'Handovers to plan', count: open.toString().padLeft(2, '0')),
          actions: const [NotificationBell(), AccountButton()],
          onRefresh: _refresh,
          children: [
            if (snap.connectionState != ConnectionState.done)
              Semantics(
                label: 'Loading',
                child: Container(height: 160, decoration: BoxDecoration(color: AppColors.of(context).tint2, borderRadius: BorderRadius.circular(AppRadius.lg))),
              )
            else if (chats == null)
              Note(
                title: "Couldn't load your chats.",
                body: 'Check your connection and try again.',
                action: PrimaryButton(label: 'Try again', onPressed: _refresh),
              )
            else if (chats.isEmpty)
              const Note(
                dashed: true,
                title: 'No chats yet.',
                body: 'When a finder approves a claim, a private chat opens here to plan the handover. Your contact details stay hidden.',
              )
            else
              for (final chat in chats) _ChatRow(chat: chat, onTap: () => _open(chat)),
          ],
        );
      },
    );
  }
}

// One chat: the item, where the handover stands, and the last message. One button for screen readers.
class _ChatRow extends StatelessWidget {
  const _ChatRow({required this.chat, required this.onTap});

  final Conversation chat;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final item = chat.item;
    final last = chat.last;
    final returned = item?.status == ItemStatus.resolved;
    final name = item?.name ?? 'A closed report';
    final preview = last == null ? 'No messages yet. Say hello and pick a place to meet.' : '${last.mine ? 'You' : chat.other}: ${last.body}';
    final when = relativeTime(chat.lastActive);
    final status = returned ? 'Returned' : 'Approved';
    const shape = RoundedRectangleBorder(borderRadius: BorderRadius.all(Radius.circular(AppRadius.lg)));
    return Semantics(
      button: true,
      label: 'Chat about $name. $status. $preview. $when',
      excludeSemantics: true,
      onTap: onTap,
      child: PressScale(
        child: Material(
          color: c.page,
          shape: shape.copyWith(side: BorderSide(color: returned ? c.line : c.ink, width: 1.5)),
          clipBehavior: Clip.antiAlias,
          child: InkWell(
            onTap: onTap,
            highlightColor: c.tint,
            child: Padding(
              padding: const EdgeInsets.all(12),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                spacing: 14,
                children: [
                  if (item != null) ItemPhoto(item: item, size: 56),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      spacing: 4,
                      children: [
                        Stamp('$status · $when', small: true, color: c.muted),
                        Text(name, maxLines: 2, overflow: TextOverflow.ellipsis, style: AppType.title.copyWith(fontSize: 18, color: c.ink)),
                        Text(preview, maxLines: 2, overflow: TextOverflow.ellipsis, style: AppType.bodySm.copyWith(color: c.text)),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

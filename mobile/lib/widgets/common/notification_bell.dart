import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../data/format.dart';
import '../../data/notifications.dart';
import '../../theme/tokens.dart';
import '../ui/stamp.dart';
import 'notifications_scope.dart';

/// Header bell with DESIGN.md's badge: an orange pill with an ink count, hidden at zero. Opens the list in a sheet.
/// Show it to signed-in people only.
class NotificationBell extends StatelessWidget {
  const NotificationBell({super.key});

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final count = NotificationsScope.of(context).unread;
    return IconButton(
      tooltip: count == 0 ? 'Notifications' : 'Notifications, $count new',
      style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
      onPressed: () => showNotifications(context),
      icon: Stack(
        clipBehavior: Clip.none,
        children: [
          Icon(LucideIcons.bell, size: 24, color: c.ink),
          if (count > 0)
            Positioned(
              top: -7,
              right: -9,
              child: ExcludeSemantics(
                child: Container(
                  constraints: const BoxConstraints(minWidth: 18, minHeight: 18),
                  padding: const EdgeInsets.symmetric(horizontal: 5),
                  alignment: Alignment.center,
                  decoration: BoxDecoration(color: c.accent, borderRadius: BorderRadius.circular(9)),
                  child: Text(count > 99 ? '99+' : '$count', style: AppType.labelSm.copyWith(color: AppColors.onAccent, height: 1.2)),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

/// The list, newest first. Rows that were unread when it opened keep their "New" mark while it is open.
Future<void> showNotifications(BuildContext context) {
  final controller = NotificationsScope.read(context);
  final fresh = {for (final n in controller.items) if (!n.read) n.id};
  controller.markAllRead();
  return showModalBottomSheet<void>(
    context: context,
    useSafeArea: true,
    isScrollControlled: true,
    showDragHandle: true,
    builder: (sheet) {
      final c = AppColors.of(sheet);
      final items = NotificationsScope.of(sheet).items;
      return ConstrainedBox(
        constraints: BoxConstraints(maxHeight: MediaQuery.sizeOf(sheet).height * .75),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(kGutter, 0, kGutter, 12),
              child: Semantics(header: true, child: Text('Notifications', style: AppType.title.copyWith(color: c.ink))),
            ),
            if (items.isEmpty)
              Padding(
                padding: EdgeInsets.fromLTRB(kGutter, 0, kGutter, 24 + MediaQuery.paddingOf(sheet).bottom),
                child: Text(
                  "Nothing yet. You'll hear here when someone claims your report or the finder replies to your claim.",
                  style: AppType.bodyUi.copyWith(color: c.text),
                ),
              )
            else
              Flexible(
                child: ListView(
                  shrinkWrap: true,
                  padding: EdgeInsets.only(bottom: 16 + MediaQuery.paddingOf(sheet).bottom),
                  children: [
                    for (final n in items)
                      _Row(
                        notification: n,
                        fresh: fresh.contains(n.id),
                        onTap: () {
                          Navigator.pop(sheet);
                          // a claim on my report is decided on the Claims tab; a reply to my claim shows on the item
                          if (n.kind == NotificationKind.claimReceived) {
                            context.go('/manage-dashboard');
                          } else {
                            context.push('/item/${n.itemId}');
                          }
                        },
                      ),
                  ],
                ),
              ),
          ],
        ),
      );
    },
  );
}

// DESIGN.md: unread rows get a 3px orange bar on the left and the word "New".
class _Row extends StatelessWidget {
  const _Row({required this.notification, required this.fresh, required this.onTap});

  final AppNotification notification;
  final bool fresh;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final text = notificationText(notification);
    final when = relativeTime(notification.createdAt);
    return Semantics(
      button: true,
      label: '${fresh ? 'New. ' : ''}$text $when.',
      excludeSemantics: true,
      onTap: onTap,
      child: InkWell(
        onTap: onTap,
        highlightColor: c.tint,
        child: Container(
          constraints: const BoxConstraints(minHeight: 56),
          padding: const EdgeInsets.fromLTRB(kGutter, 12, kGutter, 12),
          decoration: BoxDecoration(
            border: Border(left: BorderSide(color: fresh ? c.accent : Colors.transparent, width: 3)),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            spacing: 4,
            children: [
              Text(text, style: (fresh ? AppType.bodyUiStrong : AppType.bodyUi).copyWith(color: c.ink)),
              Row(
                spacing: 10,
                children: [
                  if (fresh) Stamp('New', small: true, color: c.accentInk),
                  Flexible(child: Stamp(when, small: true, color: c.muted)),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}

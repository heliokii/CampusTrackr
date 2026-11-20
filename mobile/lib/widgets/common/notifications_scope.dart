import 'package:material_ui/material_ui.dart';

import '../../data/notifications.dart';

/// Hands the app's NotificationsController to every screen (the bell, the Claims tab).
class NotificationsScope extends InheritedNotifier<NotificationsController> {
  const NotificationsScope({super.key, required NotificationsController notifications, required super.child})
    : super(notifier: notifications);

  /// Rebuilds the caller when notifications change.
  static NotificationsController of(BuildContext context) =>
      context.dependOnInheritedWidgetOfExactType<NotificationsScope>()!.notifier!;

  /// For callbacks and listeners: no rebuild.
  static NotificationsController read(BuildContext context) =>
      context.getInheritedWidgetOfExactType<NotificationsScope>()!.notifier!;
}

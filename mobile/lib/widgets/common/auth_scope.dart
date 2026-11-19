import 'package:material_ui/material_ui.dart';

import '../../data/auth.dart';

/// Hands the app's AuthController to every screen.
class AuthScope extends InheritedNotifier<AuthController> {
  const AuthScope({super.key, required AuthController auth, required super.child}) : super(notifier: auth);

  /// Rebuilds the caller when the session changes.
  static AuthController of(BuildContext context) => context.dependOnInheritedWidgetOfExactType<AuthScope>()!.notifier!;

  /// For callbacks: no rebuild.
  static AuthController read(BuildContext context) => context.getInheritedWidgetOfExactType<AuthScope>()!.notifier!;
}

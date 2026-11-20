import 'package:campustrackr/data/auth.dart';
import 'package:campustrackr/data/notifications.dart';
import 'package:campustrackr/data/places.dart';
import 'package:campustrackr/theme/tokens.dart';
import 'package:campustrackr/widgets/common/auth_scope.dart';
import 'package:campustrackr/widgets/common/notifications_scope.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

/// Pumps one screen on its own on a 360dp phone, with the app's scopes around it. For screens that need an
/// account, which demo mode doesn't have. Returns the notifications controller, to show sample notifications.
Future<NotificationsController> pumpAlone(
  WidgetTester tester,
  Widget screen, {
  Brightness brightness = Brightness.light,
  double textScale = 1,
}) async {
  tester.view.physicalSize = const Size(720, 1560);
  tester.view.devicePixelRatio = 2;
  tester.platformDispatcher.platformBrightnessTestValue = brightness;
  tester.platformDispatcher.textScaleFactorTestValue = textScale;
  addTearDown(tester.view.reset);
  addTearDown(tester.platformDispatcher.clearAllTestValues);
  if (buildings.isEmpty) await tester.runAsync(loadPlaces);
  final auth = AuthController();
  final notifications = NotificationsController(auth);
  addTearDown(notifications.dispose);
  final router = GoRouter(routes: [GoRoute(path: '/', builder: (_, _) => screen)]);
  await tester.pumpWidget(
    AuthScope(
      auth: auth,
      child: NotificationsScope(
        notifications: notifications,
        child: MaterialApp.router(theme: buildTheme(Brightness.light), darkTheme: buildTheme(Brightness.dark), routerConfig: router),
      ),
    ),
  );
  await tester.pumpAndSettle();
  return notifications;
}

Future<void> tapVisible(WidgetTester tester, Finder finder) async {
  await tester.ensureVisible(finder);
  await tester.pumpAndSettle();
  await tester.tap(finder);
  await tester.pumpAndSettle();
}

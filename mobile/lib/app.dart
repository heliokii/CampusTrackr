import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'data/auth.dart';
import 'screens/auth_screen.dart';
import 'screens/browse_screen.dart';
import 'screens/forgot_password_screen.dart';
import 'screens/item_screen.dart';
import 'screens/not_found_screen.dart';
import 'theme/tokens.dart';
import 'widgets/common/auth_scope.dart';

/// Paths mirror the web routes so shared links keep their shape.
/// Signed-in people who land on `/auth` go on to `?next=` (same-app paths only) or Browse.
GoRouter createRouter({required AuthController auth, String initialLocation = '/'}) => GoRouter(
  initialLocation: initialLocation,
  refreshListenable: auth,
  redirect: (_, state) =>
      state.matchedLocation == '/auth' && auth.signedIn ? safeNext(state.uri.queryParameters['next']) : null,
  routes: [
    GoRoute(path: '/', builder: (_, _) => const BrowseScreen()),
    GoRoute(path: '/browse', builder: (_, _) => const BrowseScreen()),
    GoRoute(path: '/item/:id', builder: (_, state) => ItemScreen(id: state.pathParameters['id']!)),
    GoRoute(path: '/auth', builder: (_, _) => const AuthScreen()),
    GoRoute(path: '/forgot-password', builder: (_, _) => const ForgotPasswordScreen()),
  ],
  errorBuilder: (_, _) => const NotFoundScreen(),
);

/// Light and dark follow the phone's setting; the Account picker arrives in A6.
class CampusTrackrApp extends StatelessWidget {
  const CampusTrackrApp({super.key, required this.auth, required this.router});

  final AuthController auth;
  final GoRouter router;

  @override
  Widget build(BuildContext context) => AuthScope(
    auth: auth,
    child: MaterialApp.router(
      title: 'CampusTrackr',
      debugShowCheckedModeBanner: false,
      theme: buildTheme(Brightness.light),
      darkTheme: buildTheme(Brightness.dark),
      routerConfig: router,
    ),
  );
}

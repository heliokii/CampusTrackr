import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'data/auth.dart';
import 'screens/auth_screen.dart';
import 'screens/browse_screen.dart';
import 'screens/forgot_password_screen.dart';
import 'screens/item_screen.dart';
import 'screens/not_found_screen.dart';
import 'screens/report_screen.dart';
import 'theme/tokens.dart';
import 'widgets/common/auth_scope.dart';
import 'widgets/common/bottom_bar.dart';

/// Paths mirror the web routes so shared links keep their shape.
/// Signed-in people who land on `/auth` go on to `?next=` (same-app paths only) or Browse.
/// Browse and Report are tabs that keep their state (a half-filled report survives a look at Browse);
/// item, account and error screens cover the bottom bar.
GoRouter createRouter({required AuthController auth, String initialLocation = '/'}) => GoRouter(
  initialLocation: initialLocation,
  refreshListenable: auth,
  redirect: (_, state) =>
      state.matchedLocation == '/auth' && auth.signedIn ? safeNext(state.uri.queryParameters['next']) : null,
  routes: [
    StatefulShellRoute.indexedStack(
      builder: (_, _, shell) => _Tabs(shell: shell, auth: auth),
      branches: [
        StatefulShellBranch(
          routes: [
            GoRoute(path: '/', builder: (_, _) => const BrowseScreen()),
            GoRoute(path: '/browse', builder: (_, _) => const BrowseScreen()),
          ],
        ),
        StatefulShellBranch(
          routes: [
            GoRoute(
              path: '/report',
              redirect: (_, state) => auth.signedIn ? null : '/auth?next=${Uri.encodeComponent(state.uri.toString())}',
              builder: (_, state) =>
                  ReportScreen(type: state.uri.queryParameters['type'], name: state.uri.queryParameters['name']),
            ),
          ],
        ),
      ],
    ),
    GoRoute(path: '/item/:id', builder: (_, state) => ItemScreen(id: state.pathParameters['id']!)),
    GoRoute(path: '/auth', builder: (_, _) => const AuthScreen()),
    GoRoute(path: '/forgot-password', builder: (_, _) => const ForgotPasswordScreen()),
  ],
  errorBuilder: (_, _) => const NotFoundScreen(),
);

// The bottom bar under the tabs. Report needs an account, so guests sign in first and come back to it.
class _Tabs extends StatelessWidget {
  const _Tabs({required this.shell, required this.auth});

  final StatefulNavigationShell shell;
  final AuthController auth;

  @override
  Widget build(BuildContext context) => Scaffold(
    body: shell,
    bottomNavigationBar: BottomBar(
      index: shell.currentIndex,
      onTap: (i) {
        if (i == 1 && !auth.signedIn) {
          context.push('/auth?next=${Uri.encodeComponent('/report')}');
          return;
        }
        // tapping the current tab again goes back to its first screen
        shell.goBranch(i, initialLocation: i == shell.currentIndex);
      },
    ),
  );
}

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

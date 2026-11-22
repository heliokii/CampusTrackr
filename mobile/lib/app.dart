import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'data/auth.dart';
import 'data/items.dart';
import 'data/notifications.dart';
import 'data/offline.dart';
import 'data/report.dart';
import 'data/settings.dart';
import 'screens/account_screen.dart';
import 'screens/auth_screen.dart';
import 'screens/browse_screen.dart';
import 'screens/chat_screen.dart';
import 'screens/dashboard_screen.dart';
import 'screens/desk_screen.dart';
import 'screens/forgot_password_screen.dart';
import 'screens/home_screen.dart';
import 'screens/item_screen.dart';
import 'screens/map_screen.dart';
import 'screens/not_found_screen.dart';
import 'screens/report_screen.dart';
import 'screens/thread_screen.dart';
import 'theme/tokens.dart';
import 'widgets/common/auth_scope.dart';
import 'widgets/common/bottom_bar.dart';
import 'widgets/common/notifications_scope.dart';

/// Paths mirror the web routes so shared links keep their shape.
/// Signed-in people who land on `/auth` go on to `?next=` (same-app paths only) or Browse.
/// Browse, Map, Report, Claims and Chat are tabs that keep their state (a half-filled report survives a look at Browse);
/// item, chat thread, account and error screens cover the bottom bar.
GoRouter createRouter({required AuthController auth, String initialLocation = '/'}) {
  String? signInFirst(GoRouterState state) => auth.signedIn ? null : '/auth?next=${Uri.encodeComponent(state.uri.toString())}';
  return GoRouter(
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
              GoRoute(path: '/', builder: (_, state) => _browse(state)),
              GoRoute(path: '/browse', builder: (_, state) => _browse(state)),
            ],
          ),
          // built the first time the tab opens, never on the start-up path
          StatefulShellBranch(routes: [GoRoute(path: '/map', builder: (_, _) => const MapScreen())]),
          StatefulShellBranch(
            routes: [
              GoRoute(
                path: '/report',
                redirect: (_, state) => signInFirst(state),
                builder: (_, state) => ReportScreen(
                  type: state.uri.queryParameters['type'],
                  name: state.uri.queryParameters['name'],
                  building: state.uri.queryParameters['building'],
                  floor: state.uri.queryParameters['floor'],
                ),
              ),
            ],
          ),
          StatefulShellBranch(
            routes: [
              GoRoute(path: '/manage-dashboard', redirect: (_, state) => signInFirst(state), builder: (_, _) => const DashboardScreen()),
            ],
          ),
          StatefulShellBranch(
            routes: [GoRoute(path: '/chat', redirect: (_, state) => signInFirst(state), builder: (_, _) => const ChatScreen())],
          ),
        ],
      ),
      GoRoute(path: '/item/:id', builder: (_, state) => ItemScreen(id: state.pathParameters['id']!)),
      // the thread covers the bottom bar, so the composer has the room
      GoRoute(path: '/chat/:id', redirect: (_, state) => signInFirst(state), builder: (_, state) => ThreadScreen(id: state.pathParameters['id']!)),
      GoRoute(path: '/auth', builder: (_, _) => const AuthScreen()),
      GoRoute(path: '/forgot-password', builder: (_, _) => const ForgotPasswordScreen()),
      // the first-launch welcome (proposed), also opened from Account
      GoRoute(path: '/home', builder: (_, _) => const HomeScreen()),
      GoRoute(path: '/account', redirect: (_, state) => signInFirst(state), builder: (_, _) => const AccountScreen()),
      // desk staff only; the screen tells anyone else, and RLS gives them nothing (A10)
      GoRoute(path: '/desk', redirect: (_, state) => signInFirst(state), builder: (_, _) => const DeskScreen()),
    ],
    errorBuilder: (_, _) => const NotFoundScreen(),
  );
}

BrowseScreen _browse(GoRouterState state) =>
    BrowseScreen(building: state.uri.queryParameters['building'], floor: state.uri.queryParameters['floor']);

// Each tab's path and whether it needs an account, in the bottom bar's order (the shell branches follow it).
const _tabs = [('/', false), ('/map', false), ('/report', true), ('/manage-dashboard', true), ('/chat', true)];

// The bottom bar under the tabs. Guests who tap a tab that needs an account sign in first and come back.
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
        final (path, needsAccount) = _tabs[i];
        if (needsAccount && !auth.signedIn) {
          context.push('/auth?next=${Uri.encodeComponent(path)}');
          return;
        }
        // tapping the current tab again goes back to its first screen
        shell.goBranch(i, initialLocation: i == shell.currentIndex);
      },
    ),
  );
}

/// Light and dark follow the phone unless Account picks one ([themeMode], kept on the phone).
class CampusTrackrApp extends StatefulWidget {
  const CampusTrackrApp({super.key, required this.auth, required this.router});

  final AuthController auth;
  final GoRouter router;

  @override
  State<CampusTrackrApp> createState() => _CampusTrackrAppState();
}

class _CampusTrackrAppState extends State<CampusTrackrApp> {
  // follows the session: loads and listens while someone is signed in
  late final _notifications = NotificationsController(widget.auth);
  final _messenger = GlobalKey<ScaffoldMessengerState>();

  // Wi-Fi without internet sends no network event, so coming back to the app tries again
  final _life = AppLifecycleListener(
    onResume: () {
      if (offline.value) listItems(refresh: true);
    },
  );

  @override
  void initState() {
    super.initState();
    offline.addListener(_sendWaiting);
    widget.auth.addListener(_sendWaiting);
    _sendWaiting();
  }

  @override
  void dispose() {
    offline.removeListener(_sendWaiting);
    widget.auth.removeListener(_sendWaiting);
    _life.dispose();
    _notifications.dispose();
    super.dispose();
  }

  // reports filed without a connection go out once it's back, or when their account signs in; a toast says so
  Future<void> _sendWaiting() async {
    if (offline.value) return;
    final n = await sendQueued();
    if (n == 0 || !mounted) return;
    listItems(refresh: true);
    _messenger.currentState?.showSnackBar(SnackBar(content: Text(n == 1 ? 'Your saved report was sent.' : '$n saved reports were sent.')));
  }

  @override
  Widget build(BuildContext context) => AuthScope(
    auth: widget.auth,
    child: NotificationsScope(
      notifications: _notifications,
      child: ValueListenableBuilder(
        valueListenable: themeMode,
        builder: (context, mode, _) => MaterialApp.router(
          scaffoldMessengerKey: _messenger,
          title: 'CampusTrackr',
          debugShowCheckedModeBanner: false,
          theme: buildTheme(Brightness.light),
          darkTheme: buildTheme(Brightness.dark),
          themeMode: mode,
          routerConfig: widget.router,
        ),
      ),
    ),
  );
}

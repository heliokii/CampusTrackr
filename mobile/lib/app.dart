import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'screens/browse_screen.dart';
import 'screens/not_found_screen.dart';
import 'theme/tokens.dart';

/// Paths mirror the web routes so shared links keep their shape.
GoRouter createRouter({String initialLocation = '/'}) => GoRouter(
  initialLocation: initialLocation,
  routes: [
    GoRoute(path: '/', builder: (_, _) => const BrowseScreen()),
    GoRoute(path: '/browse', builder: (_, _) => const BrowseScreen()),
  ],
  errorBuilder: (_, _) => const NotFoundScreen(),
);

/// Light and dark follow the phone's setting; the Account picker arrives in A6.
class CampusTrackrApp extends StatelessWidget {
  const CampusTrackrApp({super.key, required this.router});

  final GoRouter router;

  @override
  Widget build(BuildContext context) => MaterialApp.router(
    title: 'CampusTrackr',
    debugShowCheckedModeBanner: false,
    theme: buildTheme(Brightness.light),
    darkTheme: buildTheme(Brightness.dark),
    routerConfig: router,
  );
}

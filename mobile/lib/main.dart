import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import 'app.dart';
import 'data/auth.dart';
import 'data/items.dart';
import 'data/offline.dart';
import 'data/places.dart';
import 'data/settings.dart';
import 'data/supabase.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  // Draw behind the status and navigation bars (required from Android 15, the iOS default)
  SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
  SystemChrome.setSystemUIOverlayStyle(
    const SystemUiOverlayStyle(systemNavigationBarColor: Colors.transparent, systemNavigationBarContrastEnforced: false),
  );
  await Future.wait([initBackend(), loadPlaces(), loadSettings()]);
  // back online after a spell without: load the reports again (the app then sends any waiting ones)
  watchConnection(onBack: () => listItems(refresh: true));
  final auth = AuthController();
  // the welcome screen opens on first launch only
  runApp(CampusTrackrApp(auth: auth, router: createRouter(auth: auth, initialLocation: seenHome ? '/' : '/home')));
}

// Choices kept on this phone (shared_preferences): the theme, and whether the welcome screen has been seen.
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// System, light or dark, picked in Account. The app rebuilds its theme when it changes.
final themeMode = ValueNotifier(ThemeMode.system);

/// The welcome screen (`/home`) opens on first launch only.
var seenHome = false;

const _themeKey = 'theme', _seenHomeKey = 'seen_home';

/// Read before the first frame (a few bytes, so it stays on the start-up path).
Future<void> loadSettings() async {
  try {
    final prefs = await SharedPreferences.getInstance();
    themeMode.value = ThemeMode.values.asNameMap()[prefs.getString(_themeKey)] ?? ThemeMode.system;
    seenHome = prefs.getBool(_seenHomeKey) ?? false;
  } catch (e) {
    // the defaults (follow the phone, show the welcome) are fine; nothing the user typed is lost
    debugPrint('settings: $e');
  }
}

Future<void> setThemeMode(ThemeMode mode) async {
  themeMode.value = mode;
  await (await SharedPreferences.getInstance()).setString(_themeKey, mode.name);
}

Future<void> markHomeSeen() async {
  if (seenHome) return;
  seenHome = true;
  await (await SharedPreferences.getInstance()).setBool(_seenHomeKey, true);
}

import 'package:supabase_flutter/supabase_flutter.dart';

// Keys come from `flutter run --dart-define-from-file=env.json` (see env.example.json).
// The publishable key is the public anon key; never put the secret key in the app.
const _url = String.fromEnvironment('SUPABASE_URL');
const _publishableKey = String.fromEnvironment('SUPABASE_PUBLISHABLE_KEY');

/// No keys at build time means demo mode: sample data, accounts off. CI builds this way.
const isDemo = _url == '' || _publishableKey == '';

Future<void> initBackend() async {
  if (!isDemo) await Supabase.initialize(url: _url, publishableKey: _publishableKey);
}

/// The Supabase client. Only valid outside demo mode.
SupabaseClient get supabase => Supabase.instance.client;

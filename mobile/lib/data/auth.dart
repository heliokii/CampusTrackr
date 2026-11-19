// Accounts: the session, Supabase Auth calls, and the plain-words messages and checks the screens show.
// Copy is ported from the retired web app's Auth, ForgotPage and ResetPassword screens (git tag web-m2).
import 'dart:async';

import 'package:material_ui/material_ui.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'supabase.dart';

const minPassword = 8;

typedef FieldErrors = Map<String, String>;

enum AuthStep { signIn, signUp, code, sendCode, newPassword, signOut }

enum SignUpResult { signedIn, needsCode }

/// What to tell people when an auth call fails. A missing status code means the network failed.
String authMessage(AuthStep step, Object error) {
  final e = error is AuthException ? error : null;
  final code = e?.code ?? '';
  final answered = e?.statusCode != null;
  if (code == 'weak_password') return 'Use a longer password with letters and numbers.';
  return switch (step) {
    AuthStep.signIn => code == 'invalid_credentials' || e?.statusCode == '400'
        ? "That email and password don't match an account."
        : "Couldn't sign in. Check your connection and try again.",
    AuthStep.signUp => code == 'user_already_exists' || code == 'email_exists' || (e?.message.contains('registered') ?? false)
        ? 'That email already has an account. Sign in instead.'
        : "Couldn't create the account. Try again.",
    AuthStep.code => answered
        ? 'That code is wrong or has expired. Send a new code and try again.'
        : "Couldn't check the code. Check your connection and try again.",
    AuthStep.sendCode => "Couldn't send the code. Check your connection and try again.",
    AuthStep.newPassword => code == 'same_password'
        ? "Choose a password you haven't used here before."
        : "Couldn't save the new password. Try again.",
    AuthStep.signOut => "Couldn't sign out. Try again.",
  };
}

String? validateEmail(String email) => email.trim().contains('@') ? null : 'Enter your school email.';

String? validateCode(String code) => RegExp(r'^\d{6}$').hasMatch(code) ? null : 'Enter the 6-digit code from the email.';

FieldErrors validateSignIn(String email, String password) => {
  'email': ?validateEmail(email),
  if (password.isEmpty) 'password': 'Enter your password.',
};

FieldErrors validateSignUp({required String name, required String email, required String password, required bool consent}) => {
  if (name.trim().isEmpty) 'name': 'Enter your name.',
  'email': ?validateEmail(email),
  if (password.length < minPassword) 'password': 'Use at least $minPassword characters.',
  if (!consent) 'consent': 'Agree to this to create an account.',
};

FieldErrors validateNewPassword({required String code, required String password, required String confirm}) => {
  'code': ?validateCode(code),
  if (password.length < minPassword)
    'password': 'Use at least $minPassword characters.'
  else if (password != confirm)
    'confirm': 'The two passwords are different.',
};

/// Where to go after sign-in. Only in-app paths, so a link can't send people elsewhere.
String safeNext(String? next, [String fallback = '/browse']) =>
    next != null && next.startsWith('/') && !next.startsWith('//') && !next.startsWith(r'/\') ? next : fallback;

/// The session for the whole app. Demo mode never has one, and its forms are locked.
class AuthController extends ChangeNotifier {
  AuthController() {
    if (isDemo) return;
    _session = supabase.auth.currentSession;
    _sub = supabase.auth.onAuthStateChange.listen((data) {
      _session = data.session;
      notifyListeners();
    });
  }

  Session? _session;
  StreamSubscription<AuthState>? _sub;

  bool get signedIn => _session != null;

  // Each call returns null on success, or the message to show.

  Future<String?> signIn(String email, String password) =>
      _run(AuthStep.signIn, () => supabase.auth.signInWithPassword(email: email.trim(), password: password));

  Future<(SignUpResult?, String?)> signUp({required String name, required String email, required String password}) async {
    try {
      final res = await supabase.auth.signUp(
        email: email.trim(),
        password: password,
        data: {'full_name': name.trim(), 'consent': true},
      );
      return (res.session != null ? SignUpResult.signedIn : SignUpResult.needsCode, null);
    } on Exception catch (e) {
      return (null, authMessage(AuthStep.signUp, e));
    }
  }

  Future<String?> confirmEmail(String email, String code) =>
      _run(AuthStep.code, () => supabase.auth.verifyOTP(type: OtpType.signup, email: email.trim(), token: code));

  Future<String?> resendCode(String email) =>
      _run(AuthStep.sendCode, () => supabase.auth.resend(type: OtpType.signup, email: email.trim()));

  Future<String?> sendResetCode(String email) async {
    try {
      await supabase.auth.resetPasswordForEmail(email.trim());
      return null;
    } on AuthException catch (e) {
      // same answer whether or not the email has an account
      return e.statusCode == '400' ? null : authMessage(AuthStep.sendCode, e);
    } on Exception catch (e) {
      return authMessage(AuthStep.sendCode, e);
    }
  }

  /// The email whose reset code was accepted but whose new password isn't saved yet.
  String? _codeAcceptedFor;

  /// The code signs the person in for a moment; then the new password is saved.
  /// After a failed save, a retry for the same email skips the code, which works only once.
  Future<String?> resetPassword(String email, String code, String password) async {
    final address = email.trim();
    if (_codeAcceptedFor != address) {
      final error = await _run(AuthStep.code, () => supabase.auth.verifyOTP(type: OtpType.recovery, email: address, token: code));
      if (error != null) return error;
      _codeAcceptedFor = address;
    }
    final error = await _run(AuthStep.newPassword, () => supabase.auth.updateUser(UserAttributes(password: password)));
    if (error == null) _codeAcceptedFor = null;
    return error;
  }

  Future<String?> signOut() => _run(AuthStep.signOut, () => supabase.auth.signOut());

  Future<String?> _run(AuthStep step, Future<Object?> Function() call) async {
    try {
      await call();
      return null;
    } on Exception catch (e) {
      return authMessage(step, e);
    }
  }

  @override
  void dispose() {
    _sub?.cancel();
    super.dispose();
  }
}

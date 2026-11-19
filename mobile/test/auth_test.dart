import 'package:campustrackr/data/auth.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'app_test.dart' show openApp;

void main() {
  group('checks before anything is sent', () {
    test('sign in needs an email and a password', () {
      expect(validateSignIn('', ''), {'email': 'Enter your school email.', 'password': 'Enter your password.'});
      expect(validateSignIn('a@g.batstate-u.edu.ph', 'x'), isEmpty);
    });

    test('create account needs a name, an email, 8 characters and consent', () {
      expect(validateSignUp(name: ' ', email: 'nope', password: 'short', consent: false).keys, ['name', 'email', 'password', 'consent']);
      expect(validateSignUp(name: 'Ana', email: 'ana@school.edu', password: '12345678', consent: true), isEmpty);
    });

    test('a new password needs the 6-digit code and two matching entries', () {
      expect(validateNewPassword(code: '12345', password: '12345678', confirm: '12345678'), {'code': 'Enter the 6-digit code from the email.'});
      expect(validateNewPassword(code: '123456', password: 'short', confirm: 'short'), {'password': 'Use at least 8 characters.'});
      expect(validateNewPassword(code: '123456', password: '12345678', confirm: '87654321'), {'confirm': 'The two passwords are different.'});
      expect(validateNewPassword(code: '123456', password: '12345678', confirm: '12345678'), isEmpty);
    });

    test('codes are exactly 6 digits', () {
      expect(validateCode('123456'), isNull);
      expect(validateCode('12345a'), isNotNull);
      expect(validateCode('1234567'), isNotNull);
    });
  });

  group('messages for failed calls', () {
    test('wrong password, and no connection', () {
      expect(authMessage(AuthStep.signIn, const AuthException('Invalid login', statusCode: '400', code: 'invalid_credentials')), "That email and password don't match an account.");
      expect(authMessage(AuthStep.signIn, Exception('offline')), "Couldn't sign in. Check your connection and try again.");
    });

    test('an email that already has an account', () {
      expect(authMessage(AuthStep.signUp, const AuthException('User already registered', statusCode: '422', code: 'user_already_exists')), 'That email already has an account. Sign in instead.');
    });

    test('a wrong or expired code differs from a network failure', () {
      expect(authMessage(AuthStep.code, const AuthException('Token has expired', statusCode: '403', code: 'otp_expired')), startsWith('That code is wrong or has expired'));
      expect(authMessage(AuthStep.code, const AuthException('fetch failed')), startsWith("Couldn't check the code"));
    });

    test('a weak password says how to fix it on any step', () {
      expect(authMessage(AuthStep.newPassword, const AuthException('weak', statusCode: '422', code: 'weak_password')), 'Use a longer password with letters and numbers.');
    });
  });

  test('after sign-in, only in-app paths are followed', () {
    expect(safeNext('/item/abc'), '/item/abc');
    expect(safeNext(null), '/browse');
    expect(safeNext('https://evil.example'), '/browse');
    expect(safeNext('//evil.example'), '/browse');
    expect(safeNext(r'/\evil.example'), '/browse');
  });

  group('auth screens in demo mode', () {
    testWidgets('sign-in fields are locked and the demo notice explains why', (tester) async {
      await openApp(tester, '/auth');
      expect(find.text('DEMO DATA'), findsOneWidget);
      expect(tester.widgetList<TextField>(find.byType(TextField)).every((f) => f.enabled == false), isTrue);
      expect(tester.widget<FilledButton>(find.byType(FilledButton)).onPressed, isNull);
    });

    testWidgets('Create account shows the name, consent and the 8-character rule', (tester) async {
      final semantics = tester.ensureSemantics();
      await openApp(tester, '/auth');
      await tester.tap(find.text('Create account').first);
      await tester.pumpAndSettle();
      expect(find.text('Your name'), findsOneWidget);
      expect(find.textContaining('Data Privacy Act of 2012'), findsOneWidget);
      expect(find.text('At least 8 characters.'), findsOneWidget);
      // fields are named for screen readers by their visible label
      expect(tester.getSemantics(find.bySemanticsLabel(RegExp('^Your name'))), isSemantics(isTextField: true));
      semantics.dispose();
    });

    testWidgets('Forgot your password opens the reset screen', (tester) async {
      await openApp(tester, '/auth');
      await tester.ensureVisible(find.text('Forgot your password?'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Forgot your password?'));
      await tester.pumpAndSettle();
      expect(find.text('Reset your password'), findsWidgets);
      expect(find.text('Send code'), findsOneWidget);
    });
  });
}

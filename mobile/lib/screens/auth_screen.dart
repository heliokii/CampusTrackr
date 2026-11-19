import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../data/auth.dart';
import '../data/supabase.dart';
import '../theme/tokens.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/auth_scope.dart';
import '../widgets/common/demo_notice.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/form/consent_check.dart';
import '../widgets/form/field.dart';
import '../widgets/form/form_error.dart';
import '../widgets/ui/segmented.dart';

/// `/auth`: sign in, or create an account and confirm it with the 6-digit code from the email.
/// Once a session exists, the router's redirect sends people on (to `?next=` or Browse).
class AuthScreen extends StatefulWidget {
  const AuthScreen({super.key});

  @override
  State<AuthScreen> createState() => _AuthScreenState();
}

class _AuthScreenState extends State<AuthScreen> {
  var _tab = 0;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return AppScaffold(
      title: 'Sign in to claim and report',
      children: [
        Text(
          'Use your school email. It stays private: other students never see your name, email or number.',
          style: AppType.bodyUi.copyWith(color: c.text),
        ),
        if (isDemo) const DemoNotice('Accounts are off in this demo copy because it has no backend. Browsing works without an account.'),
        Segmented(labels: const ['Sign in', 'Create account'], value: _tab, onChanged: (i) => setState(() => _tab = i)),
        AnimatedSwitcher(
          duration: AppMotion.of(context, AppMotion.quick),
          child: _tab == 0 ? const _SignInForm(key: ValueKey('sign-in')) : const _CreateAccountForm(key: ValueKey('create')),
        ),
      ],
    );
  }
}

void _failed() => HapticFeedback.mediumImpact();

void _toast(BuildContext context, String text) =>
    ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(text)));

class _SignInForm extends StatefulWidget {
  const _SignInForm({super.key});

  @override
  State<_SignInForm> createState() => _SignInFormState();
}

class _SignInFormState extends State<_SignInForm> {
  final _email = TextEditingController();
  final _password = TextEditingController();
  var _busy = false;
  FieldErrors _errors = const {};
  String? _formError;

  Future<void> _submit() async {
    final errors = validateSignIn(_email.text, _password.text);
    setState(() {
      _errors = errors;
      _formError = null;
    });
    if (errors.isNotEmpty) return _failed();
    setState(() => _busy = true);
    final error = await AuthScope.read(context).signIn(_email.text, _password.text);
    if (!mounted) return;
    setState(() {
      _busy = false;
      _formError = error;
    });
    if (error != null) return _failed();
    HapticFeedback.lightImpact();
    TextInput.finishAutofillContext();
  }

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final locked = isDemo || _busy;
    return AutofillGroup(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 20,
        children: [
          Field(label: 'School email', controller: _email, kind: FieldKind.email, enabled: !locked, error: _errors['email']),
          Field(
            label: 'Password',
            controller: _password,
            kind: FieldKind.password,
            enabled: !locked,
            error: _errors['password'],
            action: TextInputAction.done,
            onSubmitted: (_) => _submit(),
          ),
          if (_formError case final message?) FormError(message),
          PrimaryButton(label: 'Sign in', busyLabel: 'Signing in…', busy: _busy, onPressed: isDemo ? null : _submit),
          Align(
            alignment: Alignment.centerLeft,
            child: TextButton(onPressed: () => context.push('/forgot-password'), child: const Text('Forgot your password?')),
          ),
        ],
      ),
    );
  }
}

class _CreateAccountForm extends StatefulWidget {
  const _CreateAccountForm({super.key});

  @override
  State<_CreateAccountForm> createState() => _CreateAccountFormState();
}

class _CreateAccountFormState extends State<_CreateAccountForm> {
  final _name = TextEditingController();
  final _email = TextEditingController();
  final _password = TextEditingController();
  final _code = TextEditingController();
  var _consent = false;
  var _busy = false;
  FieldErrors _errors = const {};
  String? _formError;

  /// Set once the account exists and waits for the code from the email.
  String? _sentTo;

  Future<void> _create() async {
    final errors = validateSignUp(name: _name.text, email: _email.text, password: _password.text, consent: _consent);
    setState(() {
      _errors = errors;
      _formError = null;
    });
    if (errors.isNotEmpty) return _failed();
    setState(() => _busy = true);
    final (result, error) = await AuthScope.read(context).signUp(name: _name.text, email: _email.text, password: _password.text);
    if (!mounted) return;
    setState(() {
      _busy = false;
      _formError = error;
      if (result == SignUpResult.needsCode) _sentTo = _email.text.trim();
    });
    if (error != null) return _failed();
    HapticFeedback.lightImpact();
    if (result == SignUpResult.signedIn) _welcome();
  }

  Future<void> _confirm() async {
    final email = _sentTo;
    if (email == null || _busy) return;
    final error = validateCode(_code.text);
    setState(() {
      _errors = {'code': ?error};
      _formError = null;
    });
    if (error != null) return _failed();
    setState(() => _busy = true);
    final failed = await AuthScope.read(context).confirmEmail(email, _code.text);
    if (!mounted) return;
    setState(() {
      _busy = false;
      _formError = failed;
    });
    if (failed != null) return _failed();
    HapticFeedback.lightImpact();
    _welcome();
  }

  Future<void> _resend() async {
    final email = _sentTo;
    if (email == null) return;
    final error = await AuthScope.read(context).resendCode(email);
    if (mounted) _toast(context, error ?? 'New code sent.');
  }

  void _welcome() {
    TextInput.finishAutofillContext();
    _toast(context, 'Account created. Welcome.');
  }

  @override
  void dispose() {
    for (final c in [_name, _email, _password, _code]) {
      c.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    if (_sentTo case final email?) {
      return Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 20,
        children: [
          Semantics(
            liveRegion: true,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              spacing: 6,
              children: [
                Text('Check your email', style: AppType.bodyUiStrong.copyWith(color: c.ink)),
                Text('We sent a 6-digit code to $email. Enter it to finish signing up.', style: AppType.bodyUi.copyWith(color: c.text)),
              ],
            ),
          ),
          Field(
            label: 'Code',
            controller: _code,
            kind: FieldKind.code,
            enabled: !_busy,
            error: _errors['code'],
            action: TextInputAction.done,
            // the sixth digit sends it, the way one-time codes work in system apps
            onChanged: (value) {
              if (value.length == 6) _confirm();
            },
            onSubmitted: (_) => _confirm(),
          ),
          if (_formError case final message?) FormError(message),
          PrimaryButton(label: 'Confirm email', busyLabel: 'Checking…', busy: _busy, onPressed: _confirm),
          Wrap(
            spacing: 24,
            children: [
              TextButton(onPressed: _busy ? null : _resend, child: const Text('Send a new code')),
              TextButton(
                onPressed: _busy
                    ? null
                    : () => setState(() {
                        _sentTo = null;
                        _code.clear();
                        _formError = null;
                      }),
                child: const Text('Change email'),
              ),
            ],
          ),
        ],
      );
    }

    final locked = isDemo || _busy;
    return AutofillGroup(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 20,
        children: [
          Field(
            label: 'Your name',
            controller: _name,
            kind: FieldKind.name,
            enabled: !locked,
            help: 'Only you see it. Other students see “a verified student”.',
            error: _errors['name'],
          ),
          Field(label: 'School email', controller: _email, kind: FieldKind.email, enabled: !locked, error: _errors['email']),
          Field(
            label: 'Password',
            controller: _password,
            kind: FieldKind.newPassword,
            enabled: !locked,
            help: 'At least $minPassword characters.',
            error: _errors['password'],
            action: TextInputAction.done,
          ),
          ConsentCheck(
            label:
                'I agree that CampusTrackr keeps my email private and uses it only for sign-in and updates about my reports and claims (Data Privacy Act of 2012).',
            value: _consent,
            enabled: !locked,
            error: _errors['consent'],
            onChanged: (value) => setState(() => _consent = value),
          ),
          if (_formError case final message?) FormError(message),
          PrimaryButton(label: 'Create account', busyLabel: 'Creating account…', busy: _busy, onPressed: isDemo ? null : _create),
        ],
      ),
    );
  }
}

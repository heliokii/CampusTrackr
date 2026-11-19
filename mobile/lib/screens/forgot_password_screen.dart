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
import '../widgets/form/field.dart';
import '../widgets/form/form_error.dart';

/// `/forgot-password`: email, then the 6-digit code and a new password on one screen.
/// (proposed: the app uses a code instead of the web's emailed link, so no website is needed)
class ForgotPasswordScreen extends StatefulWidget {
  const ForgotPasswordScreen({super.key});

  @override
  State<ForgotPasswordScreen> createState() => _ForgotPasswordScreenState();
}

class _ForgotPasswordScreenState extends State<ForgotPasswordScreen> {
  final _email = TextEditingController();
  final _code = TextEditingController();
  final _password = TextEditingController();
  final _confirm = TextEditingController();
  var _busy = false;
  FieldErrors _errors = const {};
  String? _formError;

  /// Set once a code is on its way.
  String? _sentTo;

  Future<void> _send() async {
    final email = _sentTo ?? _email.text;
    final error = validateEmail(email);
    setState(() {
      _errors = {'email': ?error};
      _formError = null;
    });
    if (error != null) return HapticFeedback.mediumImpact();
    setState(() => _busy = true);
    final failed = await AuthScope.read(context).sendResetCode(email);
    if (!mounted) return;
    final resend = _sentTo != null;
    setState(() {
      _busy = false;
      _formError = failed;
      if (failed == null) _sentTo = email.trim();
    });
    if (failed != null) return HapticFeedback.mediumImpact();
    if (resend) ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('New code sent.')));
  }

  Future<void> _save() async {
    final email = _sentTo;
    if (email == null) return;
    final errors = validateNewPassword(code: _code.text, password: _password.text, confirm: _confirm.text);
    setState(() {
      _errors = errors;
      _formError = null;
    });
    if (errors.isNotEmpty) return HapticFeedback.mediumImpact();
    setState(() => _busy = true);
    final failed = await AuthScope.read(context).resetPassword(email, _code.text, _password.text);
    if (!mounted) return;
    setState(() {
      _busy = false;
      _formError = failed;
    });
    if (failed != null) return HapticFeedback.mediumImpact();
    HapticFeedback.lightImpact();
    TextInput.finishAutofillContext();
    ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Password updated.')));
    context.go('/browse');
  }

  @override
  void dispose() {
    for (final c in [_email, _code, _password, _confirm]) {
      c.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final locked = isDemo || _busy;
    return AppScaffold(
      title: 'Reset your password',
      children: [
        if (isDemo) const DemoNotice('Accounts are off in this demo copy because it has no backend.'),
        if (_sentTo case final email?) ...[
          Semantics(
            liveRegion: true,
            child: Text(
              'If an account uses $email, a 6-digit code is on its way. Codes work once.',
              style: AppType.bodyUi.copyWith(color: c.text),
            ),
          ),
          AutofillGroup(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              spacing: 20,
              children: [
                Field(label: 'Code', controller: _code, kind: FieldKind.code, enabled: !_busy, error: _errors['code']),
                Field(
                  label: 'New password',
                  controller: _password,
                  kind: FieldKind.newPassword,
                  enabled: !_busy,
                  help: 'At least $minPassword characters.',
                  error: _errors['password'],
                ),
                Field(
                  label: 'Type it again',
                  controller: _confirm,
                  kind: FieldKind.newPassword,
                  enabled: !_busy,
                  error: _errors['confirm'],
                  action: TextInputAction.done,
                  onSubmitted: (_) => _save(),
                ),
              ],
            ),
          ),
          if (_formError case final message?) FormError(message),
          PrimaryButton(label: 'Save password', busyLabel: 'Saving…', busy: _busy, onPressed: _save),
          Align(
            alignment: Alignment.centerLeft,
            child: TextButton(onPressed: _busy ? null : _send, child: const Text('Send a new code')),
          ),
        ] else ...[
          Text("Enter your school email. We'll send a 6-digit code to reset your password.", style: AppType.bodyUi.copyWith(color: c.text)),
          AutofillGroup(
            child: Field(
              label: 'School email',
              controller: _email,
              kind: FieldKind.email,
              enabled: !locked,
              error: _errors['email'],
              action: TextInputAction.done,
              onSubmitted: (_) => _send(),
            ),
          ),
          if (_formError case final message?) FormError(message),
          PrimaryButton(label: 'Send code', busyLabel: 'Sending…', busy: _busy, onPressed: isDemo ? null : _send),
        ],
      ],
    );
  }
}

import 'package:flutter/semantics.dart';
import 'package:flutter/services.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// What the field holds. Sets the keyboard, autofill (password managers, one-time codes) and autocorrect.
enum FieldKind { text, name, email, password, newPassword, code }

/// Label above, helper or error below (DESIGN.md text input).
class Field extends StatefulWidget {
  const Field({
    super.key,
    required this.label,
    required this.controller,
    this.kind = FieldKind.text,
    this.help,
    this.error,
    this.enabled = true,
    this.action = TextInputAction.next,
    this.onSubmitted,
    this.onChanged,
    this.maxLines = 1,
  });

  final String label;
  final TextEditingController controller;
  final FieldKind kind;
  final String? help;
  final String? error;
  final bool enabled;

  /// Next moves to the following field; done submits.
  final TextInputAction action;
  final ValueChanged<String>? onSubmitted;
  final ValueChanged<String>? onChanged;

  /// More than 1 makes a text area: it grows to this many lines and Enter starts a new line.
  final int maxLines;

  @override
  State<Field> createState() => _FieldState();
}

class _FieldState extends State<Field> {
  var _hidden = true;

  bool get _secret => widget.kind == FieldKind.password || widget.kind == FieldKind.newPassword;

  @override
  void didUpdateWidget(Field old) {
    super.didUpdateWidget(old);
    final error = widget.error;
    if (error != null && error != old.error) {
      SemanticsService.sendAnnouncement(View.of(context), '${widget.label}: $error', TextDirection.ltr);
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final kind = widget.kind;
    final plain = kind == FieldKind.text || kind == FieldKind.name;
    final field = TextField(
      controller: widget.controller,
      enabled: widget.enabled,
      obscureText: _secret && _hidden,
      autocorrect: plain,
      enableSuggestions: plain,
      textCapitalization: kind == FieldKind.name ? TextCapitalization.words : TextCapitalization.none,
      keyboardType: switch (kind) {
        _ when widget.maxLines > 1 => TextInputType.multiline,
        FieldKind.email => TextInputType.emailAddress,
        FieldKind.code => TextInputType.number,
        FieldKind.name => TextInputType.name,
        _ => TextInputType.text,
      },
      autofillHints: switch (kind) {
        FieldKind.name => const [AutofillHints.name],
        FieldKind.email => const [AutofillHints.email],
        FieldKind.password => const [AutofillHints.password],
        FieldKind.newPassword => const [AutofillHints.newPassword],
        FieldKind.code => const [AutofillHints.oneTimeCode],
        FieldKind.text => null,
      },
      inputFormatters: kind == FieldKind.code
          ? [FilteringTextInputFormatter.digitsOnly, LengthLimitingTextInputFormatter(6)]
          : null,
      minLines: widget.maxLines > 1 ? 3 : null,
      maxLines: widget.maxLines,
      textInputAction: widget.maxLines > 1 ? TextInputAction.newline : widget.action,
      onSubmitted: widget.onSubmitted,
      onChanged: widget.onChanged,
      style: (kind == FieldKind.code ? AppType.codeInput : AppType.bodyUi).copyWith(color: widget.enabled ? c.ink : c.muted),
      decoration: InputDecoration(
        fillColor: widget.enabled ? c.page : c.tint,
        // the error edge is set here because the message is drawn below, flush with the label
        enabledBorder: widget.error == null ? null : Theme.of(context).inputDecorationTheme.errorBorder,
        focusedBorder: widget.error == null ? null : Theme.of(context).inputDecorationTheme.focusedErrorBorder,
        // room for the show-password button laid over the field
        suffixIcon: _secret ? const SizedBox(width: 48, height: 48) : null,
      ),
    );
    final note = widget.error ?? widget.help;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 6,
      children: [
        ExcludeSemantics(child: Text(widget.label, style: AppType.bodyUiStrong.copyWith(color: c.ink))),
        Stack(
          children: [
            // The field is named by this hidden label; the button stays outside the merge so it keeps its own action.
            MergeSemantics(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                spacing: 6,
                children: [
                  Semantics(label: widget.label, child: const SizedBox.shrink()),
                  field,
                  if (note != null)
                    Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      spacing: 6,
                      children: [
                        if (widget.error != null)
                          Padding(
                            padding: const EdgeInsets.only(top: 2),
                            child: Icon(LucideIcons.circleAlert, size: 16, color: c.danger),
                          ),
                        Expanded(
                          child: Text(note, style: AppType.bodySm.copyWith(color: widget.error != null ? c.danger : c.muted)),
                        ),
                      ],
                    ),
                ],
              ),
            ),
            if (_secret)
              Positioned(
                top: 0,
                right: 0,
                child: IconButton(
                  tooltip: _hidden ? 'Show password' : 'Hide password',
                  style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
                  onPressed: widget.enabled ? () => setState(() => _hidden = !_hidden) : null,
                  icon: Icon(_hidden ? LucideIcons.eye : LucideIcons.eyeOff, size: 20, color: c.muted),
                ),
              ),
          ],
        ),
      ],
    );
  }
}

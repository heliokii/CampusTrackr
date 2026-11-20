import 'package:flutter/semantics.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// A form value picked from a list or a calendar: label above, an ink-edged 48dp button showing the value,
/// then help or error text below (the same frame as Field).
class PickerField extends StatefulWidget {
  const PickerField({
    super.key,
    required this.label,
    required this.value,
    required this.placeholder,
    required this.onTap,
    this.icon = LucideIcons.chevronDown,
    this.help,
    this.error,
  });

  final String label, placeholder;

  /// Null shows the placeholder.
  final String? value;
  final VoidCallback onTap;
  final IconData icon;
  final String? help, error;

  @override
  State<PickerField> createState() => _PickerFieldState();
}

class _PickerFieldState extends State<PickerField> {
  @override
  void didUpdateWidget(PickerField old) {
    super.didUpdateWidget(old);
    final error = widget.error;
    if (error != null && error != old.error) {
      SemanticsService.sendAnnouncement(View.of(context), '${widget.label}: $error', TextDirection.ltr);
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final error = widget.error;
    final note = error ?? widget.help;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 6,
      children: [
        ExcludeSemantics(child: Text(widget.label, style: AppType.bodyUiStrong.copyWith(color: c.ink))),
        OutlinedButton(
          onPressed: widget.onTap,
          style: ButtonStyle(
            alignment: Alignment.centerLeft,
            padding: const WidgetStatePropertyAll(EdgeInsets.fromLTRB(14, 12, 12, 12)),
            textStyle: WidgetStatePropertyAll(AppType.bodyUi),
            side: WidgetStateProperty.resolveWith((s) {
              if (s.contains(WidgetState.focused)) return BorderSide(color: c.accent, width: 2);
              return error != null ? BorderSide(color: c.danger, width: 2) : BorderSide(color: c.ink, width: 1.5);
            }),
          ),
          child: Semantics(
            label: '${widget.label}: ${widget.value ?? widget.placeholder}',
            excludeSemantics: true,
            child: Row(
              spacing: 10,
              children: [
                Expanded(
                  child: Text(
                    widget.value ?? widget.placeholder,
                    style: AppType.bodyUi.copyWith(color: widget.value == null ? c.muted : c.ink),
                  ),
                ),
                Icon(widget.icon, size: 20, color: c.ink),
              ],
            ),
          ),
        ),
        if (note != null)
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            spacing: 6,
            children: [
              if (error != null)
                Padding(
                  padding: const EdgeInsets.only(top: 2),
                  child: Icon(LucideIcons.circleAlert, size: 16, color: c.danger),
                ),
              Expanded(child: Text(note, style: AppType.bodySm.copyWith(color: error != null ? c.danger : c.muted))),
            ],
          ),
      ],
    );
  }
}

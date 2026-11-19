import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'form_error.dart';

/// A checkbox whose whole row is the touch target, read as one control with its sentence.
class ConsentCheck extends StatelessWidget {
  const ConsentCheck({
    super.key,
    required this.label,
    required this.value,
    required this.onChanged,
    this.error,
    this.enabled = true,
  });

  final String label;
  final bool value;
  final ValueChanged<bool> onChanged;
  final String? error;
  final bool enabled;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    void toggle() {
      HapticFeedback.selectionClick();
      onChanged(!value);
    }

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 8,
      children: [
        MergeSemantics(
          child: InkWell(
            onTap: enabled ? toggle : null,
            borderRadius: BorderRadius.circular(AppRadius.md),
            child: ConstrainedBox(
              constraints: const BoxConstraints(minHeight: 48),
              child: Padding(
                padding: const EdgeInsets.symmetric(vertical: 12),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  spacing: 12,
                  children: [
                    // 24dp box keeps the checkbox flush with the field edges; the whole row is the touch target
                    SizedBox.square(
                      dimension: 24,
                      child: Checkbox(value: value, onChanged: enabled ? (_) => toggle() : null),
                    ),
                    Expanded(child: Text(label, style: AppType.bodySm.copyWith(color: c.text))),
                  ],
                ),
              ),
            ),
          ),
        ),
        if (error case final message?) FormError(message),
      ],
    );
  }
}

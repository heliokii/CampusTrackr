import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'press_scale.dart';

/// The one primary action of a form: full width, press feedback, and a spinner while it waits.
class PrimaryButton extends StatelessWidget {
  const PrimaryButton({super.key, required this.label, required this.onPressed, this.busy = false, this.busyLabel});

  final String label;

  /// Said while busy, like "Signing in…".
  final String? busyLabel;

  /// Null disables the button (for example in demo mode).
  final VoidCallback? onPressed;
  final bool busy;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final action = busy ? null : onPressed;
    final button = FilledButton(
      onPressed: action,
      // busy: disabled (read as "Signing in…, disabled") but kept solid, so it doesn't flash faded
      style: busy
          ? FilledButton.styleFrom(
              disabledBackgroundColor: c.ink,
              disabledForegroundColor: c.page,
              side: BorderSide(color: c.ink, width: 1.5),
            )
          : null,
      child: busy
          ? Row(
              mainAxisSize: MainAxisSize.min,
              spacing: 10,
              children: [
                SizedBox.square(
                  dimension: 18,
                  child: CircularProgressIndicator.adaptive(strokeWidth: 2, valueColor: AlwaysStoppedAnimation(c.page)),
                ),
                Text(busyLabel ?? label),
              ],
            )
          : Text(label),
    );
    return action == null ? button : PressScale(child: button);
  }
}

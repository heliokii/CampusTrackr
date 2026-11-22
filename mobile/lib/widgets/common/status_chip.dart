import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import '../ui/stamp.dart';

/// DESIGN.md default chip: Paper Tint, ink mono label. The status is always in words.
class StatusChip extends StatelessWidget {
  const StatusChip(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return DecoratedBox(
      decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.sm)),
      child: Padding(padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4), child: Stamp(text, small: true, color: c.ink)),
    );
  }
}

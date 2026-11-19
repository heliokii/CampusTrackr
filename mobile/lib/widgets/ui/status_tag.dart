import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'stamp.dart';
import 'tag_clipper.dart';

/// Small tag on item cards: orange for found, ink for lost. The word always says which.
class StatusTag extends StatelessWidget {
  const StatusTag({super.key, required this.lost});

  final bool lost;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return ClipPath(
      clipper: const TagClipper(corner: 8, holeX: 9, holeRadius: 2.75),
      child: Container(
        height: 24,
        padding: const EdgeInsets.fromLTRB(18, 0, 10, 0),
        color: lost ? c.ink : c.accent,
        child: Center(
          widthFactor: 1,
          child: Stamp(lost ? 'Lost' : 'Found', small: true, color: lost ? c.page : AppColors.onAccent),
        ),
      ),
    );
  }
}

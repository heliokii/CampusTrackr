import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// "Campus" in ink, "Trackr" in Found-Tag Orange. The logotype keeps its orange at any size.
class Wordmark extends StatelessWidget {
  const Wordmark({super.key, this.large = false});

  /// The cover size, for Home only; it shrinks to fit rather than break the word.
  final bool large;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final mark = Text.rich(
      TextSpan(text: 'Campus', children: [TextSpan(text: 'Trackr', style: TextStyle(color: c.accent))]),
      // on the Text, not the span, so contrast checks see large type
      style: (large ? AppType.wordmark : AppType.wordmarkSm).copyWith(color: c.ink),
      maxLines: 1,
    );
    return large ? FittedBox(fit: BoxFit.scaleDown, alignment: AlignmentDirectional.centerStart, child: mark) : mark;
  }
}

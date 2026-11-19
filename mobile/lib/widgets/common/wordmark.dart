import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// "Campus" in ink, "Trackr" in Found-Tag Orange. The logotype keeps its orange at any size.
class Wordmark extends StatelessWidget {
  const Wordmark({super.key});

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Text.rich(
      TextSpan(
        text: 'Campus',
        style: AppType.wordmarkSm.copyWith(color: c.ink),
        children: [TextSpan(text: 'Trackr', style: TextStyle(color: c.accent))],
      ),
    );
  }
}

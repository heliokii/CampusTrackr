import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'stamp.dart';

/// DESIGN.md offline banner: a full-width ink strip under the bar with an OFFLINE stamp and what still works.
/// Read out when it appears.
class OfflineBanner extends StatelessWidget {
  const OfflineBanner(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return MergeSemantics(
      child: Semantics(
        liveRegion: true,
        child: ColoredBox(
          color: c.inverse,
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: kGutter, vertical: 12),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              spacing: 4,
              children: [
                const Stamp('Offline', color: AppColors.onInverse),
                Text(text, style: AppType.bodySm.copyWith(color: c.inverseText)),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

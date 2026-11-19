import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// IBM Plex Mono uppercase stamp (DESIGN.md Label). Screen readers get the original case.
class Stamp extends StatelessWidget {
  const Stamp(this.text, {super.key, this.small = false, this.color, this.maxLines, this.overflow});

  final String text;

  /// 11px label-sm, for chips, tags and floor buttons.
  final bool small;
  final Color? color;
  final int? maxLines;
  final TextOverflow? overflow;

  @override
  Widget build(BuildContext context) => Text(
    text.toUpperCase(),
    semanticsLabel: text,
    maxLines: maxLines,
    overflow: overflow,
    style: (small ? AppType.labelSm : AppType.label).copyWith(color: color),
  );
}

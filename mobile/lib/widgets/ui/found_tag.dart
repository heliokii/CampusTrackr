import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'stamp.dart';
import 'tag_clipper.dart';

/// The item's identity card: an orange luggage tag for found items, an ink tag for lost reports.
class FoundTag extends StatelessWidget {
  const FoundTag({super.key, required this.rows, this.lost = false});

  /// (term, value) pairs, usually Category, Where, When, Status.
  final List<(String, String)> rows;
  final bool lost;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final fg = lost ? c.page : AppColors.onAccent;
    return ClipPath(
      clipper: const TagClipper(corner: 26, holeX: 26, holeRadius: 7.25),
      child: ColoredBox(
        color: lost ? c.ink : c.accent,
        child: CustomPaint(
          painter: _HoleRing(fg.withValues(alpha: .22)),
          child: Padding(
            padding: const EdgeInsets.fromLTRB(58, 20, 22, 20),
            child: Table(
              columnWidths: const {0: IntrinsicColumnWidth(), 1: FlexColumnWidth()},
              defaultVerticalAlignment: TableCellVerticalAlignment.baseline,
              textBaseline: TextBaseline.alphabetic,
              children: [
                for (final (i, (term, value)) in rows.indexed)
                  TableRow(
                    children: [
                      Padding(
                        padding: EdgeInsets.only(right: 16, bottom: i < rows.length - 1 ? 9 : 0),
                        child: Stamp(term, small: true, color: fg),
                      ),
                      Padding(
                        padding: EdgeInsets.only(bottom: i < rows.length - 1 ? 9 : 0),
                        child: Text(value, style: AppType.tagValue.copyWith(color: fg)),
                      ),
                    ],
                  ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

// The faint ring around the punched hole.
class _HoleRing extends CustomPainter {
  const _HoleRing(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) => canvas.drawCircle(
    Offset(26, size.height / 2),
    9.5,
    Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 3,
  );

  @override
  bool shouldRepaint(_HoleRing old) => old.color != color;
}

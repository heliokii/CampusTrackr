import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'stamp.dart';

/// The proposal's ticket: an orange number block and an ink strip with a perforation.
/// Use it only for data the heading doesn't say: a count, a step, a status, a place.
class Ticket extends StatelessWidget {
  const Ticket({super.key, required this.mark, required this.label, this.count});

  /// A letter, step number or 20px icon. Hidden from screen readers.
  final Widget mark;
  final String label;
  final String? count;

  static const _cut = 50.0;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return MergeSemantics(
      child: ClipPath(
        clipper: const _Notches(_cut),
        child: IntrinsicHeight(
          child: Row(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Container(
                width: _cut,
                color: c.accent,
                alignment: Alignment.center,
                child: ExcludeSemantics(
                  child: IconTheme(
                    data: const IconThemeData(color: AppColors.onAccent, size: 20),
                    child: DefaultTextStyle(style: AppType.ticketNumber.copyWith(color: AppColors.onAccent), child: mark),
                  ),
                ),
              ),
              Flexible(
                child: CustomPaint(
                  painter: _Strip(c.inverse, c.page),
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(18, 10, 16, 10),
                    child: Wrap(
                      spacing: 16,
                      runSpacing: 4,
                      crossAxisAlignment: WrapCrossAlignment.center,
                      children: [
                        Stamp(label, color: AppColors.onInverse),
                        if (count != null) Stamp(count!, color: c.inverseMuted),
                      ],
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

// Half-circle notches cut top and bottom where the two parts meet.
class _Notches extends CustomClipper<Path> {
  const _Notches(this.x);

  final double x;

  @override
  Path getClip(Size size) => Path.combine(
    PathOperation.difference,
    Path()..addRect(Offset.zero & size),
    Path()
      ..addOval(Rect.fromCircle(center: Offset(x, 0), radius: 6))
      ..addOval(Rect.fromCircle(center: Offset(x, size.height), radius: 6)),
  );

  @override
  bool shouldReclip(_Notches old) => old.x != x;
}

// Ink strip with a dashed paper perforation down its left edge (3.5px dash, 3.5px gap).
class _Strip extends CustomPainter {
  const _Strip(this.strip, this.paper);

  final Color strip, paper;

  @override
  void paint(Canvas canvas, Size size) {
    canvas.drawRect(Offset.zero & size, Paint()..color = strip);
    final dot = Paint()..color = paper;
    for (var y = 0.0; y < size.height; y += 7) {
      canvas.drawRect(Rect.fromLTWH(0, y, 2, 3.5), dot);
    }
  }

  @override
  bool shouldRepaint(_Strip old) => old.strip != strip || old.paper != paper;
}

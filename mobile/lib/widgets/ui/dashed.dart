// Dashed strokes. Dashed means unfinished (DESIGN.md): open paths, steps not reached, empty dropzones.
import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';

/// Strokes [path] in dashes; dash and gap default to 3x the stroke width, like a browser's dashed border.
void drawDashed(Canvas canvas, Path path, Paint paint, {double? dash, double? gap}) {
  final on = dash ?? paint.strokeWidth * 3;
  final off = gap ?? paint.strokeWidth * 3;
  for (final metric in path.computeMetrics()) {
    for (var d = 0.0; d < metric.length; d += on + off) {
      canvas.drawPath(metric.extractPath(d, math.min(d + on, metric.length)), paint);
    }
  }
}

/// A dashed rounded edge drawn inside the box, for use as a CustomPaint foregroundPainter.
class DashedEdge extends CustomPainter {
  const DashedEdge({required this.color, required this.radius, this.width = 1.5});

  final Color color;
  final double radius, width;

  @override
  void paint(Canvas canvas, Size size) {
    final rect = (Offset.zero & size).deflate(width / 2);
    final paint = Paint()
      ..color = color
      ..strokeWidth = width
      ..style = PaintingStyle.stroke;
    drawDashed(canvas, Path()..addRRect(RRect.fromRectAndRadius(rect, Radius.circular(radius))), paint);
  }

  @override
  bool shouldRepaint(DashedEdge old) => old.color != color || old.radius != radius || old.width != width;
}

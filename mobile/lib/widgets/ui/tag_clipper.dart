import 'package:material_ui/material_ui.dart';

/// Luggage-tag silhouette: corners clipped on the hole side and a punched hole (DESIGN.md Shapes).
/// Shared by FoundTag and StatusTag.
class TagClipper extends CustomClipper<Path> {
  const TagClipper({required this.corner, required this.holeX, required this.holeRadius});

  final double corner, holeX, holeRadius;

  @override
  Path getClip(Size size) {
    final w = size.width, h = size.height;
    final tag = Path()
      ..moveTo(corner, 0)
      ..lineTo(w, 0)
      ..lineTo(w, h)
      ..lineTo(corner, h)
      ..lineTo(0, h - corner)
      ..lineTo(0, corner)
      ..close();
    final hole = Path()..addOval(Rect.fromCircle(center: Offset(holeX, h / 2), radius: holeRadius));
    return Path.combine(PathOperation.difference, tag, hole);
  }

  @override
  bool shouldReclip(TagClipper old) => old.corner != corner || old.holeX != holeX || old.holeRadius != holeRadius;
}

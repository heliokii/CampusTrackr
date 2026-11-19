import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// Press feedback: scales to 0.96 while pressed (DESIGN.md Buttons). Instant under reduced motion.
class PressScale extends StatefulWidget {
  const PressScale({super.key, required this.child});

  final Widget child;

  @override
  State<PressScale> createState() => _PressScaleState();
}

class _PressScaleState extends State<PressScale> {
  var _down = false;

  void _set(bool down) {
    if (down != _down) setState(() => _down = down);
  }

  @override
  Widget build(BuildContext context) => Listener(
    onPointerDown: (_) => _set(true),
    onPointerUp: (_) => _set(false),
    onPointerCancel: (_) => _set(false),
    child: AnimatedScale(
      scale: _down ? .96 : 1,
      duration: AppMotion.of(context, AppMotion.quick),
      curve: AppMotion.house,
      child: widget.child,
    ),
  );
}

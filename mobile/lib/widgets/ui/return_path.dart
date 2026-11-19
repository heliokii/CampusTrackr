import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'dashed.dart';

const returnSteps = ['Reported', 'Claimed', 'Approved', 'Returned'];

/// Reported, Claimed, Approved, Returned. Dashed until done; Returned turns orange.
/// Vertical under 680dp (phones), horizontal above.
class ReturnPath extends StatelessWidget {
  const ReturnPath({super.key, required this.step});

  /// The current step, 1 to 4.
  final int step;

  @override
  Widget build(BuildContext context) => Semantics(
    container: true,
    label: 'Return path',
    explicitChildNodes: true,
    child: LayoutBuilder(
      builder: (context, box) {
        final vertical = box.maxWidth < 680;
        final steps = [
          for (var i = 0; i < returnSteps.length; i++)
            _Step(
              n: i + 1,
              label: returnSteps[i],
              state: i + 1 < step ? _State.done : (i + 1 == step ? _State.current : _State.todo),
              last: i == returnSteps.length - 1,
              vertical: vertical,
            ),
        ];
        return vertical
            ? Column(crossAxisAlignment: CrossAxisAlignment.start, spacing: 14, children: steps)
            : Row(crossAxisAlignment: CrossAxisAlignment.start, children: [for (final s in steps) Expanded(child: s)]);
      },
    ),
  );
}

enum _State { done, current, todo }

class _Step extends StatelessWidget {
  const _Step({required this.n, required this.label, required this.state, required this.last, required this.vertical});

  final int n;
  final String label;
  final _State state;
  final bool last, vertical;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final orange = state == _State.current && last;
    final faint = c.ink.withValues(alpha: .35);
    final dot = Container(
      width: 40,
      height: 40,
      alignment: Alignment.center,
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        color: orange ? c.accent : (state == _State.current ? c.ink : c.page),
        border: Border.all(color: orange ? c.accent : (state == _State.todo ? faint : c.ink), width: 1.5),
      ),
      child: Text(
        '$n',
        style: AppType.stepNumber.copyWith(
          color: switch (state) {
            _State.current => orange ? AppColors.onAccent : c.page,
            _State.todo => c.muted,
            _State.done => c.ink,
          },
        ),
      ),
    );
    final name = Text(
      label,
      style: state == _State.todo ? AppType.bodyUi.copyWith(color: c.muted) : AppType.bodyUiStrong.copyWith(color: c.ink),
    );
    final spoken = switch (state) {
      _State.done => '$label, done',
      _State.current => '$label, current step',
      _State.todo => '$label, not yet',
    };
    return Semantics(
      label: spoken,
      excludeSemantics: true,
      child: CustomPaint(
        painter: last ? null : _Connector(color: state == _State.done ? c.ink : faint, dashed: state != _State.done, vertical: vertical),
        child: vertical
            ? Row(spacing: 10, children: [dot, Flexible(child: name)])
            : Padding(
                padding: const EdgeInsets.only(right: 12),
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, spacing: 10, children: [dot, name]),
              ),
      ),
    );
  }
}

// The line to the next step: under the dots, solid once this step is done.
class _Connector extends CustomPainter {
  const _Connector({required this.color, required this.dashed, required this.vertical});

  final Color color;
  final bool dashed, vertical;

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = color
      ..strokeWidth = 2
      ..style = PaintingStyle.stroke;
    // vertical: from under this dot down across the 14dp gap; horizontal: from this dot to the next column
    final path = vertical
        ? (Path()
            ..moveTo(20, 40)
            ..lineTo(20, size.height + 14))
        : (Path()
            ..moveTo(40, 20)
            ..lineTo(size.width, 20));
    dashed ? drawDashed(canvas, path, paint) : canvas.drawPath(path, paint);
  }

  @override
  bool shouldRepaint(_Connector old) => old.color != color || old.dashed != dashed || old.vertical != vertical;
}

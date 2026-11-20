import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';

import '../../data/format.dart';
import '../../theme/tokens.dart';
import 'dashed.dart';

/// Skewed floor slabs, top floor first. [value] null means all floors.
class FloorPicker extends StatelessWidget {
  const FloorPicker({
    super.key,
    required this.levels,
    required this.value,
    required this.onChanged,
    this.counts = const {},
    this.label = 'Floor',
    this.allowAll = true,
  });

  final int levels;
  final int? value;
  final ValueChanged<int?> onChanged;

  /// Active reports per floor, shown beside the floor name.
  final Map<int, int> counts;
  final String label;

  /// Offers "All floors" (filters). A report sits on one floor, so the report form turns it off.
  final bool allowAll;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      container: true,
      label: label,
      explicitChildNodes: true,
      // left-aligned at its own width, even inside a stretching column
      child: Align(
        alignment: AlignmentDirectional.centerStart,
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 240),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            spacing: 4,
            children: [
              for (var f = levels; f >= 1; f--)
                _Slab(
                  text: '${f}F',
                  count: counts[f] ?? 0,
                  selected: value == f,
                  spoken: '${ordinal(f)} floor${(counts[f] ?? 0) > 0 ? ', ${counts[f]} reports' : ''}',
                  onTap: () => onChanged(value == f ? null : f),
                ),
              if (levels > 1 && allowAll)
                _Slab(text: 'All floors', selected: value == null, dashed: true, spoken: 'All floors', onTap: () => onChanged(null)),
            ],
          ),
        ),
      ),
    );
  }
}

class _Slab extends StatelessWidget {
  const _Slab({
    required this.text,
    required this.selected,
    required this.spoken,
    required this.onTap,
    this.count = 0,
    this.dashed = false,
  });

  final String text, spoken;
  final int count;
  final bool selected, dashed;
  final VoidCallback onTap;

  static final _skew = Matrix4.skewX(-12 * math.pi / 180);
  static final _upright = Matrix4.skewX(12 * math.pi / 180);

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final edge = selected ? c.accent : c.ink;
    Widget button = TextButton(
      onPressed: onTap,
      style: ButtonStyle(
        minimumSize: const WidgetStatePropertyAll(Size.fromHeight(48)),
        padding: const WidgetStatePropertyAll(EdgeInsets.symmetric(horizontal: 12)),
        backgroundColor: WidgetStatePropertyAll(selected ? c.accent : c.page),
        foregroundColor: WidgetStatePropertyAll(selected ? AppColors.onAccent : c.ink),
        overlayColor: WidgetStateProperty.resolveWith(
          (s) => !selected && (s.contains(WidgetState.pressed) || s.contains(WidgetState.hovered)) ? c.tint : Colors.transparent,
        ),
        textStyle: WidgetStatePropertyAll(AppType.labelSm),
        shape: const WidgetStatePropertyAll(RoundedRectangleBorder(borderRadius: BorderRadius.all(Radius.circular(AppRadius.xs)))),
        side: WidgetStateProperty.resolveWith((s) {
          if (s.contains(WidgetState.focused)) return BorderSide(color: selected ? c.ink : c.accent, width: 2);
          return dashed ? BorderSide.none : BorderSide(color: edge, width: 1.5);
        }),
      ),
      child: Semantics(
        label: spoken,
        selected: selected,
        child: ExcludeSemantics(
          child: Transform(
            transform: _upright,
            alignment: Alignment.center,
            child: Row(
              children: [
                Expanded(child: Text(text)),
                if (count > 0) Text('$count'),
              ],
            ),
          ),
        ),
      ),
    );
    if (dashed) button = CustomPaint(foregroundPainter: DashedEdge(color: edge, radius: AppRadius.xs), child: button);
    return Transform(transform: _skew, alignment: Alignment.center, child: button);
  }
}

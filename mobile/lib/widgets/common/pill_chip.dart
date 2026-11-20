import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'press_scale.dart';

/// DESIGN.md filter chip: the contents pill with an ink edge; picked means an ink fill.
/// With [menu] it opens a list (chevron, no picked state for screen readers: the label says the value).
class PillChip extends StatelessWidget {
  const PillChip({super.key, required this.label, required this.selected, required this.onTap, this.menu = false});

  final String label;
  final bool selected, menu;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final fg = selected ? c.page : c.ink;
    return PressScale(
      child: OutlinedButton(
        onPressed: onTap,
        style: ButtonStyle(
          shape: const WidgetStatePropertyAll(StadiumBorder()),
          padding: WidgetStatePropertyAll(EdgeInsets.fromLTRB(16, 10, menu ? 12 : 16, 10)),
          backgroundColor: WidgetStatePropertyAll(selected ? c.ink : c.page),
          foregroundColor: WidgetStatePropertyAll(fg),
          side: WidgetStateProperty.resolveWith(
            (s) => s.contains(WidgetState.focused) ? BorderSide(color: c.accent, width: 2) : BorderSide(color: c.ink, width: 1.5),
          ),
        ),
        child: Semantics(
          selected: menu ? null : selected,
          child: Row(
            mainAxisSize: MainAxisSize.min,
            spacing: 6,
            children: [
              Flexible(child: Text(label, overflow: TextOverflow.ellipsis)),
              if (menu) Icon(LucideIcons.chevronDown, size: 18, color: fg),
            ],
          ),
        ),
      ),
    );
  }
}

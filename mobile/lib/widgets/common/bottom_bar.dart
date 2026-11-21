import 'package:flutter/services.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// DESIGN.md bottom bar: labeled icons, the current tab in ink with a 3px orange bar on top, the others muted.
/// Browse, Map, Report, Claims and Chat (CLAUDE.md, section 3).
class BottomBar extends StatelessWidget {
  const BottomBar({super.key, required this.index, required this.onTap});

  final int index;
  final ValueChanged<int> onTap;

  static const tabs = [
    (LucideIcons.search, 'Browse'),
    (LucideIcons.map, 'Map'),
    (LucideIcons.squarePen, 'Report'),
    (LucideIcons.inbox, 'Claims'),
    (LucideIcons.messagesSquare, 'Chat'),
  ];

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return DecoratedBox(
      decoration: BoxDecoration(color: c.page, border: Border(top: BorderSide(color: c.line))),
      child: SafeArea(
        top: false,
        child: Row(
          children: [
            for (final (i, (icon, label)) in tabs.indexed)
              Expanded(
                child: _Tab(
                  icon: icon,
                  label: label,
                  current: i == index,
                  onTap: () {
                    HapticFeedback.selectionClick();
                    onTap(i);
                  },
                ),
              ),
          ],
        ),
      ),
    );
  }
}

class _Tab extends StatelessWidget {
  const _Tab({required this.icon, required this.label, required this.current, required this.onTap});

  final IconData icon;
  final String label;
  final bool current;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final color = current ? c.ink : c.muted;
    return Semantics(
      button: true,
      selected: current,
      label: label,
      excludeSemantics: true,
      onTap: onTap,
      child: InkWell(
        onTap: onTap,
        highlightColor: c.tint,
        child: ConstrainedBox(
          constraints: const BoxConstraints(minHeight: 64),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            spacing: 4,
            children: [
              // the "now" mark: a short orange bar over the current tab's icon
              Container(width: 48, height: 3, color: current ? c.accent : Colors.transparent),
              const SizedBox(height: 3),
              Icon(icon, size: 24, color: color),
              Text(
                label,
                textAlign: TextAlign.center,
                style: (current ? AppType.bodyUiStrong : AppType.bodyUi).copyWith(fontSize: 13, color: color),
              ),
              const SizedBox(height: 4),
            ],
          ),
        ),
      ),
    );
  }
}

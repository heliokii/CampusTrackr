import 'package:flutter/services.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// Pick one of [options] (id, label) from a bottom sheet (proposed). Returns the picked id,
/// or null when the sheet is dismissed, so the caller changes nothing.
Future<String?> showChoiceSheet(
  BuildContext context, {
  required String title,
  required List<(String, String)> options,
  String? selected,
}) => showModalBottomSheet<String>(
  context: context,
  useSafeArea: true,
  isScrollControlled: true,
  showDragHandle: true,
  builder: (context) => _ChoiceSheet(title: title, options: options, selected: selected),
);

class _ChoiceSheet extends StatelessWidget {
  const _ChoiceSheet({required this.title, required this.options, required this.selected});

  final String title;
  final List<(String, String)> options;
  final String? selected;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return ConstrainedBox(
      constraints: BoxConstraints(maxHeight: MediaQuery.sizeOf(context).height * .75),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(kGutter, 0, kGutter, 12),
            child: Semantics(
              header: true,
              child: Text(title, style: AppType.title.copyWith(color: c.ink)),
            ),
          ),
          Flexible(
            child: ListView(
              shrinkWrap: true,
              padding: EdgeInsets.only(bottom: 16 + MediaQuery.paddingOf(context).bottom),
              children: [
                for (final (id, label) in options)
                  _Row(
                    label: label,
                    selected: id == selected,
                    onTap: () {
                      HapticFeedback.selectionClick();
                      Navigator.pop(context, id);
                    },
                  ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

// DESIGN.md list row: the current row gets Paper Tint and a 3px orange bar on the left.
class _Row extends StatelessWidget {
  const _Row({required this.label, required this.selected, required this.onTap});

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Semantics(
      button: true,
      selected: selected,
      inMutuallyExclusiveGroup: true,
      child: InkWell(
        onTap: onTap,
        highlightColor: c.tint,
        child: Container(
          constraints: const BoxConstraints(minHeight: 52),
          padding: const EdgeInsets.fromLTRB(kGutter, 12, kGutter, 12),
          decoration: BoxDecoration(
            color: selected ? c.tint : null,
            border: Border(left: BorderSide(color: selected ? c.accent : Colors.transparent, width: 3)),
          ),
          child: Row(
            spacing: 12,
            children: [
              Expanded(
                child: Text(label, style: (selected ? AppType.bodyUiStrong : AppType.bodyUi).copyWith(color: c.ink)),
              ),
              if (selected) Icon(LucideIcons.check, size: 20, color: c.ink),
            ],
          ),
        ),
      ),
    );
  }
}

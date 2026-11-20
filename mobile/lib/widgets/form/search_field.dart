import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// DESIGN.md search field: paper, 1.5px ink edge, 16px radius, the query in ink at 600.
class SearchField extends StatelessWidget {
  const SearchField({super.key, required this.controller, required this.onChanged});

  final TextEditingController controller;
  final ValueChanged<String> onChanged;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    OutlineInputBorder edge(Color color, double width) => OutlineInputBorder(
      borderRadius: const BorderRadius.all(Radius.circular(AppRadius.search)),
      borderSide: BorderSide(color: color, width: width),
    );
    return ValueListenableBuilder(
      valueListenable: controller,
      builder: (context, value, _) => Stack(
        alignment: Alignment.centerRight,
        children: [
          // named by a hidden label; the clear button stays outside the merge so it keeps its own action
          MergeSemantics(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Semantics(label: 'Search reports', child: const SizedBox.shrink()),
                TextField(
                  controller: controller,
                  onChanged: onChanged,
                  textInputAction: TextInputAction.search,
                  style: AppType.bodyUiStrong.copyWith(color: c.ink),
                  decoration: InputDecoration(
                    hintText: 'Describe it: color, brand, where you last had it',
                    hintMaxLines: 2,
                    hintStyle: AppType.bodyUi.copyWith(color: c.muted),
                    contentPadding: const EdgeInsets.symmetric(vertical: 14),
                    enabledBorder: edge(c.ink, 1.5),
                    focusedBorder: edge(c.accent, 2),
                    prefixIcon: Icon(LucideIcons.search, size: 20, color: c.ink),
                    suffixIcon: value.text.isEmpty ? null : const SizedBox(width: 48, height: 48),
                  ),
                ),
              ],
            ),
          ),
          if (value.text.isNotEmpty)
            IconButton(
              tooltip: 'Clear search',
              style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
              onPressed: () {
                controller.clear();
                onChanged('');
              },
              icon: Icon(LucideIcons.x, size: 20, color: c.muted),
            ),
        ],
      ),
    );
  }
}

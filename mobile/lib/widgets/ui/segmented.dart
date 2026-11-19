import 'dart:ui' show SemanticsRole;

import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// DESIGN.md tabs: a paper thumb slides along a tint track (12px track, 3px padding, 9px thumb).
class Segmented extends StatelessWidget {
  const Segmented({super.key, required this.labels, required this.value, required this.onChanged});

  final List<String> labels;
  final int value;
  final ValueChanged<int> onChanged;

  static const _pad = 3.0;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Semantics(
      container: true,
      role: SemanticsRole.tabBar,
      explicitChildNodes: true,
      child: DecoratedBox(
        decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.tabs)),
        child: LayoutBuilder(
          builder: (context, box) {
            final n = labels.length;
            final width = (box.maxWidth - _pad * (n + 1)) / n;
            return Stack(
              children: [
                AnimatedPositioned(
                  duration: AppMotion.of(context, AppMotion.open),
                  curve: AppMotion.house,
                  left: _pad + value * (width + _pad),
                  top: _pad,
                  bottom: _pad,
                  width: width,
                  child: DecoratedBox(
                    decoration: BoxDecoration(color: c.page, borderRadius: BorderRadius.circular(AppRadius.md)),
                  ),
                ),
                Row(
                  children: [
                    for (var i = 0; i < n; i++)
                      Expanded(
                        child: Semantics(
                          container: true,
                          role: SemanticsRole.tab,
                          selected: i == value,
                          child: InkWell(
                            borderRadius: BorderRadius.circular(AppRadius.md),
                            // the selected tab keeps a tap action too (screen readers need one); it does nothing
                            onTap: () {
                              if (i == value) return;
                              HapticFeedback.selectionClick();
                              onChanged(i);
                            },
                            child: ConstrainedBox(
                              constraints: const BoxConstraints(minHeight: 48),
                              child: Center(
                                child: Padding(
                                  padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 10),
                                  child: Text(
                                    labels[i],
                                    textAlign: TextAlign.center,
                                    style: AppType.bodyUiStrong.copyWith(color: i == value ? c.ink : c.muted),
                                  ),
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                  ],
                ),
              ],
            );
          },
        ),
      ),
    );
  }
}

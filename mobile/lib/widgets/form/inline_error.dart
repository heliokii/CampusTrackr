import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// A field's error under a group of buttons (category chips, floor slabs), styled like Field's and read out when it
/// appears.
class InlineError extends StatelessWidget {
  const InlineError(this.message, {super.key});

  final String message;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Semantics(
      liveRegion: true,
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        spacing: 6,
        children: [
          Padding(padding: const EdgeInsets.only(top: 2), child: Icon(LucideIcons.circleAlert, size: 16, color: c.danger)),
          Expanded(child: Text(message, style: AppType.bodySm.copyWith(color: c.danger))),
        ],
      ),
    );
  }
}

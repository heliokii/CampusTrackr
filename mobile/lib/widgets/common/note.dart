import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import '../ui/dashed.dart';

/// Empty and error states: one sentence, one next step. Dashed when nothing is there yet.
class Note extends StatelessWidget {
  const Note({super.key, required this.title, required this.body, this.action, this.dashed = false});

  final String title, body;
  final Widget? action;
  final bool dashed;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final box = Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.lg)),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 8,
        children: [
          Text(title, style: AppType.title.copyWith(fontSize: 18, color: c.ink)),
          Text(body, style: AppType.bodyUi.copyWith(color: c.text)),
          if (action != null) Padding(padding: const EdgeInsets.only(top: 8), child: action),
        ],
      ),
    );
    return dashed ? CustomPaint(foregroundPainter: DashedEdge(color: c.ink, radius: AppRadius.lg), child: box) : box;
  }
}

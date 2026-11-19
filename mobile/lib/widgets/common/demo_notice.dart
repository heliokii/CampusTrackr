import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import '../ui/stamp.dart';

/// Shown while the app runs without a backend, so sample data is never mistaken for real reports.
class DemoNotice extends StatelessWidget {
  const DemoNotice(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.lg)),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        spacing: 4,
        children: [
          Stamp('Demo data', color: c.accentInk),
          Text(text, style: AppType.bodySm.copyWith(color: c.text)),
        ],
      ),
    );
  }
}

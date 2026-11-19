import 'package:material_ui/material_ui.dart';

import '../theme/tokens.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/ui/dashed.dart';
import '../widgets/ui/stamp.dart';

/// Placeholder for `/` and `/browse`. A2 replaces it with search, filters and item cards.
class BrowseScreen extends StatelessWidget {
  const BrowseScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return AppScaffold(
      body: ListView(
        padding: const EdgeInsets.fromLTRB(kGutter, 32, kGutter, 48),
        children: [
          Semantics(header: true, child: Text('Lost and found', style: AppType.pageTitle.copyWith(color: c.ink))),
          const SizedBox(height: 20),
          // dashed: this screen is still being built
          CustomPaint(
            foregroundPainter: DashedEdge(color: c.ink, radius: AppRadius.lg),
            child: Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.lg)),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                spacing: 8,
                children: [
                  Stamp('Next build', color: c.muted),
                  Text(
                    'Search in plain words, filter by building and floor, and open any report on campus.',
                    style: AppType.bodyUi.copyWith(color: c.text),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

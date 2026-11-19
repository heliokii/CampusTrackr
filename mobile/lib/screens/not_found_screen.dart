import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../theme/tokens.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/press_scale.dart';
import '../widgets/ui/ticket.dart';

/// Unknown links land here.
class NotFoundScreen extends StatelessWidget {
  const NotFoundScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return AppScaffold(
      body: ListView(
        padding: const EdgeInsets.fromLTRB(kGutter, 48, kGutter, 48),
        children: [
          const Align(alignment: Alignment.centerLeft, child: Ticket(mark: Text('?'), label: 'Error 404')),
          const SizedBox(height: 20),
          Semantics(header: true, child: Text('This page went missing', style: AppType.pageTitle.copyWith(color: c.ink))),
          const SizedBox(height: 12),
          Text('The link may be old or mistyped.', style: AppType.lead.copyWith(color: c.ink)),
          const SizedBox(height: 32),
          Align(
            alignment: Alignment.centerLeft,
            child: PressScale(
              child: FilledButton(onPressed: () => context.go('/'), child: const Text('Back to browse')),
            ),
          ),
        ],
      ),
    );
  }
}

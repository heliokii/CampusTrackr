import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../theme/tokens.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/press_scale.dart';
import '../widgets/ui/ticket.dart';

/// Unknown links land here, and reports that no longer exist.
class NotFoundScreen extends StatelessWidget {
  const NotFoundScreen({super.key, this.title = 'This page went missing', this.lead = 'The link may be old or mistyped.'});

  final String title, lead;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return AppScaffold(
      title: title,
      kicker: const Ticket(mark: Text('?'), label: 'Error 404'),
      children: [
        Text(lead, style: AppType.lead.copyWith(color: c.ink)),
        Align(
          alignment: Alignment.centerLeft,
          child: PressScale(
            child: FilledButton(onPressed: () => context.go('/'), child: const Text('Back to browse')),
          ),
        ),
      ],
    );
  }
}

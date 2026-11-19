import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'wordmark.dart';

/// Screen frame: a 64dp header with the wordmark (tap for home), then the screen.
class AppScaffold extends StatelessWidget {
  const AppScaffold({super.key, required this.body});

  final Widget body;

  @override
  Widget build(BuildContext context) {
    void home() => context.go('/');
    return Scaffold(
      appBar: AppBar(
        title: Semantics(
          button: true,
          label: 'CampusTrackr home',
          onTap: home,
          excludeSemantics: true,
          child: InkWell(
            onTap: home,
            borderRadius: BorderRadius.circular(AppRadius.md),
            child: const Padding(padding: EdgeInsets.symmetric(vertical: 14), child: Wordmark()),
          ),
        ),
      ),
      body: body,
    );
  }
}

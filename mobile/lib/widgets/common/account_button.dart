import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'auth_scope.dart';

/// Header action: Sign in when signed out; Account (profile, theme, sign out) when signed in.
class AccountButton extends StatelessWidget {
  const AccountButton({super.key});

  @override
  Widget build(BuildContext context) {
    final auth = AuthScope.of(context);
    return Padding(
      padding: EdgeInsets.only(right: auth.signedIn ? 8 : kGutter),
      child: auth.signedIn
          ? IconButton(
              tooltip: 'Account',
              style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
              onPressed: () => context.push('/account'),
              icon: Icon(LucideIcons.circleUserRound, size: 24, color: AppColors.of(context).ink),
            )
          : OutlinedButton(onPressed: () => context.push('/auth'), child: const Text('Sign in')),
    );
  }
}

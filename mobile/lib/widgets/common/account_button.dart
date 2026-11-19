import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'auth_scope.dart';

/// Header action: Sign in when signed out, Sign out when signed in.
class AccountButton extends StatelessWidget {
  const AccountButton({super.key});

  @override
  Widget build(BuildContext context) {
    final auth = AuthScope.of(context);
    return Padding(
      padding: const EdgeInsets.only(right: kGutter),
      child: auth.signedIn
          ? OutlinedButton(
              onPressed: () async {
                final error = await auth.signOut();
                if (error != null && context.mounted) {
                  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(error)));
                }
              },
              child: const Text('Sign out'),
            )
          : OutlinedButton(onPressed: () => context.push('/auth'), child: const Text('Sign in')),
    );
  }
}

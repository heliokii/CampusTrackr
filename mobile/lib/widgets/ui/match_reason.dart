import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'stamp.dart';

/// Why a result matched the search. Keyword hits now; "Same meaning" arrives with semantic search (A8).
class MatchReason extends StatelessWidget {
  const MatchReason({super.key, required this.words});

  /// Query words found in the item, as the user typed them.
  final List<String> words;

  @override
  Widget build(BuildContext context) {
    if (words.isEmpty) return const SizedBox.shrink();
    final c = AppColors.of(context);
    return DecoratedBox(
      decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.sm)),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
        child: Stamp(
          'Exact ${words.length > 1 ? 'words' : 'word'} · ${words.join(', ')}',
          small: true,
          color: c.ink,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
        ),
      ),
    );
  }
}

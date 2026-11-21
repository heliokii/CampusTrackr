import 'package:material_ui/material_ui.dart';

import '../../data/search.dart';
import '../../theme/tokens.dart';
import 'stamp.dart';

/// Why a result matched the search: `EXACT WORD · tumbler`, `SAME MEANING`, `SAME BUILDING · CICS`.
/// A default chip (tint, ink): the card's found tag is already its one orange element.
class MatchReason extends StatelessWidget {
  const MatchReason({super.key, required this.words, this.kind = MatchKind.none, this.place = ''});

  /// Query words found in the item, as the user typed them.
  final List<String> words;

  /// Why it matched; shared [words] alone mean an exact word.
  final MatchKind kind;

  /// The building's short name, for a building match.
  final String place;

  /// What the chip says, also read out with the card.
  static String? text(List<String> words, MatchKind kind, String place) => switch (kind) {
    _ when words.isNotEmpty => 'Exact ${words.length > 1 ? 'words' : 'word'} · ${words.join(', ')}',
    MatchKind.meaning => 'Same meaning',
    MatchKind.building => place.isEmpty ? 'Same building' : 'Same building · $place',
    _ => null,
  };

  @override
  Widget build(BuildContext context) {
    final label = text(words, kind, place);
    if (label == null) return const SizedBox.shrink();
    final c = AppColors.of(context);
    return DecoratedBox(
      decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.sm)),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
        child: Stamp(
          label,
          small: true,
          color: c.ink,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
        ),
      ),
    );
  }
}

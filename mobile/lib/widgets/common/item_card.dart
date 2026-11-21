import 'package:material_ui/material_ui.dart';

import '../../data/format.dart';
import '../../data/items.dart';
import '../../data/places.dart';
import '../../data/search.dart';
import '../../theme/tokens.dart';
import '../ui/match_reason.dart';
import '../ui/stamp.dart';
import '../ui/status_tag.dart';
import 'item_photo.dart';
import 'press_scale.dart';

/// One report in a list (proposed for phones): thumbnail left, tag, name, place and time right.
/// Read as one button by screen readers, with the place in words.
class ItemCard extends StatelessWidget {
  const ItemCard({super.key, required this.item, required this.onTap, this.matched = const [], this.kind = MatchKind.none});

  final Item item;
  final VoidCallback onTap;

  /// Query words found in the report, and why it matched the search; shown as the match reason.
  final List<String> matched;
  final MatchKind kind;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final b = buildingById(item.buildingId);
    final when = relativeTime(item.createdAt);
    final pending = item.status == ItemStatus.pendingClaim;
    final place = b == null ? '' : (b.abbr.isEmpty ? b.name : b.abbr);
    final reason = MatchReason.text(matched, kind, place);
    final spoken = [
      '${item.lost ? 'Lost' : 'Found'}: ${item.name}',
      '${placeLong(b, item.floor)}, $when',
      if (pending) 'Claim pending',
      ?reason,
    ].join('. ');
    const shape = RoundedRectangleBorder(borderRadius: BorderRadius.all(Radius.circular(AppRadius.lg)));
    return Semantics(
      button: true,
      label: spoken,
      excludeSemantics: true,
      onTap: onTap,
      child: PressScale(
        child: Material(
          color: c.page,
          shape: shape.copyWith(side: BorderSide(color: c.line, width: 1.5)),
          clipBehavior: Clip.antiAlias,
          child: InkWell(
            onTap: onTap,
            highlightColor: c.tint,
            child: Padding(
              padding: const EdgeInsets.all(12),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                spacing: 14,
                children: [
                  ItemPhoto(item: item, size: 88),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      spacing: 6,
                      children: [
                        Wrap(
                          spacing: 8,
                          runSpacing: 6,
                          crossAxisAlignment: WrapCrossAlignment.center,
                          children: [
                            StatusTag(lost: item.lost),
                            if (pending)
                              DecoratedBox(
                                decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.sm)),
                                child: Padding(
                                  padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                                  child: Stamp('Claim pending', small: true, color: c.ink),
                                ),
                              ),
                          ],
                        ),
                        Text(
                          item.name,
                          maxLines: 3,
                          overflow: TextOverflow.ellipsis,
                          style: AppType.title.copyWith(fontSize: 18, color: c.ink),
                        ),
                        Stamp('${placeShort(b, item.floor)} · $when', small: true, color: c.muted),
                        MatchReason(words: matched, kind: kind, place: place),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

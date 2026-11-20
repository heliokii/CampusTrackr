import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../data/items.dart';
import '../../theme/tokens.dart';
import '../ui/stamp.dart';

// The web app's category icons (git tag web-m2, ItemPhoto.jsx).
const _icons = {
  'ids-cards': LucideIcons.idCard,
  'electronics': LucideIcons.laptop,
  'keys': LucideIcons.keyRound,
  'bags': LucideIcons.backpack,
  'wallets': LucideIcons.wallet,
  'bottles': LucideIcons.cupSoda,
  'school-supplies': LucideIcons.calculator,
  'books-notes': LucideIcons.bookOpen,
  'clothing': LucideIcons.shirt,
  'accessories': LucideIcons.glasses,
  'personal': LucideIcons.package,
  'other': LucideIcons.circleHelp,
};

/// The item's first photo, or a quiet placeholder with its category icon.
/// [size] gives a square thumbnail; without it the photo is 4:3 at full width.
class ItemPhoto extends StatelessWidget {
  const ItemPhoto({super.key, required this.item, this.size});

  final Item item;
  final double? size;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final large = size == null;
    final placeholder = ColoredBox(
      color: c.tint2,
      child: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          spacing: 8,
          children: [
            Icon(_icons[item.categoryId] ?? LucideIcons.circleHelp, size: large ? 48 : 32, color: c.muted),
            if (large) Stamp('No photo yet', color: c.muted),
          ],
        ),
      ),
    );
    final url = item.photos.firstOrNull;
    final pixels = ((size ?? 400) * MediaQuery.devicePixelRatioOf(context)).round();
    final photo = url == null
        ? placeholder
        : Image.network(
            url,
            fit: BoxFit.cover,
            cacheWidth: large ? pixels : null,
            cacheHeight: large ? null : pixels,
            errorBuilder: (_, _, _) => placeholder,
            frameBuilder: (_, child, frame, sync) => sync || frame != null ? child : ColoredBox(color: c.tint2),
          );
    final radius = BorderRadius.circular(large ? AppRadius.lg : AppRadius.md);
    return ExcludeSemantics(
      child: ClipRRect(
        borderRadius: radius,
        child: DecoratedBox(
          // DESIGN.md photo outline: 1px inside at 10% ink (black in light, white in dark)
          position: DecorationPosition.foreground,
          decoration: BoxDecoration(
            borderRadius: radius,
            border: Border.all(color: c.ink.withValues(alpha: .1)),
          ),
          // an empty placeholder doesn't need a photo's height (2:1, as on the web)
          child: large
              ? AspectRatio(aspectRatio: url == null ? 2 : 4 / 3, child: photo)
              : SizedBox.square(dimension: size, child: photo),
        ),
      ),
    );
  }
}

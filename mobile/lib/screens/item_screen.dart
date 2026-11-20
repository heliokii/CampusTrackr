import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';
import 'package:share_plus/share_plus.dart';

import '../data/format.dart';
import '../data/items.dart';
import '../data/places.dart';
import '../data/search.dart';
import '../data/supabase.dart';
import '../theme/tokens.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/auth_scope.dart';
import '../widgets/common/demo_notice.dart';
import '../widgets/common/item_card.dart';
import '../widgets/common/item_photo.dart';
import '../widgets/common/photo_viewer.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/ui/found_tag.dart';
import '../widgets/ui/return_path.dart';
import '../widgets/ui/stamp.dart';
import '../widgets/ui/ticket.dart';
import 'not_found_screen.dart';
import 'report_screen.dart';

/// `/item/:id`: decide "is this mine?" and act. Never names who reported it.
class ItemScreen extends StatefulWidget {
  const ItemScreen({super.key, required this.id});

  final String id;

  @override
  State<ItemScreen> createState() => _ItemScreenState();
}

class _ItemScreenState extends State<ItemScreen> {
  late Future<Item?> _item = getItem(widget.id);

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return FutureBuilder(
      future: _item,
      builder: (context, snap) {
        if (snap.connectionState != ConnectionState.done) {
          return AppScaffold(
            title: 'Report',
            children: [
              Semantics(
                label: 'Loading report',
                child: AspectRatio(
                  aspectRatio: 4 / 3,
                  child: DecoratedBox(
                    decoration: BoxDecoration(color: c.tint2, borderRadius: BorderRadius.circular(AppRadius.lg)),
                  ),
                ),
              ),
            ],
          );
        }
        if (snap.hasError) {
          return AppScaffold(
            title: "Couldn't load this report",
            children: [
              Text('Check your connection and try again.', style: AppType.lead.copyWith(color: c.ink)),
              PrimaryButton(label: 'Try again', onPressed: () => setState(() => _item = getItem(widget.id))),
            ],
          );
        }
        final item = snap.data;
        if (item == null) {
          return const NotFoundScreen(
            title: 'This report went missing',
            lead: 'The report may have been closed after the item went home, or the link is incomplete.',
          );
        }
        return _ItemView(item: item);
      },
    );
  }
}

class _ItemView extends StatelessWidget {
  const _ItemView({required this.item});

  final Item item;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final b = buildingById(item.buildingId);
    final alt = [item.name, if (item.description.isNotEmpty) item.description].join('. ');
    Widget heading(String text) =>
        Semantics(header: true, child: Text(text, style: AppType.title.copyWith(color: c.ink)));
    return AppScaffold(
      title: item.name,
      kicker: Ticket(
        mark: const Icon(LucideIcons.tag),
        label: '${item.lost ? 'Lost' : 'Found'} · ${placeShort(b, item.floor)}',
        count: relativeTime(item.createdAt),
      ),
      actions: [
        IconButton(
          tooltip: 'Share',
          style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
          onPressed: () => SharePlus.instance.share(ShareParams(text: shareText(item))),
          icon: Icon(LucideIcons.share2, size: 22, color: c.ink),
        ),
        const SizedBox(width: 4),
      ],
      children: [
        if (isDemo) const DemoNotice('This is a made-up sample report.'),
        if (item.photos.isEmpty)
          ItemPhoto(item: item)
        else
          Semantics(
            button: true,
            label: 'Open photo: $alt',
            excludeSemantics: true,
            onTap: () => showPhotos(context, urls: item.photos, alt: alt),
            child: GestureDetector(
              onTap: () => showPhotos(context, urls: item.photos, alt: alt),
              child: ItemPhoto(item: item),
            ),
          ),
        FoundTag(
          lost: item.lost,
          rows: [
            ('Category', categoryLabel(item.categoryId)),
            ('Where', placeLong(b, item.floor)),
            ('When', formatWhen(item.happenedAt)),
            ('Status', statusText(item)),
          ],
        ),
        _Actions(item: item),
        if (!item.lost) ...[heading('On its way back'), ReturnPath(step: returnStep(item.status))],
        heading('Description'),
        Text(
          item.description.isEmpty ? 'No description given.' : item.description,
          style: AppType.bodyUi.copyWith(color: c.text),
        ),
        Stamp('Reported by a verified student', color: c.muted),
        _PossibleMatches(item: item),
      ],
    );
  }
}

// What this visitor can do next. Claims arrive in A4; until then signed-in people see a placeholder.
class _Actions extends StatelessWidget {
  const _Actions({required this.item});

  final Item item;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final signedIn = AuthScope.of(context).signedIn;
    Widget note(String title, String body) => Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.lg)),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        spacing: 4,
        children: [
          Text(title, style: AppType.bodyUiStrong.copyWith(color: c.ink)),
          Text(body, style: AppType.bodyUi.copyWith(color: c.text)),
        ],
      ),
    );
    final privacy = Text(
      'To claim, you describe something not visible in the photo. The finder sees your proof; your contact details stay hidden.',
      style: AppType.bodySm.copyWith(color: c.muted),
    );
    if (item.lost) {
      return Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 12,
        children: [
          note('Found something like this?', 'Hand it to the guard desk, or report it found so the owner can find it.'),
          PrimaryButton(label: 'Report it found', onPressed: () => openReport(context, lost: false, name: item.name)),
        ],
      );
    }
    if (item.status == ItemStatus.pendingClaim) {
      return Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 12,
        children: [
          note('Someone has claimed this item.', "The finder is checking their proof. If it's yours too, check back soon."),
          privacy,
        ],
      );
    }
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 12,
      children: [
        if (signedIn)
          Text('Claiming opens in the next update.', style: AppType.bodyUi.copyWith(color: c.text))
        else
          PrimaryButton(
            label: 'Sign in to claim',
            onPressed: () => context.push('/auth?next=${Uri.encodeComponent('/item/${item.id}')}'),
          ),
        privacy,
      ],
    );
  }
}

// Reports of the other kind that share words with this one (proposed). Hidden when there are none,
// and when the list can't load: it's a hint, not the point of the screen.
class _PossibleMatches extends StatelessWidget {
  const _PossibleMatches({required this.item});

  final Item item;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return FutureBuilder(
      future: listItems(),
      builder: (context, snap) {
        final hits = snap.hasData ? possibleMatches(item, snap.data!) : const <Hit>[];
        if (hits.isEmpty) return const SizedBox.shrink();
        return Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 12,
          children: [
            const SizedBox(height: 8),
            Semantics(header: true, child: Text('Possible matches', style: AppType.title.copyWith(color: c.ink))),
            Text(
              item.lost ? 'Found reports that share words with this one.' : 'Lost reports that share words with this one.',
              style: AppType.bodyUi.copyWith(color: c.text),
            ),
            for (final h in hits)
              ItemCard(item: h.item, matched: h.matched, onTap: () => context.push('/item/${h.item.id}')),
          ],
        );
      },
    );
  }
}

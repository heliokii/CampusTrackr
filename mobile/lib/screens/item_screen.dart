import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';
import 'package:share_plus/share_plus.dart';

import '../data/claims.dart';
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
import 'claim_sheet.dart';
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

  // the signed-in person's relation to the item (their report? their claim?); null for guests and in demo mode
  Future<Viewer>? _viewer;
  var _signedIn = false;

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final signedIn = AuthScope.of(context).signedIn && !isDemo;
    if (signedIn != _signedIn) {
      _signedIn = signedIn;
      _viewer = signedIn ? viewerOf(widget.id) : null;
    }
  }

  // after a claim: the item is now held, and the claim is the viewer's
  void _reload() => setState(() {
    _item = getItem(widget.id);
    if (_signedIn) _viewer = viewerOf(widget.id);
  });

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
        return FutureBuilder(
          future: _viewer,
          builder: (context, viewer) => _ItemView(
            item: item,
            // a viewer that failed to load is treated as unknown: claiming still works, and the database has the last word
            viewer: viewer.data,
            viewerLoading: _viewer != null && viewer.connectionState != ConnectionState.done,
            onClaimed: _reload,
          ),
        );
      },
    );
  }
}

class _ItemView extends StatelessWidget {
  const _ItemView({required this.item, required this.viewer, required this.viewerLoading, required this.onClaimed});

  final Item item;
  final Viewer? viewer;
  final bool viewerLoading;
  final VoidCallback onClaimed;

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
        _Actions(item: item, viewer: viewer, loading: viewerLoading, onClaimed: onClaimed),
        if (!item.lost) ...[
          heading('On its way back'),
          ReturnPath(step: returnStep(item.status, claim: viewer?.claim?.status)),
        ],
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

// What this visitor can do next: sign in, claim, wait for the finder, or (on their own report) check claims.
class _Actions extends StatelessWidget {
  const _Actions({required this.item, required this.viewer, required this.loading, required this.onClaimed});

  final Item item;
  final Viewer? viewer;
  final bool loading;
  final VoidCallback onClaimed;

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
    Widget stack(List<Widget> children) => Column(crossAxisAlignment: CrossAxisAlignment.stretch, spacing: 12, children: children);
    final privacy = Text(
      'To claim, you describe something not visible in the photo. The finder sees your proof; your contact details stay hidden.',
      style: AppType.bodySm.copyWith(color: c.muted),
    );
    final toClaims = OutlinedButton(onPressed: () => context.go('/manage-dashboard'), child: const Text('View claims'));
    if (loading) return const SizedBox.shrink();
    final mine = viewer?.mine ?? false;
    final claim = viewer?.claim;

    if (item.lost) {
      if (mine) return note('This is your report.', 'Finders see it, and it stays with your other reports on the Claims tab.');
      return stack([
        note('Found something like this?', 'Hand it to the guard desk, or report it found so the owner can find it.'),
        PrimaryButton(label: 'Report it found', onPressed: () => openReport(context, lost: false, name: item.name)),
      ]);
    }
    final returned = item.status == ItemStatus.resolved;
    // after an approval the handover is planned in a private chat, keyed by the claim
    final openChat = claim?.status == ClaimStatus.approved
        ? PrimaryButton(label: 'Open chat', onPressed: () => context.push('/chat/${claim!.id}'))
        : null;
    if (mine) {
      return stack([
        note('This is your report.', switch (claim?.status) {
          _ when returned => 'Returned. This report is now closed.',
          ClaimStatus.pending => 'Someone has claimed it. Check their proof on the Claims tab.',
          ClaimStatus.approved => 'You approved a claim. A private chat is open to plan the handover.',
          _ => 'Claims on it show up on the Claims tab, with the proof the claimant gives.',
        }),
        ?openChat,
        toClaims,
      ]);
    }
    if (claim?.status == ClaimStatus.pending) {
      return note('Your claim is with the finder.', "We'll tell you when they reply.");
    }
    if (openChat != null) {
      return stack([
        returned
            ? note('Returned.', 'This report is now closed. The chat stays open if you need it.')
            : note('Claim approved.', 'A private chat is open to plan the handover.'),
        openChat,
      ]);
    }
    if (item.status == ItemStatus.pendingClaim) {
      return stack([
        note('Someone has claimed this item.', "The finder is checking their proof. If it's yours too, check back soon."),
        privacy,
      ]);
    }
    final rejected = claim?.status == ClaimStatus.rejected;
    final reason = claim?.rejectReason ?? '';
    return stack([
      if (rejected)
        note(
          "Your last claim wasn't approved.",
          reason.isEmpty ? 'You can try again with a detail only the owner would know.' : 'The finder said: "$reason"',
        ),
      if (signedIn)
        PrimaryButton(
          label: rejected ? 'Claim again' : 'Claim this item',
          onPressed: () async {
            if (await showClaimSheet(context, item)) onClaimed();
          },
        )
      else
        PrimaryButton(
          label: 'Sign in to claim',
          onPressed: () => context.push('/auth?next=${Uri.encodeComponent('/item/${item.id}')}'),
        ),
      privacy,
    ]);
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

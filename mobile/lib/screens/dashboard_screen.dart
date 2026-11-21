import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/claims.dart';
import '../data/format.dart';
import '../data/items.dart';
import '../data/notifications.dart';
import '../data/places.dart';
import '../theme/tokens.dart';
import '../widgets/common/account_button.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/item_card.dart';
import '../widgets/common/item_photo.dart';
import '../widgets/common/note.dart';
import '../widgets/common/notification_bell.dart';
import '../widgets/common/notifications_scope.dart';
import '../widgets/common/photo_viewer.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/form/field.dart';
import '../widgets/form/form_error.dart';
import '../widgets/ui/segmented.dart';
import '../widgets/ui/stamp.dart';
import '../widgets/ui/ticket.dart';
import 'report_screen.dart';

/// `/manage-dashboard` (the Claims tab): claims on my reports to decide, my own claims, and everything I reported.
class DashboardScreen extends StatefulWidget {
  const DashboardScreen({super.key, this.load = loadDashboard});

  /// Where the data comes from (tests pass sample data).
  final Future<Dashboard> Function() load;

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  late Future<Dashboard> _data = widget.load();
  var _tab = 0; // Responses, My claims, My reports
  NotificationsController? _notifications;
  String? _latest;

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final n = NotificationsScope.read(context);
    if (n != _notifications) {
      _notifications?.removeListener(_onNotice);
      _notifications = n..addListener(_onNotice);
      _latest = n.items.firstOrNull?.id;
    }
  }

  @override
  void dispose() {
    _notifications?.removeListener(_onNotice);
    super.dispose();
  }

  // a new notification means a claim arrived or was decided: the lists are out of date
  void _onNotice() {
    final latest = _notifications?.items.firstOrNull?.id;
    if (latest != null && latest != _latest) {
      _latest = latest;
      _refresh();
    }
  }

  Future<void> _refresh() async {
    final next = widget.load();
    setState(() {
      _data = next;
    });
    try {
      await next;
    } catch (_) {
      // the error state says what happened; the spinner just stops
    }
  }

  @override
  Widget build(BuildContext context) {
    return FutureBuilder(
      future: _data,
      builder: (context, snap) {
        final data = snap.data;
        final waiting = data?.received.where((c) => c.status == ClaimStatus.pending).length;
        return AppScaffold(
          root: true,
          title: 'Claims and reports',
          kicker: waiting == null || waiting == 0
              ? null
              : Ticket(mark: const Icon(LucideIcons.inbox), label: 'Waiting for you', count: waiting.toString().padLeft(2, '0')),
          actions: const [NotificationBell(), AccountButton()],
          onRefresh: _refresh,
          children: [
            Segmented(labels: const ['Responses', 'My claims', 'My reports'], value: _tab, onChanged: (i) => setState(() => _tab = i)),
            if (snap.connectionState != ConnectionState.done)
              Semantics(
                label: 'Loading',
                child: Container(height: 160, decoration: BoxDecoration(color: AppColors.of(context).tint2, borderRadius: BorderRadius.circular(AppRadius.lg))),
              )
            else if (data == null)
              Note(
                title: "Couldn't load your claims.",
                body: 'Check your connection and try again.',
                action: PrimaryButton(label: 'Try again', onPressed: _refresh),
              )
            else
              ...switch (_tab) {
                0 => _responses(data.received),
                1 => _myClaims(data.mine),
                _ => _myReports(data.reports),
              },
          ],
        );
      },
    );
  }

  List<Widget> _responses(List<Claim> claims) {
    if (claims.isEmpty) {
      return [
        const Note(
          dashed: true,
          title: 'No claims on your reports yet.',
          body: "When someone says a found item you reported is theirs, their proof shows up here for you to check.",
        ),
      ];
    }
    return [
      for (final (i, claim) in claims.indexed) _ResponseCard(index: i + 1, claim: claim, onDecided: _refresh),
    ];
  }

  List<Widget> _myClaims(List<Claim> claims) {
    if (claims.isEmpty) {
      return [
        Note(
          dashed: true,
          title: "You haven't claimed anything.",
          body: 'Found something that looks like yours? Open it and claim it with a detail only you would know.',
          action: PrimaryButton(label: 'Browse found items', onPressed: () => context.go('/')),
        ),
      ];
    }
    return [for (final claim in claims) _MyClaim(claim: claim)];
  }

  List<Widget> _myReports(List<Item> reports) {
    if (reports.isEmpty) {
      return [
        Note(
          dashed: true,
          title: "You haven't reported anything.",
          body: 'Lost something, or holding something that isn\'t yours? A report helps it find its way back.',
          action: PrimaryButton(label: 'Report an item', onPressed: () => openReport(context)),
        ),
      ];
    }
    return [
      for (final item in reports) ItemCard(item: item, onTap: () => context.push('/item/${item.id}')),
    ];
  }
}

String _statusWord(ClaimStatus s) => switch (s) {
  ClaimStatus.pending => 'Waiting',
  ClaimStatus.approved => 'Approved',
  ClaimStatus.rejected => 'Not approved',
};

// DESIGN.md default chip: Paper Tint, ink mono label. The status is always in words.
class _Chip extends StatelessWidget {
  const _Chip(this.text);

  final String text;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return DecoratedBox(
      decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.sm)),
      child: Padding(padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4), child: Stamp(text, small: true, color: c.ink)),
    );
  }
}

// A claim on one of my reports: index, the item, the proof, and the decision (DESIGN.md problems-list row).
class _ResponseCard extends StatelessWidget {
  const _ResponseCard({required this.index, required this.claim, required this.onDecided});

  final int index;
  final Claim claim;
  final VoidCallback onDecided;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final item = claim.item;
    final reason = claim.rejectReason ?? '';
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(AppRadius.lg),
        border: Border.all(color: claim.status == ClaimStatus.pending ? c.ink : c.line, width: 1.5),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 12,
        children: [
          Row(
            spacing: 10,
            children: [
              Stamp(index.toString().padLeft(2, '0'), color: c.accentInk),
              Expanded(child: Stamp(relativeTime(claim.createdAt), small: true, color: c.muted)),
              _Chip(_statusWord(claim.status)),
            ],
          ),
          if (item != null)
            Semantics(
              button: true,
              label: 'Open ${item.name}, ${placeLong(buildingById(item.buildingId), item.floor)}',
              excludeSemantics: true,
              onTap: () => context.push('/item/${item.id}'),
              child: InkWell(
                onTap: () => context.push('/item/${item.id}'),
                borderRadius: BorderRadius.circular(AppRadius.md),
                child: Row(
                  spacing: 12,
                  children: [
                    ItemPhoto(item: item, size: 56),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        spacing: 2,
                        children: [
                          Text(item.name, style: AppType.title.copyWith(fontSize: 18, color: c.ink)),
                          Stamp(placeShort(buildingById(item.buildingId), item.floor), small: true, color: c.muted),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          Stamp('Their proof', small: true, color: c.muted),
          Text(claim.proof, style: AppType.bodyUi.copyWith(color: c.ink)),
          if (claim.proofPath case final path?) _ProofPhoto(path: path),
          switch (claim.status) {
            ClaimStatus.pending => Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              spacing: 10,
              children: [
                PrimaryButton(label: 'Approve claim', onPressed: () => _decide(context, approve: true)),
                OutlinedButton(onPressed: () => _decide(context, approve: false), child: const Text('Reject')),
              ],
            ),
            ClaimStatus.approved => Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              spacing: 10,
              children: [
                Text('You approved this claim. Plan the handover in a private chat.', style: AppType.bodySm.copyWith(color: c.muted)),
                OutlinedButton(onPressed: () => context.push('/chat/${claim.id}'), child: const Text('Open chat')),
              ],
            ),
            ClaimStatus.rejected => Text(
              reason.isEmpty ? 'You rejected this claim.' : 'You rejected this claim: "$reason"',
              style: AppType.bodySm.copyWith(color: c.muted),
            ),
          },
        ],
      ),
    );
  }

  Future<void> _decide(BuildContext context, {required bool approve}) async {
    final done = await showModalBottomSheet<bool>(
      context: context,
      useSafeArea: true,
      isScrollControlled: true,
      showDragHandle: true,
      builder: (_) => DecisionSheet(claim: claim, approve: approve),
    );
    if (done ?? false) onDecided();
  }
}

// The proof photo lives in a private bucket: a signed link, fetched when the card shows.
class _ProofPhoto extends StatefulWidget {
  const _ProofPhoto({required this.path});

  final String path;

  @override
  State<_ProofPhoto> createState() => _ProofPhotoState();
}

class _ProofPhotoState extends State<_ProofPhoto> {
  late final Future<String> _url = proofUrl(widget.path);

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return FutureBuilder(
      future: _url,
      builder: (context, snap) {
        final url = snap.data;
        if (snap.hasError) return Text("Couldn't load the proof photo.", style: AppType.bodySm.copyWith(color: c.muted));
        return Align(
          alignment: Alignment.centerLeft,
          child: Semantics(
            button: true,
            label: 'Open proof photo from the claimant',
            excludeSemantics: true,
            onTap: url == null ? null : () => showPhotos(context, urls: [url], alt: 'Proof photo from the claimant'),
            child: GestureDetector(
              onTap: url == null ? null : () => showPhotos(context, urls: [url], alt: 'Proof photo from the claimant'),
              child: ClipRRect(
                borderRadius: BorderRadius.circular(AppRadius.md),
                child: Container(
                  width: 120,
                  height: 120,
                  color: c.tint2,
                  child: url == null ? null : Image.network(url, fit: BoxFit.cover, cacheWidth: (120 * MediaQuery.devicePixelRatioOf(context)).round()),
                ),
              ),
            ),
          ),
        );
      },
    );
  }
}

/// Confirms a decision; a rejection can carry a short reason the claimant sees. True when it was saved.
class DecisionSheet extends StatefulWidget {
  const DecisionSheet({super.key, required this.claim, required this.approve});

  final Claim claim;
  final bool approve;

  @override
  State<DecisionSheet> createState() => _DecisionSheetState();
}

class _DecisionSheetState extends State<DecisionSheet> {
  final _reason = TextEditingController();
  String? _error, _formError;
  var _busy = false;

  @override
  void dispose() {
    _reason.dispose();
    super.dispose();
  }

  Future<void> _save() async {
    if (_reason.text.trim().length > 500) {
      setState(() => _error = 'Keep it under 500 characters.');
      HapticFeedback.mediumImpact();
      return;
    }
    setState(() {
      _busy = true;
      _error = _formError = null;
    });
    try {
      await decideClaim(widget.claim.id, approve: widget.approve, reason: _reason.text);
      if (!mounted) return;
      HapticFeedback.lightImpact();
      final messenger = ScaffoldMessenger.of(context);
      Navigator.pop(context, true);
      messenger.showSnackBar(
        SnackBar(
          content: Text(
            widget.approve ? 'Claim approved. We told the claimant.' : 'Claim rejected. The item is open to claims again.',
          ),
        ),
      );
    } catch (_) {
      if (!mounted) return;
      HapticFeedback.mediumImpact();
      setState(() {
        _busy = false;
        _formError = "Couldn't save your decision. Check your connection and try again.";
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final approve = widget.approve;
    return Padding(
      padding: EdgeInsets.only(bottom: MediaQuery.viewInsetsOf(context).bottom),
      child: SingleChildScrollView(
        padding: EdgeInsets.fromLTRB(kGutter, 0, kGutter, 24 + MediaQuery.paddingOf(context).bottom),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 20,
          children: [
            Semantics(
              header: true,
              child: Text(approve ? 'Approve this claim?' : 'Reject this claim?', style: AppType.title.copyWith(color: c.ink)),
            ),
            Text(
              approve
                  ? "We'll tell the claimant, and a private chat opens for the two of you to plan the handover."
                  : "We'll tell the claimant, and the item opens to other claims again.",
              style: AppType.bodyUi.copyWith(color: c.text),
            ),
            if (!approve)
              Field(
                label: 'Reason (optional)',
                controller: _reason,
                maxLines: 3,
                enabled: !_busy,
                help: 'The claimant sees this. Keep it kind and short, like "The sticker doesn\'t match."',
                error: _error,
              ),
            if (_formError case final error?) FormError(error),
            PrimaryButton(
              label: approve ? 'Approve claim' : 'Reject claim',
              busy: _busy,
              busyLabel: 'Saving…',
              onPressed: _save,
            ),
            Center(
              child: TextButton(onPressed: _busy ? null : () => Navigator.pop(context, false), child: const Text('Cancel')),
            ),
          ],
        ),
      ),
    );
  }
}

// One of my claims: the item (when it is still visible) and where the claim stands.
class _MyClaim extends StatelessWidget {
  const _MyClaim({required this.claim});

  final Claim claim;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final item = claim.item;
    final reason = claim.rejectReason ?? '';
    final status = switch (claim.status) {
      ClaimStatus.pending => 'Waiting for the finder to check your proof.',
      ClaimStatus.approved => 'Approved. A private chat is open to plan the handover.',
      ClaimStatus.rejected => reason.isEmpty ? "Not approved." : 'Not approved. The finder said: "$reason"',
    };
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 8,
      children: [
        if (item != null)
          ItemCard(item: item, onTap: () => context.push('/item/${item.id}'))
        else
          Text('A report that has since closed', style: AppType.bodyUiStrong.copyWith(color: c.ink)),
        Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          spacing: 10,
          children: [
            _Chip(_statusWord(claim.status)),
            Expanded(child: Text(status, style: AppType.bodySm.copyWith(color: c.text))),
          ],
        ),
        if (claim.status == ClaimStatus.approved)
          OutlinedButton(onPressed: () => context.push('/chat/${claim.id}'), child: const Text('Open chat')),
      ],
    );
  }
}

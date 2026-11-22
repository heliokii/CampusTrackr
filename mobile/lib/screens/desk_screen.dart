import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/claims.dart';
import '../data/desk.dart';
import '../data/format.dart';
import '../data/places.dart';
import '../theme/tokens.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/item_photo.dart';
import '../widgets/common/note.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/common/proof_photo.dart';
import '../widgets/common/status_chip.dart';
import '../widgets/form/form_error.dart';
import '../widgets/ui/segmented.dart';
import '../widgets/ui/stamp.dart';
import '../widgets/ui/ticket.dart';
import 'dashboard_screen.dart' show DecisionSheet;
import 'desk_intake_screen.dart';

/// `/desk` (A10): the security desk. Log items handed in, check their claims, and release them to their owners.
/// Desk staff only: anyone else is told so, and the database gives them nothing anyway.
class DeskScreen extends StatefulWidget {
  const DeskScreen({super.key, this.load = loadDesk, this.release = releaseItem, this.log = logSurrendered});

  final Future<Desk> Function() load;
  final Future<void> Function(String itemId) release;
  final Future<({String id, int failedPhotos})> Function(Map<String, dynamic> row, List<Uint8List> photos, String shelf) log;

  @override
  State<DeskScreen> createState() => _DeskScreenState();
}

class _DeskScreenState extends State<DeskScreen> {
  late Future<Desk> _data = widget.load();
  var _tab = 0; // On shelf, To release, Released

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

  Future<void> _logItem() async {
    final logged = await Navigator.of(
      context,
      rootNavigator: true,
    ).push<bool>(MaterialPageRoute(builder: (_) => DeskIntakeScreen(log: widget.log)));
    if (logged ?? false) {
      setState(() => _tab = 0);
      _refresh();
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return FutureBuilder(
      future: _data,
      builder: (context, snap) {
        final desk = snap.data;
        final shelved = desk?.items.where((d) => d.status != DeskStatus.released).length;
        return AppScaffold(
          title: 'Security desk',
          kicker: desk == null || !desk.staff
              ? null
              : Ticket(mark: const Icon(LucideIcons.archive), label: 'On the shelves', count: shelved.toString().padLeft(2, '0')),
          onRefresh: _refresh,
          children: [
            if (snap.connectionState != ConnectionState.done)
              Semantics(
                label: 'Loading',
                child: Container(height: 160, decoration: BoxDecoration(color: c.tint2, borderRadius: BorderRadius.circular(AppRadius.lg))),
              )
            else if (desk == null)
              Note(
                title: "Couldn't load the desk.",
                body: 'Check your connection and try again.',
                action: PrimaryButton(label: 'Try again', onPressed: _refresh),
              )
            else if (!desk.staff)
              const Note(
                title: 'This page is for the security desk.',
                body: 'Desk staff log items handed in and release them to their owners here. Ask the campus security office if you should have access.',
              )
            else ...[
              PrimaryButton(label: 'Log a surrendered item', onPressed: _logItem),
              Segmented(labels: const ['On shelf', 'To release', 'Released'], value: _tab, onChanged: (i) => setState(() => _tab = i)),
              ..._list(desk.items.where((d) => d.status == DeskStatus.values[_tab]).toList()),
            ],
          ],
        );
      },
    );
  }

  List<Widget> _list(List<DeskItem> items) {
    if (items.isEmpty) {
      final (title, body) = switch (DeskStatus.values[_tab]) {
        DeskStatus.onShelf => ('Nothing on the shelves.', 'Log items as they are handed in, with the shelf or box they go on.'),
        DeskStatus.toRelease => ('Nothing to release.', 'An item shows up here once its claim is approved and the owner can come by.'),
        DeskStatus.released => ('Nothing released yet.', 'Items handed back to their owners are listed here, with who released them.'),
      };
      return [Note(dashed: true, title: title, body: body)];
    }
    return [for (final d in items) _DeskCard(entry: d, release: widget.release, onChanged: _refresh)];
  }
}

// One item at the desk, as a stacked table row (DESIGN.md tables under 680px): shelf, status, the item and place,
// then the claim to check, the release, or who released it.
class _DeskCard extends StatelessWidget {
  const _DeskCard({required this.entry, required this.release, required this.onChanged});

  final DeskItem entry;
  final Future<void> Function(String itemId) release;
  final VoidCallback onChanged;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final item = entry.item;
    final claim = entry.latest;
    final pending = entry.status == DeskStatus.onShelf && claim?.status == ClaimStatus.pending;
    final place = placeLong(buildingById(item.buildingId), item.floor);
    final status = switch (entry.status) {
      DeskStatus.onShelf => pending ? 'Claim to check' : 'On shelf',
      DeskStatus.toRelease => 'To release',
      DeskStatus.released => 'Released',
    };
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(AppRadius.lg),
        // an ink edge when the desk has something to do
        border: Border.all(color: pending || entry.status == DeskStatus.toRelease ? c.ink : c.line, width: 1.5),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 12,
        children: [
          // wraps under large text
          Wrap(
            alignment: WrapAlignment.spaceBetween,
            crossAxisAlignment: WrapCrossAlignment.center,
            spacing: 10,
            runSpacing: 8,
            children: [Stamp('Shelf ${entry.shelf}', color: c.ink), StatusChip(status)],
          ),
          Semantics(
            button: true,
            label: 'Open ${item.name}, found at $place',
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
                        Stamp('Logged ${relativeTime(entry.loggedAt)}', small: true, color: c.muted),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
          if (claim != null && entry.status != DeskStatus.released && claim.status != ClaimStatus.rejected) ...[
            Stamp('Their proof', small: true, color: c.muted),
            Text(claim.proof, style: AppType.bodyUi.copyWith(color: c.ink)),
            if (claim.proofPath case final path?) ProofPhoto(path: path),
          ],
          if (pending) ...[
            PrimaryButton(label: 'Approve claim', onPressed: () => _decide(context, claim!, approve: true)),
            OutlinedButton(onPressed: () => _decide(context, claim!, approve: false), child: const Text('Reject')),
          ] else if (entry.status == DeskStatus.toRelease)
            OutlinedButton(onPressed: () => _release(context), child: const Text('Release to owner'))
          else if (entry.releasedAt case final at?)
            Text(
              'Released ${formatWhen(at)} ${entry.releasedByMe ? 'by you' : 'by desk staff'}.',
              style: AppType.bodySm.copyWith(color: c.muted),
            ),
        ],
      ),
    );
  }

  Future<void> _decide(BuildContext context, Claim claim, {required bool approve}) async {
    final done = await showModalBottomSheet<bool>(
      context: context,
      useSafeArea: true,
      isScrollControlled: true,
      showDragHandle: true,
      builder: (_) => DecisionSheet(claim: claim, approve: approve),
    );
    if (done ?? false) onChanged();
  }

  Future<void> _release(BuildContext context) async {
    final done = await showModalBottomSheet<bool>(
      context: context,
      useSafeArea: true,
      isScrollControlled: true,
      showDragHandle: true,
      builder: (_) => _ReleaseSheet(entry: entry, release: release),
    );
    if (done ?? false) onChanged();
  }
}

// Confirms the handover at the desk. True once the release is saved.
class _ReleaseSheet extends StatefulWidget {
  const _ReleaseSheet({required this.entry, required this.release});

  final DeskItem entry;
  final Future<void> Function(String itemId) release;

  @override
  State<_ReleaseSheet> createState() => _ReleaseSheetState();
}

class _ReleaseSheetState extends State<_ReleaseSheet> {
  var _busy = false;
  String? _error;

  Future<void> _save() async {
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await widget.release(widget.entry.item.id);
      if (!mounted) return;
      HapticFeedback.lightImpact();
      final messenger = ScaffoldMessenger.of(context);
      Navigator.pop(context, true);
      messenger.showSnackBar(const SnackBar(content: Text('Released. This report is now closed.')));
    } catch (_) {
      if (!mounted) return;
      HapticFeedback.mediumImpact();
      setState(() {
        _busy = false;
        _error = "Couldn't save the release. Check your connection and try again.";
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return SingleChildScrollView(
      padding: EdgeInsets.fromLTRB(kGutter, 0, kGutter, 24 + MediaQuery.paddingOf(context).bottom),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 20,
        children: [
          Semantics(header: true, child: Text('Release ${widget.entry.item.name}?', style: AppType.title.copyWith(color: c.ink))),
          Text(
            'Before you hand it over, ask them to describe a detail from their proof, and check it matches. '
            'The release is recorded under your account, and the report closes.',
            style: AppType.bodyUi.copyWith(color: c.text),
          ),
          if (_error case final error?) FormError(error),
          PrimaryButton(label: 'Release item', busy: _busy, busyLabel: 'Saving…', onPressed: _save),
          Center(child: TextButton(onPressed: _busy ? null : () => Navigator.pop(context, false), child: const Text('Cancel'))),
        ],
      ),
    );
  }
}

import 'dart:async';
import 'dart:typed_data';

import 'package:flutter/scheduler.dart';
import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/items.dart';
import '../data/offline.dart';
import '../data/places.dart';
import '../data/search.dart';
import '../data/semantic.dart';
import '../data/supabase.dart';
import '../theme/tokens.dart';
import '../widgets/common/account_button.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/auth_scope.dart';
import '../widgets/common/choice_sheet.dart';
import '../widgets/common/demo_notice.dart';
import '../widgets/common/item_card.dart';
import '../widgets/common/note.dart';
import '../widgets/common/notification_bell.dart';
import '../widgets/common/pill_chip.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/form/search_field.dart';
import '../widgets/ui/floor_picker.dart';
import '../widgets/ui/offline_banner.dart';
import '../widgets/ui/segmented.dart';
import '../widgets/ui/ticket.dart';
import 'report_screen.dart';

/// `/` and `/browse`: find my item fast. Search and filters run on the device over the open reports.
/// Opening a report pushes it, so this screen stays mounted and keeps its search and filters.
class BrowseScreen extends StatefulWidget {
  const BrowseScreen({super.key, this.building, this.floor});

  /// A building id and floor from a link (the map's "View items here"); unknown ones are ignored.
  final String? building, floor;

  @override
  State<BrowseScreen> createState() => _BrowseScreenState();
}

class _BrowseScreenState extends State<BrowseScreen> {
  late Future<List<Item>> _items = listItems();
  final _query = TextEditingController();
  var _kind = 0; // All, Found, Lost
  String? _category, _building;
  int? _floor;

  bool? get _lost => switch (_kind) {
    1 => false,
    2 => true,
    _ => null,
  };

  bool get _filtered => _query.text.trim().isNotEmpty || _kind != 0 || _category != null || _building != null;

  // the query's vector (A8), and the query it belongs to: a vector for older words is never used
  Float32List? _meaning;
  var _meant = '';
  Timer? _typing;

  @override
  void initState() {
    super.initState();
    _applyPlace();
    offline.addListener(_onOffline);
    if (semanticOn) {
      semantic.addListener(_onSemantic);
      // the model loads once the screen is up and the phone is idle, never on the start-up path
      WidgetsBinding.instance.addPostFrameCallback((_) => SchedulerBinding.instance.scheduleTask(semantic.warmUp, Priority.idle));
    }
  }

  // new vectors (the model finished, or read more reports) can change the results
  void _onSemantic() {
    if (!mounted) return;
    setState(() {});
    if (_meant != _query.text.trim()) _queueMeaning();
  }

  // the banner comes and goes; back online, the fresh reports (just loaded) replace the saved ones
  void _onOffline() {
    if (!mounted) return;
    setState(() {
      if (!offline.value) _items = listItems();
    });
    if (!offline.value && semanticOn) _items.then(semantic.index, onError: (Object _) {});
  }

  // a short pause after typing, so the model reads the query once, not on every letter
  void _queueMeaning() {
    if (!semanticOn || !semantic.ready) return;
    _typing?.cancel();
    _typing = Timer(const Duration(milliseconds: 250), () async {
      final q = _query.text.trim();
      final vector = await semantic.embedQuery(q);
      if (!mounted || q != _query.text.trim()) return;
      setState(() {
        _meaning = vector;
        _meant = q;
      });
    });
  }

  @override
  void didUpdateWidget(BrowseScreen old) {
    super.didUpdateWidget(old);
    if (old.building != widget.building || old.floor != widget.floor) _applyPlace();
  }

  // the place filters from a link; the other filters stay as they were
  void _applyPlace() {
    final b = buildingById(widget.building);
    if (b == null) return;
    final floor = int.tryParse(widget.floor ?? '');
    _building = b.id;
    _floor = floor != null && floor >= 1 && floor <= b.levels ? floor : null;
  }

  @override
  void dispose() {
    offline.removeListener(_onOffline);
    if (semanticOn) semantic.removeListener(_onSemantic);
    _typing?.cancel();
    _query.dispose();
    super.dispose();
  }

  Future<void> _refresh() async {
    final next = listItems(refresh: true);
    setState(() {
      _items = next;
    });
    try {
      final items = await next;
      // new and edited reports get their vectors (does nothing until the model is ready)
      if (semanticOn) semantic.index(items);
    } catch (_) {
      // the error state below says what happened; the spinner just stops
    }
  }

  void _clear() => setState(() {
    _query.clear();
    _kind = 0;
    _category = _building = _floor = null;
  });

  Future<void> _pickCategory() async {
    final id = await showChoiceSheet(
      context,
      title: 'Category',
      selected: _category ?? '',
      options: [('', 'All categories'), for (final c in categories) (c.id, c.label)],
    );
    if (id != null) setState(() => _category = id.isEmpty ? null : id);
  }

  Future<void> _pickBuilding() async {
    final id = await showChoiceSheet(
      context,
      title: 'Building',
      selected: _building ?? '',
      options: [('', 'All buildings'), for (final b in buildings) (b.id, b.label)],
    );
    if (id == null) return;
    setState(() {
      _building = id.isEmpty ? null : id;
      _floor = null; // floors belong to one building
    });
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return FutureBuilder(
      future: _items,
      builder: (context, snap) {
        final items = snap.data;
        final building = buildingById(_building);
        // floor counts ignore the floor filter, so every floor shows what it holds
        final onBuilding = items == null
            ? const <Hit>[]
            : searchItems(
                items,
                q: _query.text,
                lost: _lost,
                category: _category,
                building: _building,
                meaning: _meant == _query.text.trim() ? _meaning : null,
                vectors: semantic.vectors,
              );
        final hits = _floor == null
            ? onBuilding
            : [
                for (final h in onBuilding)
                  if (h.item.floor == _floor) h,
              ];
        final loading = snap.connectionState != ConnectionState.done;
        final results = [
          if (loading)
            SliverList.separated(
              itemCount: 4,
              separatorBuilder: (_, _) => const SizedBox(height: 12),
              itemBuilder: (_, i) => i == 0 ? Semantics(label: 'Loading reports', child: const _Skeleton()) : const _Skeleton(),
            )
          else if (snap.hasError)
            SliverToBoxAdapter(
              child: Note(
                title: "Couldn't load reports.",
                body: 'Check your connection and try again.',
                action: PrimaryButton(label: 'Try again', onPressed: _refresh),
              ),
            )
          else if (hits.isEmpty)
            SliverToBoxAdapter(
              child: Note(
                dashed: true,
                title: _filtered || _floor != null ? 'Nothing matches yet.' : 'No open reports yet.',
                body: !(_filtered || _floor != null)
                    ? 'New reports come in all day.'
                    : _lost == true
                    ? 'Try other words, or report it found so the owner can find it.'
                    : 'Try other words, or report it lost so the finder can find you.',
                // someone browsing lost reports is holding something; everyone else is missing something
                action: PrimaryButton(
                  label: _lost == true ? 'Report it found' : 'Report it lost',
                  onPressed: () => openReport(context, lost: _lost != true, name: _query.text),
                ),
              ),
            )
          else
            SliverList.separated(
              itemCount: hits.length,
              separatorBuilder: (_, _) => const SizedBox(height: 12),
              itemBuilder: (context, i) =>
                  ItemCard(item: hits[i].item, matched: hits[i].matched, kind: hits[i].kind, onTap: () => context.push('/item/${hits[i].item.id}')),
            ),
          SliverToBoxAdapter(
            child: Padding(
              padding: const EdgeInsets.only(top: 24),
              child: Text(
                'Pilot: BatStateU Alangilan · Building data © OpenStreetMap contributors (ODbL)',
                style: AppType.bodySm.copyWith(color: c.muted),
              ),
            ),
          ),
        ];
        return AppScaffold(
          root: true,
          title: 'Lost and found',
          kicker: Ticket(
            mark: const Icon(LucideIcons.search),
            label: 'Open reports · Alangilan',
            count: items == null ? '—' : items.length.toString().padLeft(2, '0'),
          ),
          actions: [if (AuthScope.of(context).signedIn) const NotificationBell(), const AccountButton()],
          banner: offline.value ? OfflineBanner(offlineText(itemsLoadedAt)) : null,
          onRefresh: _refresh,
          slivers: results,
          children: [
            if (isDemo) const DemoNotice('These are made-up sample reports, so you can try search and filters.'),
            SearchField(
              controller: _query,
              onChanged: (_) {
                setState(() {});
                _queueMeaning();
              },
            ),
            Segmented(labels: const ['All', 'Found', 'Lost'], value: _kind, onChanged: (i) => setState(() => _kind = i)),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                PillChip(
                  label: _category == null ? 'Category' : categoryLabel(_category),
                  selected: _category != null,
                  menu: true,
                  onTap: _pickCategory,
                ),
                PillChip(label: building?.label ?? 'Building', selected: building != null, menu: true, onTap: _pickBuilding),
              ],
            ),
            if (building != null && building.levels > 1)
              FloorPicker(
                levels: building.levels,
                value: _floor,
                label: 'Floor in ${building.name}',
                counts: {for (final h in onBuilding) h.item.floor: onBuilding.where((o) => o.item.floor == h.item.floor).length},
                onChanged: (f) => setState(() => _floor = f),
              ),
            if (snap.hasData)
              Row(
                children: [
                  Expanded(
                    child: Semantics(
                      liveRegion: true,
                      child: Text(
                        '${hits.length} ${hits.length == 1 ? 'report' : 'reports'}',
                        style: AppType.bodyUiStrong.copyWith(color: c.ink),
                      ),
                    ),
                  ),
                  if (_filtered || _floor != null) TextButton(onPressed: _clear, child: const Text('Clear filters')),
                ],
              ),
          ],
        );
      },
    );
  }
}

// A card-shaped block in deep tint while reports load. Static, so there is nothing to switch off for reduced motion.
class _Skeleton extends StatelessWidget {
  const _Skeleton();

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    Widget bar(double width) => Container(
      width: width,
      height: 14,
      decoration: BoxDecoration(color: c.tint2, borderRadius: BorderRadius.circular(AppRadius.xs)),
    );
    return ExcludeSemantics(
      child: Container(
        padding: const EdgeInsets.all(12),
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(AppRadius.lg),
          border: Border.all(color: c.line, width: 1.5),
        ),
        child: Row(
          spacing: 14,
          children: [
            Container(
              width: 88,
              height: 88,
              decoration: BoxDecoration(color: c.tint2, borderRadius: BorderRadius.circular(AppRadius.md)),
            ),
            Column(crossAxisAlignment: CrossAxisAlignment.start, spacing: 10, children: [bar(56), bar(150), bar(100)]),
          ],
        ),
      ),
    );
  }
}

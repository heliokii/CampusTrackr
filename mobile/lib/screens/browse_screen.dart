import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/items.dart';
import '../data/places.dart';
import '../data/search.dart';
import '../data/supabase.dart';
import '../theme/tokens.dart';
import '../widgets/common/account_button.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/choice_sheet.dart';
import '../widgets/common/demo_notice.dart';
import '../widgets/common/item_card.dart';
import '../widgets/common/pill_chip.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/form/search_field.dart';
import '../widgets/ui/dashed.dart';
import '../widgets/ui/floor_picker.dart';
import '../widgets/ui/segmented.dart';
import '../widgets/ui/ticket.dart';
import 'report_screen.dart';

/// `/` and `/browse`: find my item fast. Search and filters run on the device over the open reports.
/// Opening a report pushes it, so this screen stays mounted and keeps its search and filters.
class BrowseScreen extends StatefulWidget {
  const BrowseScreen({super.key});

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

  @override
  void dispose() {
    _query.dispose();
    super.dispose();
  }

  Future<void> _refresh() async {
    final next = listItems(refresh: true);
    setState(() {
      _items = next;
    });
    try {
      await next;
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
            : searchItems(items, q: _query.text, lost: _lost, category: _category, building: _building);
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
              child: _Note(
                title: "Couldn't load reports.",
                body: 'Check your connection and try again.',
                action: PrimaryButton(label: 'Try again', onPressed: _refresh),
              ),
            )
          else if (hits.isEmpty)
            SliverToBoxAdapter(
              child: _Note(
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
                  ItemCard(item: hits[i].item, matched: hits[i].matched, onTap: () => context.push('/item/${hits[i].item.id}')),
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
          actions: const [AccountButton()],
          onRefresh: _refresh,
          slivers: results,
          children: [
            if (isDemo) const DemoNotice('These are made-up sample reports, so you can try search and filters.'),
            SearchField(controller: _query, onChanged: (_) => setState(() {})),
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

// Empty and error states: one sentence, one next step. Dashed when nothing is there yet.
class _Note extends StatelessWidget {
  const _Note({required this.title, required this.body, this.action, this.dashed = false});

  final String title, body;
  final Widget? action;
  final bool dashed;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final box = Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.lg)),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 8,
        children: [
          Text(title, style: AppType.title.copyWith(fontSize: 18, color: c.ink)),
          Text(body, style: AppType.bodyUi.copyWith(color: c.text)),
          if (action != null) Padding(padding: const EdgeInsets.only(top: 8), child: action),
        ],
      ),
    );
    return dashed
        ? CustomPaint(
            foregroundPainter: DashedEdge(color: c.ink, radius: AppRadius.lg),
            child: box,
          )
        : box;
  }
}

import 'dart:convert';
import 'dart:math' show Point;

import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:maplibre_gl/maplibre_gl.dart';
import 'package:material_ui/material_ui.dart';

import '../data/campus_map.dart';
import '../data/format.dart';
import '../data/items.dart';
import '../data/places.dart';
import '../theme/tokens.dart';
import '../widgets/common/press_scale.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/ui/floor_picker.dart';
import '../widgets/ui/stamp.dart';
import 'report_screen.dart';

/// A building and floor picked on the map.
typedef Place = ({String buildingId, int floor});

/// Opens the map as a picker (the report wizard's "Pick on the map"). Null when nothing was picked.
Future<Place?> pickPlace(BuildContext context) =>
    Navigator.of(context, rootNavigator: true).push<Place>(MaterialPageRoute(builder: (_) => const MapScreen(pick: true)));

/// `/map` (proposed): the 3D campus with every floor as a slab, and the building list as the way in for everyone,
/// screen reader users included (the map itself is a picture for them). Pick a building, then a floor, then
/// see what was found there or report there.
class MapScreen extends StatefulWidget {
  const MapScreen({super.key, this.pick = false, this.showMap = true, this.loadItems = listItems, this.load = loadCampus});

  /// The report wizard's picker: the action is **Use this place**, which pops a [Place].
  final bool pick;

  /// Off in widget tests, where platform views don't draw; the panel works the same without it.
  final bool showMap;

  // where the data comes from (tests pass stand-ins)
  final Future<List<Item>> Function() loadItems;
  final Future<Campus> Function() load;

  @override
  State<MapScreen> createState() => _MapScreenState();
}

class _MapScreenState extends State<MapScreen> {
  late final Future<Campus> _campus = widget.load();
  Campus? _loaded;
  var _counts = const <String, Map<int, int>>{};
  String? _selected;
  int? _floor;
  MapLibreMapController? _map;
  var _styled = false;

  @override
  void initState() {
    super.initState();
    _campus.then((c) => _loaded = c, onError: (Object _) {});
    // the counts tint the map and fill the panel; without them the map still works
    widget.loadItems().then(
      (items) {
        if (!mounted) return;
        setState(() => _counts = openCounts(items));
        _redraw();
      },
      onError: (Object e) => debugPrint('map counts: $e'),
    );
  }

  void _redraw() {
    final map = _map, campus = _loaded;
    if (map == null || campus == null || !_styled) return;
    map.setGeoJsonSource('floors', floorSlabs(campus, selected: _selected, floor: _floor, counts: _counts));
  }

  void _select(String? id, {int? floor, bool fly = false}) {
    HapticFeedback.selectionClick();
    setState(() {
      _selected = id;
      _floor = floor;
    });
    _redraw();
    final center = id == null ? null : _loaded?.center(id);
    final map = _map;
    if (fly && center != null && map != null) {
      final update = CameraUpdate.newLatLngZoom(LatLng(center.$1, center.$2), 18.2);
      final duration = AppMotion.of(context, const Duration(milliseconds: 900));
      duration == Duration.zero ? map.moveCamera(update) : map.animateCamera(update, duration: duration);
    }
  }

  Future<void> _onTap(Point<double> point, LatLng _) async {
    final hits = await _map?.queryRenderedFeatures(point, ['floors'], null) ?? const [];
    if (!mounted) return;
    final props = hits.isEmpty ? null : (hits.first as Map)['properties'] as Map?;
    if (props == null) {
      _select(null);
    } else {
      _select(props['bid'] as String, floor: (props['floor'] as num).toInt());
    }
  }

  // Sources and layers go in once the inline style is ready; the style itself is only a background, so the map
  // needs no tile server and works offline.
  Future<void> _onStyleLoaded(_MapLook look, double bottomInset) async {
    final map = _map, campus = _loaded;
    if (map == null || campus == null) return;
    await map.addGeoJsonSource('campus', campus.outline);
    await map.addGeoJsonSource('roads', campus.roads);
    await map.addGeoJsonSource('floors', floorSlabs(campus, selected: _selected, floor: _floor, counts: _counts));
    await map.addFillLayer('campus', 'campus-fill', FillLayerProperties(fillColor: look.site, fillOpacity: .9), enableInteraction: false);
    await map.addLineLayer(
      'campus',
      'campus-line',
      LineLayerProperties(lineColor: look.edge, lineWidth: 1.5, lineDasharray: const ['literal', [3, 2]]),
      enableInteraction: false,
    );
    await map.addLineLayer(
      'roads',
      'roads',
      LineLayerProperties(
        lineColor: look.road,
        lineCap: 'round',
        lineJoin: 'round',
        lineWidth: const ['interpolate', ['linear'], ['zoom'], 16, 2, 19, 9],
      ),
      enableInteraction: false,
    );
    await map.addFillExtrusionLayer(
      'floors',
      'floors',
      const FillExtrusionLayerProperties(
        fillExtrusionColor: ['to-color', ['get', 'color']],
        fillExtrusionBase: ['get', 'base'],
        fillExtrusionHeight: ['get', 'top'],
        fillExtrusionOpacity: .96,
      ),
    );
    _styled = true;
    final b = campus.bounds;
    await map.moveCamera(
      CameraUpdate.newLatLngBounds(
        LatLngBounds(southwest: LatLng(b.sw.$1, b.sw.$2), northeast: LatLng(b.ne.$1, b.ne.$2)),
        left: 24,
        top: 72,
        right: 24,
        bottom: bottomInset,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final dark = Theme.of(context).brightness == Brightness.dark;
    final top = MediaQuery.paddingOf(context).top;
    final look = _MapLook.of(c, dark: dark);
    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: dark ? SystemUiOverlayStyle.light : SystemUiOverlayStyle.dark,
      child: Scaffold(
        backgroundColor: dark ? c.page : mapGround,
        body: Stack(
          children: [
            if (widget.showMap)
              Positioned.fill(
                child: FutureBuilder(
                  future: _campus,
                  builder: (context, snap) {
                    final campus = snap.data;
                    if (campus == null) return const SizedBox.expand();
                    final b = campus.bounds;
                    final bottomInset = MediaQuery.sizeOf(context).height * .42;
                    // a picture for screen readers: the panel below does everything the map does
                    return ExcludeSemantics(
                      child: MapLibreMap(
                        key: ValueKey(dark), // a new style for the other theme
                        styleString: look.style,
                        initialCameraPosition: CameraPosition(
                          target: LatLng((b.sw.$1 + b.ne.$1) / 2, (b.sw.$2 + b.ne.$2) / 2),
                          zoom: 16.8,
                          tilt: 55,
                          bearing: -30,
                        ),
                        attributionEnabled: false, // the OpenStreetMap credit is drawn below, always visible
                        compassEnabled: false,
                        onMapCreated: (map) {
                          _map = map;
                          _styled = false;
                        },
                        onStyleLoadedCallback: () => _onStyleLoaded(look, bottomInset),
                        onMapClick: _onTap,
                      ),
                    );
                  },
                ),
              ),
            Positioned(
              top: top + 8,
              left: widget.pick ? 64 : 12, // clear of the back button
              right: 12,
              child: Align(
                alignment: AlignmentDirectional.centerEnd,
                child: Container(
                  padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                  decoration: BoxDecoration(color: c.page, borderRadius: BorderRadius.circular(AppRadius.sm)),
                  child: Text('© OpenStreetMap contributors (ODbL)', style: AppType.bodySm.copyWith(fontSize: 12, color: c.muted)),
                ),
              ),
            ),
            if (widget.pick)
              Positioned(
                top: top + 4,
                left: 8,
                child: IconButton(
                  tooltip: 'Back',
                  style: IconButton.styleFrom(minimumSize: const Size(48, 48), backgroundColor: c.page, side: BorderSide(color: c.ink, width: 1.5)),
                  onPressed: () => Navigator.pop(context),
                  icon: Icon(Theme.of(context).platform == TargetPlatform.iOS ? LucideIcons.chevronLeft : LucideIcons.arrowLeft, size: 24, color: c.ink),
                ),
              ),
            // without the map behind it, the panel is all there is, so it fills the screen
            DraggableScrollableSheet(
              initialChildSize: widget.showMap ? .42 : 1,
              minChildSize: .16,
              maxChildSize: widget.showMap ? .92 : 1,
              snap: widget.showMap,
              snapSizes: widget.showMap ? const [.42] : null,
              builder: (context, scroll) => DecoratedBox(
                decoration: BoxDecoration(
                  color: c.page,
                  borderRadius: const BorderRadius.vertical(top: Radius.circular(AppRadius.xxl)),
                  border: Border(top: BorderSide(color: c.ink, width: 1.5)),
                ),
                child: ListView(
                  key: ValueKey(_selected), // a new building starts at the top of the panel
                  controller: scroll,
                  padding: EdgeInsets.fromLTRB(kGutter, 8, kGutter, 24 + MediaQuery.paddingOf(context).bottom),
                  children: [
                    Center(
                      child: Container(
                        width: 32,
                        height: 4,
                        margin: const EdgeInsets.only(bottom: 16),
                        decoration: BoxDecoration(color: c.muted, borderRadius: BorderRadius.circular(2)),
                      ),
                    ),
                    ...switch (buildingById(_selected)) {
                      final b? => _detail(c, b),
                      _ => _list(c),
                    },
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  List<Widget> _list(AppColors c) => [
    Stamp('${buildings.length} buildings · BatStateU Alangilan', color: c.muted),
    const SizedBox(height: 4),
    Semantics(
      header: true,
      child: Text(widget.pick ? 'Where was it?' : 'Campus map', style: AppType.pageTitle.copyWith(color: c.ink)),
    ),
    const SizedBox(height: 4),
    Text(
      widget.pick ? 'Pick the building, then the floor.' : 'Pick a building to see its floors and what was found there.',
      style: AppType.bodyUi.copyWith(color: c.text),
    ),
    const SizedBox(height: 12),
    for (final b in buildings)
      _BuildingRow(building: b, open: totalOf(_counts[b.id]), current: b.id == _selected, onTap: () => _select(b.id, fly: true)),
  ];

  List<Widget> _detail(AppColors c, Building b) {
    final floors = _counts[b.id] ?? const <int, int>{};
    final floor = _floor;
    final total = totalOf(floors);
    final onFloor = floor == null ? 0 : floors[floor] ?? 0;
    String reports(int n) => n == 1 ? '1 open report' : '$n open reports';
    final count = floor != null && b.levels > 1
        ? (onFloor == 0 ? 'Nothing found on the ${ordinal(floor)} floor yet.' : '${reports(onFloor)} on the ${ordinal(floor)} floor.')
        : (total == 0 ? 'No open reports in this building yet.' : '${reports(total)} in this building.');
    // one-floor buildings need no pick
    final place = b.levels == 1 ? 1 : floor;
    return [
      Align(
        alignment: AlignmentDirectional.centerStart,
        child: TextButton.icon(
          onPressed: () => _select(null),
          icon: Icon(LucideIcons.chevronLeft, size: 18, color: c.ink),
          label: const Text('All buildings'),
        ),
      ),
      Stamp(b.abbr.isNotEmpty ? b.abbr : (b.named ? 'Building' : 'Name not confirmed yet'), color: c.accentInk),
      const SizedBox(height: 4),
      Semantics(header: true, child: Text(b.name, style: AppType.pageTitle.copyWith(color: c.ink))),
      const SizedBox(height: 8),
      Text(
        b.levels == 1
            ? 'One floor.'
            : floor == null
            ? '${b.levels} floors. Pick one to see it from above.'
            : '${ordinal(floor)} floor of ${b.levels}.',
        style: AppType.bodyUi.copyWith(color: c.text),
      ),
      Text(count, style: AppType.bodyUiStrong.copyWith(color: c.ink)),
      if (b.levels > 1) ...[
        const SizedBox(height: 16),
        FloorPicker(levels: b.levels, value: floor, counts: floors, label: 'Floor in ${b.name}', allowAll: !widget.pick, onChanged: (f) => _select(b.id, floor: f)),
      ],
      const SizedBox(height: 20),
      if (widget.pick) ...[
        PrimaryButton(
          label: 'Use this place',
          onPressed: place == null ? null : () => Navigator.pop<Place>(context, (buildingId: b.id, floor: place)),
        ),
        if (place == null) ...[
          const SizedBox(height: 8),
          Text('Pick a floor first.', style: AppType.bodySm.copyWith(color: c.muted)),
        ],
      ] else ...[
        PrimaryButton(
          label: 'View items here',
          onPressed: () => context.go(Uri(path: '/browse', queryParameters: {'building': b.id, 'floor': ?floor?.toString()}).toString()),
        ),
        const SizedBox(height: 12),
        PressScale(
          child: OutlinedButton(onPressed: () => openReport(context, building: b.id, floor: place), child: const Text('Report here')),
        ),
      ],
      const SizedBox(height: 16),
      Text('Building data © OpenStreetMap contributors (ODbL). Heights are approximate.', style: AppType.bodySm.copyWith(color: c.muted)),
    ];
  }
}

// The map's colors for this theme: DESIGN.md map ground and roads in light; the dark theme's page, tint and
// line in dark (proposed). Building pastels stay the same in both.
class _MapLook {
  const _MapLook({required this.ground, required this.site, required this.edge, required this.road});

  final String ground, site, edge, road;

  factory _MapLook.of(AppColors c, {required bool dark}) => _MapLook(
    ground: hex(dark ? c.page : mapGround),
    site: hex(dark ? c.tint : c.page),
    edge: hex(c.ink),
    road: hex(dark ? c.line : mapRoad),
  );

  String get style => jsonEncode({
    'version': 8,
    'sources': <String, dynamic>{},
    'layers': [
      {
        'id': 'ground',
        'type': 'background',
        'paint': {'background-color': ground},
      },
    ],
  });
}

// One building in the list: its name, its floors as pips, and its open reports. The current one gets the tint
// and the orange bar (DESIGN.md list rows).
class _BuildingRow extends StatelessWidget {
  const _BuildingRow({required this.building, required this.open, required this.current, required this.onTap});

  final Building building;
  final int open;
  final bool current;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final b = building;
    final floors = b.levels == 1 ? '1 floor' : '${b.levels} floors';
    final reports = open == 0 ? 'no open reports' : (open == 1 ? '1 open report' : '$open open reports');
    return Semantics(
      button: true,
      selected: current,
      label: '${b.label}. $floors, $reports',
      excludeSemantics: true,
      onTap: onTap,
      child: InkWell(
        onTap: onTap,
        highlightColor: c.tint,
        borderRadius: BorderRadius.circular(AppRadius.md),
        child: Container(
          constraints: const BoxConstraints(minHeight: 56),
          padding: const EdgeInsets.fromLTRB(12, 8, 12, 8),
          decoration: BoxDecoration(
            color: current ? c.tint : null,
            borderRadius: BorderRadius.circular(AppRadius.md),
            border: current ? Border(left: BorderSide(color: c.accent, width: 3)) : null,
          ),
          child: Row(
            spacing: 12,
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  spacing: 2,
                  children: [
                    Text(b.name, style: AppType.bodyUiStrong.copyWith(color: c.ink)),
                    Text(
                      b.abbr.isNotEmpty ? b.abbr : (b.named ? floors : 'Name not confirmed yet'),
                      style: AppType.bodySm.copyWith(color: c.muted),
                    ),
                  ],
                ),
              ),
              // one pip per floor, lowest at the bottom like the slabs
              Column(
                mainAxisSize: MainAxisSize.min,
                spacing: 2,
                children: [
                  for (var f = 0; f < b.levels; f++)
                    Container(width: 12, height: 4, decoration: BoxDecoration(border: Border.all(color: c.ink), borderRadius: BorderRadius.circular(1))),
                ],
              ),
              SizedBox(
                width: 40,
                child: Stamp(open.toString().padLeft(2, '0'), color: open == 0 ? c.muted : c.ink),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

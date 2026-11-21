// The 3D campus map's data (A7), ported from the proposal's H.2 map: the campus outline, the roads, and one
// extruded slab per floor of every building, from the bundled OpenStreetMap GeoJSON. Map colors are data colors
// and live here, not in tokens.dart (CLAUDE.md, section 5).
import 'dart:convert';
import 'dart:math' as math;

import 'package:flutter/services.dart' show rootBundle;
import 'package:material_ui/material_ui.dart';

import 'items.dart';

/// DESIGN.md map colors. The picked floor is Found-Tag Orange.
const mapGround = Color(0xFFEEF2F7), mapRoad = Color(0xFFC9D2DE), mapSelected = Color(0xFFFFB59A), mapPicked = Color(0xFFFF5B1F);

// building pastels, alternating by floor so floors read apart
const _pastels = [
  (Color(0xFFC9D6E8), Color(0xFFB7C7DE)),
  (Color(0xFFD7CFE6), Color(0xFFC7BDDB)),
  (Color(0xFFCDE3D6), Color(0xFFBAD6C5)),
  (Color(0xFFE6DACA), Color(0xFFDACBB6)),
  (Color(0xFFE4CDD5), Color(0xFFD8BAC5)),
  (Color(0xFFD0E1E6), Color(0xFFBCD3DA)),
];

/// Metres of air between floor slabs, so floors read apart.
const _gap = 0.6;

/// "#RRGGBB" for map styles.
String hex(Color c) => '#${(c.toARGB32() & 0xFFFFFF).toRadixString(16).padLeft(6, '0').toUpperCase()}';

class Campus {
  const Campus({required this.outline, required this.roads, required this.buildings});

  /// The campus boundary, a GeoJSON Feature.
  final Map<String, dynamic> outline;

  /// The service roads, a FeatureCollection.
  final Map<String, dynamic> roads;

  /// Building Features in file order (which sets their pastel).
  final List<Map<String, dynamic>> buildings;

  /// South-west and north-east corners of the campus, as (lat, lng).
  ({(double, double) sw, (double, double) ne}) get bounds {
    final ring = ((outline['geometry'] as Map)['coordinates'] as List).first as List;
    final lngs = [for (final p in ring) ((p as List)[0] as num).toDouble()];
    final lats = [for (final p in ring) ((p as List)[1] as num).toDouble()];
    return (sw: (lats.reduce(math.min), lngs.reduce(math.min)), ne: (lats.reduce(math.max), lngs.reduce(math.max)));
  }

  /// Where to fly for a building, as (lat, lng).
  (double, double)? center(String buildingId) {
    final b = buildings.where((f) => f['properties']['id'] == buildingId).firstOrNull;
    final c = b?['properties']['center'] as List?;
    return c == null ? null : ((c[1] as num).toDouble(), (c[0] as num).toDouble());
  }
}

Campus parseCampus(String geojson) {
  final features = ((jsonDecode(geojson) as Map<String, dynamic>)['features'] as List).cast<Map<String, dynamic>>();
  List<Map<String, dynamic>> kind(String k) => [for (final f in features) if (f['properties']['kind'] == k) f];
  return Campus(
    outline: kind('campus').first,
    roads: {'type': 'FeatureCollection', 'features': kind('road')},
    buildings: kind('building'),
  );
}

/// Read when the map screen opens, never on the start-up path.
Future<Campus> loadCampus() async => parseCampus(await rootBundle.loadString('assets/data/batstateu-alangilan.geojson'));

/// Open reports per building and floor (the hotspot data, and the counts beside each floor).
Map<String, Map<int, int>> openCounts(Iterable<Item> items) {
  final out = <String, Map<int, int>>{};
  for (final item in items.where((i) => i.open)) {
    final floors = out.putIfAbsent(item.buildingId, () => {});
    floors[item.floor] = (floors[item.floor] ?? 0) + 1;
  }
  return out;
}

int totalOf(Map<int, int>? floors) => floors?.values.fold<int>(0, (a, b) => a + b) ?? 0;

/// One slab per floor of every building, with its color in `color`, `base` and `top` in metres, and the ids
/// `bid` and `floor` for taps. The picked floor is orange and the rest of the picked building light orange;
/// floors above the picked one are left out, so it can be seen from above. Elsewhere the top floor warms toward
/// the selected color as the building's open reports rise (hotspot; the panel says the count in words).
Map<String, dynamic> floorSlabs(Campus campus, {String? selected, int? floor, Map<String, Map<int, int>> counts = const {}}) {
  final most = counts.values.map(totalOf).fold<int>(0, math.max);
  final features = <Map<String, dynamic>>[];
  for (final (i, b) in campus.buildings.indexed) {
    final p = b['properties'] as Map<String, dynamic>;
    final id = p['id'] as String;
    final levels = p['levels'] as int;
    final height = (p['floor_h'] as num).toDouble();
    final (odd, even) = _pastels[i % _pastels.length];
    for (var f = 1; f <= levels; f++) {
      if (id == selected && floor != null && f > floor) continue;
      final pastel = f.isOdd ? odd : even;
      final Color color;
      if (id == selected) {
        color = f == floor ? mapPicked : mapSelected;
      } else if (f == levels && most > 0) {
        // capped short of the selected color, so a hotspot never reads as a selection
        color = Color.lerp(pastel, mapSelected, .7 * totalOf(counts[id]) / most)!;
      } else {
        color = pastel;
      }
      features.add({
        'type': 'Feature',
        'id': '$id-$f',
        'geometry': b['geometry'],
        'properties': {'bid': id, 'floor': f, 'base': (f - 1) * height, 'top': f * height - (levels > 1 ? _gap : 0), 'color': hex(color)},
      });
    }
  }
  return {'type': 'FeatureCollection', 'features': features};
}

import 'dart:convert';

import 'package:flutter/services.dart' show rootBundle;

/// A campus building from the GeoJSON. Location is always (building, floor).
class Building {
  const Building({required this.id, required this.name, required this.abbr, required this.levels, required this.named});

  final String id, name, abbr;
  final int levels;

  /// False while the campus hasn't confirmed the name ("Building 07").
  final bool named;

  /// "CICS Building (CICS)" in lists; buildings without an abbreviation show the name alone.
  String get label => abbr.isEmpty ? name : '$name ($abbr)';
}

class Category {
  const Category(this.id, this.label);

  final String id, label;
}

/// Buildings in list order: named ones first, then by name ("Building 01" to "Building 12" are zero-padded).
List<Building> parseBuildings(String geojson) {
  final features = (jsonDecode(geojson) as Map<String, dynamic>)['features'] as List<dynamic>;
  final list = [
    for (final f in features.cast<Map<String, dynamic>>())
      if (f['properties']['kind'] == 'building')
        Building(
          id: f['properties']['id'] as String,
          name: (f['properties']['name'] as String).replaceAll(' (name needed)', ''),
          abbr: f['properties']['abbr'] as String? ?? '',
          levels: f['properties']['levels'] as int,
          named: f['properties']['name_verified'] == true,
        ),
  ];
  list.sort((a, b) => a.named != b.named ? (a.named ? -1 : 1) : a.name.toLowerCase().compareTo(b.name.toLowerCase()));
  return list;
}

List<Category> parseCategories(String json) => [
  for (final c in (jsonDecode(json) as List<dynamic>).cast<Map<String, dynamic>>())
    Category(c['id'] as String, c['label'] as String),
];

/// Filled by [loadPlaces] before the first frame. Empty until then.
var buildings = const <Building>[];
var categories = const <Category>[];

/// Reads the bundled campus map and category list (a few KB, so it stays on the start-up path).
Future<void> loadPlaces() async {
  buildings = parseBuildings(await rootBundle.loadString('assets/data/batstateu-alangilan.geojson'));
  categories = parseCategories(await rootBundle.loadString('assets/data/categories.json'));
}

Building? buildingById(String? id) => buildings.where((b) => b.id == id).firstOrNull;

String categoryLabel(String? id) => categories.where((c) => c.id == id).firstOrNull?.label ?? 'Other';

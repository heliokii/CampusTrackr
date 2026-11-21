// Item data access, ported from the web app's items.js (git tag web-m2).
// Demo mode reads sample reports; live mode reads Supabase.
// Reporter identity is never selected: public views must not show who reported an item.
import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'claims.dart' show ClaimStatus;
import 'demo_items.dart';
import 'format.dart';
import 'offline.dart';
import 'places.dart';
import 'supabase.dart';

enum ItemStatus { active, pendingClaim, resolved, archived }

class Item {
  const Item({
    required this.id,
    required this.lost,
    required this.name,
    required this.categoryId,
    required this.description,
    required this.buildingId,
    required this.floor,
    required this.happenedAt,
    required this.createdAt,
    required this.status,
    this.photos = const [],
  });

  final String id, name, categoryId, description, buildingId;

  /// A lost report (someone is looking for it) rather than a found one.
  final bool lost;
  final int floor;
  final DateTime happenedAt, createdAt;
  final ItemStatus status;

  /// Photo URLs in display order.
  final List<String> photos;

  bool get open => status == ItemStatus.active || status == ItemStatus.pendingClaim;

  factory Item.fromRow(Map<String, dynamic> r, {String Function(String path) photoUrl = _photoUrl}) {
    final photos = [...(r['item_photos'] as List<dynamic>? ?? const []).cast<Map<String, dynamic>>()]
      ..sort((a, b) => (a['position'] as int).compareTo(b['position'] as int));
    return Item(
      id: r['id'] as String,
      lost: r['report_type'] == 'lost',
      name: r['item_name'] as String,
      categoryId: r['category_id'] as String,
      description: r['description'] as String? ?? '',
      buildingId: r['building_id'] as String,
      floor: r['floor'] as int,
      happenedAt: DateTime.parse(r['happened_at'] as String),
      createdAt: DateTime.parse(r['created_at'] as String),
      status: switch (r['status']) {
        'pending_claim' => ItemStatus.pendingClaim,
        'resolved' => ItemStatus.resolved,
        'archived' => ItemStatus.archived,
        _ => ItemStatus.active,
      },
      photos: [for (final p in photos) photoUrl(p['path'] as String)],
    );
  }
}

/// Every public column of a report, with its photos. Never reporter_id (unreadable since 0003_storage.sql).
const itemColumns =
    'id, report_type, item_name, category_id, description, building_id, floor, happened_at, status, created_at, item_photos(path, position)';

String _photoUrl(String path) => supabase.storage.from('item-photos').getPublicUrl(path);

Future<List<Item>>? _cache;

/// Open reports, newest first. Kept for the session; [refresh] loads them again (pull to refresh, after a report).
Future<List<Item>> listItems({bool refresh = false}) {
  // demo data never changes, so it skips the cache (a cached future would also outlive each widget test's zone)
  if (isDemo) return Future.value(demoItems);
  if (!refresh && _cache != null) return _cache!;
  final future = _cache = _fetchItems();
  // a failed load isn't kept, so the next screen tries again
  future.then(
    (_) {},
    onError: (Object _) {
      if (identical(_cache, future)) _cache = null;
    },
  );
  return future;
}

// shortcut: loads up to 500 open reports and filters on the device; move filters to SQL if a site passes 500 open reports
Future<List<Item>> _fetchItems() => loadOpenItems(
  () => supabase
      .from('items')
      .select(itemColumns)
      .inFilter('status', ['active', 'pending_claim'])
      .order('created_at', ascending: false)
      .limit(500),
);

/// When the reports in hand came from the server: the last load, or the saved copy's time while offline.
DateTime? itemsLoadedAt;

/// Loads the open reports and keeps a copy on the phone (A9). With no answer from the server, the copy instead;
/// a refusal from the server is still an error.
Future<List<Item>> loadOpenItems(
  Future<List<Map<String, dynamic>>> Function() fetch, {
  Future<OfflineStore> Function() store = localStore,
}) async {
  try {
    // a dead zone can hold a request for minutes; after 10 s the saved copy is the better answer
    final rows = await fetch().timeout(const Duration(seconds: 10));
    final at = itemsLoadedAt = DateTime.now();
    offline.value = false;
    unawaited(store().then((s) => s.saveCatalog(rows, at)).catchError((Object e) => debugPrint('catalog not saved: $e')));
    return rows.map(Item.fromRow).toList();
  } catch (e) {
    if (!isOfflineError(e)) rethrow;
    final saved = await store().then((s) => s.loadCatalog()).catchError((Object _) => null);
    if (saved == null) rethrow;
    itemsLoadedAt = saved.savedAt;
    offline.value = true;
    return saved.rows.map(Item.fromRow).toList();
  }
}

/// Null when the item does not exist or this person can't see it. Offline, the saved copy (open reports only).
Future<Item?> getItem(String id) async {
  if (isDemo) return demoItems.where((it) => it.id == id).firstOrNull;
  try {
    final row = await supabase.from('items').select(itemColumns).eq('id', id).maybeSingle().timeout(const Duration(seconds: 10));
    return row == null ? null : Item.fromRow(row);
  } on PostgrestException catch (e) {
    if (e.code == '22P02') return null; // an id that isn't a uuid is simply not found
    rethrow;
  } catch (_) {
    final saved = (await listItems()).where((it) => it.id == id).firstOrNull;
    if (saved == null) rethrow;
    return saved;
  }
}

/// Return Path step: 1 Reported, 2 Claimed, 3 Approved, 4 Returned. [claim] is the latest claim the viewer
/// can see (their own, or any on their report); visitors only know the item's status.
int returnStep(ItemStatus status, {ClaimStatus? claim}) => switch (status) {
  ItemStatus.resolved => 4,
  _ when claim == ClaimStatus.approved => 3,
  ItemStatus.pendingClaim => 2,
  _ => 1,
};

String statusText(Item item) => switch (item.status) {
  ItemStatus.active => item.lost ? 'Still missing' : 'Waiting for its owner',
  ItemStatus.pendingClaim => 'Claim pending',
  ItemStatus.resolved => 'Returned',
  ItemStatus.archived => 'Archived',
};

/// What Share sends. Only the item and the place, never who reported it.
// shortcut: no link yet; add an App Links / Universal Links URL once the project has a domain (CLAUDE.md section 11)
String shareText(Item item) {
  final place = placeShort(buildingById(item.buildingId), item.floor);
  return item.lost
      ? 'Lost: ${item.name}, around $place. Seen it? Report it on CampusTrackr.'
      : 'Found: ${item.name}, at $place. Is it yours? Search for it on CampusTrackr.';
}

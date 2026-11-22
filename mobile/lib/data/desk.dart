// The security desk (A10): items surrendered at the desk, where each is kept, its claims, and the release to its
// owner. Only desk staff read any of it (RLS in 0007_desk.sql); students never see a shelf.
import 'dart:typed_data';

import 'package:supabase_flutter/supabase_flutter.dart';

import 'claims.dart';
import 'items.dart';
import 'report.dart';
import 'supabase.dart';

enum DeskStatus { onShelf, toRelease, released }

class DeskItem {
  const DeskItem({
    required this.item,
    required this.shelf,
    required this.loggedAt,
    this.releasedAt,
    this.releasedByMe = false,
    this.claims = const [],
  });

  final Item item;

  /// Where it is kept: a shelf, box or drawer label.
  final String shelf;
  final DateTime loggedAt;
  final DateTime? releasedAt;
  final bool releasedByMe;

  /// Claims on it, newest first.
  final List<Claim> claims;

  Claim? get latest => claims.firstOrNull;

  /// Released; or approved and waiting for its owner to come by; or on the shelf (maybe with a claim to check).
  DeskStatus get status => releasedAt != null
      ? DeskStatus.released
      : latest?.status == ClaimStatus.approved
      ? DeskStatus.toRelease
      : DeskStatus.onShelf;

  factory DeskItem.fromRow(Map<String, dynamic> r, {required String me}) {
    final item = r['items'] as Map<String, dynamic>;
    final claims = [for (final c in (item['claims'] as List<dynamic>? ?? const []).cast<Map<String, dynamic>>()) Claim.fromRow(c)]
      ..sort((a, b) => b.createdAt.compareTo(a.createdAt));
    return DeskItem(
      item: Item.fromRow(item),
      shelf: r['shelf'] as String,
      loggedAt: DateTime.parse(r['logged_at'] as String),
      releasedAt: r['released_at'] == null ? null : DateTime.parse(r['released_at'] as String),
      releasedByMe: r['released_by'] == me,
      claims: claims,
    );
  }
}

/// [staff] is false for anyone the desk isn't for; they get no items (and RLS would give them none).
typedef Desk = ({bool staff, List<DeskItem> items});

Future<Desk> loadDesk() async {
  final me = supabase.auth.currentUser!.id;
  if (!await isStaff()) return (staff: false, items: const <DeskItem>[]);
  final rows = await supabase
      .from('desk_items')
      .select(
        'shelf, logged_at, released_at, released_by, '
        'items($itemColumns, claims(id, item_id, proof, proof_path, status, reject_reason, created_at, decided_at))',
      )
      .order('logged_at', ascending: false);
  return (staff: true, items: [for (final r in rows) DeskItem.fromRow(r, me: me)]);
}

/// Desk staff or an admin (profiles.role, read through is_staff() in 0001_core.sql).
Future<bool> isStaff() => supabase.rpc<bool>('is_staff');

/// The field error for a shelf label, or null when it will do.
String? validateShelf(String shelf) {
  final text = shelf.trim();
  if (text.isEmpty) return 'Add where it is kept, like "B-04" or "Box 3".';
  if (text.length > 40) return 'Keep it under 40 characters.';
  return null;
}

/// Files the found report from the desk account, then puts it on its shelf. Safe to call again with the same row
/// after a failure: a report already filed, or already shelved, counts as done.
Future<({String id, int failedPhotos})> logSurrendered(Map<String, dynamic> row, List<Uint8List> photos, String shelf) async {
  final filed = await sendReport(row, photos);
  try {
    await supabase.from('desk_items').insert({'item_id': filed.id, 'shelf': shelf.trim()});
  } on PostgrestException catch (e) {
    if (e.code != '23505') rethrow;
  }
  return filed;
}

/// Hands the item to the owner of its approved claim: the report closes, and the desk records who released it.
Future<void> releaseItem(String itemId) => supabase.rpc<void>('release_item', params: {'item': itemId});

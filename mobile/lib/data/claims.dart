// Claims: a student says "this found item is mine", with a detail that isn't in the photo.
// Only the claimant, the item's reporter and desk staff can read one (RLS in 0004_claims.sql).
import 'package:flutter/foundation.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'items.dart';
import 'supabase.dart';

enum ClaimStatus { pending, approved, rejected }

class Claim {
  const Claim({
    required this.id,
    required this.itemId,
    required this.proof,
    required this.status,
    required this.createdAt,
    this.proofPath,
    this.rejectReason,
    this.decidedAt,
    this.item,
  });

  final String id, itemId, proof;

  /// Path of the proof photo in the private proofs bucket; read it with [proofUrl].
  final String? proofPath;
  final String? rejectReason;
  final ClaimStatus status;
  final DateTime createdAt;
  final DateTime? decidedAt;

  /// The claimed report, when it came with the claim and is still visible to this person.
  final Item? item;

  factory Claim.fromRow(Map<String, dynamic> r, {String Function(String path)? photoUrl}) {
    final item = r['items'] as Map<String, dynamic>?;
    return Claim(
      id: r['id'] as String,
      itemId: r['item_id'] as String,
      proof: r['proof'] as String,
      proofPath: r['proof_path'] as String?,
      status: ClaimStatus.values.byName(r['status'] as String),
      rejectReason: r['reject_reason'] as String?,
      createdAt: DateTime.parse(r['created_at'] as String),
      decidedAt: r['decided_at'] == null ? null : DateTime.parse(r['decided_at'] as String),
      item: item == null ? null : (photoUrl == null ? Item.fromRow(item) : Item.fromRow(item, photoUrl: photoUrl)),
    );
  }
}

const _claimColumns = 'id, item_id, proof, proof_path, status, reject_reason, created_at, decided_at, items($itemColumns)';

/// The field error for a claim's proof, or null when it will do.
String? validateProof(String proof) {
  final text = proof.trim();
  if (text.length < 10) return "Add a detail that isn't in the photo, like a mark or a sticker.";
  if (text.length > 2000) return 'Keep it under 2,000 characters.';
  return null;
}

/// Someone else claimed the item first (one claim at a time), or it closed meanwhile.
bool claimTaken(Object error) => error is PostgrestException && (error.code == '42501' || error.code == '23505');

/// Sends the claim, then its proof photo to `proofs/<claim id>/0.webp`. A photo that fails never loses the claim.
Future<({String id, bool photoFailed})> submitClaim(String itemId, String proof, Uint8List? photo) async {
  final row = await supabase.from('claims').insert({'item_id': itemId, 'proof': proof.trim()}).select('id').single();
  final id = row['id'] as String;
  if (photo == null) return (id: id, photoFailed: false);
  final path = '$id/0.webp';
  try {
    await supabase.storage.from('proofs').uploadBinary(path, photo, fileOptions: const FileOptions(contentType: 'image/webp'));
    await supabase.from('claims').update({'proof_path': path}).eq('id', id);
    return (id: id, photoFailed: false);
  } catch (e) {
    debugPrint('proof photo for $id failed: $e');
    return (id: id, photoFailed: true);
  }
}

/// What the signed-in person has to do with an item: is it their report, and the latest claim they can see on it
/// (their own claim, or, on their report, anyone's).
typedef Viewer = ({bool mine, Claim? claim});

Future<Viewer> viewerOf(String itemId) async {
  final (mine, row) = await (
    supabase.rpc<bool>('owns_item', params: {'item': itemId}),
    supabase.from('claims').select(_claimColumns).eq('item_id', itemId).order('created_at', ascending: false).limit(1).maybeSingle(),
  ).wait;
  return (mine: mine, claim: row == null ? null : Claim.fromRow(row));
}

typedef Dashboard = ({List<Claim> received, List<Claim> mine, List<Item> reports});

/// The Claims tab: claims on my reports, my own claims, and every report I filed (any status).
Future<Dashboard> loadDashboard() async {
  final me = supabase.auth.currentUser!.id;
  final rows = await supabase.rpc<List<dynamic>>('my_items').select(itemColumns);
  final reports = [for (final r in rows.cast<Map<String, dynamic>>()) Item.fromRow(r)];
  final ids = [for (final r in reports) r.id];
  final (received, mine) = await (
    ids.isEmpty
        ? Future.value(const <Map<String, dynamic>>[])
        : supabase.from('claims').select(_claimColumns).inFilter('item_id', ids).order('created_at', ascending: false),
    supabase.from('claims').select(_claimColumns).eq('claimant_id', me).order('created_at', ascending: false),
  ).wait;
  return (received: received.map(Claim.fromRow).toList(), mine: mine.map(Claim.fromRow).toList(), reports: reports);
}

/// The finder's (or the desk's) decision. A rejection may carry a short reason, which the claimant sees.
Future<void> decideClaim(String id, {required bool approve, String reason = ''}) async {
  final changed = await supabase
      .from('claims')
      .update({'status': approve ? 'approved' : 'rejected', if (!approve && reason.trim().isNotEmpty) 'reject_reason': reason.trim()})
      .eq('id', id)
      .select('id');
  // a policy that doesn't match updates nothing and says nothing
  if (changed.isEmpty) throw StateError('claim $id was not updated');
}

/// A link to the proof photo that works for an hour (the bucket is private).
Future<String> proofUrl(String path) => supabase.storage.from('proofs').createSignedUrl(path, 3600);

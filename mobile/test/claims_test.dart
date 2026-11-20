import 'package:campustrackr/data/claims.dart';
import 'package:campustrackr/data/items.dart';
import 'package:campustrackr/data/notifications.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

void main() {
  final itemRow = {
    'id': 'i1',
    'report_type': 'found',
    'item_name': 'Vacuum tumbler, black',
    'category_id': 'bottles',
    'description': '',
    'building_id': 'ceafa',
    'floor': 1,
    'happened_at': '2026-11-20T01:00:00+00:00',
    'created_at': '2026-11-20T02:00:00+00:00',
    'status': 'pending_claim',
    'item_photos': <Map<String, dynamic>>[],
  };

  test('a claim row maps with its item, and a decided one keeps its reason', () {
    final claim = Claim.fromRow({
      'id': 'c1',
      'item_id': 'i1',
      'proof': 'A scratch shaped like a 7 under the base',
      'proof_path': 'c1/0.webp',
      'status': 'rejected',
      'reject_reason': 'The dent is on the other side.',
      'created_at': '2026-11-20T03:00:00+00:00',
      'decided_at': '2026-11-20T04:00:00+00:00',
      'items': itemRow,
    }, photoUrl: (p) => p);
    expect(claim.status, ClaimStatus.rejected);
    expect(claim.rejectReason, 'The dent is on the other side.');
    expect(claim.decidedAt, DateTime.utc(2026, 11, 20, 4));
    expect(claim.item?.name, 'Vacuum tumbler, black');
    expect(Claim.fromRow({...itemRow, 'id': 'c2', 'item_id': 'i1', 'proof': 'x' * 12, 'status': 'pending', 'items': null}).item, isNull);
  });

  test('a proof needs a real detail, and not an essay', () {
    expect(validateProof('mine'), "Add a detail that isn't in the photo, like a mark or a sticker.");
    expect(validateProof('   it is blu   '), isNotNull); // spaces don't count
    expect(validateProof('A cat sticker on the lid'), isNull);
    expect(validateProof('x' * 2001), 'Keep it under 2,000 characters.');
  });

  test('a claim refused by the one-at-a-time rule reads as taken', () {
    expect(claimTaken(const PostgrestException(message: 'new row violates row-level security policy', code: '42501')), isTrue);
    expect(claimTaken(const PostgrestException(message: 'duplicate key', code: '23505')), isTrue);
    expect(claimTaken(const PostgrestException(message: 'timeout', code: '57014')), isFalse);
    expect(claimTaken(StateError('offline')), isFalse);
  });

  test('an approved claim puts the Return Path on Approved; a returned item stays Returned', () {
    expect(returnStep(ItemStatus.pendingClaim, claim: ClaimStatus.approved), 3);
    expect(returnStep(ItemStatus.pendingClaim, claim: ClaimStatus.pending), 2);
    expect(returnStep(ItemStatus.active, claim: ClaimStatus.rejected), 1);
    expect(returnStep(ItemStatus.resolved, claim: ClaimStatus.approved), 4);
  });

  test('notifications read in plain words and never name the other person', () {
    AppNotification n(String kind, {String? item}) => AppNotification.fromRow({
      'id': 'n1',
      'kind': kind,
      'item_id': 'i1',
      'read_at': null,
      'created_at': '2026-11-20T03:00:00+00:00',
      'items': item == null ? null : {'item_name': item},
    });
    expect(notificationText(n('claim_received', item: 'Vacuum tumbler, black')), 'Someone claimed Vacuum tumbler, black. Check their proof.');
    expect(notificationText(n('claim_approved', item: 'Keys')), 'Your claim on Keys was approved.');
    expect(notificationText(n('claim_rejected')), "Your claim on a report wasn't approved.");
    expect(n('claim_received').read, isFalse);
    expect(n('claim_received').asRead.read, isTrue);
  });
}

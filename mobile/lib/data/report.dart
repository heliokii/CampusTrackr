// Filing a report: the wizard's draft, its checks and the upload (photos are compressed in photos.dart).
// A report that can't reach the server waits on the phone and goes out once it is back online (A9).
import 'dart:math';

import 'package:flutter/foundation.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'auth.dart' show FieldErrors;
import 'offline.dart';
import 'places.dart';
import 'supabase.dart';

/// Photos per report (proposed): enough for front, back and a mark.
const maxPhotos = 3;

/// What the wizard has collected so far. Kept while going back and forth between steps.
class ReportDraft {
  bool? lost;
  String name = '';
  String? categoryId;
  String description = '';
  final photos = <Uint8List>[];
  String? buildingId;
  int? floor;
  DateTime happenedAt = DateTime.now();

  /// Nothing entered yet, so a prefill from a link can't overwrite someone's work.
  bool get pristine =>
      lost == null && name.isEmpty && categoryId == null && description.isEmpty && photos.isEmpty && buildingId == null;

  /// One-floor buildings don't ask for a floor.
  int? get floorToSave => (buildingById(buildingId)?.levels ?? 0) == 1 ? 1 : floor;
}

/// Problems with one step (1 Type, 2 What, 3 Where and when), or with all of them for step 4.
FieldErrors validateStep(ReportDraft d, int step, {DateTime? now}) {
  final errors = <String, String>{};
  if (step == 1 || step == 4) {
    if (d.lost == null) errors['type'] = 'Pick lost or found.';
  }
  if (step == 2 || step == 4) {
    final name = d.name.trim();
    if (name.length < 2) {
      errors['name'] = 'Name the item in a few words, like "black umbrella".';
    } else if (name.length > 120) {
      errors['name'] = 'Keep the name under 120 characters.';
    }
    if (d.categoryId == null) errors['category'] = 'Pick the closest category.';
    if (d.description.trim().length > 2000) errors['description'] = 'Keep the description under 2,000 characters.';
  }
  if (step == 3 || step == 4) {
    final b = buildingById(d.buildingId);
    final floor = d.floorToSave;
    if (b == null) {
      errors['building'] = 'Pick the building.';
    } else if (floor == null || floor < 1 || floor > b.levels) {
      errors['floor'] = 'Pick the floor.';
    }
    // a minute of slack for the phone's clock
    if (d.happenedAt.isAfter((now ?? DateTime.now()).add(const Duration(minutes: 1)))) {
      errors['when'] = "That time hasn't happened yet.";
    }
  }
  return errors;
}

/// The insert row for a finished draft. The phone picks the id, so a report sent twice (an answer lost in a dead
/// zone, then the queued copy) is filed once.
Map<String, dynamic> reportRow(ReportDraft d) => {
  'id': newId(),
  'report_type': d.lost! ? 'lost' : 'found',
  'item_name': d.name.trim(),
  'category_id': d.categoryId,
  'description': d.description.trim(),
  'building_id': d.buildingId,
  'floor': d.floorToSave,
  'happened_at': d.happenedAt.toUtc().toIso8601String(),
};

final _random = Random.secure();

/// A random UUID (version 4).
String newId() {
  final b = [for (var i = 0; i < 16; i++) _random.nextInt(256)];
  b[6] = b[6] & 0x0f | 0x40;
  b[8] = b[8] & 0x3f | 0x80;
  final h = [for (final x in b) x.toRadixString(16).padLeft(2, '0')].join();
  return '${h.substring(0, 8)}-${h.substring(8, 12)}-${h.substring(12, 16)}-${h.substring(16, 20)}-${h.substring(20)}';
}

/// Saves the report, then its photos under `<item id>/<n>.webp`. A photo that fails is counted, never
/// a reason to lose the report: the report is already saved by then.
Future<({String id, int failedPhotos})> sendReport(Map<String, dynamic> row, List<Uint8List> photos) async {
  final id = row['id'] as String;
  try {
    // a dead zone can hold a request; after 15 s the report waits on the phone instead
    await supabase.from('items').insert(row).timeout(const Duration(seconds: 15));
  } on PostgrestException catch (e) {
    // shortcut: a report filed before (its answer was lost) counts as filed and its photos aren't checked; if that
    // first send stopped partway through the photos, the rest stay missing
    if (e.code == '23505') return (id: id, failedPhotos: 0);
    rethrow;
  }
  var failed = 0;
  for (final (i, bytes) in photos.indexed) {
    final path = '$id/$i.webp';
    try {
      await supabase.storage.from('item-photos').uploadBinary(path, bytes, fileOptions: const FileOptions(contentType: 'image/webp'));
      await supabase.from('item_photos').insert({'item_id': id, 'path': path, 'position': i});
    } catch (e) {
      debugPrint('photo $i of $id failed: $e');
      failed++;
    }
  }
  return (id: id, failedPhotos: failed);
}

/// How many of the signed-in account's reports wait on this phone (the note on the report form).
final queuedReports = ValueNotifier(0);

/// Keeps a report that got no answer, for the signed-in account; [sendQueued] sends it later.
Future<void> queueReport(
  Map<String, dynamic> row,
  List<Uint8List> photos, {
  String? user,
  Future<OfflineStore> Function() store = localStore,
}) async {
  await (await store()).add((userId: user ?? supabase.auth.currentUser!.id, row: row, photos: photos));
  queuedReports.value++;
}

typedef SendReport = Future<Object?> Function(Map<String, dynamic> row, List<Uint8List> photos);

Future<int>? _sending;

/// Sends the signed-in account's waiting reports, oldest first, and says how many went. One run at a time.
/// A report leaves the phone only once it is filed: no answer stops the run, a refusal moves on to the next.
Future<int> sendQueued({String? user, Future<OfflineStore> Function() store = localStore, SendReport send = sendReport}) =>
    _sending ??= _sendQueued(user ?? (isDemo ? null : supabase.auth.currentUser?.id), store, send).whenComplete(() => _sending = null);

Future<int> _sendQueued(String? user, Future<OfflineStore> Function() store, SendReport send) async {
  if (user == null) {
    queuedReports.value = 0;
    return 0;
  }
  var sent = 0;
  try {
    final local = await store();
    final waiting = await local.queued(user);
    queuedReports.value = waiting.length;
    if (waiting.isEmpty) return 0;
    // after a long spell offline the session has expired; the server would refuse every report
    if (!isDemo && supabase.auth.currentSession?.isExpired == true) await supabase.auth.refreshSession();
    for (final r in waiting) {
      try {
        await send(r.row, r.photos);
      } catch (e) {
        if (isOfflineError(e)) {
          offline.value = true;
          break;
        }
        debugPrint('queued report ${r.row['id']} refused: $e');
        continue;
      }
      await local.remove(r.row['id'] as String);
      sent++;
      queuedReports.value--;
    }
  } catch (e) {
    // the store or the session; the reports wait for the next try
    debugPrint('queued reports: $e');
  }
  return sent;
}

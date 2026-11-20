// Filing a report: the wizard's draft, its checks, photo compression and the upload.
import 'package:flutter/foundation.dart';
import 'package:flutter_image_compress/flutter_image_compress.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'auth.dart' show FieldErrors;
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

/// A photo as WebP, about 1600px on its short side, without its EXIF data (which can hold the place it was taken).
/// Null when the file can't be read as an image.
Future<Uint8List?> compressPhoto(XFile file) => FlutterImageCompress.compressWithFile(
  file.path,
  minWidth: 1600,
  minHeight: 1600,
  quality: 80,
  format: CompressFormat.webp,
);

/// Saves the report, then its photos under `<item id>/<n>.webp`. A photo that fails is counted, never
/// a reason to lose the report: the report is already saved by then.
Future<({String id, int failedPhotos})> fileReport(ReportDraft d) async {
  final row = await supabase
      .from('items')
      .insert({
        'report_type': d.lost! ? 'lost' : 'found',
        'item_name': d.name.trim(),
        'category_id': d.categoryId,
        'description': d.description.trim(),
        'building_id': d.buildingId,
        'floor': d.floorToSave,
        'happened_at': d.happenedAt.toUtc().toIso8601String(),
      })
      .select('id')
      .single();
  final id = row['id'] as String;
  var failed = 0;
  for (final (i, bytes) in d.photos.indexed) {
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

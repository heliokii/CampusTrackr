import 'package:flutter/foundation.dart';
import 'package:flutter_image_compress/flutter_image_compress.dart';

/// A photo as WebP, about [side] px on its short side (1600 by default), without its EXIF data (which can hold the
/// place it was taken). Null when the file can't be read as an image. Report photos, claim proofs, profile photos.
Future<Uint8List?> compressPhoto(XFile file, {int side = 1600}) => FlutterImageCompress.compressWithFile(
  file.path,
  minWidth: side,
  minHeight: side,
  quality: 80,
  format: CompressFormat.webp,
);

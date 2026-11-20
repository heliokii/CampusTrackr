import 'package:flutter/foundation.dart';
import 'package:flutter_image_compress/flutter_image_compress.dart';

/// A photo as WebP, about 1600px on its short side, without its EXIF data (which can hold the place it was taken).
/// Null when the file can't be read as an image. Used for report photos and claim proofs.
Future<Uint8List?> compressPhoto(XFile file) => FlutterImageCompress.compressWithFile(
  file.path,
  minWidth: 1600,
  minHeight: 1600,
  quality: 80,
  format: CompressFormat.webp,
);

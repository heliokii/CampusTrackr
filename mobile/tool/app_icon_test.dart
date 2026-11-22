// Draws the app icon (A11): an orange found tag on its string, on navy ink. Not part of `flutter test`; run it after
// changing the drawing, from mobile/:  flutter test tool/app_icon_test.dart
// It writes the Android launcher icons (legacy, adaptive and monochrome) and the iOS AppIcon set. iOS icons have no
// alpha channel, as App Store Connect asks, so they are encoded here as RGB PNGs.
import 'dart:io';
import 'dart:math' as math;
import 'dart:typed_data';
import 'dart:ui';

import 'package:campustrackr/theme/tokens.dart';
import 'package:flutter_test/flutter_test.dart';

const _white = Color(0xFFFFFFFF);

/// The tag, in a unit square: [scale] of the icon's size around its center, hanging from its string at 35°.
void paintIcon(Canvas canvas, double size, {bool background = true, bool rounded = false, double scale = .95, bool mono = false}) {
  final c = AppColors.light;
  if (background) {
    final box = Offset.zero & Size(size, size);
    final fill = Paint()..color = c.ink;
    rounded ? canvas.drawRRect(RRect.fromRectAndRadius(box, Radius.circular(size * .22)), fill) : canvas.drawRect(box, fill);
  }
  canvas
    ..save()
    ..translate(size / 2, size / 2)
    ..scale(size * scale)
    // centers the turned shape's bounds (tag and string) on the icon
    ..translate(-.04, .059)
    ..rotate(35 * math.pi / 180)
    ..translate(-.52, -.5);
  // the tag, pointed at the string end, with its hole punched through
  final tag = Path()
    ..moveTo(.36, .36)
    ..lineTo(.80, .36)
    ..lineTo(.80, .64)
    ..lineTo(.36, .64)
    ..lineTo(.24, .50)
    ..close();
  final hole = Path()..addOval(Rect.fromCircle(center: const Offset(.335, .5), radius: .04));
  canvas.drawPath(Path.combine(PathOperation.difference, tag, hole), Paint()..color = mono ? _white : c.accent);
  final string = Path()
    ..moveTo(.335, .5)
    ..quadraticBezierTo(.20, .47, .12, .30);
  canvas.drawPath(
    string,
    Paint()
      ..color = mono ? _white : c.inverseText
      ..style = PaintingStyle.stroke
      ..strokeWidth = .025
      ..strokeCap = StrokeCap.round,
  );
  canvas.restore();
}

Future<Uint8List> _rgba(int size, void Function(Canvas canvas, double size) paint) async {
  final recorder = PictureRecorder();
  paint(Canvas(recorder), size.toDouble());
  final image = await recorder.endRecording().toImage(size, size);
  final bytes = await image.toByteData(format: ImageByteFormat.rawRgba);
  return bytes!.buffer.asUint8List();
}

Future<void> _androidPng(String path, int size, void Function(Canvas canvas, double size) paint) async {
  final recorder = PictureRecorder();
  paint(Canvas(recorder), size.toDouble());
  final image = await recorder.endRecording().toImage(size, size);
  final png = await image.toByteData(format: ImageByteFormat.png);
  File(path)
    ..createSync(recursive: true)
    ..writeAsBytesSync(png!.buffer.asUint8List());
}

final _crcTable = [
  for (var n = 0; n < 256; n++)
    () {
      var c = n;
      for (var k = 0; k < 8; k++) {
        c = c & 1 == 1 ? 0xEDB88320 ^ (c >> 1) : c >> 1;
      }
      return c;
    }(),
];

int _crc(List<int> bytes) {
  var c = 0xFFFFFFFF;
  for (final b in bytes) {
    c = _crcTable[(c ^ b) & 0xFF] ^ (c >> 8);
  }
  return c ^ 0xFFFFFFFF;
}

/// An 8-bit RGB PNG (no alpha) from RGBA pixels.
Uint8List rgbPng(int width, int height, Uint8List rgba) {
  final raw = BytesBuilder();
  for (var y = 0; y < height; y++) {
    raw.addByte(0); // no filter
    for (var x = 0; x < width; x++) {
      final i = (y * width + x) * 4;
      raw.add([rgba[i], rgba[i + 1], rgba[i + 2]]);
    }
  }
  Uint8List be32(int v) => Uint8List(4)..buffer.asByteData().setUint32(0, v);
  List<int> chunk(String type, List<int> data) {
    final body = [...type.codeUnits, ...data];
    return [...be32(data.length), ...body, ...be32(_crc(body))];
  }

  return Uint8List.fromList([
    0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, // signature
    ...chunk('IHDR', [...be32(width), ...be32(height), 8, 2, 0, 0, 0]),
    ...chunk('IDAT', ZLibEncoder().convert(raw.takeBytes())),
    ...chunk('IEND', const []),
  ]);
}

void main() {
  testWidgets('draw the app icon', (tester) async {
    await tester.runAsync(() async {
      const res = 'android/app/src/main/res';
      const densities = {'mdpi': 1.0, 'hdpi': 1.5, 'xhdpi': 2.0, 'xxhdpi': 3.0, 'xxxhdpi': 4.0};
      for (final MapEntry(key: d, value: x) in densities.entries) {
        // before Android 8: the whole icon, rounded
        await _androidPng('$res/mipmap-$d/ic_launcher.png', (48 * x).round(), (c, s) => paintIcon(c, s, rounded: true, scale: .85));
        // Android 8 and later: the tag over an ink background layer, inside the 66 dp safe circle of 108 dp (the string's end is 0.42 from the center)
        await _androidPng('$res/mipmap-$d/ic_launcher_foreground.png', (108 * x).round(), (c, s) => paintIcon(c, s, background: false, scale: .72));
        // Android 13 themed icons: the shape alone, recolored by the launcher
        await _androidPng(
          '$res/mipmap-$d/ic_launcher_monochrome.png',
          (108 * x).round(),
          (c, s) => paintIcon(c, s, background: false, scale: .72, mono: true),
        );
      }

      const ios = 'ios/Runner/Assets.xcassets/AppIcon.appiconset';
      for (final file in Directory(ios).listSync().whereType<File>().where((f) => f.path.endsWith('.png'))) {
        // Icon-App-83.5x83.5@2x.png → 83.5 × 2 = 167 px
        final m = RegExp(r'(\d+(?:\.\d+)?)x\d+(?:\.\d+)?@(\d)x\.png$').firstMatch(file.path)!;
        final size = (double.parse(m[1]!) * int.parse(m[2]!)).round();
        file.writeAsBytesSync(rgbPng(size, size, await _rgba(size, (c, s) => paintIcon(c, s))));
      }
    });
  });
}

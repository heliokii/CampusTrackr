import 'package:flutter/services.dart';
import 'package:image_picker/image_picker.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../data/photos.dart';
import '../../theme/tokens.dart';
import '../common/choice_sheet.dart';
import '../ui/dashed.dart';

/// DESIGN.md photo dropzone: dashed while empty (nothing attached yet), solid once it holds photos.
/// Picks from the camera or the gallery and hands back compressed WebP bytes. Report photos and claim proofs.
class PhotoField extends StatefulWidget {
  const PhotoField({
    super.key,
    required this.label,
    required this.help,
    required this.photos,
    required this.max,
    required this.onAdd,
    required this.onRemove,
  });

  final String label, help;
  final List<Uint8List> photos;
  final int max;
  final ValueChanged<Uint8List> onAdd;
  final ValueChanged<int> onRemove;

  @override
  State<PhotoField> createState() => _PhotoFieldState();
}

class _PhotoFieldState extends State<PhotoField> {
  var _busy = false;

  Future<void> _add() async {
    final source = await showChoiceSheet(
      context,
      title: 'Add a photo',
      options: const [('camera', 'Take a photo'), ('gallery', 'Choose from gallery')],
    );
    if (source == null) return;
    setState(() => _busy = true);
    String? problem;
    try {
      final file = await ImagePicker().pickImage(source: source == 'camera' ? ImageSource.camera : ImageSource.gallery);
      if (file != null) {
        final bytes = await compressPhoto(file);
        if (bytes == null) {
          problem = "Couldn't use that photo. Try another one.";
        } else {
          widget.onAdd(bytes);
        }
      }
    } on PlatformException {
      problem = source == 'camera'
          ? "Couldn't open the camera. Check that CampusTrackr may use it in your phone's settings."
          : "Couldn't open your photos. Check that CampusTrackr may use them in your phone's settings.";
    }
    if (!mounted) return;
    setState(() => _busy = false);
    if (problem != null) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(problem)));
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final photos = widget.photos;
    final full = photos.length >= widget.max;
    final onTap = _busy || full ? null : _add;
    final add = Semantics(
      button: true,
      label: _busy ? 'Adding photo' : 'Add a photo',
      excludeSemantics: true,
      onTap: onTap,
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(AppRadius.md),
        // at least the size of a thumbnail; grows (and wraps its words) with large text
        child: Container(
          width: photos.isEmpty ? double.infinity : 88,
          constraints: const BoxConstraints(minHeight: 88),
          padding: const EdgeInsets.all(8),
          alignment: Alignment.center,
          child: _busy
              ? SizedBox.square(dimension: 22, child: CircularProgressIndicator.adaptive(strokeWidth: 2, valueColor: AlwaysStoppedAnimation(c.ink)))
              : Row(
                  mainAxisSize: MainAxisSize.min,
                  spacing: 8,
                  children: [
                    Icon(LucideIcons.imagePlus, size: 24, color: c.ink),
                    if (photos.isEmpty)
                      Flexible(child: Text('Add a photo', style: AppType.bodyUiStrong.copyWith(color: c.ink))),
                  ],
                ),
        ),
      ),
    );
    final box = Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: c.tint,
        borderRadius: BorderRadius.circular(AppRadius.lg),
        border: photos.isEmpty ? null : Border.all(color: c.ink, width: 1.5),
      ),
      child: Wrap(
        spacing: 8,
        runSpacing: 8,
        children: [
          for (final (i, p) in photos.indexed)
            Stack(
              children: [
                PhotoThumb(bytes: p),
                Positioned(
                  top: -4,
                  right: -4,
                  child: IconButton(
                    tooltip: 'Remove photo ${i + 1}',
                    style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
                    onPressed: () => widget.onRemove(i),
                    icon: DecoratedBox(
                      decoration: BoxDecoration(color: c.inverse, shape: BoxShape.circle),
                      child: const Padding(
                        padding: EdgeInsets.all(4),
                        child: Icon(LucideIcons.x, size: 16, color: AppColors.onInverse),
                      ),
                    ),
                  ),
                ),
              ],
            ),
          if (!full) add,
        ],
      ),
    );
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 6,
      children: [
        Semantics(header: true, child: Text(widget.label, style: AppType.bodyUiStrong.copyWith(color: c.ink))),
        photos.isEmpty ? CustomPaint(foregroundPainter: DashedEdge(color: c.ink, radius: AppRadius.lg), child: box) : box,
        Text(widget.help, style: AppType.bodySm.copyWith(color: c.muted)),
      ],
    );
  }
}

/// An attached photo, 88px square.
class PhotoThumb extends StatelessWidget {
  const PhotoThumb({super.key, required this.bytes});

  final Uint8List bytes;

  @override
  Widget build(BuildContext context) {
    final pixels = (88 * MediaQuery.devicePixelRatioOf(context)).round();
    return ClipRRect(
      borderRadius: BorderRadius.circular(AppRadius.md),
      child: Image.memory(bytes, width: 88, height: 88, fit: BoxFit.cover, cacheWidth: pixels, excludeFromSemantics: true),
    );
  }
}

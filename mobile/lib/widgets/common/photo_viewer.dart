import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import '../ui/stamp.dart';

/// Full-screen photos with pinch zoom (proposed). Opened from the item screen.
Future<void> showPhotos(BuildContext context, {required List<String> urls, required String alt}) => Navigator.of(context).push(
  MaterialPageRoute<void>(
    fullscreenDialog: true,
    builder: (_) => _PhotoViewer(urls: urls, alt: alt),
  ),
);

class _PhotoViewer extends StatefulWidget {
  const _PhotoViewer({required this.urls, required this.alt});

  final List<String> urls;
  final String alt;

  @override
  State<_PhotoViewer> createState() => _PhotoViewerState();
}

class _PhotoViewerState extends State<_PhotoViewer> {
  var _page = 0;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final n = widget.urls.length;
    return Scaffold(
      appBar: AppBar(
        automaticallyImplyLeading: false,
        leading: IconButton(
          tooltip: 'Close',
          style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
          onPressed: () => Navigator.pop(context),
          icon: Icon(LucideIcons.x, size: 24, color: c.ink),
        ),
        title: n > 1
            ? Stamp('${(_page + 1).toString().padLeft(2, '0')} / ${n.toString().padLeft(2, '0')}', color: c.muted)
            : null,
      ),
      body: PageView.builder(
        itemCount: n,
        onPageChanged: (i) => setState(() => _page = i),
        itemBuilder: (_, i) => InteractiveViewer(
          maxScale: 4,
          child: Center(
            child: Image.network(
              widget.urls[i],
              semanticLabel: n > 1 ? 'Photo ${i + 1} of $n: ${widget.alt}' : 'Photo: ${widget.alt}',
              errorBuilder: (_, _, _) => Text("Couldn't load this photo.", style: AppType.bodyUi.copyWith(color: c.text)),
            ),
          ),
        ),
      ),
    );
  }
}

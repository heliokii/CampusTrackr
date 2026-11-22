import 'package:material_ui/material_ui.dart';

import '../../data/claims.dart';
import '../../theme/tokens.dart';
import 'photo_viewer.dart';

/// A claim's proof photo. It lives in a private bucket: a signed link, fetched when the photo shows.
class ProofPhoto extends StatefulWidget {
  const ProofPhoto({super.key, required this.path});

  final String path;

  @override
  State<ProofPhoto> createState() => _ProofPhotoState();
}

class _ProofPhotoState extends State<ProofPhoto> {
  late final Future<String> _url = proofUrl(widget.path);

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return FutureBuilder(
      future: _url,
      builder: (context, snap) {
        final url = snap.data;
        if (snap.hasError) return Text("Couldn't load the proof photo.", style: AppType.bodySm.copyWith(color: c.muted));
        return Align(
          alignment: Alignment.centerLeft,
          child: Semantics(
            button: true,
            label: 'Open proof photo from the claimant',
            excludeSemantics: true,
            onTap: url == null ? null : () => showPhotos(context, urls: [url], alt: 'Proof photo from the claimant'),
            child: GestureDetector(
              onTap: url == null ? null : () => showPhotos(context, urls: [url], alt: 'Proof photo from the claimant'),
              child: ClipRRect(
                borderRadius: BorderRadius.circular(AppRadius.md),
                child: Container(
                  width: 120,
                  height: 120,
                  color: c.tint2,
                  child: url == null ? null : Image.network(url, fit: BoxFit.cover, cacheWidth: (120 * MediaQuery.devicePixelRatioOf(context)).round()),
                ),
              ),
            ),
          ),
        );
      },
    );
  }
}

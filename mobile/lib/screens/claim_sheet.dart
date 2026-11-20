import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../data/claims.dart';
import '../data/items.dart';
import '../theme/tokens.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/form/field.dart';
import '../widgets/form/form_error.dart';
import '../widgets/form/photo_field.dart';

/// The claim form over the item screen (DESIGN.md claim modal, as a sheet). True when a claim was sent.
Future<bool> showClaimSheet(BuildContext context, Item item) async =>
    await showModalBottomSheet<bool>(
      context: context,
      useSafeArea: true,
      isScrollControlled: true,
      showDragHandle: true,
      builder: (_) => ClaimSheet(item: item),
    ) ??
    false;

class ClaimSheet extends StatefulWidget {
  const ClaimSheet({super.key, required this.item});

  final Item item;

  @override
  State<ClaimSheet> createState() => _ClaimSheetState();
}

class _ClaimSheetState extends State<ClaimSheet> {
  final _proof = TextEditingController();
  final _photos = <Uint8List>[];
  String? _error, _formError;
  var _busy = false;

  @override
  void dispose() {
    _proof.dispose();
    super.dispose();
  }

  Future<void> _send() async {
    final error = validateProof(_proof.text);
    setState(() => _error = error);
    if (error != null) {
      HapticFeedback.mediumImpact();
      return;
    }
    setState(() {
      _busy = true;
      _formError = null;
    });
    try {
      final sent = await submitClaim(widget.item.id, _proof.text, _photos.firstOrNull);
      if (!mounted) return;
      HapticFeedback.lightImpact();
      final messenger = ScaffoldMessenger.of(context);
      Navigator.pop(context, true);
      messenger.showSnackBar(
        SnackBar(
          content: Text(
            sent.photoFailed
                ? "Claim sent, but the photo didn't upload. We'll tell you when the finder replies."
                : "Claim sent. We'll tell you when the finder replies.",
          ),
        ),
      );
    } catch (e) {
      if (!mounted) return;
      HapticFeedback.mediumImpact();
      setState(() {
        _busy = false;
        _formError = claimTaken(e)
            ? 'Someone else has just claimed this item. Check back soon: it opens again if their proof doesn\'t match.'
            : "Couldn't send your claim. Check your connection and try again.";
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Padding(
      // stays above the keyboard
      padding: EdgeInsets.only(bottom: MediaQuery.viewInsetsOf(context).bottom),
      child: SingleChildScrollView(
        padding: EdgeInsets.fromLTRB(kGutter, 0, kGutter, 24 + MediaQuery.paddingOf(context).bottom),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 20,
          children: [
            Semantics(header: true, child: Text('Is this yours?', style: AppType.title.copyWith(color: c.ink))),
            Text(
              'Tell the finder something about ${widget.item.name} that only the owner would know.',
              style: AppType.bodyUi.copyWith(color: c.text),
            ),
            Field(
              label: 'Describe something not visible in the photo',
              controller: _proof,
              maxLines: 6,
              enabled: !_busy,
              help: 'A scratch, a sticker on the back, the lock screen, what is inside.',
              error: _error,
            ),
            PhotoField(
              label: 'Proof photo (optional)',
              help: 'A receipt, or an older photo of you with it. Leave faces and ID numbers out.',
              photos: _photos,
              max: 1,
              onAdd: (bytes) => setState(() => _photos.add(bytes)),
              onRemove: (i) => setState(() => _photos.removeAt(i)),
            ),
            Text('The finder sees your proof. Your contact details stay hidden.', style: AppType.bodySm.copyWith(color: c.muted)),
            if (_formError case final error?) FormError(error),
            PrimaryButton(label: 'Send claim', busy: _busy, busyLabel: 'Sending…', onPressed: _send),
            Center(
              child: TextButton(onPressed: _busy ? null : () => Navigator.pop(context, false), child: const Text('Cancel')),
            ),
          ],
        ),
      ),
    );
  }
}

import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';
import 'package:image_picker/image_picker.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/account.dart';
import '../data/photos.dart';
import '../data/settings.dart';
import '../theme/tokens.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/auth_scope.dart';
import '../widgets/common/choice_sheet.dart';
import '../widgets/common/note.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/form/form_error.dart';
import '../widgets/ui/segmented.dart';
import '../widgets/ui/stamp.dart';

/// `/account`: your profile (seen by nobody else), what you've done here, and the theme.
class AccountScreen extends StatefulWidget {
  const AccountScreen({
    super.key,
    this.load = loadAccount,
    this.upload = uploadAvatar,
    this.photoUrl = avatarUrl,
    this.delete = deleteAccount,
  });

  // where the data comes from (tests pass stand-ins)
  final Future<Account> Function() load;
  final Future<String> Function(Uint8List webp) upload;
  final Future<String> Function(String path) photoUrl;
  final Future<void> Function() delete;

  @override
  State<AccountScreen> createState() => _AccountScreenState();
}

class _AccountScreenState extends State<AccountScreen> {
  late Future<Account> _data = widget.load();
  Future<String>? _photo;
  String? _photoPath;
  var _uploading = false;

  Future<void> _refresh() async {
    final next = widget.load();
    setState(() {
      _data = next;
    });
    try {
      await next;
    } catch (_) {
      // the error state says what happened; the spinner just stops
    }
  }

  // a signed link for the current photo, fetched once per path
  Future<String>? _photoFor(String? path) {
    if (path != _photoPath) {
      _photoPath = path;
      _photo = path == null ? null : widget.photoUrl(path);
    }
    return _photo;
  }

  Future<void> _changePhoto() async {
    final source = await showChoiceSheet(
      context,
      title: 'Profile photo',
      options: const [('camera', 'Take a photo'), ('gallery', 'Choose from gallery')],
    );
    if (source == null) return;
    setState(() => _uploading = true);
    String? problem;
    try {
      final file = await ImagePicker().pickImage(source: source == 'camera' ? ImageSource.camera : ImageSource.gallery);
      final bytes = file == null ? null : await compressPhoto(file, side: 512);
      if (file != null && bytes == null) problem = "Couldn't use that photo. Try another one.";
      if (bytes != null) {
        final path = await widget.upload(bytes);
        _photoPath = null; // the same path holds a new photo: fetch a fresh link
        _photoFor(path);
        HapticFeedback.lightImpact();
      }
    } on PlatformException {
      problem = source == 'camera'
          ? "Couldn't open the camera. Check that CampusTrackr may use it in your phone's settings."
          : "Couldn't open your photos. Check that CampusTrackr may use them in your phone's settings.";
    } catch (_) {
      problem = "Couldn't save the photo. Check your connection and try again.";
    }
    if (!mounted) return;
    setState(() => _uploading = false);
    if (problem != null) {
      HapticFeedback.mediumImpact();
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(problem)));
    }
  }

  Future<void> _signOut() async {
    final auth = AuthScope.read(context);
    final messenger = ScaffoldMessenger.of(context);
    // leave the protected screen first, so signing out doesn't bounce to the sign-in screen
    context.go('/');
    final error = await auth.signOut();
    if (error != null) messenger.showSnackBar(SnackBar(content: Text(error)));
  }

  Future<void> _delete() async {
    final deleted = await showModalBottomSheet<bool>(
      context: context,
      useSafeArea: true,
      isScrollControlled: true,
      showDragHandle: true,
      builder: (_) => _DeleteSheet(delete: widget.delete),
    );
    if (deleted != true || !mounted) return;
    final auth = AuthScope.read(context);
    final messenger = ScaffoldMessenger.of(context);
    context.go('/');
    if (auth.signedIn) await auth.signOut(); // the account is gone; this only clears the session on the phone
    messenger.showSnackBar(const SnackBar(content: Text('Your account and everything in it were deleted.')));
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return FutureBuilder(
      future: _data,
      builder: (context, snap) {
        final account = snap.data;
        final photo = _uploading ? _photo : _photoFor(account?.avatarPath ?? _photoPath);
        return AppScaffold(
          title: 'Account',
          onRefresh: _refresh,
          children: [
            if (snap.connectionState != ConnectionState.done)
              Semantics(
                label: 'Loading',
                child: Container(height: 120, decoration: BoxDecoration(color: c.tint2, borderRadius: BorderRadius.circular(AppRadius.lg))),
              )
            else if (account == null)
              Note(
                title: "Couldn't load your account.",
                body: 'Check your connection and try again.',
                action: PrimaryButton(label: 'Try again', onPressed: _refresh),
              )
            else ...[
              _Profile(account: account, photo: photo, busy: _uploading, onChangePhoto: _changePhoto),
              _Stats(account: account),
              if (account.staff)
                OutlinedButton.icon(
                  onPressed: () => context.push('/desk'),
                  icon: Icon(LucideIcons.archive, size: 18, color: c.ink),
                  label: const Text('Open the security desk'),
                ),
            ],
            const SizedBox(height: 4),
            Semantics(header: true, child: Text('Theme', style: AppType.title.copyWith(color: c.ink))),
            ValueListenableBuilder(
              valueListenable: themeMode,
              builder: (context, mode, _) => Segmented(
                labels: const ['System', 'Light', 'Dark'],
                value: ThemeMode.values.indexOf(mode),
                onChanged: (i) {
                  HapticFeedback.selectionClick();
                  setThemeMode(ThemeMode.values[i]);
                },
              ),
            ),
            Text('System follows your phone. The choice stays on this phone.', style: AppType.bodySm.copyWith(color: c.muted)),
            Align(
              alignment: AlignmentDirectional.centerStart,
              child: TextButton(onPressed: () => context.push('/home'), child: const Text('About CampusTrackr')),
            ),
            OutlinedButton(onPressed: _signOut, child: const Text('Sign out')),
            Align(alignment: AlignmentDirectional.centerStart, child: TextButton(onPressed: _delete, child: const Text('Delete account'))),
          ],
        );
      },
    );
  }
}

// Confirms deleting the account. True once it is deleted.
class _DeleteSheet extends StatefulWidget {
  const _DeleteSheet({required this.delete});

  final Future<void> Function() delete;

  @override
  State<_DeleteSheet> createState() => _DeleteSheetState();
}

class _DeleteSheetState extends State<_DeleteSheet> {
  var _busy = false;
  String? _error;

  Future<void> _confirm() async {
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await widget.delete();
      if (!mounted) return;
      HapticFeedback.lightImpact();
      Navigator.pop(context, true);
    } catch (e) {
      if (!mounted) return;
      HapticFeedback.mediumImpact();
      setState(() {
        _busy = false;
        _error = deskAccountRefused(e)
            ? 'Desk accounts are removed by the campus security office. Ask them to close this one.'
            : "Couldn't delete the account. Check your connection and try again.";
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return SingleChildScrollView(
      padding: EdgeInsets.fromLTRB(kGutter, 0, kGutter, 24 + MediaQuery.paddingOf(context).bottom),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 20,
        children: [
          Semantics(header: true, child: Text('Delete your account?', style: AppType.title.copyWith(color: c.ink))),
          Text(
            'Your profile, reports, claims, chats and photos are deleted from CampusTrackr, and you are signed out. '
            "Claims you're waiting on are withdrawn. This can't be undone.",
            style: AppType.bodyUi.copyWith(color: c.text),
          ),
          if (_error case final error?) FormError(error),
          PrimaryButton(label: 'Delete my account', busy: _busy, busyLabel: 'Deleting…', onPressed: _confirm),
          Center(child: TextButton(onPressed: _busy ? null : () => Navigator.pop(context, false), child: const Text('Cancel'))),
        ],
      ),
    );
  }
}

// The photo (or initials), the name and the email. Only this person ever sees them.
class _Profile extends StatelessWidget {
  const _Profile({required this.account, required this.photo, required this.busy, required this.onChangePhoto});

  final Account account;
  final Future<String>? photo;
  final bool busy;
  final VoidCallback onChangePhoto;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final name = account.name.trim();
    final hasPhoto = photo != null;
    return Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(borderRadius: BorderRadius.circular(AppRadius.lg), border: Border.all(color: c.line, width: 1.5)),
      child: Row(
        spacing: 16,
        children: [
          Semantics(
            button: true,
            label: busy ? 'Saving photo' : (hasPhoto ? 'Change profile photo' : 'Add a profile photo'),
            excludeSemantics: true,
            onTap: busy ? null : onChangePhoto,
            child: InkWell(
              onTap: busy ? null : onChangePhoto,
              customBorder: const CircleBorder(),
              child: Container(
                width: 72,
                height: 72,
                clipBehavior: Clip.antiAlias,
                alignment: Alignment.center,
                decoration: BoxDecoration(shape: BoxShape.circle, color: c.tint2, border: Border.all(color: c.ink, width: 1.5)),
                child: busy
                    ? const SizedBox.square(dimension: 24, child: CircularProgressIndicator.adaptive(strokeWidth: 2))
                    : FutureBuilder(
                        future: photo,
                        builder: (context, url) => url.hasData
                            ? Image.network(url.data!, width: 72, height: 72, fit: BoxFit.cover, cacheWidth: (72 * MediaQuery.devicePixelRatioOf(context)).round())
                            : Text(initials(name), style: AppType.title.copyWith(color: c.ink)),
                      ),
              ),
            ),
          ),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              spacing: 4,
              children: [
                Text(name.isEmpty ? 'No name yet' : name, style: AppType.title.copyWith(color: c.ink)),
                if (account.email.isNotEmpty) Text(account.email, style: AppType.bodySm.copyWith(color: c.text)),
                Stamp('Only you see this', small: true, color: c.muted),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

// Three counts in tabular figures, each read as one sentence by screen readers.
class _Stats extends StatelessWidget {
  const _Stats({required this.account});

  final Account account;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    Widget stat(int n, String label) => Expanded(
      child: Semantics(
        label: '$n ${label.toLowerCase()}',
        excludeSemantics: true,
        child: Container(
          padding: const EdgeInsets.all(16),
          decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.lg)),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            spacing: 8,
            children: [
              Text(n.toString().padLeft(2, '0'), style: AppType.ticketNumber.copyWith(color: c.ink, fontFeatures: const [FontFeature.tabularFigures()])),
              Stamp(label, small: true, color: c.muted),
            ],
          ),
        ),
      ),
    );
    return IntrinsicHeight(
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 8,
        children: [stat(account.reports, 'Reports filed'), stat(account.returned, 'Items returned'), stat(account.claims, 'Claims made')],
      ),
    );
  }
}

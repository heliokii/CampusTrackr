import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';
import 'package:image_picker/image_picker.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/format.dart';
import '../data/items.dart';
import '../data/places.dart';
import '../data/report.dart';
import '../theme/tokens.dart';
import '../widgets/common/account_button.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/auth_scope.dart';
import '../widgets/common/choice_sheet.dart';
import '../widgets/common/pill_chip.dart';
import '../widgets/common/press_scale.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/form/field.dart';
import '../widgets/form/form_error.dart';
import '../widgets/form/picker_field.dart';
import '../widgets/ui/dashed.dart';
import '../widgets/ui/floor_picker.dart';
import '../widgets/ui/found_tag.dart';
import '../widgets/ui/ticket.dart';

/// Opens the report form, signing in first when needed. [lost] and [name] prefill it (from an empty search
/// or a lost report's "Report it found").
void openReport(BuildContext context, {bool? lost, String name = ''}) {
  final query = {if (lost != null) 'type': lost ? 'lost' : 'found', if (name.trim().isNotEmpty) 'name': name.trim()};
  final target = Uri(path: '/report', queryParameters: query.isEmpty ? null : query).toString();
  if (AuthScope.read(context).signedIn) {
    context.go(target);
  } else {
    context.push('/auth?next=${Uri.encodeComponent(target)}');
  }
}

/// `/report`: four steps (Type, What, Where and when, Review). The draft lives here, so going back,
/// switching tabs and coming back keep every value.
class ReportScreen extends StatefulWidget {
  const ReportScreen({super.key, this.type, this.name});

  /// 'lost' or 'found' from a link; anything else is ignored.
  final String? type;
  final String? name;

  @override
  State<ReportScreen> createState() => _ReportScreenState();
}

class _ReportScreenState extends State<ReportScreen> {
  var _draft = ReportDraft();
  var _step = 1;
  var _errors = <String, String>{};
  var _busy = false;
  var _addingPhoto = false;
  String? _formError;
  final _name = TextEditingController();
  final _description = TextEditingController();

  @override
  void initState() {
    super.initState();
    _prefill();
  }

  @override
  void didUpdateWidget(ReportScreen old) {
    super.didUpdateWidget(old);
    if (old.type != widget.type || old.name != widget.name) _prefill();
  }

  @override
  void dispose() {
    _name.dispose();
    _description.dispose();
    super.dispose();
  }

  // A link only fills an untouched form, so it never overwrites someone's work.
  void _prefill() {
    final lost = switch (widget.type) {
      'lost' => true,
      'found' => false,
      _ => null,
    };
    if (lost == null || !_draft.pristine) return;
    _draft.lost = lost;
    _name.text = _draft.name = widget.name?.trim() ?? '';
    _step = 2;
  }

  void _pickType(bool lost) {
    HapticFeedback.selectionClick();
    setState(() {
      _draft.lost = lost;
      _errors = {};
      _step = 2;
    });
  }

  void _next() {
    final errors = validateStep(_draft, _step);
    setState(() => _errors = errors);
    if (errors.isNotEmpty) {
      HapticFeedback.mediumImpact();
      return;
    }
    setState(() => _step++);
  }

  void _back() => setState(() {
    _step--;
    _errors = {};
    _formError = null;
  });

  Future<void> _addPhoto() async {
    final source = await showChoiceSheet(
      context,
      title: 'Add a photo',
      options: const [('camera', 'Take a photo'), ('gallery', 'Choose from gallery')],
    );
    if (source == null) return;
    setState(() => _addingPhoto = true);
    String? problem;
    try {
      final file = await ImagePicker().pickImage(source: source == 'camera' ? ImageSource.camera : ImageSource.gallery);
      if (file != null) {
        final bytes = await compressPhoto(file);
        if (bytes == null) {
          problem = "Couldn't use that photo. Try another one.";
        } else {
          _draft.photos.add(bytes);
        }
      }
    } on PlatformException {
      problem = source == 'camera'
          ? "Couldn't open the camera. Check that CampusTrackr may use it in your phone's settings."
          : "Couldn't open your photos. Check that CampusTrackr may use them in your phone's settings.";
    }
    if (!mounted) return;
    setState(() => _addingPhoto = false);
    if (problem != null) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(problem)));
  }

  Future<void> _pickBuilding() async {
    final id = await showChoiceSheet(
      context,
      title: 'Building',
      selected: _draft.buildingId,
      options: [for (final b in buildings) (b.id, b.label)],
    );
    if (id == null || id == _draft.buildingId) return;
    setState(() {
      _draft.buildingId = id;
      _draft.floor = null; // floors belong to one building
      _errors.remove('building');
    });
  }

  // shortcut: the pickers work in the phone's time zone, which is Manila for the pilot; convert if other campuses join
  Future<void> _pickDay() async {
    final now = DateTime.now();
    final day = await showDatePicker(
      context: context,
      initialDate: _draft.happenedAt,
      firstDate: now.subtract(const Duration(days: 365)),
      lastDate: now,
    );
    if (day == null) return;
    final t = _draft.happenedAt;
    setState(() => _draft.happenedAt = DateTime(day.year, day.month, day.day, t.hour, t.minute));
  }

  Future<void> _pickTime() async {
    final time = await showTimePicker(context: context, initialTime: TimeOfDay.fromDateTime(_draft.happenedAt));
    if (time == null) return;
    final t = _draft.happenedAt;
    setState(() => _draft.happenedAt = DateTime(t.year, t.month, t.day, time.hour, time.minute));
  }

  Future<void> _submit() async {
    final errors = validateStep(_draft, 4);
    if (errors.isNotEmpty) {
      // back to the first step that needs a fix
      HapticFeedback.mediumImpact();
      setState(() {
        _errors = errors;
        _step = errors.containsKey('type') ? 1 : (errors.keys.any(const {'name', 'category', 'description'}.contains) ? 2 : 3);
      });
      return;
    }
    setState(() {
      _busy = true;
      _formError = null;
    });
    try {
      final filed = await fileReport(_draft);
      listItems(refresh: true);
      if (!mounted) return;
      HapticFeedback.lightImpact();
      setState(() {
        _draft = ReportDraft();
        _name.clear();
        _description.clear();
        _step = 1;
        _busy = false;
      });
      final n = filed.failedPhotos;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(n == 0 ? 'Report filed.' : "Report filed. $n ${n == 1 ? "photo didn't" : "photos didn't"} upload.")),
      );
      context.push('/item/${filed.id}');
    } catch (_) {
      if (!mounted) return;
      HapticFeedback.mediumImpact();
      setState(() {
        _busy = false;
        _formError = "Couldn't send your report. Check your connection and try again.";
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final lost = _draft.lost ?? true;
    final title = switch (_step) {
      1 => 'Lost or found?',
      2 => lost ? 'What did you lose?' : 'What did you find?',
      3 => lost ? 'Where did you lose it?' : 'Where did you find it?',
      _ => 'Check your report',
    };
    return PopScope(
      // system back and the edge swipe step back through the form before leaving it
      canPop: _step == 1,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop && !_busy) _back();
      },
      child: AppScaffold(
        key: ValueKey(_step), // each step starts at the top
        root: _step == 1,
        onBack: _step > 1 && !_busy ? _back : null,
        title: title,
        kicker: Ticket(mark: const Icon(LucideIcons.squarePen), label: 'Report', count: '0$_step / 04'),
        actions: [if (_step == 1) const AccountButton()],
        children: switch (_step) {
          1 => _typeStep(),
          2 => _whatStep(),
          3 => _whereStep(),
          _ => _reviewStep(),
        },
      ),
    );
  }

  List<Widget> _typeStep() => [
    _TypeCard(
      icon: LucideIcons.search,
      title: 'I lost something',
      body: 'Describe it so a finder can match it.',
      picked: _draft.lost == true,
      onTap: () => _pickType(true),
    ),
    _TypeCard(
      icon: LucideIcons.tag,
      title: 'I found something',
      body: 'Log it so the owner can find it.',
      picked: _draft.lost == false,
      onTap: () => _pickType(false),
    ),
  ];

  List<Widget> _whatStep() {
    final c = AppColors.of(context);
    final lost = _draft.lost ?? true;
    return [
      Field(
        label: 'Item name',
        controller: _name,
        help: 'A few words, like "black umbrella".',
        error: _errors['name'],
        onChanged: (v) => _draft.name = v,
      ),
      Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 8,
        children: [
          Semantics(header: true, child: Text('Category', style: AppType.bodyUiStrong.copyWith(color: c.ink))),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              for (final cat in categories)
                PillChip(
                  label: cat.label,
                  selected: _draft.categoryId == cat.id,
                  onTap: () {
                    HapticFeedback.selectionClick();
                    setState(() {
                      _draft.categoryId = cat.id;
                      _errors.remove('category');
                    });
                  },
                ),
            ],
          ),
          if (_errors['category'] case final error?) _InlineError(error),
        ],
      ),
      Field(
        label: 'Description',
        controller: _description,
        maxLines: 6,
        help: lost
            ? 'Color, brand, stickers, marks.'
            : "Color, brand, stickers, marks. Leave out one detail only the owner would know. You'll use it to check claims.",
        error: _errors['description'],
        onChanged: (v) => _draft.description = v,
      ),
      _Photos(photos: _draft.photos, busy: _addingPhoto, onAdd: _addPhoto, onRemove: (i) => setState(() => _draft.photos.removeAt(i))),
      PrimaryButton(label: 'Next', onPressed: _next),
    ];
  }

  List<Widget> _whereStep() {
    final b = buildingById(_draft.buildingId);
    final lost = _draft.lost ?? true;
    return [
      PickerField(
        label: 'Building',
        value: b?.label,
        placeholder: 'Choose a building',
        icon: LucideIcons.mapPin,
        error: _errors['building'],
        onTap: _pickBuilding,
      ),
      if (b != null && b.levels > 1)
        Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 6,
          children: [
            // the slabs carry their own spoken label
            ExcludeSemantics(child: Text('Floor', style: AppType.bodyUiStrong.copyWith(color: AppColors.of(context).ink))),
            FloorPicker(
              levels: b.levels,
              value: _draft.floor,
              allowAll: false,
              label: 'Floor in ${b.name}',
              onChanged: (f) => setState(() {
                _draft.floor = f;
                _errors.remove('floor');
              }),
            ),
            if (_errors['floor'] case final error?) _InlineError(error),
          ],
        ),
      PickerField(
        label: 'Day',
        value: formatDay(_draft.happenedAt),
        placeholder: '',
        icon: LucideIcons.calendar,
        help: lost ? 'About when you last had it.' : 'When you found it.',
        onTap: _pickDay,
      ),
      PickerField(
        label: 'Time',
        value: formatTime(_draft.happenedAt),
        placeholder: '',
        icon: LucideIcons.clock,
        error: _errors['when'],
        onTap: _pickTime,
      ),
      PrimaryButton(label: 'Next', onPressed: _next),
    ];
  }

  List<Widget> _reviewStep() {
    final c = AppColors.of(context);
    final lost = _draft.lost ?? true;
    final b = buildingById(_draft.buildingId);
    return [
      FoundTag(
        lost: lost,
        rows: [
          ('Item', _draft.name.trim()),
          ('Category', categoryLabel(_draft.categoryId)),
          ('Where', placeLong(b, _draft.floorToSave ?? 1)),
          ('When', formatWhen(_draft.happenedAt)),
        ],
      ),
      if (_draft.photos.isNotEmpty)
        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: [for (final p in _draft.photos) _Thumb(bytes: p)],
        ),
      Text(
        _draft.description.trim().isEmpty ? 'No description.' : _draft.description.trim(),
        style: AppType.bodyUi.copyWith(color: c.text),
      ),
      Text(
        'Your name and contact details never appear on the report. It says "a verified student".',
        style: AppType.bodySm.copyWith(color: c.muted),
      ),
      if (_formError case final error?) FormError(error),
      PrimaryButton(label: 'Submit report', busy: _busy, busyLabel: 'Sending…', onPressed: _submit),
    ];
  }
}

// A field's error under a group of buttons (category chips, floor slabs), styled like Field's and read out when it appears.
class _InlineError extends StatelessWidget {
  const _InlineError(this.message);

  final String message;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Semantics(
      liveRegion: true,
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        spacing: 6,
        children: [
          Padding(padding: const EdgeInsets.only(top: 2), child: Icon(LucideIcons.circleAlert, size: 16, color: c.danger)),
          Expanded(child: Text(message, style: AppType.bodySm.copyWith(color: c.danger))),
        ],
      ),
    );
  }
}

// Step 1: one big target per kind of report. Picked edge in orange (orange means picked).
class _TypeCard extends StatelessWidget {
  const _TypeCard({required this.icon, required this.title, required this.body, required this.picked, required this.onTap});

  final IconData icon;
  final String title, body;
  final bool picked;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Semantics(
      button: true,
      selected: picked,
      label: '$title. $body',
      excludeSemantics: true,
      onTap: onTap,
      child: PressScale(
        child: Material(
          color: c.tint,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(AppRadius.lg),
            side: BorderSide(color: picked ? c.accent : c.ink, width: picked ? 2 : 1.5),
          ),
          clipBehavior: Clip.antiAlias,
          child: InkWell(
            onTap: onTap,
            highlightColor: c.tint2,
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Row(
                spacing: 16,
                children: [
                  Icon(icon, size: 28, color: c.ink),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      spacing: 4,
                      children: [
                        Text(title, style: AppType.title.copyWith(color: c.ink)),
                        Text(body, style: AppType.bodyUi.copyWith(color: c.text)),
                      ],
                    ),
                  ),
                  Icon(LucideIcons.chevronRight, size: 20, color: c.ink),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

// Photo dropzone: dashed while empty (nothing attached yet), solid once it holds photos.
class _Photos extends StatelessWidget {
  const _Photos({required this.photos, required this.busy, required this.onAdd, required this.onRemove});

  final List<Uint8List> photos;
  final bool busy;
  final VoidCallback onAdd;
  final ValueChanged<int> onRemove;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final full = photos.length >= maxPhotos;
    final add = Semantics(
      button: true,
      label: busy ? 'Adding photo' : 'Add a photo',
      excludeSemantics: true,
      onTap: busy || full ? null : onAdd,
      child: InkWell(
        onTap: busy || full ? null : onAdd,
        borderRadius: BorderRadius.circular(AppRadius.md),
        // at least the size of a thumbnail; grows (and wraps its words) with large text
        child: Container(
          width: photos.isEmpty ? double.infinity : 88,
          constraints: const BoxConstraints(minHeight: 88),
          padding: const EdgeInsets.all(8),
          alignment: Alignment.center,
          child: busy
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
                _Thumb(bytes: p),
                Positioned(
                  top: -4,
                  right: -4,
                  child: IconButton(
                    tooltip: 'Remove photo ${i + 1}',
                    style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
                    onPressed: () => onRemove(i),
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
        Semantics(header: true, child: Text('Photos', style: AppType.bodyUiStrong.copyWith(color: c.ink))),
        photos.isEmpty ? CustomPaint(foregroundPainter: DashedEdge(color: c.ink, radius: AppRadius.lg), child: box) : box,
        Text(
          'Up to $maxPhotos. Leave faces and ID numbers out of the picture.',
          style: AppType.bodySm.copyWith(color: c.muted),
        ),
      ],
    );
  }
}

class _Thumb extends StatelessWidget {
  const _Thumb({required this.bytes});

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

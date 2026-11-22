import 'package:flutter/services.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/desk.dart';
import '../data/items.dart';
import '../data/places.dart';
import '../data/report.dart';
import '../theme/tokens.dart';
import '../widgets/common/app_scaffold.dart';
import '../widgets/common/choice_sheet.dart';
import '../widgets/common/pill_chip.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/form/field.dart';
import '../widgets/form/form_error.dart';
import '../widgets/form/inline_error.dart';
import '../widgets/form/photo_field.dart';
import '../widgets/form/picker_field.dart';
import '../widgets/ui/floor_picker.dart';

/// The desk's intake form (A10): one page for an item someone hands in. It files a found report from the desk
/// account and records the shelf. Opened from the desk as a page of its own; it pops true once the item is logged.
class DeskIntakeScreen extends StatefulWidget {
  const DeskIntakeScreen({super.key, this.log = logSurrendered});

  final Future<({String id, int failedPhotos})> Function(Map<String, dynamic> row, List<Uint8List> photos, String shelf) log;

  @override
  State<DeskIntakeScreen> createState() => _DeskIntakeScreenState();
}

class _DeskIntakeScreenState extends State<DeskIntakeScreen> {
  final _draft = ReportDraft()..lost = false;
  final _name = TextEditingController();
  final _description = TextEditingController();
  final _shelf = TextEditingController();
  var _errors = <String, String>{};
  var _busy = false;
  String? _formError;

  // the id from the first try, so trying again after a failure files the report once
  String? _id;

  @override
  void dispose() {
    _name.dispose();
    _description.dispose();
    _shelf.dispose();
    super.dispose();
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

  Future<void> _submit() async {
    final errors = {...validateStep(_draft, 4), 'shelf': ?validateShelf(_shelf.text)};
    setState(() => _errors = errors);
    if (errors.isNotEmpty) {
      HapticFeedback.mediumImpact();
      return;
    }
    final row = reportRow(_draft);
    row['id'] = _id ??= row['id'] as String;
    setState(() {
      _busy = true;
      _formError = null;
    });
    try {
      final filed = await widget.log(row, [..._draft.photos], _shelf.text);
      listItems(refresh: true);
      if (!mounted) return;
      HapticFeedback.lightImpact();
      final messenger = ScaffoldMessenger.of(context);
      final n = filed.failedPhotos;
      Navigator.pop(context, true);
      messenger.showSnackBar(
        SnackBar(
          content: Text(
            'Logged on shelf ${_shelf.text.trim()}.${n == 0 ? '' : " $n ${n == 1 ? "photo didn't" : "photos didn't"} upload."}',
          ),
        ),
      );
    } catch (_) {
      if (!mounted) return;
      HapticFeedback.mediumImpact();
      setState(() {
        _busy = false;
        _formError = "Couldn't log the item. Check your connection and try again.";
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final b = buildingById(_draft.buildingId);
    return AppScaffold(
      title: 'Log a surrendered item',
      children: [
        Field(
          label: 'Item name',
          controller: _name,
          help: 'A few words, like "black umbrella".',
          error: _errors['name'],
          enabled: !_busy,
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
            if (_errors['category'] case final error?) InlineError(error),
          ],
        ),
        Field(
          label: 'Description',
          controller: _description,
          maxLines: 4,
          help: 'Color, brand, stickers, marks. Leave out one detail only the owner would know, to check claims with.',
          error: _errors['description'],
          enabled: !_busy,
          onChanged: (v) => _draft.description = v,
        ),
        PhotoField(
          label: 'Photos',
          help: 'Up to $maxPhotos. Leave faces and ID numbers out of the picture.',
          photos: _draft.photos,
          max: maxPhotos,
          onAdd: (bytes) => setState(() => _draft.photos.add(bytes)),
          onRemove: (i) => setState(() => _draft.photos.removeAt(i)),
        ),
        PickerField(
          label: 'Where it was found',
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
              ExcludeSemantics(child: Text('Floor', style: AppType.bodyUiStrong.copyWith(color: c.ink))),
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
              if (_errors['floor'] case final error?) InlineError(error),
            ],
          ),
        Field(
          label: 'Shelf or box',
          controller: _shelf,
          help: 'Where it is kept at the desk, like "B-04". Only desk staff see this.',
          error: _errors['shelf'],
          enabled: !_busy,
        ),
        if (_formError case final error?) FormError(error),
        PrimaryButton(label: 'Log item', busy: _busy, busyLabel: 'Saving…', onPressed: _submit),
      ],
    );
  }
}

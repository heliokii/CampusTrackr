import 'package:flutter/semantics.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';

/// A form-level message, read out when it appears. Words and an icon, never color alone.
class FormError extends StatefulWidget {
  const FormError(this.message, {super.key});

  final String message;

  @override
  State<FormError> createState() => _FormErrorState();
}

class _FormErrorState extends State<FormError> {
  void _announce() => SemanticsService.sendAnnouncement(View.of(context), widget.message, TextDirection.ltr);

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) _announce();
    });
  }

  @override
  void didUpdateWidget(FormError old) {
    super.didUpdateWidget(old);
    if (widget.message != old.message) _announce();
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
      decoration: BoxDecoration(color: c.tint, borderRadius: BorderRadius.circular(AppRadius.md)),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        spacing: 8,
        children: [
          Padding(
            padding: const EdgeInsets.only(top: 2),
            child: Icon(LucideIcons.circleAlert, size: 16, color: c.danger),
          ),
          Expanded(child: Text(widget.message, style: AppType.bodySm.copyWith(color: c.danger))),
        ],
      ),
    );
  }
}

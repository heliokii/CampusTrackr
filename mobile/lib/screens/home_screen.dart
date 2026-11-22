import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/settings.dart';
import '../theme/tokens.dart';
import '../widgets/common/press_scale.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/common/wordmark.dart';
import '../widgets/ui/dashed.dart';
import '../widgets/ui/stamp.dart';
import 'report_screen.dart';

/// `/home`: the welcome on first launch (proposed), also opened from Account. The proposal cover in ten seconds:
/// what the app does, then the two ways in.
class HomeScreen extends StatelessWidget {
  const HomeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final back = context.canPop();
    void lost() {
      markHomeSeen();
      // search first: an empty search offers "Report it lost" with the words carried over
      context.go('/');
    }

    void found() {
      markHomeSeen();
      openReport(context, lost: false);
    }

    return Scaffold(
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(kGutter, 8, kGutter, 40),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              SizedBox(
                height: 48,
                child: back
                    ? Align(
                        alignment: AlignmentDirectional.centerStart,
                        child: IconButton(
                          tooltip: 'Back',
                          style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
                          onPressed: () => context.pop(),
                          icon: Icon(
                            Theme.of(context).platform == TargetPlatform.iOS ? LucideIcons.chevronLeft : LucideIcons.arrowLeft,
                            size: 24,
                            color: c.ink,
                          ),
                        ),
                      )
                    : null,
              ),
              // the cover's mono top rule
              Container(
                padding: const EdgeInsets.only(bottom: 12),
                decoration: BoxDecoration(border: Border(bottom: BorderSide(color: c.ink, width: 1.5))),
                child: Stamp('BatStateU Alangilan · CampusTrackr', color: c.muted),
              ),
              const SizedBox(height: 28),
              Semantics(header: true, label: 'CampusTrackr', excludeSemantics: true, child: const Wordmark(large: true)),
              const SizedBox(height: 20),
              Text.rich(
                TextSpan(
                  text: 'A lost and found that ',
                  children: [
                    // the highlighter mark, DESIGN.md's one allowed gradient, drawn as a low, wide stroke
                    TextSpan(
                      text: 'gets things back to their owners.',
                      style: TextStyle(
                        decoration: TextDecoration.underline,
                        decorationColor: c.accent.withValues(alpha: .35),
                        decorationThickness: 7,
                      ),
                    ),
                    const TextSpan(
                      text: ' Report it, search it in plain words, prove it’s yours, and arrange the return without giving out your number.',
                    ),
                  ],
                ),
                style: AppType.lead.copyWith(color: c.ink),
              ),
              const SizedBox(height: 28),
              PrimaryButton(label: 'I lost something', onPressed: lost),
              const SizedBox(height: 12),
              PressScale(child: OutlinedButton(onPressed: found, child: const Text('I found something'))),
              const SizedBox(height: 48),
              Semantics(header: true, child: Text('How it gets back', style: AppType.title.copyWith(color: c.ink))),
              const SizedBox(height: 20),
              const _Steps(),
            ],
          ),
        ),
      ),
    );
  }
}

const _steps = [
  ('Report', 'The finder or the owner files a report: photo, category, description, and the building and floor.'),
  ('Match', 'Search in plain words. The app compares meaning, not just keywords, and suggests likely matches.'),
  ('Claim and return', 'The owner proves the item is theirs. Once the finder approves, a private chat opens to set a safe handover spot on campus.'),
];

// The proposal's three steps on a dashed line; the last stop is orange (the item is home).
class _Steps extends StatelessWidget {
  const _Steps();

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 24,
      children: [
        for (final (i, (title, body)) in _steps.indexed)
          MergeSemantics(
            child: CustomPaint(
              painter: i == _steps.length - 1 ? null : _Line(color: c.ink.withValues(alpha: .35)),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                spacing: 16,
                children: [
                  Container(
                    width: 48,
                    height: 48,
                    alignment: Alignment.center,
                    decoration: BoxDecoration(
                      shape: BoxShape.circle,
                      color: i == _steps.length - 1 ? c.accent : c.page,
                      border: Border.all(color: i == _steps.length - 1 ? c.accent : c.ink, width: 1.5),
                    ),
                    child: Text(
                      '${i + 1}',
                      style: AppType.stepNumber.copyWith(color: i == _steps.length - 1 ? AppColors.onAccent : c.ink),
                    ),
                  ),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      spacing: 4,
                      children: [
                        Padding(
                          padding: const EdgeInsets.only(top: 10),
                          child: Text(title, style: AppType.title.copyWith(color: c.ink)),
                        ),
                        Text(body, style: AppType.bodyUi.copyWith(color: c.text)),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
      ],
    );
  }
}

// From under this step's circle down across the gap to the next one.
class _Line extends CustomPainter {
  const _Line({required this.color});

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = color
      ..strokeWidth = 2
      ..style = PaintingStyle.stroke;
    drawDashed(canvas, Path()..moveTo(24, 52)..lineTo(24, size.height + 20), paint);
  }

  @override
  bool shouldRepaint(_Line old) => old.color != color;
}

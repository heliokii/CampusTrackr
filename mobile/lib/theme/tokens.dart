// DESIGN.md tokens for the app: colors, type, radii, motion, and the Material theme built from them.
// Components read colors with AppColors.of(context); never hard-code hex outside this file.
import 'package:material_ui/material_ui.dart';

class AppColors {
  const AppColors({
    required this.page,
    required this.tint,
    required this.tint2,
    required this.ink,
    required this.text,
    required this.muted,
    required this.line,
    required this.accent,
    required this.accentInk,
    required this.inverse,
    required this.inverseText,
    required this.inverseMuted,
    required this.danger,
  });

  final Color page, tint, tint2, ink, text, muted, line, accent, accentInk, inverse, inverseText, inverseMuted, danger;

  /// Text on Found-Tag Orange is always Harbor Ink, in both themes (5.6:1).
  static const onAccent = Color(0xFF0F1B2D);

  /// Ticket strip text stays white in both themes.
  static const onInverse = Color(0xFFFFFFFF);

  static const light = AppColors(
    page: Color(0xFFFFFFFF),
    tint: Color(0xFFF1F4F8),
    tint2: Color(0xFFE3E9F1),
    ink: Color(0xFF0F1B2D),
    text: Color(0xFF2A3647),
    muted: Color(0xFF5B6879),
    line: Color(0xFFD3DAE4),
    accent: Color(0xFFFF5B1F),
    accentInk: Color(0xFFB93A0B),
    inverse: Color(0xFF0F1B2D),
    inverseText: Color(0xFFD5DDE8),
    inverseMuted: Color(0xFFAAB6C6),
    danger: Color(0xFFC0262D),
  );

  static const dark = AppColors(
    page: Color(0xFF0F1B2D),
    tint: Color(0xFF1A2940),
    tint2: Color(0xFF22324A),
    ink: Color(0xFFFFFFFF),
    text: Color(0xFFC9D3E0),
    muted: Color(0xFFAAB6C6),
    line: Color(0xFF33445E),
    accent: Color(0xFFFF5B1F),
    accentInk: Color(0xFFFF7A45),
    inverse: Color(0xFF22324A),
    inverseText: Color(0xFFC9D3E0),
    inverseMuted: Color(0xFFAAB6C6),
    danger: Color(0xFFFF8A80),
  );

  static AppColors of(BuildContext context) => Theme.of(context).brightness == Brightness.dark ? dark : light;
}

/// Type scale at phone sizes (the web clamp() values at 360px).
abstract final class AppType {
  static const _tabular = [FontFeature.tabularFigures()];

  /// Archivo with matching weight and width axes. Width above 100 is for headings and numbers only.
  static TextStyle _archivo(double size, int weight, {double width = 100, double height = 1.5, double trackingEm = 0}) =>
      TextStyle(
        fontFamily: 'Archivo',
        fontSize: size,
        height: height,
        letterSpacing: trackingEm * size,
        fontWeight: FontWeight.values[(weight / 100).round().clamp(1, 9) - 1],
        fontVariations: [FontVariation('wght', weight.toDouble()), FontVariation('wdth', width)],
      );

  static TextStyle _mono(double size, double trackingEm) => TextStyle(
    fontFamily: 'IBM Plex Mono',
    fontSize: size,
    height: 1.4,
    letterSpacing: trackingEm * size,
    fontWeight: FontWeight.w500,
    fontFeatures: _tabular,
  );

  static final wordmarkSm = _archivo(20, 800, width: 112, height: 1, trackingEm: -0.045);

  /// The cover wordmark on Home (clamp(36px, 12.2cqi, 168px) on a 360dp phone).
  static final wordmark = _archivo(40, 800, width: 112, height: .88, trackingEm: -0.045);
  static final pageTitle = _archivo(26, 760, width: 108, height: 1.1, trackingEm: -0.025);
  static final title = _archivo(20, 700, width: 104, height: 1.25, trackingEm: -0.01);
  static final lead = _archivo(18, 400);
  static final bodyUi = _archivo(16, 400);
  static final bodyUiStrong = _archivo(16, 600);
  static final bodySm = _archivo(14, 400);
  static final button = _archivo(16, 600, height: 1.2);

  /// The compact title that fades into the bar when the large title scrolls away (iOS pattern).
  static final barTitle = _archivo(17, 600, height: 1.2);
  static final tagValue = _archivo(15.5, 600, height: 1.35);
  static final ticketNumber = _archivo(21, 800, width: 120, height: 1);
  static final stepNumber = _archivo(17, 800, width: 120, height: 1).copyWith(fontFeatures: _tabular);

  /// IBM Plex Mono stamps: labels, counters, codes, floor names. Never sentences.
  static final label = _mono(12, 0.08);
  static final labelSm = _mono(11, 0.07);

  /// One-time codes: wide mono digits that are easy to check against the email.
  static final codeInput = _mono(20, 0.3);
}

abstract final class AppRadius {
  static const xs = 5.0, sm = 6.0, md = 9.0, tabs = 12.0, lg = 14.0, search = 16.0, xl = 18.0, xxl = 22.0;
}

abstract final class AppMotion {
  static const house = Cubic(.22, .8, .24, 1);
  static const quick = Duration(milliseconds: 150);
  static const open = Duration(milliseconds: 250);

  /// Zero when the phone asks for reduced motion.
  static Duration of(BuildContext context, Duration d) => MediaQuery.disableAnimationsOf(context) ? Duration.zero : d;
}

/// Side gutter on phones (the web's clamp(16px, 4vw, 48px) at phone widths).
const kGutter = 16.0;

ThemeData buildTheme(Brightness brightness) {
  final c = brightness == Brightness.dark ? AppColors.dark : AppColors.light;
  return ThemeData(
    brightness: brightness,
    fontFamily: 'Archivo',
    scaffoldBackgroundColor: c.page,
    splashFactory: NoSplash.splashFactory,
    materialTapTargetSize: MaterialTapTargetSize.shrinkWrap,
    colorScheme: ColorScheme(
      brightness: brightness,
      primary: c.ink,
      onPrimary: c.page,
      secondary: c.ink,
      onSecondary: c.page,
      error: c.danger,
      onError: c.page,
      surface: c.page,
      onSurface: c.text,
    ),
    textTheme: TextTheme(bodyMedium: AppType.bodyUi.copyWith(color: c.text), bodyLarge: AppType.bodyUi.copyWith(color: c.text)),
    // Page transitions stay on the defaults: predictive back on Android, edge swipe on iOS.
    // The bar's hairline is drawn by AppScaffold only once content scrolls under it
    appBarTheme: AppBarTheme(
      backgroundColor: c.page,
      foregroundColor: c.ink,
      elevation: 0,
      scrolledUnderElevation: 0,
      surfaceTintColor: Colors.transparent,
      toolbarHeight: 64,
      titleSpacing: kGutter,
    ),
    filledButtonTheme: FilledButtonThemeData(style: _button(c, fill: c.ink, onFill: c.page, hover: c.text)),
    outlinedButtonTheme: OutlinedButtonThemeData(style: _button(c, fill: c.page, onFill: c.ink, hover: c.tint)),
    // Text links: ink, 600, full 48dp touch height, flush with the text column
    textButtonTheme: TextButtonThemeData(
      style: ButtonStyle(
        minimumSize: const WidgetStatePropertyAll(Size(48, 48)),
        padding: const WidgetStatePropertyAll(EdgeInsets.zero),
        alignment: Alignment.centerLeft,
        foregroundColor: WidgetStateProperty.resolveWith((s) => s.contains(WidgetState.disabled) ? c.muted : c.ink),
        overlayColor: const WidgetStatePropertyAll(Colors.transparent),
        textStyle: WidgetStatePropertyAll(AppType.button),
      ),
    ),
    // The Ink Edge Rule: 1.5px ink edge, 2px orange when focused, 2px red with an error
    inputDecorationTheme: InputDecorationThemeData(
      filled: true,
      fillColor: c.page,
      contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      border: _edge(c.ink, 1.5),
      enabledBorder: _edge(c.ink, 1.5),
      focusedBorder: _edge(c.accent, 2),
      errorBorder: _edge(c.danger, 2),
      focusedErrorBorder: _edge(c.danger, 2),
      disabledBorder: _edge(c.muted, 1.5),
      helperStyle: AppType.bodySm.copyWith(color: c.muted),
      errorStyle: AppType.bodySm.copyWith(color: c.danger),
      helperMaxLines: 3,
      errorMaxLines: 3,
    ),
    textSelectionTheme: TextSelectionThemeData(
      cursorColor: c.accent,
      selectionHandleColor: c.accent,
      selectionColor: c.accent.withValues(alpha: .25),
    ),
    checkboxTheme: CheckboxThemeData(
      fillColor: WidgetStateProperty.resolveWith((s) => s.contains(WidgetState.selected) ? c.ink : c.page),
      checkColor: WidgetStatePropertyAll(c.page),
      side: BorderSide(color: c.ink, width: 1.5),
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.all(Radius.circular(4))),
    ),
    // Overlays stand apart by an ink edge, never a shadow (The Flat Paper Rule); 22px like modals
    bottomSheetTheme: BottomSheetThemeData(
      backgroundColor: c.page,
      surfaceTintColor: Colors.transparent,
      elevation: 0,
      modalElevation: 0,
      dragHandleColor: c.muted,
      shape: RoundedRectangleBorder(
        borderRadius: const BorderRadius.vertical(top: Radius.circular(AppRadius.xxl)),
        side: BorderSide(color: c.ink, width: 1.5),
      ),
    ),
    // DESIGN.md toast: inverse fill, 14px radius, floating above the bottom edge
    snackBarTheme: SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      backgroundColor: c.inverse,
      contentTextStyle: AppType.bodyUi.copyWith(color: c.inverseText),
      elevation: 0,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.all(Radius.circular(AppRadius.lg))),
    ),
  );
}

OutlineInputBorder _edge(Color color, double width) => OutlineInputBorder(
  borderRadius: const BorderRadius.all(Radius.circular(AppRadius.md)),
  borderSide: BorderSide(color: color, width: width),
);

// Buttons: ink, never orange. 48dp tall (Android minimum), 9px radius, 1.5px ink edge, orange edge on focus.
ButtonStyle _button(AppColors c, {required Color fill, required Color onFill, required Color hover}) {
  final filled = fill == c.ink;
  Color faded(Color color, Set<WidgetState> s) => s.contains(WidgetState.disabled) ? color.withValues(alpha: .55) : color;
  return ButtonStyle(
    minimumSize: const WidgetStatePropertyAll(Size(48, 48)),
    padding: const WidgetStatePropertyAll(EdgeInsets.symmetric(horizontal: 18, vertical: 10)),
    shape: const WidgetStatePropertyAll(RoundedRectangleBorder(borderRadius: BorderRadius.all(Radius.circular(AppRadius.md)))),
    elevation: const WidgetStatePropertyAll(0),
    overlayColor: const WidgetStatePropertyAll(Colors.transparent),
    textStyle: WidgetStatePropertyAll(AppType.button),
    foregroundColor: WidgetStateProperty.resolveWith((s) => faded(onFill, s)),
    backgroundColor: WidgetStateProperty.resolveWith(
      (s) => faded(s.contains(WidgetState.pressed) || s.contains(WidgetState.hovered) ? hover : fill, s),
    ),
    side: WidgetStateProperty.resolveWith((s) {
      if (s.contains(WidgetState.focused)) return BorderSide(color: c.accent, width: 2);
      final hot = filled && (s.contains(WidgetState.pressed) || s.contains(WidgetState.hovered));
      return BorderSide(color: faded(hot ? hover : c.ink, s), width: 1.5);
    }),
  );
}

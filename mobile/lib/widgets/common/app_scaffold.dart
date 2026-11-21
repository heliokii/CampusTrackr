import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../../theme/tokens.dart';
import 'wordmark.dart';

/// Screen frame with a large title (iOS pattern, kept on Android too).
/// The title starts large in the content; once it scrolls under the bar a compact copy fades in,
/// and the bar's hairline appears only while content is underneath it.
class AppScaffold extends StatefulWidget {
  const AppScaffold({
    super.key,
    required this.title,
    required this.children,
    this.kicker,
    this.root = false,
    this.actions = const [],
    this.slivers = const [],
    this.onRefresh,
    this.onBack,
    this.banner,
  });

  final String title;

  /// A full-width strip right under the bar (the offline banner).
  final Widget? banner;

  /// A ticket above the title, only when it carries data the title doesn't.
  final Widget? kicker;
  final List<Widget> children;

  /// The home screen: the wordmark stays in the bar and there is no back button.
  final bool root;
  final List<Widget> actions;

  /// Long lists after [children], built lazily and inset by the gutter.
  final List<Widget> slivers;

  /// Pull to refresh, when set.
  final RefreshCallback? onRefresh;

  /// Shows the back button with this action instead of popping the page (a wizard's previous step).
  final VoidCallback? onBack;

  @override
  State<AppScaffold> createState() => _AppScaffoldState();
}

class _AppScaffoldState extends State<AppScaffold> {
  final _header = GlobalKey();
  var _under = false; // content is under the bar
  var _collapsed = false; // the large title has gone under the bar
  // Read after each frame: scroll notifications can fire mid-layout (a list shrinking), when sizes can't be read.
  var _headerHeight = double.infinity;

  bool _onScroll(ScrollNotification n) {
    if (n.depth != 0) return false;
    final under = n.metrics.pixels > 0;
    final collapsed = n.metrics.pixels >= _headerHeight;
    if (under != _under || collapsed != _collapsed) {
      setState(() {
        _under = under;
        _collapsed = collapsed;
      });
    }
    return false;
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final back = widget.onBack != null || (!widget.root && context.canPop());
    final ios = Theme.of(context).platform == TargetPlatform.iOS;
    final bottom = 48 + MediaQuery.paddingOf(context).bottom;
    WidgetsBinding.instance.addPostFrameCallback((_) => _headerHeight = _header.currentContext?.size?.height ?? _headerHeight);
    Widget scroll = CustomScrollView(
          keyboardDismissBehavior: ScrollViewKeyboardDismissBehavior.onDrag,
          physics: const AlwaysScrollableScrollPhysics(),
          slivers: [
            SliverAppBar(
              pinned: true,
              automaticallyImplyLeading: false,
              shape: _under ? Border(bottom: BorderSide(color: c.line)) : null,
              titleSpacing: back ? 0 : kGutter,
              leading: back
                  ? IconButton(
                      tooltip: 'Back',
                      style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
                      onPressed: widget.onBack ?? () => context.pop(),
                      icon: Icon(ios ? LucideIcons.chevronLeft : LucideIcons.arrowLeft, size: 24, color: c.ink),
                    )
                  : null,
              // with nothing to go back to (a link, a redirect), the wordmark is the way home
              title: widget.root || !back
                  ? const _HomeButton()
                  : ExcludeSemantics(
                      child: AnimatedOpacity(
                        opacity: _collapsed ? 1 : 0,
                        duration: AppMotion.of(context, AppMotion.quick),
                        curve: AppMotion.house,
                        child: Text(
                          widget.title,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: AppType.barTitle.copyWith(color: c.ink),
                        ),
                      ),
                    ),
              actions: widget.actions,
            ),
            SliverToBoxAdapter(
              // a box, so its height can be read; the banner is in it, so the title collapses when it reaches the bar
              child: Column(
                key: _header,
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  ?widget.banner,
                  Padding(
                    padding: const EdgeInsets.fromLTRB(kGutter, 24, kGutter, 0),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      spacing: 20,
                      children: [
                        ?widget.kicker,
                        Semantics(header: true, child: Text(widget.title, style: AppType.pageTitle.copyWith(color: c.ink))),
                      ],
                    ),
                  ),
                ],
              ),
            ),
            SliverPadding(
              padding: EdgeInsets.fromLTRB(kGutter, 16, kGutter, widget.slivers.isEmpty ? bottom : 0),
              sliver: SliverToBoxAdapter(
                child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, spacing: 20, children: widget.children),
              ),
            ),
            for (final sliver in widget.slivers)
              SliverPadding(padding: const EdgeInsets.symmetric(horizontal: kGutter), sliver: sliver),
            if (widget.slivers.isNotEmpty) SliverToBoxAdapter(child: SizedBox(height: bottom)),
          ],
        );
    if (widget.onRefresh case final onRefresh?) {
      // the spinner starts under the bar, not behind it
      final edge = Theme.of(context).appBarTheme.toolbarHeight! + MediaQuery.paddingOf(context).top;
      scroll = RefreshIndicator.adaptive(onRefresh: onRefresh, edgeOffset: edge, child: scroll);
    }
    return Scaffold(
      body: NotificationListener<ScrollNotification>(onNotification: _onScroll, child: scroll),
    );
  }
}

// The wordmark in the root bar; tapping it goes home.
class _HomeButton extends StatelessWidget {
  const _HomeButton();

  @override
  Widget build(BuildContext context) {
    void home() => context.go('/');
    return Semantics(
      button: true,
      label: 'CampusTrackr home',
      onTap: home,
      excludeSemantics: true,
      child: InkWell(
        onTap: home,
        borderRadius: BorderRadius.circular(AppRadius.md),
        child: const Padding(padding: EdgeInsets.symmetric(vertical: 14), child: Wordmark()),
      ),
    );
  }
}

import 'package:flutter/semantics.dart';
import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';
import 'package:material_ui/material_ui.dart';

import '../data/chat.dart';
import '../data/claims.dart';
import '../data/format.dart';
import '../data/items.dart';
import '../theme/tokens.dart';
import '../widgets/common/note.dart';
import '../widgets/common/pill_chip.dart';
import '../widgets/common/primary_button.dart';
import '../widgets/form/form_error.dart';
import '../widgets/ui/return_path.dart';
import '../widgets/ui/stamp.dart';
import 'not_found_screen.dart';

/// `/chat/:id`: the handover chat for one approved claim (the id is the claim's). The finder marks the item returned.
class ThreadScreen extends StatefulWidget {
  const ThreadScreen({
    super.key,
    required this.id,
    this.load = loadThread,
    this.send = sendMessage,
    this.listen = listenToThread,
    this.markReturned = markItemReturned,
  });

  final String id;

  // where messages come from and go to (tests pass stand-ins)
  final Future<Conversation?> Function(String id) load;
  final Future<ChatMessage> Function(String id, String body) send;
  final VoidCallback Function(String id, void Function(ChatMessage) onMessage) listen;
  final Future<void> Function(String itemId) markReturned;

  @override
  State<ThreadScreen> createState() => _ThreadScreenState();
}

class _ThreadScreenState extends State<ThreadScreen> {
  final _draft = TextEditingController();
  Conversation? _chat;
  var _messages = const <ChatMessage>[];
  var _loading = true, _failed = false, _sending = false;
  String? _error;
  VoidCallback? _stop;

  @override
  void initState() {
    super.initState();
    // listen before loading, so nothing sent in between is missed (duplicates merge away)
    _stop = widget.listen(widget.id, _onMessage);
    _open();
  }

  @override
  void dispose() {
    _stop?.call();
    _draft.dispose();
    super.dispose();
  }

  Future<void> _open() async {
    try {
      final chat = await widget.load(widget.id);
      if (!mounted) return;
      setState(() {
        _chat = chat;
        // messages that arrived while loading join the loaded ones
        _messages = _messages.fold<List<ChatMessage>>(chat?.messages ?? const [], mergeMessage);
        _loading = _failed = false;
      });
    } catch (_) {
      if (mounted) {
        setState(() {
          _loading = false;
          _failed = true;
        });
      }
    }
  }

  void _retry() {
    setState(() => _loading = true);
    _open();
  }

  void _onMessage(ChatMessage m) {
    if (!mounted) return;
    final before = _messages;
    setState(() => _messages = mergeMessage(_messages, m));
    if (!m.mine && !identical(before, _messages)) {
      SemanticsService.sendAnnouncement(View.of(context), '${_chat?.other ?? 'New message'}: ${m.body}', TextDirection.ltr);
    }
  }

  void _suggest(String place) {
    HapticFeedback.selectionClick();
    _draft.text = meetingText(place);
    _draft.selection = TextSelection.collapsed(offset: _draft.text.length);
  }

  Future<void> _send() async {
    final error = validateMessage(_draft.text);
    if (error != null) {
      setState(() => _error = error);
      HapticFeedback.mediumImpact();
      return;
    }
    setState(() {
      _sending = true;
      _error = null;
    });
    try {
      final m = await widget.send(widget.id, _draft.text);
      if (!mounted) return;
      HapticFeedback.lightImpact();
      _draft.clear();
      setState(() {
        _sending = false;
        _messages = mergeMessage(_messages, m);
      });
    } catch (_) {
      if (!mounted) return;
      HapticFeedback.mediumImpact();
      setState(() {
        _sending = false;
        _error = "Couldn't send your message. Check your connection and try again.";
      });
    }
  }

  Future<void> _confirmReturned(Item item) async {
    final done = await showModalBottomSheet<bool>(
      context: context,
      useSafeArea: true,
      isScrollControlled: true,
      showDragHandle: true,
      builder: (_) => _ReturnSheet(itemId: item.id, markReturned: widget.markReturned),
    );
    if (done ?? false) _open();
  }

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final chat = _chat;
    if (!_loading && !_failed && chat == null) {
      return const NotFoundScreen(
        title: 'This chat went missing',
        lead: 'A chat opens when a finder approves a claim, and only those two people can open it.',
      );
    }
    final ios = Theme.of(context).platform == TargetPlatform.iOS;
    return Scaffold(
      appBar: AppBar(
        automaticallyImplyLeading: false,
        titleSpacing: 0,
        shape: Border(bottom: BorderSide(color: c.line)),
        leading: IconButton(
          tooltip: 'Back',
          style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
          onPressed: () => context.canPop() ? context.pop() : context.go('/chat'),
          icon: Icon(ios ? LucideIcons.chevronLeft : LucideIcons.arrowLeft, size: 24, color: c.ink),
        ),
        title: Semantics(
          header: true,
          child: Text(
            chat?.item?.name ?? 'Chat',
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: AppType.barTitle.copyWith(color: c.ink),
          ),
        ),
      ),
      body: switch ((_loading, _failed)) {
        (true, _) => Semantics(label: 'Loading chat', child: const SizedBox.expand()),
        (_, true) => Padding(
          padding: const EdgeInsets.all(kGutter),
          child: Note(
            title: "Couldn't load this chat.",
            body: 'Check your connection and try again.',
            action: PrimaryButton(label: 'Try again', onPressed: _retry),
          ),
        ),
        _ => Column(
          children: [
            _Header(chat: chat!, onMarkReturned: _confirmReturned),
            Expanded(
              child: _messages.isEmpty
                  ? Center(
                      child: Padding(
                        padding: const EdgeInsets.all(kGutter),
                        child: Text(
                          'Say hello and pick a place to meet. Your contact details stay hidden.',
                          textAlign: TextAlign.center,
                          style: AppType.bodyUi.copyWith(color: c.muted),
                        ),
                      ),
                    )
                  : ListView.separated(
                      reverse: true,
                      keyboardDismissBehavior: ScrollViewKeyboardDismissBehavior.onDrag,
                      padding: const EdgeInsets.fromLTRB(kGutter, 16, kGutter, 16),
                      itemCount: _messages.length,
                      separatorBuilder: (_, _) => const SizedBox(height: 12),
                      itemBuilder: (_, i) => _Bubble(message: _messages[i], other: chat.other),
                    ),
            ),
            _composer(c, chat),
          ],
        ),
      },
    );
  }

  Widget _composer(AppColors c, Conversation chat) => DecoratedBox(
    decoration: BoxDecoration(border: Border(top: BorderSide(color: c.line))),
    child: SafeArea(
      top: false,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(kGutter, 10, kGutter, 12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 10,
          children: [
            if (_error case final error?) FormError(error),
            // handover helpers (proposed): a tap writes the question, it doesn't send it
            SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                spacing: 8,
                children: [for (final place in meetingPoints) PillChip(label: place, selected: false, onTap: () => _suggest(place))],
              ),
            ),
            Row(
              crossAxisAlignment: CrossAxisAlignment.end,
              spacing: 8,
              children: [
                Expanded(
                  // named by a hidden label, like the search field
                  child: MergeSemantics(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Semantics(label: 'Message to ${chat.other.toLowerCase()}', child: const SizedBox.shrink()),
                        TextField(
                          controller: _draft,
                          minLines: 1,
                          maxLines: 4,
                          enabled: !_sending,
                          textCapitalization: TextCapitalization.sentences,
                          textInputAction: TextInputAction.send,
                          onSubmitted: (_) => _send(),
                          style: AppType.bodyUi.copyWith(color: c.ink),
                          decoration: InputDecoration(hintText: 'Write a message', hintStyle: AppType.bodyUi.copyWith(color: c.muted)),
                        ),
                      ],
                    ),
                  ),
                ),
                ValueListenableBuilder(
                  valueListenable: _draft,
                  builder: (context, value, _) => IconButton(
                    tooltip: 'Send',
                    onPressed: value.text.trim().isEmpty || _sending ? null : _send,
                    style: IconButton.styleFrom(
                      minimumSize: const Size(48, 48),
                      backgroundColor: c.ink,
                      foregroundColor: c.page,
                      disabledBackgroundColor: c.tint2,
                      disabledForegroundColor: c.muted,
                      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.all(Radius.circular(AppRadius.md))),
                    ),
                    icon: const Icon(LucideIcons.sendHorizontal, size: 22),
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    ),
  );
}

// Where the handover stands, a way to the report, and for the finder, Mark as returned.
class _Header extends StatelessWidget {
  const _Header({required this.chat, required this.onMarkReturned});

  final Conversation chat;
  final ValueChanged<Item> onMarkReturned;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final item = chat.item;
    final step = returnStep(item?.status ?? ItemStatus.pendingClaim, claim: ClaimStatus.approved);
    final returned = step == returnSteps.length;
    return Padding(
      padding: const EdgeInsets.fromLTRB(kGutter, 8, kGutter, 12),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 8,
        children: [
          Stamp(
            'Step ${step.toString().padLeft(2, '0')} / ${returnSteps.length.toString().padLeft(2, '0')} · ${returnSteps[step - 1]}',
            color: returned ? c.accentInk : c.ink,
          ),
          if (returned) Text('Returned. This report is now closed.', style: AppType.bodySm.copyWith(color: c.text)),
          // one line at normal text sizes, stacked when large text needs the room
          if (item != null)
            Wrap(
              spacing: 16,
              runSpacing: 8,
              crossAxisAlignment: WrapCrossAlignment.center,
              children: [
                if (chat.finder && !returned) OutlinedButton(onPressed: () => onMarkReturned(item), child: const Text('Mark as returned')),
                TextButton(onPressed: () => context.push('/item/${item.id}'), child: const Text('View report')),
              ],
            ),
        ],
      ),
    );
  }
}

// DESIGN.md chat bubbles: mine in ink, theirs in tint, the corner nearest the sender cut to 5px.
class _Bubble extends StatelessWidget {
  const _Bubble({required this.message, required this.other});

  final ChatMessage message;
  final String other;

  @override
  Widget build(BuildContext context) {
    final c = AppColors.of(context);
    final mine = message.mine;
    const round = Radius.circular(AppRadius.lg), cut = Radius.circular(AppRadius.xs);
    final when = formatWhen(message.createdAt);
    return Semantics(
      label: '${mine ? 'You' : other}: ${message.body}. $when',
      excludeSemantics: true,
      child: Align(
        alignment: mine ? Alignment.centerRight : Alignment.centerLeft,
        child: ConstrainedBox(
          constraints: BoxConstraints(maxWidth: MediaQuery.sizeOf(context).width * .8),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: mine ? CrossAxisAlignment.end : CrossAxisAlignment.start,
            spacing: 4,
            children: [
              DecoratedBox(
                decoration: BoxDecoration(
                  color: mine ? c.ink : c.tint,
                  borderRadius: BorderRadius.only(topLeft: round, topRight: round, bottomLeft: mine ? round : cut, bottomRight: mine ? cut : round),
                ),
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                  child: Text(message.body, style: AppType.bodyUi.copyWith(color: mine ? c.page : c.ink)),
                ),
              ),
              Stamp(when, small: true, color: c.muted),
            ],
          ),
        ),
      ),
    );
  }
}

// Confirms the handover. True when the report was closed.
class _ReturnSheet extends StatefulWidget {
  const _ReturnSheet({required this.itemId, required this.markReturned});

  final String itemId;
  final Future<void> Function(String itemId) markReturned;

  @override
  State<_ReturnSheet> createState() => _ReturnSheetState();
}

class _ReturnSheetState extends State<_ReturnSheet> {
  var _busy = false;
  String? _error;

  Future<void> _save() async {
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await widget.markReturned(widget.itemId);
      if (!mounted) return;
      HapticFeedback.lightImpact();
      final messenger = ScaffoldMessenger.of(context);
      Navigator.pop(context, true);
      messenger.showSnackBar(const SnackBar(content: Text('Returned. This report is now closed.')));
    } catch (_) {
      if (!mounted) return;
      HapticFeedback.mediumImpact();
      setState(() {
        _busy = false;
        _error = "Couldn't mark it returned. Check your connection and try again.";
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
          Semantics(header: true, child: Text('Mark as returned?', style: AppType.title.copyWith(color: c.ink))),
          Text(
            'Do this once the owner has it back. The report closes and leaves Browse.',
            style: AppType.bodyUi.copyWith(color: c.text),
          ),
          if (_error case final error?) FormError(error),
          PrimaryButton(label: 'Mark as returned', busy: _busy, busyLabel: 'Saving…', onPressed: _save),
          Center(child: TextButton(onPressed: _busy ? null : () => Navigator.pop(context, false), child: const Text('Cancel'))),
        ],
      ),
    );
  }
}

package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.data.ChangeSignal
import io.github.heliokii.campustrackr.data.ChatMessage
import io.github.heliokii.campustrackr.data.ChatRepository
import io.github.heliokii.campustrackr.data.ChatSource
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.Note
import io.github.heliokii.campustrackr.ui.common.PillChip
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.ReloadOnChange
import io.github.heliokii.campustrackr.ui.common.SecondaryButton
import io.github.heliokii.campustrackr.ui.common.SheetFrame
import io.github.heliokii.campustrackr.ui.form.FormError
import io.github.heliokii.campustrackr.ui.signature.returnSteps
import io.github.heliokii.campustrackr.ui.signature.Stamp
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** `/chat/:id`: the handover chat for one approved claim. Both sides confirm the return. */
@Composable
fun ThreadScreen(
    id: String,
    canPop: Boolean,
    onPop: () -> Unit,
    onBackToChats: () -> Unit,
    onHome: () -> Unit,
    onOpenItem: (String) -> Unit,
    onToast: (String) -> Unit,
    source: ChatSource,
    changes: ChangeSignal = remember { ChangeSignal() },
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val keyboard = LocalSoftwareKeyboardController.current

    var chat by remember { mutableStateOf<Conversation?>(null) }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirming by remember { mutableStateOf(false) }
    var undoing by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    if (listState.isScrollInProgress) {
        keyboard?.hide()
    }

    suspend fun openThread() {
        runCatching { source.loadThread(id) }
            .onSuccess { loaded ->
                chat = loaded
                messages = messages.fold(loaded?.messages ?: emptyList()) { acc, m ->
                    ChatRepository.mergeMessage(acc, m)
                }
                loading = false
                failed = false
            }
            .onFailure {
                currentCoroutineContext().ensureActive() // left mid-load: nothing failed
                loading = false
                failed = chat == null
            }
    }

    // the header reads the live status; messages are merged, so nothing sent meanwhile is lost
    ReloadOnChange(changes, key = id) { openThread() }

    DisposableEffect(id) {
        val stop = source.listenToThread(id) { m ->
            val before = messages
            val next = ChatRepository.mergeMessage(before, m)
            messages = next
            if (!m.mine && next !== before) {
                view.announceForAccessibility("${chat?.other ?: "New message"}: ${m.body}")
            }
        }
        onDispose { stop() }
    }

    fun sendDraft() {
        val err = ChatRepository.validateMessage(draft)
        if (err != null) {
            error = err
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        sending = true
        error = null
        val body = draft
        scope.launch {
            try {
                val m = source.sendMessage(id, body)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                draft = ""
                sending = false
                messages = ChatRepository.mergeMessage(messages, m)
            } catch (_: Throwable) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                sending = false
                error = "Couldn't send your message. Check your connection and try again."
            }
        }
    }

    fun undoReturn() {
        undoing = true
        scope.launch {
            try {
                source.withdrawReturn(id)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Throwable) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToast("Couldn't undo that. Check your connection and try again.")
            }
            // reload either way: a refused undo usually means the other side confirmed first
            openThread()
            undoing = false
        }
    }

    if (!loading && !failed && chat == null) {
        NotFoundScreen(
            canPop = canPop,
            onPop = onPop,
            onHome = onHome,
            onBackToBrowse = onBackToChats,
            title = "This chat went missing",
            lead = "A chat opens when a finder approves a claim, and only those two people can open it.",
        )
        return
    }

    Scaffold(
        containerColor = c.page,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.page)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .height(64.dp)
                    .drawBehind {
                        drawLine(
                            color = c.line,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { if (canPop) onPop() else onBackToChats() },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        painter = painterResource(LucideR.drawable.lucide_ic_arrow_left),
                        contentDescription = "Back",
                        tint = c.ink,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    text = chat?.item?.name ?: "Chat",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = AppType.barTitle.copy(color = c.ink),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = Gutter)
                        .semantics { heading() },
                )
            }
        },
    ) { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .imePadding(),
        ) {
            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .semantics { contentDescription = "Loading chat" },
                    )
                }
                failed -> {
                    Box(modifier = Modifier.padding(Gutter)) {
                        Note(
                            title = "Couldn't load this chat.",
                            body = "Check your connection and try again.",
                            action = {
                                PrimaryButton(
                                    label = "Try again",
                                    onPressed = {
                                        loading = true
                                        scope.launch { openThread() }
                                    },
                                )
                            },
                        )
                    }
                }
                else -> {
                    val activeChat = chat!!
                    Column(modifier = Modifier.fillMaxSize()) {
                        ThreadHeader(
                            chat = activeChat,
                            onMarkReturned = { confirming = true },
                            onUndo = if (undoing) null else ::undoReturn,
                            onViewReport = { activeChat.item?.let { onOpenItem(it.id) } },
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (messages.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(Gutter),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Say hello and pick a place to meet. Your contact details stay hidden.",
                                        textAlign = TextAlign.Center,
                                        style = AppType.bodyUi.copy(color = c.muted),
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    reverseLayout = true,
                                    contentPadding = PaddingValues(Gutter),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(messages, key = { it.id }) { m ->
                                        MessageBubble(message = m, other = activeChat.other)
                                    }
                                }
                            }
                        }
                        ThreadComposer(
                            draft = draft,
                            onDraftChange = { draft = it },
                            sending = sending,
                            error = error,
                            otherName = activeChat.other,
                            onSuggest = { place ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                draft = ChatRepository.meetingText(place)
                            },
                            onSend = ::sendDraft,
                        )
                    }
                }
            }
        }
    }

    val activeChat = chat
    if (confirming && activeChat != null) {
        ReturnSheet(
            chat = activeChat,
            confirmReturn = source::confirmReturn,
            onDismiss = { didConfirm ->
                confirming = false
                if (didConfirm) scope.launch { openThread() }
            },
            onToast = onToast,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThreadHeader(
    chat: Conversation,
    onMarkReturned: () -> Unit,
    onUndo: (() -> Unit)?,
    onViewReport: () -> Unit,
) {
    val c = LocalAppColors.current
    val item = chat.item
    val status = item?.status ?: ItemStatus.PENDING_CLAIM
    val waitingOn = chat.waitingOn
    val steps = returnSteps(waitingOn)
    val step = ItemsRepository.returnStep(status, claim = ClaimStatus.APPROVED, waitingOn = waitingOn)
    val returned = status == ItemStatus.RESOLVED

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Gutter, top = 8.dp, end = Gutter, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Stamp(
            text = "Step 0$step / 0${steps.size} · ${steps[step - 1]}",
            color = if (returned) c.accentInk else c.ink,
        )
        if (returned) {
            Text(
                text = "Returned. This report is now closed.",
                style = AppType.bodySm.copy(color = c.text),
            )
        }
        if (!returned && chat.iConfirmed) {
            Text(
                text = "Waiting for the ${if (chat.finder) "owner" else "finder"} to confirm",
                style = AppType.bodySm.copy(color = c.text),
            )
        }
        if (item != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (!returned && chat.iConfirmed) {
                    InkTextButton(onPressed = onUndo) {
                        Text("Undo")
                    }
                } else if (!returned) {
                    SecondaryButton(
                        onPressed = onMarkReturned,
                        fillWidth = false,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text("Mark as returned")
                    }
                }
                InkTextButton(onPressed = onViewReport) {
                    Text("View report")
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    other: String,
) {
    val c = LocalAppColors.current
    val mine = message.mine
    val maxBubbleWidth = (LocalConfiguration.current.screenWidthDp * 0.8f).dp
    val whenStr = Format.formatWhen(message.createdAt)
    val shape = RoundedCornerShape(
        topStart = AppRadius.lg,
        topEnd = AppRadius.lg,
        bottomStart = if (mine) AppRadius.lg else AppRadius.xs,
        bottomEnd = if (mine) AppRadius.xs else AppRadius.lg,
    )

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = maxBubbleWidth)
                .semantics(mergeDescendants = true) {
                    contentDescription = "${if (mine) "You" else other}: ${message.body}. $whenStr"
                },
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(if (mine) c.ink else c.tint)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = message.body,
                    style = AppType.bodyUi.copy(color = if (mine) c.page else c.ink),
                )
            }
            Stamp(whenStr, small = true, color = c.muted)
        }
    }
}

@Composable
private fun ThreadComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    sending: Boolean,
    error: String?,
    otherName: String,
    onSuggest: (String) -> Unit,
    onSend: () -> Unit,
) {
    val c = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val canSend = draft.trim().isNotEmpty() && !sending
    val fieldShape = RoundedCornerShape(AppRadius.md)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.page)
            .drawBehind {
                drawLine(
                    color = c.line,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = Gutter, top = 10.dp, end = Gutter, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        error?.let { FormError(it) }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (place in ChatRepository.meetingPoints) {
                PillChip(
                    label = place,
                    selected = false,
                    onTap = { onSuggest(place) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(fieldShape)
                    .background(c.page)
                    .border(if (focused) 2.dp else 1.5.dp, if (focused) c.accent else c.ink, fieldShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (draft.isEmpty()) {
                    Text("Write a message", style = AppType.bodyUi.copy(color = c.muted))
                }
                BasicTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    enabled = !sending,
                    minLines = 1,
                    maxLines = 4,
                    interactionSource = interaction,
                    cursorBrush = SolidColor(c.accent),
                    textStyle = AppType.bodyUi.copy(color = c.ink),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send,
                    ),
                    keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Message to ${otherName.lowercase()}" },
                )
            }
            IconButton(
                onClick = onSend,
                enabled = canSend,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(AppRadius.md))
                    .background(if (canSend) c.ink else c.tint2),
            ) {
                Icon(
                    painter = painterResource(LucideR.drawable.lucide_ic_send_horizontal),
                    contentDescription = "Send",
                    tint = if (canSend) c.page else c.muted,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun ReturnSheet(
    chat: Conversation,
    confirmReturn: suspend (String) -> Boolean,
    onDismiss: (confirmed: Boolean) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val other = if (chat.finder) "owner" else "finder"

    fun save() {
        busy = true
        error = null
        scope.launch {
            try {
                val closed = confirmReturn(chat.claimId)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismiss(true)
                onToast(if (closed) "Returned. This report is now closed." else "Confirmed. Waiting for the $other to confirm.")
            } catch (_: Throwable) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                busy = false
                error = "Couldn't mark it returned. Check your connection and try again."
            }
        }
    }

    SheetFrame(onDismiss = { if (!busy) onDismiss(false) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Gutter, end = Gutter, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = "Mark as returned?",
                style = AppType.title.copy(color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = (if (chat.finder) "Do this once the owner has it back." else "Do this once you have it back.") +
                    if (chat.waitingOn != null) " The report closes and leaves Browse." else " The report closes when the $other confirms too.",
                style = AppType.bodyUi.copy(color = c.text),
            )
            error?.let { FormError(it) }
            PrimaryButton(
                label = "Mark as returned",
                busy = busy,
                busyLabel = "Saving…",
                onPressed = ::save,
            )
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                InkTextButton(onPressed = if (busy) null else { { onDismiss(false) } }) {
                    Text("Cancel")
                }
            }
        }
    }
}

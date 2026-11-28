package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.AppContainer
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.raised
import io.github.heliokii.campustrackr.ui.common.AccountButton
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.ItemPhoto
import io.github.heliokii.campustrackr.ui.common.Note
import io.github.heliokii.campustrackr.ui.common.NotificationBell
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.ReloadOnChange
import io.github.heliokii.campustrackr.ui.common.pressScale
import io.github.heliokii.campustrackr.ui.signature.Stamp
import io.github.heliokii.campustrackr.ui.signature.Ticket
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * `/chat` (the Chat tab): one private chat per approved claim, to plan the handover.
 * Swiping a row hides that chat from this student's list until a new message arrives.
 */
@Composable
fun ChatScreen(
    container: AppContainer,
    onOpenThread: (String) -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenAccount: () -> Unit,
    onHome: () -> Unit,
    onToast: (message: String, undo: (() -> Unit)?) -> Unit,
    visible: Boolean = true,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val signedIn by container.auth.signedIn.collectAsState()

    var chats by remember { mutableStateOf<List<Conversation>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }

    suspend fun refresh(pull: Boolean) {
        if (!pull && chats == null) loading = true
        runCatching { container.chat.loadConversations() }
            .onSuccess {
                chats = it
                loading = false
                refreshing = false
            }
            .onFailure {
                loading = false
                refreshing = false
            }
    }

    ReloadOnChange(container.changes, visible) { refresh(pull = false) }

    fun setHidden(claimId: String, at: Instant?) {
        chats = chats?.map { if (it.claimId == claimId) it.copy(hiddenAt = at) else it }
    }

    // On the container's scope, so the write and its Undo outlive this screen.
    fun hide(chat: Conversation) {
        // gone at once; MAX because the phone's clock can't be compared with message times
        setHidden(chat.claimId, Instant.MAX)
        container.scope.launch {
            runCatching { container.chat.hideChat(chat.claimId) }
                .onSuccess {
                    onToast("Chat hidden.") {
                        container.scope.launch {
                            runCatching { container.chat.unhideChat(chat.claimId) }
                                .onFailure { onToast("Couldn't undo that. Check your connection and try again.", null) }
                        }
                    }
                }
                .onFailure {
                    setHidden(chat.claimId, chat.hiddenAt)
                    onToast("Couldn't hide that chat. Check your connection and try again.", null)
                }
        }
    }

    val listed = chats?.filterNot { it.hidden }
    val openCount = listed?.count { it.item?.status != ItemStatus.RESOLVED } ?: 0

    AppScaffold(
        root = true,
        title = "Chats",
        onHome = onHome,
        kicker = if (openCount > 0) {
            {
                Ticket(
                    mark = {
                        Icon(
                            painter = painterResource(LucideR.drawable.lucide_ic_messages_square),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    label = "Handovers to plan",
                    count = openCount.toString().padStart(2, '0'),
                )
            }
        } else null,
        actions = {
            NotificationBell(
                controller = container.notifications,
                onOpenDashboard = onOpenDashboard,
                onOpenItem = onOpenItem,
            )
            AccountButton(
                signedIn = signedIn,
                onSignIn = onOpenAuth,
                onAccount = onOpenAccount,
            )
        },
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch { refresh(pull = true) }
        },
    ) {
        when {
            loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(c.tint2, RoundedCornerShape(AppRadius.lg))
                        .semantics { contentDescription = "Loading" },
                )
            }
            chats == null -> {
                Note(
                    title = "Couldn't load your chats.",
                    body = "Check your connection and try again.",
                    action = {
                        PrimaryButton(
                            label = "Try again",
                            onPressed = { scope.launch { refresh(pull = false) } },
                        )
                    },
                )
            }
            chats!!.isEmpty() -> {
                Note(
                    dashed = true,
                    title = "No chats yet.",
                    body = "When a finder approves a claim, a private chat opens here to plan the handover. Your contact details stay hidden.",
                )
            }
            listed!!.isEmpty() -> {
                Note(
                    dashed = true,
                    title = "No chats in your list.",
                    body = "A hidden chat comes back when a new message arrives.",
                )
            }
            else -> {
                for (chat in listed) {
                    key(chat.claimId) {
                        SwipeToHide(onHide = { hide(chat) }) {
                            ChatRow(
                                chat = chat,
                                onTap = { onOpenThread(chat.claimId) },
                                onHide = { hide(chat) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A swipe either way hides the row. What shows behind it says so in words. */
@Composable
private fun SwipeToHide(
    onHide: () -> Unit,
    content: @Composable () -> Unit,
) {
    val c = LocalAppColors.current
    val state = rememberSwipeToDismissBoxState()
    val hide by rememberUpdatedState(onHide)

    // not onDismiss, which runs again on each recomposition while the row stays swiped
    LaunchedEffect(state.settledValue) {
        if (state.settledValue != SwipeToDismissBoxValue.Settled) {
            hide()
            state.reset() // a hidden row has left the list; one that failed to hide slides back
        }
    }

    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            // drawn only mid-swipe, so a pressed (shrunk) row shows nothing around it
            if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(c.tint2, RoundedCornerShape(AppRadius.lg))
                        .padding(horizontal = 16.dp)
                        .clearAndSetSemantics { },
                    horizontalArrangement = Arrangement.spacedBy(
                        8.dp,
                        if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.Start else Alignment.End,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(LucideR.drawable.lucide_ic_eye_off),
                        contentDescription = null,
                        tint = c.ink,
                        modifier = Modifier.size(20.dp),
                    )
                    Text("Hide", style = AppType.button.copy(color = c.ink))
                }
            }
        },
    ) {
        content()
    }
}

@Composable
private fun ChatRow(
    chat: Conversation,
    onTap: () -> Unit,
    onHide: () -> Unit,
) {
    val c = LocalAppColors.current
    val item = chat.item
    val last = chat.last
    val returned = item?.status == ItemStatus.RESOLVED
    val name = item?.name ?: "A closed report"
    val preview = if (last == null) {
        "No messages yet. Say hello and pick a place to meet."
    } else {
        "${if (last.mine) "You" else chat.other}: ${last.body}"
    }
    val whenStr = Format.relativeTime(chat.lastActive)
    val status = if (returned) "Returned" else "Approved"
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(AppRadius.lg)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .raised(c, shape, pressed = pressed)
            .clip(shape)
            .then(if (returned) Modifier else Modifier.border(1.5.dp, c.ink, shape))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onTap)
            .semantics {
                contentDescription = "Chat about $name. $status. ${Format.sentence(preview)} $whenStr"
                // the swipe, for screen readers
                customActions = listOf(CustomAccessibilityAction("Hide chat") { onHide(); true })
            }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (item != null) {
            ItemPhoto(item = item, size = 56.dp)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics { },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Stamp("$status · $whenStr", small = true, color = c.muted)
            Text(
                text = name,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = AppType.title.copy(fontSize = 18.sp, color = c.ink),
            )
            Text(
                text = preview,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = AppType.bodySm.copy(color = c.text),
            )
        }
    }
}

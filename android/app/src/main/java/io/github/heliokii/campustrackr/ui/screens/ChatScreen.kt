package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.AppContainer
import io.github.heliokii.campustrackr.data.ChatRepository
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.AccountButton
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.ItemPhoto
import io.github.heliokii.campustrackr.ui.common.Note
import io.github.heliokii.campustrackr.ui.common.NotificationBell
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.pressScale
import io.github.heliokii.campustrackr.ui.signature.Stamp
import io.github.heliokii.campustrackr.ui.signature.Ticket
import kotlinx.coroutines.launch

/** `/chat` (the Chat tab): one private chat per approved claim, to plan the handover. */
@Composable
fun ChatScreen(
    container: AppContainer,
    onOpenThread: (String) -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenAccount: () -> Unit,
    onHome: () -> Unit,
    load: suspend () -> List<Conversation> = { ChatRepository.loadConversations() },
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val signedIn by container.auth.signedIn.collectAsState()
    val notifications by container.notifications.items.collectAsState()

    var chats by remember { mutableStateOf<List<Conversation>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var latestNoticeId by remember { mutableStateOf(notifications.firstOrNull()?.id) }

    suspend fun refresh(pull: Boolean) {
        if (!pull && chats == null) loading = true
        runCatching { load() }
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

    LaunchedEffect(Unit) {
        refresh(pull = false)
    }

    LaunchedEffect(notifications.firstOrNull()?.id) {
        val newest = notifications.firstOrNull()?.id
        if (newest != null && newest != latestNoticeId) {
            latestNoticeId = newest
            refresh(pull = false)
        }
    }

    val openCount = chats?.count { it.item?.status != ItemStatus.RESOLVED } ?: 0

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
            else -> {
                for (chat in chats!!) {
                    ChatRow(
                        chat = chat,
                        onTap = { onOpenThread(chat.claimId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatRow(
    chat: Conversation,
    onTap: () -> Unit,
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
    val shape = RoundedCornerShape(AppRadius.lg)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(shape)
            .background(c.page)
            .border(1.5.dp, if (returned) c.line else c.ink, shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onTap)
            .semantics { contentDescription = "Chat about $name. $status. $preview. $whenStr" }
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

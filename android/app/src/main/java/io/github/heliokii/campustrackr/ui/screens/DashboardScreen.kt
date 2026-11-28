package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.AppContainer
import io.github.heliokii.campustrackr.data.Claim
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.ClaimsSource
import io.github.heliokii.campustrackr.data.Dashboard
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.raised
import io.github.heliokii.campustrackr.ui.common.AccountButton
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.ItemCard
import io.github.heliokii.campustrackr.ui.common.ItemPhoto
import io.github.heliokii.campustrackr.ui.common.Note
import io.github.heliokii.campustrackr.ui.common.NotificationBell
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.ReturnControls
import io.github.heliokii.campustrackr.ui.common.ReloadOnChange
import io.github.heliokii.campustrackr.ui.common.ProofPhoto
import io.github.heliokii.campustrackr.ui.common.SecondaryButton
import io.github.heliokii.campustrackr.ui.common.SheetFrame
import io.github.heliokii.campustrackr.ui.common.StatusChip
import io.github.heliokii.campustrackr.ui.form.Field
import io.github.heliokii.campustrackr.ui.form.FormError
import io.github.heliokii.campustrackr.ui.signature.Segmented
import io.github.heliokii.campustrackr.ui.signature.Stamp
import io.github.heliokii.campustrackr.ui.signature.Ticket
import kotlinx.coroutines.launch

fun claimStatusWord(s: ClaimStatus): String = when (s) {
    ClaimStatus.PENDING -> "Waiting"
    ClaimStatus.APPROVED -> "Approved"
    ClaimStatus.REJECTED -> "Not approved"
}

/** The chip on a claim card: the item screen's words, except that a rejection stays the claim's own outcome. */
fun claimChipText(claim: Claim, viewerIsFinder: Boolean): String {
    val item = claim.item
    return if (item == null || claim.status == ClaimStatus.REJECTED) claimStatusWord(claim.status)
    else ItemsRepository.statusText(item, claim.status, claim.waitingOn(item.status, viewerIsFinder))
}

/** `/manage-dashboard` (the Activity tab): claims on my reports, my claims, and my reports. */
@Composable
fun DashboardScreen(
    container: AppContainer,
    onOpenItem: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenBrowse: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenAccount: () -> Unit,
    onHome: () -> Unit,
    onToast: (String) -> Unit,
    /** Set when a notification about a claim on my report brought the student here. */
    showResponses: Boolean = false,
    onShowedResponses: () -> Unit = {},
    visible: Boolean = true,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val signedIn by container.auth.signedIn.collectAsState()

    var tab by rememberSaveable { mutableStateOf<Int?>(null) } // null until picked
    var data by remember { mutableStateOf<Dashboard?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var decisionTarget by remember { mutableStateOf<Pair<Claim, Boolean>?>(null) }

    suspend fun refresh(pull: Boolean) {
        if (!pull && data == null) loading = true
        runCatching { container.claims.loadDashboard() }
            .onSuccess {
                data = it
                // First open: a claim waiting for a decision, else my claims, else the empty Responses.
                // With neither, nothing is picked yet, so a later load can still choose.
                if (tab == null && (it.received.isNotEmpty() || it.mine.isNotEmpty())) {
                    val toDecide = it.received.any { c -> c.status == ClaimStatus.PENDING }
                    tab = if (!toDecide && it.mine.isNotEmpty()) 1 else 0
                }
                loading = false
                refreshing = false
            }
            .onFailure {
                loading = false
                refreshing = false
            }
    }

    ReloadOnChange(container.changes, visible) { refresh(pull = false) }

    LaunchedEffect(showResponses) {
        if (showResponses) {
            tab = 0
            onShowedResponses()
        }
    }

    val waiting = data?.received?.count { it.status == ClaimStatus.PENDING } ?: 0

    @Composable
    fun returnControls(claim: Claim, finder: Boolean) {
        val item = claim.item ?: return
        ReturnControls(
            claim = claim,
            status = item.status,
            finder = finder,
            chat = container.chat,
            claims = container.claims,
            onToast = onToast,
            onChanged = { scope.launch { refresh(pull = false) } },
        )
    }

    AppScaffold(
        root = true,
        title = "Claims and reports",
        onHome = onHome,
        kicker = if (waiting > 0) {
            {
                Ticket(
                    mark = {
                        Icon(
                            painter = painterResource(LucideR.drawable.lucide_ic_inbox),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    label = "Waiting for you",
                    count = waiting.toString().padStart(2, '0'),
                )
            }
        } else null,
        actions = {
            NotificationBell(
                controller = container.notifications,
                onOpenDashboard = {
                    tab = 0
                    scope.launch { refresh(pull = false) }
                },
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
        Segmented(
            labels = listOf("Responses", "My claims", "My reports"),
            value = tab ?: 0,
            onChanged = { tab = it },
        )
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
            data == null -> {
                Note(
                    title = "Couldn't load your claims.",
                    body = "Check your connection and try again.",
                    action = {
                        PrimaryButton(
                            label = "Try again",
                            onPressed = { scope.launch { refresh(pull = false) } },
                        )
                    },
                )
            }
            else -> {
                val d = data!!
                when (tab ?: 0) {
                    0 -> {
                        if (d.received.isEmpty()) {
                            Note(
                                dashed = true,
                                title = "No claims on your reports yet.",
                                body = "When someone says a found item you reported is theirs, their proof shows up here for you to check.",
                            )
                        } else {
                            d.received.forEachIndexed { idx, claim ->
                                ResponseCard(
                                    index = idx + 1,
                                    claim = claim,
                                    onOpenItem = onOpenItem,
                                    onOpenChat = onOpenChat,
                                    onDecide = { approve -> decisionTarget = claim to approve },
                                    returnControls = { returnControls(claim, finder = true) },
                                )
                            }
                        }
                    }
                    1 -> {
                        if (d.mine.isEmpty()) {
                            Note(
                                dashed = true,
                                title = "You haven't claimed anything.",
                                body = "Found something that looks like yours? Open it and claim it with a detail only you would know.",
                                action = {
                                    PrimaryButton(label = "Browse found items", onPressed = onOpenBrowse)
                                },
                            )
                        } else {
                            for (claim in d.mine) {
                                MyClaimCard(
                                    claim = claim,
                                    onOpenItem = onOpenItem,
                                    onOpenChat = onOpenChat,
                                    returnControls = { returnControls(claim, finder = false) },
                                )
                            }
                        }
                    }
                    else -> {
                        if (d.reports.isEmpty()) {
                            Note(
                                dashed = true,
                                title = "You haven't reported anything.",
                                body = "Lost something, or holding something that isn't yours? A report helps it find its way back.",
                                action = {
                                    PrimaryButton(label = "Report an item", onPressed = onOpenReport)
                                },
                            )
                        } else {
                            for (item in d.reports) {
                                ItemCard(
                                    item = item,
                                    onTap = { onOpenItem(item.id) },
                                    claim = d.received.firstOrNull { it.itemId == item.id && it.status == ClaimStatus.APPROVED },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    decisionTarget?.let { (claim, approve) ->
        DecisionSheet(
            claim = claim,
            approve = approve,
            claims = container.claims,
            onDismiss = { decided ->
                decisionTarget = null
                if (decided) scope.launch { refresh(pull = false) }
            },
            onToast = onToast,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResponseCard(
    index: Int,
    claim: Claim,
    onOpenItem: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onDecide: (approve: Boolean) -> Unit,
    returnControls: @Composable () -> Unit,
) {
    val c = LocalAppColors.current
    val item = claim.item
    val reason = claim.rejectReason ?: ""
    val shape = RoundedCornerShape(AppRadius.lg)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .raised(c, shape)
            .then(if (claim.status == ClaimStatus.PENDING) Modifier.border(1.5.dp, c.ink, shape) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // wraps: a waiting status is too long to share the line
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Stamp(index.toString().padStart(2, '0'), color = c.accentInk)
            Stamp(text = Format.relativeTime(claim.createdAt), small = true, color = c.muted)
            StatusChip(claimChipText(claim, viewerIsFinder = true))
        }

        if (item != null) {
            val b = Places.buildingById(item.buildingId)
            val spoken = "Open ${item.name}, ${Format.placeLong(b, item.floor)}"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppRadius.md))
                    .clickable(role = Role.Button) { onOpenItem(item.id) }
                    .semantics { contentDescription = spoken },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemPhoto(item = item, size = 56.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clearAndSetSemantics { },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(item.name, style = AppType.title.copy(fontSize = 18.sp, color = c.ink))
                    Stamp(Format.placeShort(b, item.floor), small = true, color = c.muted)
                }
            }
        }

        Stamp("Their proof", small = true, color = c.muted)
        Text(claim.proof, style = AppType.bodyUi.copy(color = c.ink))
        claim.proofPath?.let { ProofPhoto(path = it) }

        when (claim.status) {
            ClaimStatus.PENDING -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(label = "Approve claim", onPressed = { onDecide(true) })
                    SecondaryButton(onPressed = { onDecide(false) }) {
                        Text("Reject")
                    }
                }
            }
            ClaimStatus.APPROVED -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (item?.status == ItemStatus.RESOLVED) "Returned. This report is now closed."
                        else "You approved this claim. Plan the handover in a private chat.",
                        style = AppType.bodySm.copy(color = c.muted),
                    )
                    SecondaryButton(onPressed = { onOpenChat(claim.id) }) {
                        Text("Open chat")
                    }
                    returnControls()
                }
            }
            ClaimStatus.REJECTED -> {
                Text(
                    if (reason.isEmpty()) "You rejected this claim." else "You rejected this claim: \"$reason\"",
                    style = AppType.bodySm.copy(color = c.muted),
                )
            }
        }
    }
}

@Composable
private fun MyClaimCard(
    claim: Claim,
    onOpenItem: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    returnControls: @Composable () -> Unit,
) {
    val c = LocalAppColors.current
    val item = claim.item
    val reason = claim.rejectReason ?: ""
    val statusMsg = when (claim.status) {
        ClaimStatus.PENDING -> "Waiting for the finder to check your proof."
        ClaimStatus.APPROVED ->
            if (item?.status == ItemStatus.RESOLVED) "Returned. This report is now closed."
            else "Approved. A private chat is open to plan the handover."
        ClaimStatus.REJECTED -> if (reason.isEmpty()) "Not approved." else "Not approved. The finder said: \"$reason\""
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (item != null) {
            ItemCard(item = item, onTap = { onOpenItem(item.id) }, showStatus = false)
        } else {
            Text("A report that has since closed", style = AppType.bodyUiStrong.copy(color = c.ink))
        }
        // stacked: a waiting status is too long to sit beside the message
        StatusChip(claimChipText(claim, viewerIsFinder = false))
        Text(statusMsg, style = AppType.bodySm.copy(color = c.text))
        if (claim.status == ClaimStatus.APPROVED) {
            SecondaryButton(onPressed = { onOpenChat(claim.id) }) {
                Text("Open chat")
            }
            returnControls()
        }
    }
}

/** Confirms approving or rejecting a claim; reused by DeskScreen in Phase K10. */
@Composable
fun DecisionSheet(
    claim: Claim,
    approve: Boolean,
    claims: ClaimsSource,
    onDismiss: (decided: Boolean) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.85f).dp

    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun save() {
        if (reason.trim().length > 500) {
            error = "Keep it under 500 characters."
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        busy = true
        error = null
        formError = null
        scope.launch {
            try {
                claims.decideClaim(claim.id, approve = approve, reason = reason)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismiss(true)
                onToast(
                    if (approve) "Claim approved. We told the claimant."
                    else "Claim rejected. The item is open to claims again."
                )
            } catch (_: Throwable) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                busy = false
                formError = "Couldn't save your decision. Check your connection and try again."
            }
        }
    }

    SheetFrame(onDismiss = { if (!busy) onDismiss(false) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = Gutter, end = Gutter, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = if (approve) "Approve this claim?" else "Reject this claim?",
                style = AppType.title.copy(color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = if (approve) {
                    "We'll tell the claimant, and a private chat opens for the two of you to plan the handover."
                } else {
                    "We'll tell the claimant, and the item opens to other claims again."
                },
                style = AppType.bodyUi.copy(color = c.text),
            )
            if (!approve) {
                Field(
                    label = "Reason (optional)",
                    value = reason,
                    onValueChange = { reason = it },
                    maxLines = 3,
                    enabled = !busy,
                    help = "The claimant sees this. Keep it kind and short, like \"The sticker doesn't match.\"",
                    error = error,
                )
            }
            formError?.let { FormError(it) }
            PrimaryButton(
                label = if (approve) "Approve claim" else "Reject claim",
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

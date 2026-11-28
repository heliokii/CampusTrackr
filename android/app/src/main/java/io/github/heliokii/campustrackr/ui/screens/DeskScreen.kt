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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import io.github.heliokii.campustrackr.data.Desk
import io.github.heliokii.campustrackr.data.DeskItem
import io.github.heliokii.campustrackr.data.DeskRepository
import io.github.heliokii.campustrackr.data.DeskStatus
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.ReportInsertRow
import io.github.heliokii.campustrackr.data.SendReportResult
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.raised
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.ItemPhoto
import io.github.heliokii.campustrackr.ui.common.Note
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.ProofPhoto
import io.github.heliokii.campustrackr.ui.common.SecondaryButton
import io.github.heliokii.campustrackr.ui.common.SheetFrame
import io.github.heliokii.campustrackr.ui.common.StatusChip
import io.github.heliokii.campustrackr.ui.form.FormError
import io.github.heliokii.campustrackr.ui.signature.Segmented
import io.github.heliokii.campustrackr.ui.signature.Stamp
import io.github.heliokii.campustrackr.ui.signature.Ticket
import kotlinx.coroutines.launch

/** `/desk` (A10): the security desk. Log items handed in, check claims, release to owners. */
@Composable
fun DeskScreen(
    container: AppContainer,
    canPop: Boolean,
    onPop: () -> Unit,
    onHome: () -> Unit,
    onOpenItem: (String) -> Unit,
    onToast: (String) -> Unit,
    load: suspend () -> Desk = { DeskRepository.loadDesk() },
    release: suspend (String) -> Unit = { DeskRepository.releaseItem(it) },
    log: suspend (ReportInsertRow, List<ByteArray>, String) -> SendReportResult = { row, photos, shelf ->
        DeskRepository.logSurrendered(container.report, row, photos, shelf)
    },
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()

    var desk by remember { mutableStateOf<Desk?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var intakeOpen by remember { mutableStateOf(false) }
    var decisionTarget by remember { mutableStateOf<Pair<Claim, Boolean>?>(null) }
    var releaseTarget by remember { mutableStateOf<DeskItem?>(null) }

    suspend fun refresh(pull: Boolean) {
        if (!pull && desk == null) loading = true
        runCatching { load() }
            .onSuccess {
                desk = it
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

    val activeDesk = desk
    val shelvedCount = activeDesk?.items?.count { it.status != DeskStatus.RELEASED } ?: 0

    AppScaffold(
        title = "Security desk",
        canPop = canPop,
        onPop = onPop,
        onHome = onHome,
        kicker = if (activeDesk != null && activeDesk.staff) {
            {
                Ticket(
                    mark = {
                        Icon(
                            painter = painterResource(LucideR.drawable.lucide_ic_archive),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    label = "On the shelves",
                    count = shelvedCount.toString().padStart(2, '0'),
                )
            }
        } else null,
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
            activeDesk == null -> {
                Note(
                    title = "Couldn't load the desk.",
                    body = "Check your connection and try again.",
                    action = {
                        PrimaryButton(
                            label = "Try again",
                            onPressed = { scope.launch { refresh(pull = false) } },
                        )
                    },
                )
            }
            !activeDesk.staff -> {
                Note(
                    title = "This page is for the security desk.",
                    body = "Desk staff log items handed in and release them to their owners here. Ask the campus security office if you should have access.",
                )
            }
            else -> {
                PrimaryButton(label = "Log a surrendered item", onPressed = { intakeOpen = true })
                Segmented(
                    labels = listOf("On shelf", "To release", "Released"),
                    value = tab,
                    onChanged = { tab = it },
                )
                val targetStatus = DeskStatus.entries[tab]
                val filtered = activeDesk.items.filter { it.status == targetStatus }
                if (filtered.isEmpty()) {
                    val (emptyTitle, emptyBody) = when (targetStatus) {
                        DeskStatus.ON_SHELF -> "Nothing on the shelves." to "Log items as they are handed in, with the shelf or box they go on."
                        DeskStatus.TO_RELEASE -> "Nothing to release." to "An item shows up here once its claim is approved and the owner can come by."
                        DeskStatus.RELEASED -> "Nothing released yet." to "Items handed back to their owners are listed here, with who released them."
                    }
                    Note(dashed = true, title = emptyTitle, body = emptyBody)
                } else {
                    for (entry in filtered) {
                        DeskCard(
                            entry = entry,
                            onOpenItem = onOpenItem,
                            onDecide = { claim, approve -> decisionTarget = claim to approve },
                            onRelease = { releaseTarget = entry },
                        )
                    }
                }
            }
        }
    }

    if (intakeOpen) {
        DeskIntakeDialog(
            container = container,
            log = log,
            onDismiss = { logged ->
                intakeOpen = false
                if (logged) {
                    tab = 0
                    scope.launch { refresh(pull = false) }
                }
            },
            onToast = onToast,
        )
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

    releaseTarget?.let { entry ->
        ReleaseSheet(
            entry = entry,
            release = release,
            onDismiss = { released ->
                releaseTarget = null
                if (released) scope.launch { refresh(pull = false) }
            },
            onToast = onToast,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeskCard(
    entry: DeskItem,
    onOpenItem: (String) -> Unit,
    onDecide: (Claim, Boolean) -> Unit,
    onRelease: () -> Unit,
) {
    val c = LocalAppColors.current
    val item = entry.item
    val claim = entry.latest
    val pending = entry.status == DeskStatus.ON_SHELF && claim?.status == ClaimStatus.PENDING
    val b = Places.buildingById(item.buildingId)
    val place = Format.placeLong(b, item.floor)
    val status = when (entry.status) {
        DeskStatus.ON_SHELF -> if (pending) "Claim to check" else "On shelf"
        DeskStatus.TO_RELEASE -> "To release"
        DeskStatus.RELEASED -> "Released"
    }
    val shape = RoundedCornerShape(AppRadius.lg)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .raised(c, shape)
            .then(if (pending || entry.status == DeskStatus.TO_RELEASE) Modifier.border(1.5.dp, c.ink, shape) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Stamp("Shelf ${entry.shelf}", color = c.ink)
            StatusChip(status)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AppRadius.md))
                .clickable(role = Role.Button) { onOpenItem(item.id) }
                .semantics { contentDescription = "Open ${item.name}, found at $place" },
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
                Stamp("Logged ${Format.relativeTime(entry.loggedAt)}", small = true, color = c.muted)
            }
        }

        if (claim != null && entry.status != DeskStatus.RELEASED && claim.status != ClaimStatus.REJECTED) {
            Stamp("Their proof", small = true, color = c.muted)
            Text(claim.proof, style = AppType.bodyUi.copy(color = c.ink))
            claim.proofPath?.let { ProofPhoto(path = it) }
        }

        when {
            pending -> {
                PrimaryButton(label = "Approve claim", onPressed = { onDecide(claim, true) })
                SecondaryButton(onPressed = { onDecide(claim, false) }) { Text("Reject") }
            }
            entry.status == DeskStatus.TO_RELEASE -> {
                SecondaryButton(onPressed = onRelease) { Text("Release to owner") }
            }
            entry.releasedAt != null -> {
                Text(
                    text = "Released ${Format.formatWhen(entry.releasedAt)} ${if (entry.releasedByMe) "by you" else "by desk staff"}.",
                    style = AppType.bodySm.copy(color = c.muted),
                )
            }
        }
    }
}

@Composable
private fun ReleaseSheet(
    entry: DeskItem,
    release: suspend (String) -> Unit,
    onDismiss: (released: Boolean) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun save() {
        busy = true
        error = null
        scope.launch {
            try {
                release(entry.item.id)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismiss(true)
                onToast("Released. This report is now closed.")
            } catch (_: Throwable) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                busy = false
                error = "Couldn't save the release. Check your connection and try again."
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
                text = "Release ${entry.item.name}?",
                style = AppType.title.copy(color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Before you hand it over, ask them to describe a detail from their proof, and check it matches. The release is recorded under your account, and the report closes.",
                style = AppType.bodyUi.copy(color = c.text),
            )
            error?.let { FormError(it) }
            PrimaryButton(
                label = "Release item",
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

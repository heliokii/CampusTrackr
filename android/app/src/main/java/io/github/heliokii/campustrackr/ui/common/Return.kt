package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.data.ChatSource
import io.github.heliokii.campustrackr.data.Claim
import io.github.heliokii.campustrackr.data.ClaimsSource
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.Item
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.form.ConsentCheck
import io.github.heliokii.campustrackr.ui.form.FormError
import kotlinx.coroutines.launch

/**
 * Mark as returned, or the wait for the other side with Undo, for the item screen and the claim cards.
 * Nothing for anyone outside the handover, or once returned. [onChanged] reloads the screen that hosts it.
 */
@Composable
fun ReturnControls(
    claim: Claim,
    status: ItemStatus,
    finder: Boolean,
    chat: ChatSource,
    claims: ClaimsSource,
    onToast: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val handover = claim.handover ?: return
    if (status == ItemStatus.RESOLVED) return
    var confirming by remember(claim.id) { mutableStateOf(false) }
    val iConfirmed = if (finder) handover.finderConfirmed else handover.ownerConfirmed

    if (iConfirmed) {
        WaitingForReturn(claim.id, finder, chat, onToast, onChanged)
    } else {
        SecondaryButton(onPressed = { confirming = true }) {
            Text("Mark as returned")
        }
    }

    if (confirming) {
        ReturnSheet(
            claimId = claim.id,
            finder = finder,
            otherConfirmed = if (finder) handover.ownerConfirmed else handover.finderConfirmed,
            chat = chat,
            claims = claims,
            onDismiss = { didConfirm ->
                confirming = false
                if (didConfirm) onChanged()
            },
            onToast = onToast,
        )
    }
}

/** After this student confirmed: who is still to confirm, and Undo to take it back, as one unit. */
@Composable
fun WaitingForReturn(
    claimId: String,
    finder: Boolean,
    chat: ChatSource,
    onToast: (String) -> Unit,
    onChanged: () -> Unit,
    fillWidth: Boolean = true,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var undoing by remember(claimId) { mutableStateOf(false) }

    fun undo() {
        undoing = true
        scope.launch {
            try {
                chat.withdrawReturn(claimId)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Throwable) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToast("Couldn't undo that. Check your connection and try again.")
            }
            // reload either way: a refused undo usually means the other side confirmed first
            onChanged()
            undoing = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = ItemsRepository.waitingText(if (finder) "owner" else "finder"),
            style = AppType.bodySm.copy(color = c.text),
        )
        SecondaryButton(
            onPressed = if (undoing) null else ::undo,
            fillWidth = fillWidth,
        ) {
            Text("Undo")
        }
    }
}

/** Asks before confirming. The owner can tick their own open lost reports, which close with the return. */
@Composable
fun ReturnSheet(
    claimId: String,
    finder: Boolean,
    otherConfirmed: Boolean,
    chat: ChatSource,
    claims: ClaimsSource,
    onDismiss: (confirmed: Boolean) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var lostReports by remember { mutableStateOf(emptyList<Item>()) }
    var lostFailed by remember { mutableStateOf(false) }
    var ticked by remember { mutableStateOf(emptySet<String>()) }
    val other = if (finder) "owner" else "finder"

    if (!finder) {
        LaunchedEffect(Unit) {
            runCatching { claims.myReports() }
                .onSuccess { mine -> lostReports = mine.filter { it.lost && it.status == ItemStatus.ACTIVE } }
                .onFailure { lostFailed = true }
        }
    }

    fun save() {
        busy = true
        error = null
        scope.launch {
            try {
                val closed = chat.confirmReturn(claimId, ticked.toList())
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismiss(true)
                onToast(if (closed) "Returned. This report is now closed." else "Confirmed. ${ItemsRepository.waitingText(other)}.")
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
                text = (if (finder) "Do this once the owner has it back." else "Do this once you have it back.") +
                    if (otherConfirmed) " The report closes and leaves Browse." else " The report closes when the $other confirms too.",
                style = AppType.bodyUi.copy(color = c.text),
            )
            if (lostReports.isNotEmpty()) {
                Column {
                    Text(
                        text = "Close your lost reports too",
                        style = AppType.bodyUiStrong.copy(color = c.ink),
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Ticked reports close when the return is complete.",
                        style = AppType.bodySm.copy(color = c.muted),
                    )
                    for (report in lostReports) {
                        ConsentCheck(
                            label = "${report.name}, ${Format.placeShort(Places.buildingById(report.buildingId), report.floor)}",
                            value = report.id in ticked,
                            onChanged = { on -> ticked = if (on) ticked + report.id else ticked - report.id },
                            enabled = !busy,
                        )
                    }
                }
            }
            if (lostFailed) {
                Text(
                    text = "Couldn't load your lost reports. You can still mark this as returned.",
                    style = AppType.bodySm.copy(color = c.muted),
                )
            }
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

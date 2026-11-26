package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.data.ClaimsRepository
import io.github.heliokii.campustrackr.data.ClaimsSource
import io.github.heliokii.campustrackr.data.Item
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.SheetFrame
import io.github.heliokii.campustrackr.ui.form.Field
import io.github.heliokii.campustrackr.ui.form.FormError
import io.github.heliokii.campustrackr.ui.form.PhotoField
import kotlinx.coroutines.launch

/** The claim form over the item screen (DESIGN.md claim modal, as a sheet). */
@Composable
fun ClaimSheet(
    item: Item,
    claims: ClaimsSource,
    onDismiss: (claimed: Boolean) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp

    var proof by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf<List<ByteArray>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun send() {
        val err = ClaimsRepository.validateProof(proof)
        error = err
        if (err != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        busy = true
        formError = null
        scope.launch {
            try {
                val sent = claims.submitClaim(item.id, proof, photos.firstOrNull())
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismiss(true)
                onToast(
                    if (sent.photoFailed) {
                        "Claim sent, but the photo didn't upload. We'll tell you when the finder replies."
                    } else {
                        "Claim sent. We'll tell you when the finder replies."
                    }
                )
            } catch (e: Throwable) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                busy = false
                formError = if (ClaimsRepository.claimTaken(e)) {
                    "Someone else has just claimed this item. Check back soon: it opens again if their proof doesn't match."
                } else {
                    "Couldn't send your claim. Check your connection and try again."
                }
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
                text = "Is this yours?",
                style = AppType.title.copy(color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Tell the finder something about ${item.name} that only the owner would know.",
                style = AppType.bodyUi.copy(color = c.text),
            )
            Field(
                label = "Describe something not visible in the photo",
                value = proof,
                onValueChange = { proof = it },
                maxLines = 6,
                enabled = !busy,
                help = "A scratch, a sticker on the back, the lock screen, what is inside.",
                error = error,
            )
            PhotoField(
                label = "Proof photo (optional)",
                help = "A receipt, or an older photo of you with it. Leave faces and ID numbers out.",
                photos = photos,
                max = 1,
                onAdd = { photos = photos + it },
                onRemove = { idx -> photos = photos.filterIndexed { i, _ -> i != idx } },
                onError = onToast,
            )
            Text(
                text = "The finder sees your proof. Your contact details stay hidden.",
                style = AppType.bodySm.copy(color = c.muted),
            )
            formError?.let { FormError(it) }
            PrimaryButton(
                label = "Send claim",
                busy = busy,
                busyLabel = "Sending…",
                onPressed = ::send,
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

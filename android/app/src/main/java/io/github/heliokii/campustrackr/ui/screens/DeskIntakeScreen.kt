package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.AppContainer
import io.github.heliokii.campustrackr.data.DeskRepository
import io.github.heliokii.campustrackr.data.FieldErrors
import io.github.heliokii.campustrackr.data.MAX_PHOTOS
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.ReportDraft
import io.github.heliokii.campustrackr.data.ReportInsertRow
import io.github.heliokii.campustrackr.data.ReportRepository
import io.github.heliokii.campustrackr.data.SendReportResult
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.ChoiceSheet
import io.github.heliokii.campustrackr.ui.common.PillChip
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.form.Field
import io.github.heliokii.campustrackr.ui.form.FormError
import io.github.heliokii.campustrackr.ui.form.InlineError
import io.github.heliokii.campustrackr.ui.form.PhotoField
import io.github.heliokii.campustrackr.ui.form.PickerField
import io.github.heliokii.campustrackr.ui.signature.FloorPicker
import kotlinx.coroutines.launch
import java.util.UUID

/** One-page intake form for surrendered items at the security desk. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeskIntakeDialog(
    container: AppContainer,
    log: suspend (ReportInsertRow, List<ByteArray>, String) -> SendReportResult,
    onDismiss: (logged: Boolean) -> Unit,
    onToast: (String) -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var draft by remember { mutableStateOf(ReportDraft(lost = false)) }
    var shelf by remember { mutableStateOf("") }
    var errors by remember { mutableStateOf<FieldErrors>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var pickingBuilding by remember { mutableStateOf(false) }
    val stableId = remember { UUID.randomUUID().toString() }

    fun submit() {
        val nextErrors = buildMap {
            putAll(ReportRepository.validateStep(draft, 4))
            DeskRepository.validateShelf(shelf)?.let { put("shelf", it) }
        }
        errors = nextErrors
        if (nextErrors.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        val row = ReportRepository.reportRow(draft, id = stableId)
        busy = true
        formError = null
        scope.launch {
            try {
                val filed = log(row, draft.photos.toList(), shelf)
                launch { runCatching { container.items.listItems(refresh = true) } }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val n = filed.failedPhotos
                onDismiss(true)
                onToast(
                    "Logged on shelf ${shelf.trim()}." +
                        if (n == 0) "" else " $n ${if (n == 1) "photo didn't" else "photos didn't"} upload."
                )
            } catch (_: Throwable) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                busy = false
                formError = "Couldn't log the item. Check your connection and try again."
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!busy) onDismiss(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val b = Places.buildingById(draft.buildingId)
        AppScaffold(
            title = "Log a surrendered item",
            onBack = { if (!busy) onDismiss(false) },
        ) {
            Field(
                label = "Item name",
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it) },
                help = "A few words, like \"black umbrella\".",
                error = errors["name"],
                enabled = !busy,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = AppType.bodyUiStrong.copy(color = c.ink),
                    modifier = Modifier.semantics { heading() },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (cat in Places.categories) {
                        PillChip(
                            label = cat.label,
                            selected = draft.categoryId == cat.id,
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                draft = draft.copy(categoryId = cat.id)
                                errors = errors - "category"
                            },
                        )
                    }
                }
                errors["category"]?.let { InlineError(it) }
            }
            Field(
                label = "Description",
                value = draft.description,
                onValueChange = { draft = draft.copy(description = it) },
                maxLines = 4,
                help = "Color, brand, stickers, marks. Leave out one detail only the owner would know, to check claims with.",
                error = errors["description"],
                enabled = !busy,
            )
            PhotoField(
                label = "Photos",
                help = "Up to $MAX_PHOTOS. Leave faces and ID numbers out of the picture.",
                photos = draft.photos,
                max = MAX_PHOTOS,
                onAdd = { draft = draft.copy(photos = draft.photos + it) },
                onRemove = { idx -> draft = draft.copy(photos = draft.photos.filterIndexed { i, _ -> i != idx }) },
                onError = onToast,
            )
            PickerField(
                label = "Where it was found",
                value = b?.label,
                placeholder = "Choose a building",
                iconRes = LucideR.drawable.lucide_ic_map_pin,
                error = errors["building"],
                onTap = { pickingBuilding = true },
            )
            if (b != null && b.levels > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Floor",
                        style = AppType.bodyUiStrong.copy(color = c.ink),
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                    FloorPicker(
                        levels = b.levels,
                        value = draft.floor,
                        allowAll = false,
                        label = "Floor in ${b.name}",
                        onChanged = { f ->
                            draft = draft.copy(floor = f)
                            errors = errors - "floor"
                        },
                    )
                    errors["floor"]?.let { InlineError(it) }
                }
            }
            Field(
                label = "Shelf or box",
                value = shelf,
                onValueChange = { shelf = it },
                help = "Where it is kept at the desk, like \"B-04\". Only desk staff see this.",
                error = errors["shelf"],
                enabled = !busy,
            )
            formError?.let { FormError(it) }
            PrimaryButton(
                label = "Log item",
                busy = busy,
                busyLabel = "Saving…",
                onPressed = ::submit,
            )
        }

        if (pickingBuilding) {
            ChoiceSheet(
                title = "Building",
                selected = draft.buildingId,
                options = Places.buildings.map { it.id to it.label },
                onPick = { id ->
                    pickingBuilding = false
                    if (id != draft.buildingId) {
                        draft = draft.copy(buildingId = id, floor = null)
                        errors = errors - "building"
                    }
                },
                onDismiss = { pickingBuilding = false },
            )
        }
    }
}

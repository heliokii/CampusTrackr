package io.github.heliokii.campustrackr.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.AppContainer
import io.github.heliokii.campustrackr.data.FieldErrors
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.MAX_PHOTOS
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.ReportDraft
import io.github.heliokii.campustrackr.data.ReportRepository
import io.github.heliokii.campustrackr.data.isOfflineError
import io.github.heliokii.campustrackr.navigation.AppRoute
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.raised
import io.github.heliokii.campustrackr.ui.common.AccountButton
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.ChoiceSheet
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.Note
import io.github.heliokii.campustrackr.ui.common.PillChip
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.SecondaryButton
import io.github.heliokii.campustrackr.ui.common.SheetFrame
import io.github.heliokii.campustrackr.ui.common.pressScale
import io.github.heliokii.campustrackr.ui.form.Field
import io.github.heliokii.campustrackr.ui.form.FormError
import io.github.heliokii.campustrackr.ui.form.InlineError
import io.github.heliokii.campustrackr.ui.form.PhotoField
import io.github.heliokii.campustrackr.ui.form.PhotoThumb
import io.github.heliokii.campustrackr.ui.form.PickerField
import io.github.heliokii.campustrackr.ui.signature.FloorPicker
import io.github.heliokii.campustrackr.ui.signature.FoundTag
import io.github.heliokii.campustrackr.ui.signature.OfflineBanner
import io.github.heliokii.campustrackr.ui.signature.Ticket
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

data class PickedPlace(val buildingId: String, val floor: Int)

/** Keeps report wizard draft and photos safely in memory across tab switches. */
class ReportWizardViewModel : ViewModel() {
    var draft by mutableStateOf(ReportDraft())
    var step by mutableIntStateOf(1)
    var errors by mutableStateOf<FieldErrors>(emptyMap())
    var formError by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)

    /** A shortcut tapped while sending; [sent] applies it. */
    private var waiting: AppRoute.Report? = null

    /** The draft the last shortcut put on the form, as it came. */
    private var fromShortcut: ReportDraft? = null

    /**
     * The one way a shortcut opens the form. Returns false, changing nothing, when it would overwrite
     * an unfinished report: ask the student, then call again with [replace].
     */
    fun start(report: AppRoute.Report, replace: Boolean = false): Boolean {
        // The draft belongs to the send in flight until it ends.
        if (busy) {
            waiting = report
            return true
        }

        val lost = when (report.type) {
            "lost" -> true
            "found" -> false
            else -> null
        }
        val name = report.name?.trim().orEmpty()
        val b = Places.buildingById(report.building)
        val floor = report.floor?.toIntOrNull()?.takeIf { b != null && it in 1..b.levels }

        // A draft that already holds everything the shortcut carries is kept, with what was typed since.
        val holdsIt = (lost == null || draft.lost == lost) &&
            (name.isEmpty() || draft.name.trim() == name) &&
            (b == null || draft.buildingId == b.id) &&
            (floor == null || draft.floor == floor)
        if (!holdsIt || replace) {
            if (!draft.pristine && !replace) return false
            draft = ReportDraft(lost = lost, name = name, buildingId = b?.id, floor = floor)
            fromShortcut = draft
            step = 1
        }
        errors = emptyMap()
        formError = null
        if (lost != null) step = 2
        return true
    }

    fun applyPickedPlace(place: PickedPlace) {
        draft = draft.copy(buildingId = place.buildingId, floor = place.floor)
        errors = errors - "building" - "floor"
    }

    /** The student left a shortcut's form: if nothing was added, the Report tab starts over. */
    fun abandon() {
        if (draft == fromShortcut) reset()
    }

    fun reset() {
        fromShortcut = null
        draft = ReportDraft()
        step = 1
        errors = emptyMap()
        formError = null
        busy = false
        waiting = null
    }

    /** The send went through: a fresh form, then the shortcut tapped meanwhile. True if there was one. */
    fun sent(): Boolean {
        val next = waiting
        reset()
        next?.let { start(it) }
        return next != null
    }

    /** The send failed: the draft stays, so the shortcut is dropped rather than overwrite it later. */
    fun failed(message: String) {
        busy = false
        waiting = null
        formError = message
    }
}

/** `/report`: four steps (Type, What, Where and when, Review). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    vm: ReportWizardViewModel,
    container: AppContainer,
    onOpenItem: (String) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenAccount: () -> Unit,
    onPickOnMap: () -> Unit,
    onHome: () -> Unit,
    onToast: (String) -> Unit,
    /** False while the form is composed but out of sight, so it leaves system Back alone. */
    active: Boolean = true,
    /** Set when the form is open over another screen: Back at [entryStep] returns there. */
    onLeave: (() -> Unit)? = null,
    entryStep: Int = 1,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val signedIn by container.auth.signedIn.collectAsState()
    val offline by container.connectivity.offline.collectAsState()
    val queuedCount by container.report.queuedCount.collectAsState()

    var pickingBuilding by remember { mutableStateOf(false) }
    var pickingDay by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }

    fun back() {
        vm.step--
        vm.errors = emptyMap()
        vm.formError = null
    }

    // Over another screen Back is held while sending: leaving would cancel the send.
    BackHandler(enabled = active && (onLeave != null || (vm.step > 1 && !vm.busy))) {
        when {
            vm.busy -> Unit
            vm.step > entryStep -> back()
            else -> onLeave?.invoke()
        }
    }

    fun pickType(lost: Boolean) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        vm.draft = vm.draft.copy(lost = lost)
        vm.errors = emptyMap()
        vm.step = 2
    }

    fun next() {
        val nextErrors = ReportRepository.validateStep(vm.draft, vm.step)
        vm.errors = nextErrors
        if (nextErrors.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        vm.step++
    }

    fun submit() {
        val nextErrors = ReportRepository.validateStep(vm.draft, 4)
        if (nextErrors.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            vm.errors = nextErrors
            vm.step = when {
                "type" in nextErrors -> 1
                nextErrors.keys.any { it in setOf("name", "category", "description") } -> 2
                else -> 3
            }
            return
        }
        vm.busy = true
        vm.formError = null
        val row = ReportRepository.reportRow(vm.draft)
        val photos = vm.draft.photos.toList()
        scope.launch {
            try {
                val filed = container.report.sendReport(row, photos)
                launch { runCatching { container.items.listItems(refresh = true) } }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val shortcut = vm.sent()
                val n = filed.failedPhotos
                onToast(
                    if (n == 0) "Report filed."
                    else "Report filed. $n ${if (n == 1) "photo didn't" else "photos didn't"} upload."
                )
                // A shortcut tapped meanwhile is on the form now; don't cover it with the filed report.
                if (!shortcut) onOpenItem(filed.id)
            } catch (e: Throwable) {
                if (isOfflineError(e)) {
                    val kept = runCatching { container.report.queueReport(row, photos) }.isSuccess
                    if (kept) {
                        container.connectivity.setOffline(true)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.sent()
                        onToast("Saved on this phone. It sends when you're back online.")
                        return@launch
                    }
                }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                vm.failed("Couldn't send your report. Check your connection and try again.")
            }
        }
    }

    val draft = vm.draft
    val lost = draft.lost ?: true
    val title = when (vm.step) {
        1 -> "Lost or found?"
        2 -> if (lost) "What did you lose?" else "What did you find?"
        3 -> if (lost) "Where did you lose it?" else "Where did you find it?"
        else -> "Check your report"
    }

    AppScaffold(
        title = title,
        root = onLeave == null && vm.step == 1,
        onBack = when {
            vm.busy -> null
            vm.step > entryStep -> ::back
            else -> onLeave
        },
        onHome = { if (onLeave == null || !vm.busy) onHome() },
        kicker = {
            Ticket(
                mark = {
                    Icon(
                        painter = painterResource(LucideR.drawable.lucide_ic_square_pen),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                label = "Report",
                count = "0${vm.step} / 04",
            )
        },
        actions = {
            if (vm.step == 1) {
                AccountButton(
                    signedIn = signedIn,
                    onSignIn = onOpenAuth,
                    onAccount = onOpenAccount,
                )
            }
        },
        banner = if (offline) {
            { OfflineBanner("Your report saves on this phone and sends when you're back online.") }
        } else null,
    ) {
        when (vm.step) {
            1 -> {
                TypeCard(
                    iconRes = LucideR.drawable.lucide_ic_search,
                    title = "I lost something",
                    body = "Describe it so a finder can match it.",
                    picked = draft.lost == true,
                    onTap = { pickType(true) },
                )
                TypeCard(
                    iconRes = LucideR.drawable.lucide_ic_tag,
                    title = "I found something",
                    body = "Log it so the owner can find it.",
                    picked = draft.lost == false,
                    onTap = { pickType(false) },
                )
                if (queuedCount > 0) {
                    Note(
                        dashed = true,
                        title = "$queuedCount ${if (queuedCount == 1) "report" else "reports"} waiting to send",
                        body = "Saved on this phone. It goes out when you're back online.",
                    )
                }
            }

            2 -> {
                Field(
                    label = "Item name",
                    value = draft.name,
                    onValueChange = { vm.draft = vm.draft.copy(name = it) },
                    help = "A few words, like \"black umbrella\".",
                    error = vm.errors["name"],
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
                                    vm.draft = vm.draft.copy(categoryId = cat.id)
                                    vm.errors = vm.errors - "category"
                                },
                            )
                        }
                    }
                    vm.errors["category"]?.let { InlineError(it) }
                }
                Field(
                    label = "Description",
                    value = draft.description,
                    onValueChange = { vm.draft = vm.draft.copy(description = it) },
                    maxLines = 6,
                    help = if (lost) {
                        "Color, brand, stickers, marks."
                    } else {
                        "Color, brand, stickers, marks. Leave out one detail only the owner would know. You'll use it to check claims."
                    },
                    error = vm.errors["description"],
                )
                PhotoField(
                    label = "Photos",
                    help = "Up to $MAX_PHOTOS. Leave faces and ID numbers out of the picture.",
                    photos = draft.photos,
                    max = MAX_PHOTOS,
                    onAdd = { bytes -> vm.draft = vm.draft.copy(photos = vm.draft.photos + bytes) },
                    onRemove = { idx ->
                        vm.draft = vm.draft.copy(photos = vm.draft.photos.filterIndexed { i, _ -> i != idx })
                    },
                    onError = onToast,
                )
                PrimaryButton(label = "Next", onPressed = ::next)
            }

            3 -> {
                val b = Places.buildingById(draft.buildingId)
                PickerField(
                    label = "Building",
                    value = b?.label,
                    placeholder = "Choose a building",
                    iconRes = LucideR.drawable.lucide_ic_map_pin,
                    error = vm.errors["building"],
                    onTap = { pickingBuilding = true },
                )
                Box(contentAlignment = Alignment.CenterStart) {
                    SecondaryButton(
                        onPressed = onPickOnMap,
                        fillWidth = false,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            painter = painterResource(LucideR.drawable.lucide_ic_map),
                            contentDescription = null,
                            tint = c.ink,
                            modifier = Modifier.size(18.dp),
                        )
                        Text("Pick on the map")
                    }
                }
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
                                vm.draft = vm.draft.copy(floor = f)
                                vm.errors = vm.errors - "floor"
                            },
                        )
                        vm.errors["floor"]?.let { InlineError(it) }
                    }
                }
                PickerField(
                    label = "Day",
                    value = Format.formatDay(draft.happenedAt),
                    placeholder = "",
                    iconRes = LucideR.drawable.lucide_ic_calendar,
                    help = if (lost) "About when you last had it." else "When you found it.",
                    onTap = { pickingDay = true },
                )
                PickerField(
                    label = "Time",
                    value = Format.formatTime(draft.happenedAt),
                    placeholder = "",
                    iconRes = LucideR.drawable.lucide_ic_clock,
                    error = vm.errors["when"],
                    onTap = { pickingTime = true },
                )
                PrimaryButton(label = "Next", onPressed = ::next)
            }

            else -> {
                val b = Places.buildingById(draft.buildingId)
                FoundTag(
                    lost = lost,
                    rows = listOf(
                        "Item" to draft.name.trim(),
                        "Category" to Places.categoryLabel(draft.categoryId),
                        "Where" to Format.placeLong(b, draft.floorToSave ?: 1),
                        "When" to Format.formatWhen(draft.happenedAt),
                    ),
                )
                if (draft.photos.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (p in draft.photos) {
                            PhotoThumb(bytes = p)
                        }
                    }
                }
                Text(
                    text = draft.description.trim().ifEmpty { "No description." },
                    style = AppType.bodyUi.copy(color = c.text),
                )
                Text(
                    text = "Your name and contact details never appear on the report. It says \"a verified student\".",
                    style = AppType.bodySm.copy(color = c.muted),
                )
                vm.formError?.let { FormError(it) }
                PrimaryButton(
                    label = "Submit report",
                    busy = vm.busy,
                    busyLabel = "Sending…",
                    onPressed = ::submit,
                )
            }
        }
    }

    if (pickingBuilding) {
        ChoiceSheet(
            title = "Building",
            selected = draft.buildingId,
            options = Places.buildings.map { it.id to it.label },
            onPick = { id ->
                pickingBuilding = false
                if (id != draft.buildingId) {
                    vm.draft = vm.draft.copy(buildingId = id, floor = null)
                    vm.errors = vm.errors - "building"
                }
            },
            onDismiss = { pickingBuilding = false },
        )
    }

    if (pickingDay) {
        val manilaNow = Format.toManila(Instant.now()).toLocalDate()
        val earliestMillis = manilaNow.minusDays(365).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val latestMillis = manilaNow.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val currentMillis = Format.toManila(draft.happenedAt).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = currentMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis in earliestMillis..latestMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickingDay = false },
            confirmButton = {
                InkTextButton(
                    onPressed = {
                        val pickedMillis = dateState.selectedDateMillis
                        if (pickedMillis != null) {
                            val newDate = Instant.ofEpochMilli(pickedMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            val oldTime = Format.toManila(draft.happenedAt).toLocalTime()
                            val combined = LocalDateTime.of(newDate, oldTime).toInstant(ZoneOffset.ofHours(8))
                            vm.draft = vm.draft.copy(happenedAt = combined)
                        }
                        pickingDay = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                InkTextButton(onPressed = { pickingDay = false }) { Text("Cancel") }
            },
            colors = DatePickerDefaults.colors(containerColor = c.page),
        ) {
            DatePicker(
                state = dateState,
                colors = DatePickerDefaults.colors(
                    containerColor = c.page,
                    titleContentColor = c.ink,
                    headlineContentColor = c.ink,
                    weekdayContentColor = c.muted,
                    dayContentColor = c.ink,
                    selectedDayContainerColor = c.ink,
                    selectedDayContentColor = c.page,
                    todayContentColor = c.accentInk,
                    todayDateBorderColor = c.accent,
                ),
            )
        }
    }

    if (pickingTime) {
        val manilaTime = Format.toManila(draft.happenedAt)
        val timeState = rememberTimePickerState(
            initialHour = manilaTime.hour,
            initialMinute = manilaTime.minute,
            is24Hour = false,
        )
        Dialog(onDismissRequest = { pickingTime = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppRadius.xxl))
                    .background(c.page)
                    .border(1.5.dp, c.ink, RoundedCornerShape(AppRadius.xxl))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Select time",
                    style = AppType.title.copy(color = c.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
                TimePicker(
                    state = timeState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = c.tint,
                        selectorColor = c.accent,
                        containerColor = c.page,
                        clockDialSelectedContentColor = c.ink,
                        clockDialUnselectedContentColor = c.ink,
                        periodSelectorSelectedContainerColor = c.ink,
                        periodSelectorSelectedContentColor = c.page,
                        timeSelectorSelectedContainerColor = c.tint,
                        timeSelectorUnselectedContainerColor = c.page,
                        timeSelectorSelectedContentColor = c.ink,
                        timeSelectorUnselectedContentColor = c.ink,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
                ) {
                    InkTextButton(onPressed = { pickingTime = false }) { Text("Cancel") }
                    InkTextButton(
                        onPressed = {
                            val date: LocalDate = Format.toManila(draft.happenedAt).toLocalDate()
                            val combined = LocalDateTime.of(date, LocalTime.of(timeState.hour, timeState.minute))
                                .toInstant(ZoneOffset.ofHours(8))
                            vm.draft = vm.draft.copy(happenedAt = combined)
                            pickingTime = false
                        },
                    ) { Text("OK") }
                }
            }
        }
    }
}

/** Shown when a shortcut would overwrite an unfinished report. */
@Composable
fun ReplaceReportSheet(onReplace: () -> Unit, onKeep: () -> Unit, onDismiss: () -> Unit) {
    val c = LocalAppColors.current
    SheetFrame(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Gutter, end = Gutter, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = "Replace your unfinished report?",
                style = AppType.title.copy(color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Replace starts a new one and clears what you typed. Keep goes back to it.",
                style = AppType.bodyUi.copy(color = c.text),
            )
            PrimaryButton(label = "Replace", onPressed = onReplace)
            SecondaryButton(onPressed = onKeep) { Text("Keep") }
        }
    }
}

@Composable
private fun TypeCard(
    iconRes: Int,
    title: String,
    body: String,
    picked: Boolean,
    onTap: () -> Unit,
) {
    val c = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(AppRadius.lg)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .raised(c, shape, pressed = picked || pressed)
            .clip(shape)
            .then(if (picked) Modifier.border(2.dp, if (c.isDark) c.accent else c.accentInk, shape) else Modifier)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onTap)
            .semantics {
                contentDescription = "$title. $body"
                selected = picked
            }
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = c.ink,
            modifier = Modifier
                .size(28.dp)
                .clearAndSetSemantics { },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics { },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = AppType.title.copy(color = c.ink))
            Text(body, style = AppType.bodyUi.copy(color = c.text))
        }
        Icon(
            painter = painterResource(LucideR.drawable.lucide_ic_chevron_right),
            contentDescription = null,
            tint = c.ink,
            modifier = Modifier
                .size(20.dp)
                .clearAndSetSemantics { },
        )
    }
}

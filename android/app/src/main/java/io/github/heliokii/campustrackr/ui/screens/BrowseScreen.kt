package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.AppContainer
import io.github.heliokii.campustrackr.data.Backend
import io.github.heliokii.campustrackr.data.ConnectivityMonitor
import io.github.heliokii.campustrackr.data.Item
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.Search
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.raised
import io.github.heliokii.campustrackr.ui.common.AccountButton
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.ChoiceSheet
import io.github.heliokii.campustrackr.ui.common.DemoNotice
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.ItemCard
import io.github.heliokii.campustrackr.ui.common.Note
import io.github.heliokii.campustrackr.ui.common.NotificationBell
import io.github.heliokii.campustrackr.ui.common.PillChip
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.ReloadOnChange
import io.github.heliokii.campustrackr.ui.common.SecondaryButton
import io.github.heliokii.campustrackr.ui.form.SearchField
import io.github.heliokii.campustrackr.ui.signature.FloorPicker
import io.github.heliokii.campustrackr.ui.signature.OfflineBanner
import io.github.heliokii.campustrackr.ui.signature.Segmented
import io.github.heliokii.campustrackr.ui.signature.Ticket
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val BROWSE_POLL_MILLIS = 30_000L

/** `/` and `/browse`: find my item fast. Search and filters run on the device over open reports. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowseScreen(
    container: AppContainer,
    initialBuilding: String?,
    initialFloor: String?,
    onOpenItem: (String) -> Unit,
    onOpenReport: (lost: Boolean, name: String) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenDashboard: () -> Unit,
    onHome: () -> Unit,
    prefillNonce: Int = 0,
    visible: Boolean = true,
    showFound: Boolean = false,
    onShowedFound: () -> Unit = {},
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val signedIn by container.auth.signedIn.collectAsState()
    val offline by container.connectivity.offline.collectAsState()
    val vectors by container.semantic.vectors.collectAsState()
    val semanticState by container.semantic.state.collectAsState()

    var items by remember { mutableStateOf<List<Item>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }

    var query by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Found, 2=Lost
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var buildingId by rememberSaveable { mutableStateOf<String?>(null) }
    var floor by rememberSaveable { mutableStateOf<Int?>(null) }

    var meaning by remember { mutableStateOf<FloatArray?>(null) }
    var meantQuery by remember { mutableStateOf("") }
    var pickingCategory by remember { mutableStateOf(false) }
    var pickingBuilding by remember { mutableStateOf(false) }

    suspend fun load(refresh: Boolean) {
        if (!refresh && items == null) loading = true
        runCatching { container.items.listItems(refresh = refresh) }
            .onSuccess { list ->
                items = list
                loading = false
                loadError = false
                refreshing = false
                if (container.semantic.ready) {
                    scope.launch { container.semantic.index(list) }
                }
            }
            .onFailure {
                currentCoroutineContext().ensureActive() // left mid-load: nothing failed
                loading = false
                refreshing = false
                if (items == null) loadError = true
            }
    }

    // shortcut: polls because items stay off Realtime (0012: it could send reporter_id); lengthen the interval if
    // the pilot's data use calls for it
    ReloadOnChange(container.changes, visible, pollMillis = BROWSE_POLL_MILLIS) { load(refresh = true) }

    LaunchedEffect(Unit) {
        // Load the embedding model after the first frame (never on the start-up path).
        // On the container's scope: a re-created activity must not cancel it for the rest of the process.
        withFrameNanos { }
        container.semantic.warmUpAsync(container.scope)
    }

    LaunchedEffect(offline) {
        if (!offline && items != null) {
            load(refresh = false)
        }
    }

    LaunchedEffect(initialBuilding, initialFloor, prefillNonce) {
        val b = Places.buildingById(initialBuilding) ?: return@LaunchedEffect
        val f = initialFloor?.toIntOrNull()
        buildingId = b.id
        floor = if (f != null && f in 1..b.levels) f else null
    }

    // Home's "I lost something": a one-time request, so the student's own pick isn't overridden later.
    LaunchedEffect(showFound) {
        if (showFound) {
            kind = 1
            onShowedFound()
        }
    }

    LaunchedEffect(query, semanticState) {
        val trimmed = query.trim()
        if (!container.semantic.ready || trimmed.isEmpty()) {
            if (trimmed.isEmpty()) {
                meaning = null
                meantQuery = ""
            }
            return@LaunchedEffect
        }
        delay(250)
        val vec = container.semantic.embedQuery(trimmed)
        if (query.trim() == trimmed) {
            meaning = vec
            meantQuery = trimmed
        }
    }

    val lostFilter: Boolean? = when (kind) {
        1 -> false
        2 -> true
        else -> null
    }
    val filtered = query.isNotBlank() || kind != 0 || category != null || buildingId != null
    val selectedBuilding = Places.buildingById(buildingId)

    val onBuildingHits = remember(items, query, lostFilter, category, buildingId, meaning, meantQuery, vectors) {
        val pool = items ?: return@remember emptyList()
        Search.searchItems(
            items = pool,
            q = query,
            lost = lostFilter,
            category = category,
            building = buildingId,
            meaning = if (meantQuery == query.trim()) meaning else null,
            vectors = vectors,
        )
    }
    val hits = remember(onBuildingHits, floor) {
        val f = floor
        if (f == null) onBuildingHits else onBuildingHits.filter { it.item.floor == f }
    }

    AppScaffold(
        root = true,
        title = "Lost and found",
        onHome = onHome,
        kicker = {
            Ticket(
                mark = {
                    Icon(
                        painter = painterResource(LucideR.drawable.lucide_ic_search),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                label = "Open reports · Alangilan",
                count = items?.size?.toString()?.padStart(2, '0') ?: "—",
            )
        },
        actions = {
            if (signedIn) {
                NotificationBell(
                    controller = container.notifications,
                    onOpenDashboard = onOpenDashboard,
                    onOpenItem = onOpenItem,
                )
            }
            AccountButton(
                signedIn = signedIn,
                onSignIn = onOpenAuth,
                onAccount = onOpenAccount,
            )
        },
        banner = if (offline) {
            { OfflineBanner(ConnectivityMonitor.offlineText(container.items.itemsLoadedAt)) }
        } else null,
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch { load(refresh = true) }
        },
        listItems = {
            when {
                loading -> {
                    items(4) { i ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = Gutter)
                                .then(
                                    if (i == 0) Modifier.semantics { contentDescription = "Loading reports" } else Modifier
                                ),
                        ) {
                            SkeletonCard()
                        }
                        if (i < 3) Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                loadError -> {
                    item(key = "error") {
                        Box(modifier = Modifier.padding(horizontal = Gutter)) {
                            Note(
                                title = "Couldn't load reports.",
                                body = "Check your connection and try again.",
                                action = {
                                    PrimaryButton(
                                        label = "Try again",
                                        onPressed = {
                                            loading = true
                                            loadError = false
                                            scope.launch { load(refresh = true) }
                                        },
                                    )
                                },
                            )
                        }
                    }
                }
                hits.isEmpty() -> {
                    item(key = "empty") {
                        Box(modifier = Modifier.padding(horizontal = Gutter)) {
                            val hasFilters = filtered || floor != null
                            // Only Lost or Found picked: the list itself is empty, nothing was searched.
                            val narrowed = category != null || buildingId != null || floor != null
                            val report = if (lostFilter == true) {
                                "report it found so the owner can find it."
                            } else {
                                "report it lost so the finder can find you."
                            }
                            Note(
                                dashed = true,
                                title = when {
                                    !hasFilters -> "No open reports yet."
                                    query.isNotBlank() || narrowed -> "Nothing matches yet."
                                    lostFilter == true -> "No lost reports yet."
                                    else -> "No found reports yet."
                                },
                                body = when {
                                    !hasFilters -> "New reports come in all day."
                                    query.isNotBlank() -> "Try other words, or $report"
                                    narrowed -> "Try other filters, or $report"
                                    else -> "Check back later, or $report"
                                },
                                action = {
                                    PrimaryButton(
                                        label = if (lostFilter == true) "Report it found" else "Report it lost",
                                        onPressed = { onOpenReport(lostFilter != true, query) },
                                    )
                                },
                            )
                        }
                    }
                }
                else -> {
                    items(hits, key = { it.item.id }) { hit ->
                        Box(modifier = Modifier.padding(horizontal = Gutter, vertical = 6.dp)) {
                            ItemCard(
                                item = hit.item,
                                matched = hit.matched,
                                kind = hit.kind,
                                onTap = { onOpenItem(hit.item.id) },
                            )
                        }
                    }
                }
            }
            item(key = "osm_credit") {
                Text(
                    text = "Pilot: BatStateU Alangilan · Building data © OpenStreetMap contributors (ODbL)",
                    style = AppType.bodySm.copy(color = c.muted),
                    modifier = Modifier.padding(start = Gutter, top = 24.dp, end = Gutter),
                )
            }
        },
    ) {
        if (Backend.isDemo) {
            DemoNotice("These are made-up sample reports, so you can try search and filters.")
        }
        SearchField(
            value = query,
            onValueChange = { query = it },
        )
        Segmented(
            labels = listOf("All", "Found", "Lost"),
            value = kind,
            onChanged = { kind = it },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillChip(
                label = if (category == null) "Category" else Places.categoryLabel(category),
                selected = category != null,
                menu = true,
                onTap = { pickingCategory = true },
            )
            PillChip(
                label = selectedBuilding?.label ?: "Building",
                selected = selectedBuilding != null,
                menu = true,
                onTap = { pickingBuilding = true },
            )
        }
        if (selectedBuilding != null && selectedBuilding.levels > 1) {
            val counts = remember(onBuildingHits) {
                onBuildingHits.groupingBy { it.item.floor }.eachCount()
            }
            FloorPicker(
                levels = selectedBuilding.levels,
                value = floor,
                label = "Floor in ${selectedBuilding.name}",
                counts = counts,
                onChanged = { floor = it },
            )
        }
        if (items != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${hits.size} ${if (hits.size == 1) "report" else "reports"}",
                    style = AppType.bodyUiStrong.copy(color = c.ink),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
                if (filtered || floor != null) {
                    InkTextButton(
                        onPressed = {
                            query = ""
                            kind = 0
                            category = null
                            buildingId = null
                            floor = null
                        },
                    ) {
                        Text("Clear filters")
                    }
                }
            }
        }
        // Looking for something lost: the way to report it stays next to the results (the empty state has its own).
        if (kind == 1 && hits.isNotEmpty()) {
            SecondaryButton(onPressed = { onOpenReport(true, query) }) {
                Text("Report it lost")
            }
        }
    }

    if (pickingCategory) {
        ChoiceSheet(
            title = "Category",
            selected = category ?: "",
            options = listOf("" to "All categories") + Places.categories.map { it.id to it.label },
            onPick = { id ->
                category = id.ifEmpty { null }
                pickingCategory = false
            },
            onDismiss = { pickingCategory = false },
        )
    }

    if (pickingBuilding) {
        ChoiceSheet(
            title = "Building",
            selected = buildingId ?: "",
            options = listOf("" to "All buildings") + Places.buildings.map { it.id to it.label },
            onPick = { id ->
                buildingId = id.ifEmpty { null }
                floor = null
                pickingBuilding = false
            },
            onDismiss = { pickingBuilding = false },
        )
    }
}

@Composable
private fun SkeletonCard() {
    val c = LocalAppColors.current
    val shape = RoundedCornerShape(AppRadius.lg)

    @Composable
    fun Bar(w: Int) {
        Box(
            modifier = Modifier
                .width(w.dp)
                .height(14.dp)
                .background(c.tint2, RoundedCornerShape(AppRadius.xs)),
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .raised(c, shape)
            .padding(12.dp)
            .clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(c.tint2, RoundedCornerShape(AppRadius.md)),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Bar(56)
            Bar(150)
            Bar(100)
        }
    }
}

package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.AppContainer
import io.github.heliokii.campustrackr.data.Building
import io.github.heliokii.campustrackr.data.CampusMapData
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.theme.AppColors
import io.github.heliokii.campustrackr.theme.AppMotion
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.SecondaryButton
import io.github.heliokii.campustrackr.ui.common.topRoundedBorder
import io.github.heliokii.campustrackr.ui.signature.FloorPicker
import io.github.heliokii.campustrackr.ui.signature.Stamp
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

private data class MapLook(
    val ground: String,
    val site: String,
    val edge: String,
    val road: String,
) {
    val styleJson: String
        get() = buildJsonObject {
            put("version", 8)
            put("sources", buildJsonObject {})
            put("layers", buildJsonArray {
                add(buildJsonObject {
                    put("id", "ground")
                    put("type", "background")
                    put("paint", buildJsonObject { put("background-color", ground) })
                })
            })
        }.toString()

    companion object {
        fun of(c: AppColors): MapLook = MapLook(
            ground = CampusMapData.hex(if (c.isDark) c.page else CampusMapData.MapGround),
            site = CampusMapData.hex(if (c.isDark) c.tint else c.page),
            edge = CampusMapData.hex(c.ink),
            road = CampusMapData.hex(if (c.isDark) c.line else CampusMapData.MapRoad),
        )
    }
}

/** `/map` (proposed): the 3D campus with every floor as a slab, and the building list for everyone. */
@Composable
fun MapScreen(
    container: AppContainer,
    active: Boolean = true,
    pick: Boolean = false,
    onPicked: ((PickedPlace) -> Unit)? = null,
    onCancelPick: (() -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    onViewItems: (buildingId: String, floor: Int?) -> Unit = { _, _ -> },
    onReportHere: (buildingId: String, floor: Int?) -> Unit = { _, _ -> },
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val look = remember(c) { MapLook.of(c) }

    var campus by remember { mutableStateOf<CampusMapData.Campus?>(null) }
    var counts by remember { mutableStateOf<Map<String, Map<Int, Int>>>(emptyMap()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var selectedFloor by remember { mutableStateOf<Int?>(null) }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var mapStyle by remember { mutableStateOf<Style?>(null) }
    var mapRendered by remember { mutableStateOf(false) }
    var cameraInitialized by remember { mutableStateOf(false) }
    val mapBg = if (c.isDark) c.page else CampusMapData.MapGround

    LaunchedEffect(Unit) {
        runCatching { CampusMapData.loadCampus(context) }.onSuccess { campus = it }
        runCatching { container.items.listItems() }.onSuccess { items ->
            counts = CampusMapData.openCounts(items)
        }
    }

    LaunchedEffect(active) {
        if (active) {
            runCatching { container.items.listItems() }.onSuccess { items ->
                counts = CampusMapData.openCounts(items)
            }
        }
    }

    fun redrawSlabs(style: Style? = mapStyle, camp: CampusMapData.Campus? = campus) {
        if (style == null || camp == null) return
        val src = style.getSourceAs<GeoJsonSource>("floors") ?: return
        src.setGeoJson(
            CampusMapData.floorSlabsGeoJson(
                campus = camp,
                selected = selectedId,
                floor = selectedFloor,
                counts = counts,
            )
        )
    }

    LaunchedEffect(selectedId, selectedFloor, counts, mapStyle, campus) {
        redrawSlabs()
    }

    fun selectBuilding(id: String?, floor: Int? = null, fly: Boolean = false) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedId = id
        selectedFloor = floor
        val map = mapLibreMap
        val center = id?.let { campus?.center(it) }
        if (fly && map != null && center != null) {
            val update = CameraUpdateFactory.newLatLngZoom(LatLng(center.lat, center.lng), 18.2)
            if (AppMotion.isReduced(context)) {
                map.moveCamera(update)
            } else {
                map.animateCamera(update, 900)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
    if (header != null) {
        // The space is kept while the tab is hidden, so the warm map never resizes.
        Box(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars).height(64.dp)) {
            if (active) header()
        }
    }
    // The picker has no header, so its controls clear the status bar themselves.
    val topInset = if (header == null) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(mapBg),
    ) {
        val screenHeightDp = maxHeight
        var creditBottom by remember { mutableStateOf(0.dp) }
        var sheetFraction by remember { mutableFloatStateOf(0.42f) }
        val animatedHeight by animateDpAsState(
            targetValue = screenHeightDp * sheetFraction,
            animationSpec = tween(durationMillis = AppMotion.duration(AppMotion.QuickMs), easing = AppMotion.HouseEasing),
            label = "mapSheetHeight",
        )

        val activeCampus = campus
        // MapLibre is native: previews and JVM tests (inspection mode) get everything but the map itself.
        if (activeCampus != null && !LocalInspectionMode.current) {
            val mapBgArgb = mapBg.toArgb()
            val mapView = remember {
                MapLibre.getInstance(context)
                val options = MapLibreMapOptions.createFromAttributes(context)
                    .textureMode(true)
                    .foregroundLoadColor(mapBgArgb)
                MapView(context, options).apply {
                    setBackgroundColor(mapBgArgb)
                    onCreate(null)
                }
            }

            // Re-apply MapLibre style in place whenever theme changes without tearing down MapView or resetting camera.
            LaunchedEffect(mapLibreMap, look, activeCampus) {
                val map = mapLibreMap ?: return@LaunchedEffect
                mapStyle = null
                map.setStyle(Style.Builder().fromJson(look.styleJson)) { style ->
                    style.addSource(GeoJsonSource("campus", activeCampus.outline.toString()))
                    style.addSource(GeoJsonSource("roads", activeCampus.roads.toString()))
                    style.addSource(
                        GeoJsonSource(
                            "floors",
                            CampusMapData.floorSlabsGeoJson(activeCampus, selectedId, selectedFloor, counts),
                        )
                    )
                    style.addLayer(
                        FillLayer("campus-fill", "campus").apply {
                            setProperties(
                                PropertyFactory.fillColor(look.site),
                                PropertyFactory.fillOpacity(0.9f),
                            )
                        }
                    )
                    style.addLayer(
                        LineLayer("campus-line", "campus").apply {
                            setProperties(
                                PropertyFactory.lineColor(look.edge),
                                PropertyFactory.lineWidth(1.5f),
                                PropertyFactory.lineDasharray(arrayOf(3f, 2f)),
                            )
                        }
                    )
                    style.addLayer(
                        LineLayer("roads", "roads").apply {
                            setProperties(
                                PropertyFactory.lineColor(look.road),
                                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                                PropertyFactory.lineWidth(
                                    Expression.interpolate(
                                        Expression.linear(),
                                        Expression.zoom(),
                                        Expression.stop(16, 2f),
                                        Expression.stop(19, 9f),
                                    )
                                ),
                            )
                        }
                    )
                    style.addLayer(
                        FillExtrusionLayer("floors", "floors").apply {
                            setProperties(
                                PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("color"))),
                                PropertyFactory.fillExtrusionBase(Expression.get("base")),
                                PropertyFactory.fillExtrusionHeight(Expression.get("top")),
                                PropertyFactory.fillExtrusionOpacity(0.96f),
                            )
                        }
                    )

                    if (!cameraInitialized) {
                        val b = activeCampus.bounds
                        val padH = with(density) { 24.dp.roundToPx() }
                        val padTop = with(density) { 72.dp.roundToPx() }
                        val padBottom = with(density) { (screenHeightDp * 0.42f).roundToPx() }
                        val latLngBounds = LatLngBounds.Builder()
                            .include(LatLng(b.sw.lat, b.sw.lng))
                            .include(LatLng(b.ne.lat, b.ne.lng))
                            .build()
                        map.moveCamera(CameraUpdateFactory.newLatLngBounds(latLngBounds, padH, padTop, padH, padBottom))
                        cameraInitialized = true
                    }
                    mapStyle = style
                }
            }

            DisposableEffect(lifecycleOwner, mapView) {
                val frameListener = MapView.OnDidFinishRenderingFrameListener { _, _, _ ->
                    if (mapStyle != null && !mapRendered) {
                        mapRendered = true
                    }
                }
                mapView.addOnDidFinishRenderingFrameListener(frameListener)
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> mapView.onStart()
                        Lifecycle.Event.ON_RESUME -> mapView.onResume()
                        Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                        Lifecycle.Event.ON_STOP -> mapView.onStop()
                        Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    mapView.removeOnDidFinishRenderingFrameListener(frameListener)
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    mapView.onDestroy()
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics { },
            ) {
                AndroidView(
                    factory = {
                        mapView.getMapAsync { map ->
                            map.uiSettings.isAttributionEnabled = false
                            map.uiSettings.isCompassEnabled = false
                            val b = activeCampus.bounds
                            val midLat = (b.sw.lat + b.ne.lat) / 2.0
                            val midLng = (b.sw.lng + b.ne.lng) / 2.0
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(midLat, midLng))
                                .zoom(16.8)
                                .tilt(55.0)
                                .bearing(-30.0)
                                .build()

                            map.addOnMapClickListener { latLng ->
                                val screenPt = map.projection.toScreenLocation(latLng)
                                val hits = map.queryRenderedFeatures(screenPt, "floors")
                                if (hits.isEmpty()) {
                                    selectBuilding(null)
                                } else {
                                    val props = hits.first().properties()
                                    val bid = props?.get("bid")?.asString
                                    val fl = props?.get("floor")?.asInt
                                    if (bid != null) selectBuilding(bid, floor = fl)
                                }
                                true
                            }
                            mapLibreMap = map
                        }
                        mapView
                    },
                    update = { view ->
                        view.setBackgroundColor(mapBgArgb)
                        val want = if (active) android.view.View.VISIBLE else android.view.View.INVISIBLE
                        if (view.visibility != want) view.visibility = want
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (active) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !mapRendered,
                        exit = fadeOut(tween(durationMillis = AppMotion.duration(AppMotion.QuickMs))),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(mapBg),
                        )
                    }
                }
            }
        }

        // Draggable sheet & map controls only exist in UI/semantics tree while active
        val listState = rememberLazyListState()
        LaunchedEffect(selectedId) {
            listState.scrollToItem(0)
        }

        if (active) {
            // OpenStreetMap attribution pill (always visible)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .onGloballyPositioned { creditBottom = with(density) { it.boundsInParent().bottom.toDp() } }
                    .then(topInset)
                    .padding(top = 8.dp, end = 12.dp, start = if (pick) 64.dp else 12.dp)
                    .background(c.page, RoundedCornerShape(AppRadius.sm))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "© OpenStreetMap contributors (ODbL)",
                    style = AppType.bodySm.copy(fontSize = 12.sp, color = c.muted),
                )
            }

            if (pick && onCancelPick != null) {
                IconButton(
                    onClick = onCancelPick,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .then(topInset)
                        .padding(top = 4.dp, start = 8.dp)
                        .size(48.dp)
                        .clip(RoundedCornerShape(AppRadius.md))
                        .background(c.page)
                        .border(1.5.dp, c.ink, RoundedCornerShape(AppRadius.md)),
                ) {
                    Icon(
                        painter = painterResource(LucideR.drawable.lucide_ic_arrow_left),
                        contentDescription = "Back",
                        tint = c.ink,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            val sheetShape = RoundedCornerShape(topStart = AppRadius.xxl, topEnd = AppRadius.xxl)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(minOf(animatedHeight, screenHeightDp - creditBottom - 8.dp)) // never over the credit
                    .testTag("map-sheet")
                    .clip(sheetShape)
                    .background(c.page)
                    .topRoundedBorder(color = c.ink, width = 1.5.dp, radius = AppRadius.xxl)
                    .let { if (pick) it.windowInsetsPadding(WindowInsets.navigationBars) else it },
            ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map-sheet-handle")
                    .pointerInput(screenHeightDp) {
                        val maxPx = with(density) { screenHeightDp.toPx() }
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                val delta = -dragAmount / maxPx
                                sheetFraction = (sheetFraction + delta).coerceIn(0.16f, 0.92f)
                            },
                            onDragEnd = {
                                sheetFraction = when {
                                    sheetFraction < 0.28f -> 0.16f
                                    sheetFraction < 0.68f -> 0.42f
                                    else -> 0.92f
                                }
                            },
                        )
                    }
                    .padding(top = 10.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .background(c.muted, RoundedCornerShape(2.dp)),
                )
            }

            val selectedBuilding = Places.buildingById(selectedId)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = Gutter, end = Gutter, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (selectedBuilding == null) {
                    item(key = "list_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Stamp("${Places.buildings.size} buildings · BatStateU Alangilan", color = c.muted)
                            Text(
                                text = if (pick) "Where was it?" else "Campus map",
                                style = AppType.pageTitle.copy(color = c.ink),
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                text = if (pick) "Pick the building, then the floor." else "Pick a building to see its floors and what was found there.",
                                style = AppType.bodyUi.copy(color = c.text),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                    items(Places.buildings, key = { it.id }) { b ->
                        BuildingRow(
                            building = b,
                            open = CampusMapData.totalOf(counts[b.id]),
                            current = b.id == selectedId,
                            onTap = { selectBuilding(b.id, fly = true) },
                        )
                    }
                } else {
                    item(key = "detail_${selectedBuilding.id}") {
                        BuildingDetail(
                            building = selectedBuilding,
                            floors = counts[selectedBuilding.id] ?: emptyMap(),
                            selectedFloor = selectedFloor,
                            pick = pick,
                            onBackToAll = { selectBuilding(null) },
                            onSelectFloor = { f -> selectBuilding(selectedBuilding.id, floor = f) },
                            onViewItems = { onViewItems(selectedBuilding.id, selectedFloor) },
                            onReportHere = { floor -> onReportHere(selectedBuilding.id, floor) },
                        )
                    }
                }
            }
            // Pinned under the list, so a long floor list never pushes it out of view.
            if (pick && selectedBuilding != null) {
                val floor = placeFloor(selectedBuilding, selectedFloor)
                Column(
                    modifier = Modifier.padding(horizontal = Gutter, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PrimaryButton(
                        label = "Use this place",
                        onPressed = if (floor == null) null else {
                            { onPicked?.invoke(PickedPlace(selectedBuilding.id, floor)) }
                        },
                    )
                    if (floor == null) {
                        Text("Pick a floor first.", style = AppType.bodySm.copy(color = c.muted))
                    }
                }
            }
            }
        }
    }
    }
}

private fun placeFloor(building: Building, selected: Int?): Int? = if (building.levels == 1) 1 else selected

@Composable
fun MapPickerDialog(
    container: AppContainer,
    onPicked: (PickedPlace) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        MapScreen(
            container = container,
            pick = true,
            onPicked = onPicked,
            onCancelPick = onDismiss,
        )
    }
}

@Composable
private fun BuildingDetail(
    building: Building,
    floors: Map<Int, Int>,
    selectedFloor: Int?,
    pick: Boolean,
    onBackToAll: () -> Unit,
    onSelectFloor: (Int?) -> Unit,
    onViewItems: () -> Unit,
    onReportHere: (Int?) -> Unit,
) {
    val c = LocalAppColors.current
    val total = CampusMapData.totalOf(floors)
    val onFloor = if (selectedFloor == null) 0 else floors[selectedFloor] ?: 0
    fun reportsLabel(n: Int) = if (n == 1) "1 open report" else "$n open reports"
    val countCopy = if (selectedFloor != null && building.levels > 1) {
        if (onFloor == 0) "Nothing found on the ${Format.ordinal(selectedFloor)} floor yet."
        else "${reportsLabel(onFloor)} on the ${Format.ordinal(selectedFloor)} floor."
    } else {
        if (total == 0) "No open reports in this building yet."
        else "${reportsLabel(total)} in this building."
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        InkTextButton(onPressed = onBackToAll) {
            Icon(
                painter = painterResource(LucideR.drawable.lucide_ic_chevron_left),
                contentDescription = null,
                tint = c.ink,
                modifier = Modifier.size(18.dp),
            )
            Text("All buildings")
        }
        Stamp(
            text = building.abbr.ifEmpty { if (building.named) "Building" else "Name not confirmed yet" },
            color = c.accentInk,
        )
        Text(
            text = building.name,
            style = AppType.pageTitle.copy(color = c.ink),
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = when {
                building.levels == 1 -> "One floor."
                selectedFloor == null -> "${building.levels} floors. Pick one to see it from above."
                else -> "${Format.ordinal(selectedFloor)} floor of ${building.levels}."
            },
            style = AppType.bodyUi.copy(color = c.text),
        )
        Text(
            text = countCopy,
            style = AppType.bodyUiStrong.copy(color = c.ink),
        )
        if (building.levels > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            FloorPicker(
                levels = building.levels,
                value = selectedFloor,
                counts = floors,
                label = "Floor in ${building.name}",
                allowAll = !pick,
                onChanged = onSelectFloor,
            )
        }
        if (!pick) {
            Spacer(modifier = Modifier.height(12.dp))
            PrimaryButton(label = "View items here", onPressed = onViewItems)
            Spacer(modifier = Modifier.height(4.dp))
            SecondaryButton(onPressed = { onReportHere(placeFloor(building, selectedFloor)) }) {
                Text("Report here")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Building data © OpenStreetMap contributors (ODbL). Heights are approximate.",
            style = AppType.bodySm.copy(color = c.muted),
        )
    }
}

@Composable
private fun BuildingRow(
    building: Building,
    open: Int,
    current: Boolean,
    onTap: () -> Unit,
) {
    val c = LocalAppColors.current
    val floorsText = if (building.levels == 1) "1 floor" else "${building.levels} floors"
    val reportsText = when (open) {
        0 -> "no open reports"
        1 -> "1 open report"
        else -> "$open open reports"
    }
    val shape = RoundedCornerShape(AppRadius.md)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(shape)
            .background(if (current) c.tint else c.page)
            .drawBehind {
                if (current) {
                    drawLine(
                        color = c.accent,
                        start = Offset(0f, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = 3.dp.toPx(),
                    )
                }
            }
            .clickable(role = Role.Button, onClick = onTap)
            .semantics {
                contentDescription = "${building.label}. $floorsText, $reportsText"
                selected = current
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics { },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(building.name, style = AppType.bodyUiStrong.copy(color = c.ink))
            Text(
                text = building.abbr.ifEmpty { if (building.named) floorsText else "Name not confirmed yet" },
                style = AppType.bodySm.copy(color = c.muted),
            )
        }
        Column(
            modifier = Modifier.clearAndSetSemantics { },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            repeat(building.levels) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(4.dp)
                        .border(1.dp, c.ink, RoundedCornerShape(1.dp)),
                )
            }
        }
        Box(
            modifier = Modifier
                .width(40.dp)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Stamp(open.toString().padStart(2, '0'), color = if (open == 0) c.muted else c.ink)
        }
    }
}

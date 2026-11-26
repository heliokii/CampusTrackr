package io.github.heliokii.campustrackr

import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.heliokii.campustrackr.data.AuthValidation
import io.github.heliokii.campustrackr.data.CampusMapData
import io.github.heliokii.campustrackr.navigation.AppRoute
import io.github.heliokii.campustrackr.navigation.TOP_TABS
import io.github.heliokii.campustrackr.navigation.reportPath
import io.github.heliokii.campustrackr.navigation.routeFromPath
import io.github.heliokii.campustrackr.theme.AppMotion
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.CampusTrackrTheme
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.AccountButton
import io.github.heliokii.campustrackr.ui.common.AppHeader
import io.github.heliokii.campustrackr.ui.common.BottomBar
import io.github.heliokii.campustrackr.ui.common.NotificationBell
import io.github.heliokii.campustrackr.ui.screens.AccountScreen
import io.github.heliokii.campustrackr.ui.screens.AuthScreen
import io.github.heliokii.campustrackr.ui.screens.BrowseScreen
import io.github.heliokii.campustrackr.ui.screens.ChatScreen
import io.github.heliokii.campustrackr.ui.screens.ClaimSheet
import io.github.heliokii.campustrackr.ui.screens.DashboardScreen
import io.github.heliokii.campustrackr.ui.screens.DeskScreen
import io.github.heliokii.campustrackr.ui.screens.ForgotPasswordScreen
import io.github.heliokii.campustrackr.ui.screens.HomeScreen
import io.github.heliokii.campustrackr.ui.screens.ItemScreen
import io.github.heliokii.campustrackr.ui.screens.MapPickerDialog
import io.github.heliokii.campustrackr.ui.screens.MapScreen
import io.github.heliokii.campustrackr.ui.screens.NotFoundScreen
import io.github.heliokii.campustrackr.ui.screens.ReplaceReportSheet
import io.github.heliokii.campustrackr.ui.screens.ReportScreen
import io.github.heliokii.campustrackr.ui.screens.ReportWizardViewModel
import io.github.heliokii.campustrackr.ui.screens.ThreadScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private fun tabIndexOf(route: AppRoute): Int = when (route) {
    is AppRoute.Browse -> 0
    is AppRoute.Map -> 1
    is AppRoute.Report -> 2
    is AppRoute.Dashboard -> 3
    is AppRoute.Chat -> 4
    else -> -1
}

/** Keeps a Compose tab alive in composition while skipping draw/touch/semantics when inactive. */
@Composable
private fun TabSlot(
    active: Boolean,
    content: @Composable () -> Unit,
) {
    val c = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (active) 1f else 0f)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    if (active) placeable.place(0, 0)
                }
            }
            .background(c.page),
    ) {
        content()
    }
}

/** A toast's one button, edged for the inverse fill. */
@Composable
private fun ToastAction(label: String, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val shape = RoundedCornerShape(AppRadius.md)
    Box(
        modifier = Modifier
            .padding(vertical = 4.dp)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .border(1.5.dp, c.inverseText, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = AppType.button.copy(color = c.inverseText))
    }
}

@Composable
fun CampusTrackrApp(
    container: AppContainer,
    initialRoute: AppRoute,
) {
    val context = LocalContext.current
    val themeMode by container.settings.themeMode.collectAsState()
    val signedIn by container.auth.signedIn.collectAsState()
    val offline by container.connectivity.offline.collectAsState()
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    fun toast(msg: String, undo: (() -> Unit)? = null) {
        scope.launch {
            snackbarHost.currentSnackbarData?.dismiss()
            val result = snackbarHost.showSnackbar(msg, undo?.let { "Undo" }, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }

    suspend fun sendWaiting() {
        if (container.connectivity.offline.value) {
            container.report.refreshQueuedCount()
            return
        }
        val n = container.report.sendQueued()
        if (n == 0) return
        runCatching { container.items.listItems(refresh = true) }
        toast(if (n == 1) "Your saved report was sent." else "$n saved reports were sent.")
    }

    LaunchedEffect(offline, signedIn) {
        sendWaiting()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && container.connectivity.offline.value) {
                scope.launch { runCatching { container.items.listItems(refresh = true) } }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    CampusTrackrTheme(themeSetting = themeMode) {
        val c = LocalAppColors.current
        val nav = rememberNavController()
        val reportVm: ReportWizardViewModel = viewModel()
        val backEntry by nav.currentBackStackEntryAsState()
        val destination = backEntry?.destination

        val initialTab = tabIndexOf(initialRoute).let { if (it >= 0) it else 0 }
        var currentTab by rememberSaveable { mutableIntStateOf(initialTab) }
        var visitedTabs by remember { mutableStateOf(setOf(0, currentTab)) }
        var mapWarmed by remember { mutableStateOf(currentTab == 1) }
        // The tab the Report tab was opened from, where Back goes after it.
        var reportOrigin by rememberSaveable { mutableIntStateOf(0) }

        var browseBuilding by rememberSaveable { mutableStateOf((initialRoute as? AppRoute.Browse)?.building) }
        var browseFloor by rememberSaveable { mutableStateOf((initialRoute as? AppRoute.Browse)?.floor) }
        var browsePrefillNonce by rememberSaveable { mutableIntStateOf(0) }
        var browseShowFound by rememberSaveable { mutableStateOf(false) }
        var activityShowResponses by rememberSaveable { mutableStateOf(false) }

        // A report shortcut waiting for Replace or Keep.
        var replaceAsk by remember { mutableStateOf<AppRoute.Report?>(null) }

        // Parse campus GeoJSON off main thread, then attach hidden MapView after first frame so Map tab opens instantaneously.
        LaunchedEffect(Unit) {
            withFrameNanos { }
            withContext(Dispatchers.IO) {
                runCatching { CampusMapData.loadCampus(context) }
            }
            mapWarmed = true
        }

        // Drop private tab state when signing out.
        LaunchedEffect(signedIn) {
            if (!signedIn) {
                visitedTabs = visitedTabs - setOf(2, 3, 4)
                if (currentTab in 2..4) currentTab = 0
                reportOrigin = 0
                reportVm.reset()
            }
        }

        val onTabsScreen = destination?.hasRoute<AppRoute.Tabs>() == true

        // The bell sits in the tab headers: look again whenever one comes into view.
        LifecycleResumeEffect(onTabsScreen, currentTab) {
            if (signedIn && onTabsScreen) scope.launch { container.notifications.load() }
            onPauseOrDispose { }
        }

        // Leaving a tab (or covering the tabs) closes its keyboard; hidden tabs stay composed and would keep focus.
        val focus = LocalFocusManager.current
        LaunchedEffect(currentTab, onTabsScreen) { focus.clearFocus() }

        fun selectTab(index: Int) {
            if (index == 2 && currentTab != 2) reportOrigin = currentTab
            visitedTabs = visitedTabs + index
            currentTab = index
        }

        fun showTab(index: Int) {
            selectTab(index)
            if (index == 1) mapWarmed = true
            if (destination?.hasRoute<AppRoute.Tabs>() != true) {
                nav.navigate(AppRoute.Tabs) {
                    popUpTo(nav.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }

        fun goToTab(index: Int) {
            val tab = TOP_TABS[index]
            if (tab.needsAccount && !signedIn) {
                nav.navigate(AppRoute.Auth(next = tab.path))
                return
            }
            showTab(index)
        }

        fun goHome() {
            showTab(0)
        }

        // For claims on my reports: Activity on Responses, whatever sub-tab was picked before.
        fun openResponses() {
            activityShowResponses = true
            goToTab(3)
        }

        fun openHome() {
            nav.navigate(AppRoute.Home) { launchSingleTop = true }
        }

        // On the container's scope, so the write outlives the screen that is being left.
        fun markHomeSeen() {
            container.scope.launch { container.settings.markHomeSeen() }
        }

        // A shortcut with a type, or one tapped over a screen, opens on top of it, so Back returns there.
        fun showReport(report: AppRoute.Report) {
            if (report.type == null && nav.currentDestination?.hasRoute<AppRoute.Tabs>() == true) {
                showTab(2)
            } else {
                nav.navigate(report)
            }
        }

        fun openReport(lost: Boolean? = null, name: String = "", building: String? = null, floor: Int? = null) {
            if (!signedIn) {
                val target = reportPath(lost = lost, name = name, building = building, floor = floor)
                nav.navigate(AppRoute.Auth(next = target))
                return
            }
            val report = AppRoute.Report(
                type = lost?.let { if (it) "lost" else "found" },
                name = name,
                building = building,
                floor = floor?.toString(),
            )
            if (reportVm.start(report)) showReport(report) else replaceAsk = report
        }

        fun openRoute(route: AppRoute, clearStack: Boolean = false) {
            val tabIdx = tabIndexOf(route)
            if (tabIdx >= 0) {
                when (route) {
                    is AppRoute.Browse -> {
                        browseBuilding = route.building
                        browseFloor = route.floor
                        browsePrefillNonce++
                    }
                    is AppRoute.Report -> reportVm.start(route)
                    else -> Unit
                }
                showTab(tabIdx)
                return
            }
            nav.navigate(route) {
                if (clearStack) popUpTo<AppRoute.Auth> { inclusive = true }
                launchSingleTop = true
            }
        }

        // Redirect signed-in users off /auth to ?next= (mirrors GoRouter redirect)
        LaunchedEffect(signedIn, backEntry) {
            if (signedIn && destination?.hasRoute<AppRoute.Auth>() == true) {
                // Sign-in opened over Home is "I found something", which has now led somewhere.
                if (nav.previousBackStackEntry?.destination?.hasRoute<AppRoute.Home>() == true) markHomeSeen()
                val next = backEntry?.toRoute<AppRoute.Auth>()?.next
                val target = routeFromPath(AuthValidation.safeNext(next))
                val tabIdx = tabIndexOf(target)
                val under = nav.previousBackStackEntry?.destination
                if (target is AppRoute.Report && under != null &&
                    (target.type != null || !under.hasRoute<AppRoute.Tabs>())
                ) {
                    reportVm.start(target)
                    nav.navigate(target) { popUpTo<AppRoute.Auth> { inclusive = true } }
                } else if (tabIdx >= 0) {
                    if (target is AppRoute.Browse) {
                        browseBuilding = target.building
                        browseFloor = target.floor
                        browsePrefillNonce++
                    } else if (target is AppRoute.Report) {
                        reportVm.start(target)
                    }
                    selectTab(tabIdx)
                    nav.navigate(AppRoute.Tabs) {
                        popUpTo<AppRoute.Auth> { inclusive = true }
                        launchSingleTop = true
                    }
                } else {
                    openRoute(target, clearStack = true)
                }
            }
        }

        // Registered before TabsShell so ReportScreen's inner BackHandler wins on steps 2..4.
        BackHandler(enabled = onTabsScreen && currentTab != 0 && !(currentTab == 2 && reportVm.step > 1)) {
            currentTab = if (currentTab == 2) reportOrigin else 0
        }

        val startDest: AppRoute = if (tabIndexOf(initialRoute) >= 0) AppRoute.Tabs else initialRoute

        replaceAsk?.let { report ->
            ReplaceReportSheet(
                onReplace = {
                    replaceAsk = null
                    reportVm.start(report, replace = true)
                    showReport(report)
                },
                onKeep = {
                    replaceAsk = null
                    showReport(report)
                },
                onDismiss = { replaceAsk = null },
            )
        }

        @Composable
        fun ReportForm(
            active: Boolean,
            onFiled: (String) -> Unit,
            onLeave: (() -> Unit)? = null,
            entryStep: Int = 1,
        ) {
            var pickingMap by remember { mutableStateOf(false) }
            ReportScreen(
                vm = reportVm,
                container = container,
                onOpenItem = onFiled,
                onOpenAuth = { nav.navigate(AppRoute.Auth()) },
                onOpenAccount = { nav.navigate(AppRoute.Account) },
                onPickOnMap = { pickingMap = true },
                onHome = ::openHome,
                onToast = ::toast,
                active = active,
                onLeave = onLeave,
                entryStep = entryStep,
            )
            if (pickingMap) {
                MapPickerDialog(
                    container = container,
                    onPicked = { place ->
                        reportVm.applyPickedPlace(place)
                        pickingMap = false
                    },
                    onDismiss = { pickingMap = false },
                )
            }
        }

        Scaffold(
            containerColor = c.page,
            snackbarHost = {
                SnackbarHost(snackbarHost) { data ->
                    Snackbar(
                        containerColor = c.inverse,
                        contentColor = c.inverseText,
                        shape = RoundedCornerShape(AppRadius.lg),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        action = data.visuals.actionLabel?.let { label -> { ToastAction(label, data::performAction) } },
                    ) {
                        Text(data.visuals.message, style = AppType.bodyUi.copy(color = c.inverseText))
                    }
                }
            },
            bottomBar = {
                if (onTabsScreen) {
                    BottomBar(
                        index = currentTab,
                        onTap = ::goToTab,
                    )
                }
            },
        ) { inner ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = inner.calculateBottomPadding()),
            ) {
                // Persistent IndexedStack-like shell for bottom tabs: keeps Browse scroll, Report draft, and MapLibre GL alive.
                val swallowWhenCovered = if (onTabsScreen) {
                    Modifier
                } else {
                    Modifier
                        .semantics { invisibleToUser() }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                }
                            }
                        }
                }
                Box(modifier = Modifier.fillMaxSize().then(swallowWhenCovered)) {
                    TabSlot(active = currentTab == 0) {
                        BrowseScreen(
                            container = container,
                            initialBuilding = browseBuilding,
                            initialFloor = browseFloor,
                            prefillNonce = browsePrefillNonce,
                            onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                            onOpenReport = { lost, name -> openReport(lost = lost, name = name) },
                            onOpenAuth = { nav.navigate(AppRoute.Auth()) },
                            onOpenAccount = { nav.navigate(AppRoute.Account) },
                            onOpenDashboard = ::openResponses,
                            onHome = ::openHome,
                            showFound = browseShowFound,
                            onShowedFound = { browseShowFound = false },
                            visible = onTabsScreen && currentTab == 0,
                        )
                    }

                    if (mapWarmed || currentTab == 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (currentTab == 1) 1f else -1f),
                        ) {
                            MapScreen(
                                container = container,
                                active = currentTab == 1,
                                header = {
                                    AppHeader(onHome = ::openHome, underBar = true) {
                                        if (signedIn) {
                                            NotificationBell(
                                                controller = container.notifications,
                                                onOpenDashboard = ::openResponses,
                                                onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                                            )
                                        }
                                        AccountButton(
                                            signedIn = signedIn,
                                            onSignIn = { nav.navigate(AppRoute.Auth()) },
                                            onAccount = { nav.navigate(AppRoute.Account) },
                                        )
                                    }
                                },
                                onViewItems = { buildingId, floor ->
                                    browseBuilding = buildingId
                                    browseFloor = floor?.toString()
                                    browsePrefillNonce++
                                    showTab(0)
                                },
                                onReportHere = { buildingId, floor ->
                                    openReport(building = buildingId, floor = floor)
                                },
                            )
                        }
                    }

                    if (signedIn && (2 in visitedTabs || currentTab == 2)) {
                        TabSlot(active = currentTab == 2) {
                            ReportForm(
                                active = onTabsScreen && currentTab == 2,
                                // The filed report opens over the tab the student came from; Back goes there.
                                onFiled = { itemId ->
                                    if (currentTab == 2) currentTab = reportOrigin
                                    nav.navigate(AppRoute.ItemDetail(itemId))
                                },
                            )
                        }
                    }

                    if (signedIn && (3 in visitedTabs || currentTab == 3)) {
                        TabSlot(active = currentTab == 3) {
                            DashboardScreen(
                                container = container,
                                onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                                onOpenChat = { claimId -> nav.navigate(AppRoute.ChatThread(claimId)) },
                                onOpenBrowse = { goToTab(0) },
                                onOpenReport = { openReport() },
                                onOpenAuth = { nav.navigate(AppRoute.Auth()) },
                                onOpenAccount = { nav.navigate(AppRoute.Account) },
                                onHome = ::openHome,
                                onToast = ::toast,
                                showResponses = activityShowResponses,
                                onShowedResponses = { activityShowResponses = false },
                                visible = onTabsScreen && currentTab == 3,
                            )
                        }
                    }

                    if (signedIn && (4 in visitedTabs || currentTab == 4)) {
                        TabSlot(active = currentTab == 4) {
                            ChatScreen(
                                container = container,
                                onOpenThread = { claimId -> nav.navigate(AppRoute.ChatThread(claimId)) },
                                onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                                onOpenDashboard = ::openResponses,
                                onOpenAuth = { nav.navigate(AppRoute.Auth()) },
                                onOpenAccount = { nav.navigate(AppRoute.Account) },
                                onHome = ::openHome,
                                onToast = ::toast,
                                visible = onTabsScreen && currentTab == 4,
                            )
                        }
                    }
                }

                val reducedMotion = AppMotion.isReduced(context)
                val smoothEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                val pushMs = 380
                val popMs = 340

                // Unified back navigation: native Android Back runs the exact same pop transition as in-app Back.
                BackHandler(enabled = nav.previousBackStackEntry != null) {
                    nav.popBackStack()
                }

                NavHost(
                    navController = nav,
                    startDestination = startDest,
                    enterTransition = {
                        if (reducedMotion || targetState.destination.hasRoute<AppRoute.Tabs>()) {
                            EnterTransition.None
                        } else {
                            fadeIn(tween(300, easing = LinearOutSlowInEasing)) +
                                slideInHorizontally(tween(pushMs, easing = smoothEase)) { (it * 0.28f).roundToInt() }
                        }
                    },
                    exitTransition = {
                        if (reducedMotion || initialState.destination.hasRoute<AppRoute.Tabs>()) {
                            ExitTransition.None
                        } else {
                            fadeOut(tween(260, easing = FastOutLinearInEasing)) +
                                slideOutHorizontally(tween(pushMs, easing = smoothEase)) { -(it * 0.10f).roundToInt() }
                        }
                    },
                    popEnterTransition = {
                        if (reducedMotion || targetState.destination.hasRoute<AppRoute.Tabs>()) {
                            EnterTransition.None
                        } else {
                            fadeIn(tween(280, easing = LinearOutSlowInEasing)) +
                                slideInHorizontally(tween(popMs, easing = smoothEase)) { -(it * 0.10f).roundToInt() }
                        }
                    },
                    popExitTransition = {
                        if (reducedMotion || initialState.destination.hasRoute<AppRoute.Tabs>()) {
                            ExitTransition.None
                        } else {
                            fadeOut(tween(260, easing = FastOutLinearInEasing)) +
                                slideOutHorizontally(tween(popMs, easing = smoothEase)) { (it * 0.28f).roundToInt() }
                        }
                    },
                ) {
                    composable<AppRoute.Tabs> { }
                    composable<AppRoute.ItemDetail> { entry ->
                        val args = entry.toRoute<AppRoute.ItemDetail>()
                        ItemScreen(
                            id = args.id,
                            container = container,
                            canPop = nav.previousBackStackEntry != null,
                            onPop = { nav.popBackStack() },
                            onHome = ::goHome,
                            onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                            onOpenReport = { lost, name -> openReport(lost = lost, name = name) },
                            onOpenAuth = { next -> nav.navigate(AppRoute.Auth(next = next)) },
                            onOpenDashboard = ::openResponses,
                            onOpenChat = { claimId -> nav.navigate(AppRoute.ChatThread(claimId)) },
                            onBackToBrowse = ::goHome,
                            onToast = ::toast,
                            claimSheetContent = { item, onDismiss ->
                                ClaimSheet(
                                    item = item,
                                    claims = container.claims,
                                    onDismiss = onDismiss,
                                    onToast = ::toast,
                                )
                            },
                        )
                    }
                    composable<AppRoute.ChatThread> { entry ->
                        val args = entry.toRoute<AppRoute.ChatThread>()
                        if (!signedIn) {
                            LaunchedEffect(Unit) {
                                nav.navigate(AppRoute.Auth(next = "/chat/${args.id}")) {
                                    popUpTo<AppRoute.ChatThread> { inclusive = true }
                                }
                            }
                        } else {
                            ThreadScreen(
                                claims = container.claims,
                                id = args.id,
                                source = container.chat,
                                changes = container.changes,
                                canPop = nav.previousBackStackEntry != null,
                                onPop = { nav.popBackStack() },
                                onBackToChats = { goToTab(4) },
                                onHome = ::goHome,
                                onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                                onToast = ::toast,
                            )
                        }
                    }
                    composable<AppRoute.Auth> {
                        AuthScreen(
                            auth = container.auth,
                            canPop = nav.previousBackStackEntry != null,
                            onPop = { nav.popBackStack() },
                            onHome = ::goHome,
                            onForgotPassword = { nav.navigate(AppRoute.ForgotPassword) },
                            onToast = ::toast,
                        )
                    }
                    composable<AppRoute.ForgotPassword> {
                        ForgotPasswordScreen(
                            auth = container.auth,
                            canPop = nav.previousBackStackEntry != null,
                            onPop = { nav.popBackStack() },
                            onHome = ::goHome,
                            onDone = ::goHome,
                            onToast = ::toast,
                        )
                    }
                    composable<AppRoute.Home> {
                        HomeScreen(
                            canPop = nav.previousBackStackEntry != null,
                            onPop = { nav.popBackStack() },
                            onLost = {
                                markHomeSeen()
                                browseShowFound = true
                                showTab(0)
                            },
                            onFound = {
                                // A guest has only left Home once past sign-in.
                                if (signedIn) markHomeSeen()
                                openReport(lost = false)
                            },
                        )
                    }
                    composable<AppRoute.Account> {
                        if (!signedIn) {
                            LaunchedEffect(Unit) {
                                // Signing out or deleting leaves for Browse first; don't pull the student to sign in.
                                if (nav.currentDestination?.hasRoute<AppRoute.Account>() != true) return@LaunchedEffect
                                nav.navigate(AppRoute.Auth(next = "/account")) {
                                    popUpTo<AppRoute.Account> { inclusive = true }
                                }
                            }
                        } else {
                            AccountScreen(
                                container = container,
                                canPop = nav.previousBackStackEntry != null,
                                onPop = { nav.popBackStack() },
                                onHome = ::goHome,
                                onOpenHomeScreen = ::openHome,
                                onOpenDesk = { nav.navigate(AppRoute.Desk) },
                                onSignedOut = ::goHome,
                                onDeleted = {
                                    goHome()
                                    // The app's scope: the Account screen's one ends as soon as it is left.
                                    scope.launch {
                                        if (container.auth.signedIn.value) container.auth.signOut()
                                        toast("Your account is deleted.")
                                    }
                                },
                                onToast = ::toast,
                            )
                        }
                    }
                    composable<AppRoute.Report> { entry ->
                        if (!signedIn) {
                            LaunchedEffect(Unit) {
                                nav.navigate(AppRoute.Auth(next = "/report")) {
                                    popUpTo<AppRoute.Report> { inclusive = true }
                                }
                            }
                        } else {
                            ReportForm(
                                active = true,
                                onFiled = { itemId ->
                                    nav.navigate(AppRoute.ItemDetail(itemId)) {
                                        popUpTo<AppRoute.Report> { inclusive = true }
                                    }
                                },
                                onLeave = {
                                    reportVm.abandon()
                                    nav.popBackStack()
                                },
                                // A shortcut with a type opens on step 2, so that is where it was entered.
                                entryStep = if (entry.toRoute<AppRoute.Report>().type != null) 2 else 1,
                            )
                        }
                    }
                    composable<AppRoute.Desk> {
                        if (!signedIn) {
                            LaunchedEffect(Unit) {
                                nav.navigate(AppRoute.Auth(next = "/desk")) {
                                    popUpTo<AppRoute.Desk> { inclusive = true }
                                }
                            }
                        } else {
                            DeskScreen(
                                container = container,
                                canPop = nav.previousBackStackEntry != null,
                                onPop = { nav.popBackStack() },
                                onHome = ::goHome,
                                onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                                onToast = ::toast,
                            )
                        }
                    }
                    composable<AppRoute.NotFound> {
                        NotFoundScreen(
                            canPop = nav.previousBackStackEntry != null,
                            onPop = { nav.popBackStack() },
                            onHome = ::goHome,
                            onBackToBrowse = ::goHome,
                        )
                    }
                }

                // Last, so nothing covers it: speaks status changes that arrive on their own, on any screen.
                // shortcut: the last news stays reachable by swiping; clear it after a delay if testers trip on it
                val news by container.notifications.announcement.collectAsState()
                Box(
                    Modifier.size(1.dp).semantics {
                        liveRegion = LiveRegionMode.Polite
                        if (news.isNotEmpty()) contentDescription = news
                    },
                )
            }
        }
    }
}

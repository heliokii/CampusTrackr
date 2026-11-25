package io.github.heliokii.campustrackr

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.heliokii.campustrackr.data.AuthValidation
import io.github.heliokii.campustrackr.navigation.AppRoute
import io.github.heliokii.campustrackr.navigation.TOP_TABS
import io.github.heliokii.campustrackr.navigation.reportPath
import io.github.heliokii.campustrackr.navigation.routeFromPath
import io.github.heliokii.campustrackr.theme.AppMotion
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.CampusTrackrTheme
import io.github.heliokii.campustrackr.theme.LocalAppColors
import kotlin.math.roundToInt
import io.github.heliokii.campustrackr.ui.common.BottomBar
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
import io.github.heliokii.campustrackr.ui.screens.ReportScreen
import io.github.heliokii.campustrackr.ui.screens.ReportWizardViewModel
import io.github.heliokii.campustrackr.ui.screens.ThreadScreen
import kotlinx.coroutines.launch

@Composable
fun CampusTrackrApp(
    container: AppContainer,
    initialRoute: AppRoute,
) {
    val themeMode by container.settings.themeMode.collectAsState()
    val signedIn by container.auth.signedIn.collectAsState()
    val offline by container.connectivity.offline.collectAsState()
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    fun toast(msg: String) {
        scope.launch {
            snackbarHost.currentSnackbarData?.dismiss()
            snackbarHost.showSnackbar(msg)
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

        val activeTabIndex = when {
            destination?.hasRoute<AppRoute.Browse>() == true -> 0
            destination?.hasRoute<AppRoute.Map>() == true -> 1
            destination?.hasRoute<AppRoute.Report>() == true -> 2
            destination?.hasRoute<AppRoute.Dashboard>() == true -> 3
            destination?.hasRoute<AppRoute.Chat>() == true -> 4
            else -> -1
        }

        // Redirect signed-in users off /auth to ?next= (mirrors GoRouter redirect)
        LaunchedEffect(signedIn, backEntry) {
            if (signedIn && destination?.hasRoute<AppRoute.Auth>() == true) {
                val next = backEntry?.toRoute<AppRoute.Auth>()?.next
                val target = routeFromPath(AuthValidation.safeNext(next))
                nav.navigate(target) {
                    popUpTo<AppRoute.Auth> { inclusive = true }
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
            nav.navigate(tab.route) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        fun goHome() {
            nav.navigate(AppRoute.Browse()) {
                popUpTo(nav.graph.findStartDestination().id) { inclusive = false }
                launchSingleTop = true
            }
        }

        fun openReport(lost: Boolean? = null, name: String = "", building: String? = null, floor: Int? = null) {
            if (!signedIn) {
                val target = reportPath(lost = lost, name = name, building = building, floor = floor)
                nav.navigate(AppRoute.Auth(next = target))
                return
            }
            nav.navigate(
                AppRoute.Report(
                    type = lost?.let { if (it) "lost" else "found" },
                    name = name.trim().ifEmpty { null },
                    building = building,
                    floor = floor?.toString(),
                )
            ) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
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
                    ) {
                        Text(data.visuals.message, style = AppType.bodyUi.copy(color = c.inverseText))
                    }
                }
            },
            bottomBar = {
                if (activeTabIndex >= 0) {
                    BottomBar(
                        index = activeTabIndex,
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
                val context = LocalContext.current
                val reducedMotion = AppMotion.isReduced(context)
                fun isTopTab(dest: NavDestination?): Boolean = dest != null && (
                    dest.hasRoute<AppRoute.Browse>() ||
                        dest.hasRoute<AppRoute.Map>() ||
                        dest.hasRoute<AppRoute.Report>() ||
                        dest.hasRoute<AppRoute.Dashboard>() ||
                        dest.hasRoute<AppRoute.Chat>()
                    )

                NavHost(
                    navController = nav,
                    startDestination = initialRoute,
                    enterTransition = {
                        if (reducedMotion || (isTopTab(initialState.destination) && isTopTab(targetState.destination))) {
                            EnterTransition.None
                        } else {
                            fadeIn(tween(AppMotion.OpenMs, easing = AppMotion.HouseEasing)) +
                                slideInHorizontally(tween(AppMotion.OpenMs, easing = AppMotion.HouseEasing)) { (it * 0.08f).roundToInt() }
                        }
                    },
                    exitTransition = {
                        if (reducedMotion || (isTopTab(initialState.destination) && isTopTab(targetState.destination))) {
                            ExitTransition.None
                        } else {
                            fadeOut(tween(AppMotion.QuickMs, easing = AppMotion.HouseEasing)) +
                                slideOutHorizontally(tween(AppMotion.OpenMs, easing = AppMotion.HouseEasing)) { -(it * 0.04f).roundToInt() }
                        }
                    },
                    popEnterTransition = {
                        if (reducedMotion || (isTopTab(initialState.destination) && isTopTab(targetState.destination))) {
                            EnterTransition.None
                        } else {
                            fadeIn(tween(AppMotion.OpenMs, easing = AppMotion.HouseEasing)) +
                                slideInHorizontally(tween(AppMotion.OpenMs, easing = AppMotion.HouseEasing)) { -(it * 0.04f).roundToInt() }
                        }
                    },
                    popExitTransition = {
                        if (reducedMotion || (isTopTab(initialState.destination) && isTopTab(targetState.destination))) {
                            ExitTransition.None
                        } else {
                            fadeOut(tween(AppMotion.QuickMs, easing = AppMotion.HouseEasing)) +
                                slideOutHorizontally(tween(AppMotion.OpenMs, easing = AppMotion.HouseEasing)) { (it * 0.08f).roundToInt() }
                        }
                    },
                ) {
                    composable<AppRoute.Browse> { entry ->
                        val args = entry.toRoute<AppRoute.Browse>()
                        BrowseScreen(
                            container = container,
                            initialBuilding = args.building,
                            initialFloor = args.floor,
                            onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                            onOpenReport = { lost, name -> openReport(lost = lost, name = name) },
                            onOpenAuth = { nav.navigate(AppRoute.Auth()) },
                            onOpenAccount = { nav.navigate(AppRoute.Account) },
                            onOpenDashboard = { goToTab(3) },
                            onHome = ::goHome,
                        )
                    }
                    composable<AppRoute.Map> {
                        MapScreen(
                            container = container,
                            onViewItems = { buildingId, floor ->
                                nav.navigate(AppRoute.Browse(building = buildingId, floor = floor?.toString())) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            onReportHere = { buildingId, floor ->
                                openReport(building = buildingId, floor = floor)
                            },
                        )
                    }
                    composable<AppRoute.Report> { entry ->
                        if (!signedIn) {
                            val args = entry.toRoute<AppRoute.Report>()
                            val next = reportPath(
                                lost = when (args.type) {
                                    "lost" -> true
                                    "found" -> false
                                    else -> null
                                },
                                name = args.name ?: "",
                                building = args.building,
                                floor = args.floor?.toIntOrNull(),
                            )
                            LaunchedEffect(Unit) {
                                nav.navigate(AppRoute.Auth(next = next)) {
                                    popUpTo<AppRoute.Report> { inclusive = true }
                                }
                            }
                        } else {
                            val args = entry.toRoute<AppRoute.Report>()
                            var pickingMap by remember { mutableStateOf(false) }
                            ReportScreen(
                                vm = reportVm,
                                container = container,
                                initialType = args.type,
                                initialName = args.name,
                                initialBuilding = args.building,
                                initialFloor = args.floor,
                                onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                                onOpenAuth = { nav.navigate(AppRoute.Auth()) },
                                onOpenAccount = { nav.navigate(AppRoute.Account) },
                                onPickOnMap = { pickingMap = true },
                                onHome = ::goHome,
                                onToast = ::toast,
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
                    }
                    composable<AppRoute.Dashboard> {
                        if (!signedIn) {
                            LaunchedEffect(Unit) {
                                nav.navigate(AppRoute.Auth(next = "/manage-dashboard")) {
                                    popUpTo<AppRoute.Dashboard> { inclusive = true }
                                }
                            }
                        } else {
                            DashboardScreen(
                                container = container,
                                onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                                onOpenChat = { claimId -> nav.navigate(AppRoute.ChatThread(claimId)) },
                                onOpenBrowse = { goToTab(0) },
                                onOpenReport = { openReport() },
                                onOpenAuth = { nav.navigate(AppRoute.Auth()) },
                                onOpenAccount = { nav.navigate(AppRoute.Account) },
                                onHome = ::goHome,
                                onToast = ::toast,
                            )
                        }
                    }
                    composable<AppRoute.Chat> {
                        if (!signedIn) {
                            LaunchedEffect(Unit) {
                                nav.navigate(AppRoute.Auth(next = "/chat")) {
                                    popUpTo<AppRoute.Chat> { inclusive = true }
                                }
                            }
                        } else {
                            ChatScreen(
                                container = container,
                                onOpenThread = { claimId -> nav.navigate(AppRoute.ChatThread(claimId)) },
                                onOpenItem = { itemId -> nav.navigate(AppRoute.ItemDetail(itemId)) },
                                onOpenDashboard = { goToTab(3) },
                                onOpenAuth = { nav.navigate(AppRoute.Auth()) },
                                onOpenAccount = { nav.navigate(AppRoute.Account) },
                                onHome = ::goHome,
                            )
                        }
                    }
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
                            onOpenDashboard = { goToTab(3) },
                            onOpenChat = { claimId -> nav.navigate(AppRoute.ChatThread(claimId)) },
                            onBackToBrowse = ::goHome,
                            onToast = ::toast,
                            claimSheetContent = { item, onDismiss ->
                                ClaimSheet(
                                    item = item,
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
                                id = args.id,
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
                            settings = container.settings,
                            canPop = nav.previousBackStackEntry != null,
                            onPop = { nav.popBackStack() },
                            onLost = ::goHome,
                            onFound = { openReport(lost = false) },
                        )
                    }
                    composable<AppRoute.Account> {
                        if (!signedIn) {
                            LaunchedEffect(Unit) {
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
                                onOpenHomeScreen = { nav.navigate(AppRoute.Home) },
                                onOpenDesk = { nav.navigate(AppRoute.Desk) },
                                onSignedOut = ::goHome,
                                onToast = ::toast,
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
            }
        }
    }
}

package io.github.heliokii.campustrackr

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import io.github.heliokii.campustrackr.navigation.routeFromPath
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.CampusTrackrTheme
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.BottomBar
import io.github.heliokii.campustrackr.ui.screens.AuthScreen
import io.github.heliokii.campustrackr.ui.screens.ForgotPasswordScreen
import io.github.heliokii.campustrackr.ui.screens.NotFoundScreen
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
        if (container.connectivity.offline.value) return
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
                NavHost(
                    navController = nav,
                    startDestination = initialRoute,
                ) {
                    composable<AppRoute.Browse> {
                        PlaceholderTabScreen(title = "Lost and found", root = true, onHome = ::goHome)
                    }
                    composable<AppRoute.Map> {
                        PlaceholderTabScreen(title = "Campus map", root = true, onHome = ::goHome)
                    }
                    composable<AppRoute.Report> {
                        if (!signedIn) {
                            LaunchedEffect(Unit) {
                                nav.navigate(AppRoute.Auth(next = "/report")) {
                                    popUpTo<AppRoute.Report> { inclusive = true }
                                }
                            }
                        } else {
                            PlaceholderTabScreen(title = "Lost or found?", root = true, onHome = ::goHome)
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
                            PlaceholderTabScreen(title = "Claims and reports", root = true, onHome = ::goHome)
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
                            PlaceholderTabScreen(title = "Chats", root = true, onHome = ::goHome)
                        }
                    }
                    composable<AppRoute.ItemDetail> {
                        PlaceholderTabScreen(
                            title = "Report",
                            root = false,
                            canPop = nav.previousBackStackEntry != null,
                            onPop = { nav.popBackStack() },
                            onHome = ::goHome,
                        )
                    }
                    composable<AppRoute.ChatThread> {
                        if (!signedIn) {
                            val id = it.toRoute<AppRoute.ChatThread>().id
                            LaunchedEffect(Unit) {
                                nav.navigate(AppRoute.Auth(next = "/chat/$id")) {
                                    popUpTo<AppRoute.ChatThread> { inclusive = true }
                                }
                            }
                        } else {
                            PlaceholderTabScreen(
                                title = "Chat",
                                root = false,
                                canPop = nav.previousBackStackEntry != null,
                                onPop = { nav.popBackStack() },
                                onHome = ::goHome,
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
                        PlaceholderTabScreen(
                            title = "CampusTrackr",
                            root = false,
                            canPop = nav.previousBackStackEntry != null,
                            onPop = { nav.popBackStack() },
                            onHome = ::goHome,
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
                            PlaceholderTabScreen(
                                title = "Account",
                                root = false,
                                canPop = nav.previousBackStackEntry != null,
                                onPop = { nav.popBackStack() },
                                onHome = ::goHome,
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
                            PlaceholderTabScreen(
                                title = "Security desk",
                                root = false,
                                canPop = nav.previousBackStackEntry != null,
                                onPop = { nav.popBackStack() },
                                onHome = ::goHome,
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

@Composable
private fun PlaceholderTabScreen(
    title: String,
    root: Boolean,
    canPop: Boolean = false,
    onPop: (() -> Unit)? = null,
    onHome: () -> Unit,
) {
    AppScaffold(
        title = title,
        root = root,
        canPop = canPop,
        onPop = onPop,
        onHome = onHome,
    ) {
        Text("Ready for next phase.", style = AppType.bodyUi.copy(color = LocalAppColors.current.muted))
    }
}

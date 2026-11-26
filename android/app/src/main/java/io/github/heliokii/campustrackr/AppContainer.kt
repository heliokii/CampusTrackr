package io.github.heliokii.campustrackr

import android.content.Context
import io.github.heliokii.campustrackr.data.AccountRepository
import io.github.heliokii.campustrackr.data.AuthController
import io.github.heliokii.campustrackr.data.ConnectivityMonitor
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.NotificationsController
import io.github.heliokii.campustrackr.data.OfflineStore
import io.github.heliokii.campustrackr.data.OnnxEmbedder
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.ReportRepository
import io.github.heliokii.campustrackr.data.SemanticSearch
import io.github.heliokii.campustrackr.data.SettingsStore
import io.github.heliokii.campustrackr.data.SqliteOfflineStore
import io.github.heliokii.campustrackr.data.SqliteVectorStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settings = SettingsStore(appContext)
    val connectivity = ConnectivityMonitor(appContext)
    val offlineStore: OfflineStore by lazy { SqliteOfflineStore(appContext) }
    val items = ItemsRepository(storeProvider = { offlineStore }, connectivity = connectivity)
    val report = ReportRepository(storeProvider = { offlineStore }, connectivity = connectivity)
    val account = AccountRepository(storeProvider = { offlineStore })
    val auth = AuthController()
    val notifications = NotificationsController(auth.userId)
    val semantic = SemanticSearch(
        embedderFactory = { OnnxEmbedder.load(appContext) },
        storeFactory = { SqliteVectorStore(appContext) },
        itemsProvider = { items.listItems() },
    )

    fun initStartupSync() {
        Places.load(appContext)
        connectivity.start(
            onBackOnline = {
                scope.launch {
                    runCatching { items.listItems(refresh = true) }
                }
            },
        )
    }
}

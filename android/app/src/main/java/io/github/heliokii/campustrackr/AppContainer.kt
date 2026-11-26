package io.github.heliokii.campustrackr

import android.content.Context
import io.github.heliokii.campustrackr.data.AccountRepository
import io.github.heliokii.campustrackr.data.AccountSource
import io.github.heliokii.campustrackr.data.AuthController
import io.github.heliokii.campustrackr.data.ChatRepository
import io.github.heliokii.campustrackr.data.ChatSource
import io.github.heliokii.campustrackr.data.ClaimsRepository
import io.github.heliokii.campustrackr.data.ClaimsSource
import io.github.heliokii.campustrackr.data.ConnectivityMonitor
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.NotificationSource
import io.github.heliokii.campustrackr.data.NotificationsController
import io.github.heliokii.campustrackr.data.OfflineStore
import io.github.heliokii.campustrackr.data.OnnxEmbedder
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.ReportInsertRow
import io.github.heliokii.campustrackr.data.ReportRepository
import io.github.heliokii.campustrackr.data.SendReportResult
import io.github.heliokii.campustrackr.data.SemanticSearch
import io.github.heliokii.campustrackr.data.SettingsStore
import io.github.heliokii.campustrackr.data.SqliteOfflineStore
import io.github.heliokii.campustrackr.data.SqliteVectorStore
import io.github.heliokii.campustrackr.data.SupabaseNotificationSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(
    context: Context,
    val auth: AuthController = AuthController(),
    val claims: ClaimsSource = ClaimsRepository,
    val chat: ChatSource = ChatRepository,
    notificationSource: NotificationSource = SupabaseNotificationSource(),
    reportRemote: (suspend (ReportInsertRow, List<ByteArray>) -> SendReportResult)? = null,
    accountSource: AccountSource? = null,
) {
    private val appContext = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settings = SettingsStore(appContext)
    val connectivity = ConnectivityMonitor(appContext)
    val offlineStore: OfflineStore by lazy { SqliteOfflineStore(appContext) }
    val items = ItemsRepository(storeProvider = { offlineStore }, connectivity = connectivity)
    val report = ReportRepository(storeProvider = { offlineStore }, connectivity = connectivity, remote = reportRemote)
    val account: AccountSource = accountSource ?: AccountRepository(storeProvider = { offlineStore })
    val notifications = NotificationsController(auth.userId, notificationSource)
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

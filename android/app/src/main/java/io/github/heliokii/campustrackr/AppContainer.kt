package io.github.heliokii.campustrackr

import android.content.Context
import io.github.heliokii.campustrackr.data.AccountRepository
import io.github.heliokii.campustrackr.data.AccountSource
import io.github.heliokii.campustrackr.data.AuthController
import io.github.heliokii.campustrackr.data.ChangeSignal
import io.github.heliokii.campustrackr.data.ChatRepository
import io.github.heliokii.campustrackr.data.ChatSource
import io.github.heliokii.campustrackr.data.ClaimsRepository
import io.github.heliokii.campustrackr.data.ClaimsSource
import io.github.heliokii.campustrackr.data.ConnectivityMonitor
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.Item
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.NotificationSource
import io.github.heliokii.campustrackr.data.NotificationsController
import io.github.heliokii.campustrackr.data.OfflineStore
import io.github.heliokii.campustrackr.data.OnnxEmbedder
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.RemoteChanges
import io.github.heliokii.campustrackr.data.ReportInsertRow
import io.github.heliokii.campustrackr.data.ReportRepository
import io.github.heliokii.campustrackr.data.SendReportResult
import io.github.heliokii.campustrackr.data.SemanticSearch
import io.github.heliokii.campustrackr.data.SettingsStore
import io.github.heliokii.campustrackr.data.SqliteOfflineStore
import io.github.heliokii.campustrackr.data.SqliteVectorStore
import io.github.heliokii.campustrackr.data.SupabaseNotificationSource
import io.github.heliokii.campustrackr.data.SupabaseRemoteChanges
import io.github.heliokii.campustrackr.data.signalling
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AppContainer(
    context: Context,
    val auth: AuthController = AuthController(),
    claims: ClaimsSource = ClaimsRepository,
    chat: ChatSource = ChatRepository,
    notificationSource: NotificationSource = SupabaseNotificationSource(),
    remote: RemoteChanges = SupabaseRemoteChanges(),
    demoItems: () -> List<Item> = { DemoItems.items },
    reportRemote: (suspend (ReportInsertRow, List<ByteArray>) -> SendReportResult)? = null,
    accountSource: AccountSource? = null,
) {
    private val appContext = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Fires after this student's writes and on Realtime changes from the other side. */
    val changes = ChangeSignal()
    val claims = claims.signalling(changes)
    val chat = chat.signalling(changes)

    val settings = SettingsStore(appContext)
    val connectivity = ConnectivityMonitor(appContext)
    val offlineStore: OfflineStore by lazy { SqliteOfflineStore(appContext) }
    val items = ItemsRepository(storeProvider = { offlineStore }, connectivity = connectivity, demoItems = demoItems)
    val report = ReportRepository(storeProvider = { offlineStore }, connectivity = connectivity, remote = reportRemote, onSent = changes::fire)
    val account: AccountSource =
        accountSource ?: AccountRepository(storeProvider = { offlineStore }, onDeleted = changes::fire)
    val notifications = NotificationsController(auth.userId, notificationSource, changes)
    val semantic = SemanticSearch(
        embedderFactory = { OnnxEmbedder.load(appContext) },
        storeFactory = { SqliteVectorStore(appContext) },
        itemsProvider = { items.listItems() },
    )

    init {
        scope.launch {
            // a new account drops the previous one's subscriptions
            auth.userId.collectLatest { uid -> remote.changes(uid).catch { }.collect { changes.fire() } }
        }
    }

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

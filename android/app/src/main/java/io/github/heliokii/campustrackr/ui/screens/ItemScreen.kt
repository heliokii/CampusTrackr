package io.github.heliokii.campustrackr.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.AppContainer
import io.github.heliokii.campustrackr.data.Backend
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.Hit
import io.github.heliokii.campustrackr.data.Item
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.Search
import io.github.heliokii.campustrackr.data.Viewer
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.DemoNotice
import io.github.heliokii.campustrackr.ui.common.ItemCard
import io.github.heliokii.campustrackr.ui.common.ItemPhoto
import io.github.heliokii.campustrackr.ui.common.PhotoViewerDialog
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.ReturnControls
import io.github.heliokii.campustrackr.ui.common.ReloadOnChange
import io.github.heliokii.campustrackr.ui.common.SecondaryButton
import io.github.heliokii.campustrackr.ui.signature.FoundTag
import io.github.heliokii.campustrackr.ui.signature.ReturnPath
import io.github.heliokii.campustrackr.ui.signature.Stamp
import io.github.heliokii.campustrackr.ui.signature.Ticket
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** `/item/:id`: decide "is this mine?" and act. Never names who reported it. */
@Composable
fun ItemScreen(
    id: String,
    container: AppContainer,
    canPop: Boolean,
    onPop: () -> Unit,
    onHome: () -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenReport: (lost: Boolean, name: String) -> Unit,
    onOpenAuth: (next: String) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenChat: (claimId: String) -> Unit,
    onBackToBrowse: () -> Unit,
    onToast: (String) -> Unit,
    claimSheetContent: (@Composable (item: Item, onDismiss: (claimed: Boolean) -> Unit) -> Unit)? = null,
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val signedIn by container.auth.signedIn.collectAsState()

    var reloadKey by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf(false) }
    var item by remember { mutableStateOf<Item?>(null) }
    var viewer by remember { mutableStateOf<Viewer?>(null) }
    var viewerLoading by remember { mutableStateOf(false) }
    var matches by remember { mutableStateOf<List<Hit>>(emptyList()) }
    var viewerOpen by remember { mutableStateOf(false) }
    var claiming by remember { mutableStateOf(false) }

    // Reloads keep what is on screen: only the first load shows the skeleton, and a failed one keeps the last answer.
    ReloadOnChange(container.changes, key = id to reloadKey) {
        runCatching { container.items.getItem(id) }
            .onSuccess { loaded ->
                item = loaded
                loading = false
                loadError = false
                if (loaded != null) {
                    runCatching { container.items.listItems() }
                        .onSuccess { pool -> matches = Search.possibleMatches(loaded, pool) }
                }
            }
            .onFailure {
                currentCoroutineContext().ensureActive() // left mid-load: nothing failed
                loading = false
                if (item == null) loadError = true
            }
    }

    ReloadOnChange(container.changes, key = Triple(id, signedIn, reloadKey)) {
        if (!signedIn) {
            viewer = null
            viewerLoading = false
            return@ReloadOnChange
        }
        if (viewer == null) viewerLoading = true
        runCatching { container.claims.viewerOf(id) }.onSuccess { viewer = it }
        viewerLoading = false
    }

    // in place, so the screen doesn't blink back to its skeleton
    fun reloadReturn() {
        scope.launch {
            runCatching { container.items.getItem(id) }.onSuccess { item = it ?: item }
            runCatching { container.claims.viewerOf(id) }.onSuccess { viewer = it }
        }
    }

    when {
        loading -> {
            AppScaffold(
                title = "Report",
                canPop = canPop,
                onPop = onPop,
                onHome = onHome,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .background(c.tint2, RoundedCornerShape(AppRadius.lg))
                        .semantics { contentDescription = "Loading report" },
                )
            }
        }
        loadError -> {
            AppScaffold(
                title = "Couldn't load this report",
                canPop = canPop,
                onPop = onPop,
                onHome = onHome,
            ) {
                Text("Check your connection and try again.", style = AppType.lead.copy(color = c.ink))
                PrimaryButton(
                    label = "Try again",
                    onPressed = {
                        loading = true
                        loadError = false
                        reloadKey++
                    },
                )
            }
        }
        item == null -> {
            NotFoundScreen(
                canPop = canPop,
                onPop = onPop,
                onHome = onHome,
                onBackToBrowse = onBackToBrowse,
                title = "This report went missing",
                lead = "The report may have been closed after the item went home, or the link is incomplete.",
            )
        }
        else -> {
            val activeItem = item!!
            val waitingOn = viewer?.claim?.handover?.let {
                ItemsRepository.waitingOn(activeItem.status, it.finderConfirmed, it.ownerConfirmed, viewer?.mine == true)
            }
            val b = Places.buildingById(activeItem.buildingId)
            val alt = listOfNotNull(
                activeItem.name,
                activeItem.description.takeIf { it.isNotEmpty() },
            ).joinToString(". ")

            AppScaffold(
                title = activeItem.name,
                canPop = canPop,
                onPop = onPop,
                onHome = onHome,
                kicker = {
                    Ticket(
                        mark = {
                            Icon(
                                painter = painterResource(LucideR.drawable.lucide_ic_tag),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = "${if (activeItem.lost) "Lost" else "Found"} · ${Format.placeShort(b, activeItem.floor)}",
                        count = Format.relativeTime(activeItem.createdAt),
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, ItemsRepository.shareText(activeItem))
                            }
                            context.startActivity(Intent.createChooser(send, "Share report"))
                        },
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(LucideR.drawable.lucide_ic_share_2),
                            contentDescription = "Share",
                            tint = c.ink,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
            ) {
                if (Backend.isDemo) {
                    DemoNotice("This is a made-up sample report.")
                }

                if (activeItem.photos.isEmpty()) {
                    ItemPhoto(item = activeItem)
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { viewerOpen = true }
                            .semantics { contentDescription = "Open photo: $alt" },
                    ) {
                        ItemPhoto(item = activeItem)
                    }
                }

                FoundTag(
                    lost = activeItem.lost,
                    rows = listOfNotNull(
                        "Category" to Places.categoryLabel(activeItem.categoryId),
                        "Where" to Format.placeLong(b, activeItem.floor),
                        "When" to Format.formatWhen(activeItem.happenedAt),
                        // Held back until this person's claim is known, so an approved claimant never reads "Claim pending".
                        if (viewerLoading) null else "Status" to ItemsRepository.statusText(activeItem, viewer?.claim?.status, waitingOn),
                    ),
                )

                ItemActions(
                    item = activeItem,
                    signedIn = signedIn,
                    viewer = viewer,
                    loading = viewerLoading,
                    onOpenReport = { onOpenReport(!activeItem.lost, activeItem.name) },
                    onOpenAuth = { onOpenAuth("/item/${activeItem.id}") },
                    onOpenDashboard = onOpenDashboard,
                    onOpenChat = onOpenChat,
                    returnControls = {
                        viewer?.claim?.let {
                            ReturnControls(
                                claim = it,
                                status = activeItem.status,
                                finder = viewer?.mine == true,
                                chat = container.chat,
                                claims = container.claims,
                                onToast = onToast,
                                onChanged = ::reloadReturn,
                            )
                        }
                    },
                    onClaim = {
                        if (claimSheetContent != null) {
                            claiming = true
                        } else {
                            onToast("Claims open in the next phase.")
                        }
                    },
                )

                if (!activeItem.lost) {
                    Text(
                        text = "On its way back",
                        style = AppType.title.copy(color = c.ink),
                        modifier = Modifier.semantics { heading() },
                    )
                    ReturnPath(
                        step = ItemsRepository.returnStep(activeItem.status, viewer?.claim?.status, waitingOn),
                        waitingOn = waitingOn,
                    )
                }

                Text(
                    text = "Description",
                    style = AppType.title.copy(color = c.ink),
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = activeItem.description.ifEmpty { "No description given." },
                    style = AppType.bodyUi.copy(color = c.text),
                )
                Stamp("Reported by a verified student", color = c.muted)

                if (matches.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Possible matches",
                            style = AppType.title.copy(color = c.ink),
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = if (activeItem.lost) {
                                "Found reports that share words with this one."
                            } else {
                                "Lost reports that share words with this one."
                            },
                            style = AppType.bodyUi.copy(color = c.text),
                        )
                        for (hit in matches) {
                            ItemCard(
                                item = hit.item,
                                matched = hit.matched,
                                onTap = { onOpenItem(hit.item.id) },
                            )
                        }
                    }
                }
            }

            if (viewerOpen && activeItem.photos.isNotEmpty()) {
                PhotoViewerDialog(
                    urls = activeItem.photos,
                    alt = alt,
                    onDismiss = { viewerOpen = false },
                )
            }

            if (claiming && claimSheetContent != null) {
                claimSheetContent(activeItem) { didClaim ->
                    claiming = false
                    if (didClaim) reloadKey++
                }
            }
        }
    }
}

@Composable
private fun ItemActions(
    item: Item,
    signedIn: Boolean,
    viewer: Viewer?,
    loading: Boolean,
    onOpenReport: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenChat: (String) -> Unit,
    returnControls: @Composable () -> Unit,
    onClaim: () -> Unit,
) {
    val c = LocalAppColors.current

    @Composable
    fun ActionNote(title: String, body: String) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.tint, RoundedCornerShape(AppRadius.lg))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = AppType.bodyUiStrong.copy(color = c.ink))
            Text(body, style = AppType.bodyUi.copy(color = c.text))
        }
    }

    if (loading) return
    val mine = viewer?.mine == true
    val claim = viewer?.claim

    if (item.lost) {
        if (mine) {
            ActionNote(
                "This is your report.",
                "Finders see it, and it stays with your other reports on the Activity tab.",
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionNote(
                    "Found something like this?",
                    "Hand it to the guard desk, or report it found so the owner can find it.",
                )
                PrimaryButton(label = "Report it found", onPressed = onOpenReport)
            }
        }
        return
    }

    val returned = item.status == ItemStatus.RESOLVED
    val approvedClaim = claim?.takeIf { it.status == ClaimStatus.APPROVED }

    if (mine) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val statusMsg = when {
                returned -> "Returned. This report is now closed."
                claim?.status == ClaimStatus.PENDING -> "Someone has claimed it. Check their proof on the Activity tab."
                claim?.status == ClaimStatus.APPROVED -> "You approved a claim. A private chat is open to plan the handover."
                else -> "Claims on it show up on the Activity tab, with the proof the claimant gives."
            }
            ActionNote("This is your report.", statusMsg)
            if (approvedClaim != null) {
                PrimaryButton(label = "Open chat", onPressed = { onOpenChat(approvedClaim.id) })
                returnControls()
            }
            SecondaryButton(onPressed = onOpenDashboard) {
                Text("View claims")
            }
        }
        return
    }

    if (claim?.status == ClaimStatus.PENDING) {
        ActionNote("Your claim is with the finder.", "We'll tell you when they reply.")
        return
    }

    if (approvedClaim != null) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (returned) {
                ActionNote("Returned.", "This report is now closed. The chat stays open if you need it.")
            } else {
                ActionNote("Claim approved.", "A private chat is open to plan the handover.")
            }
            PrimaryButton(label = "Open chat", onPressed = { onOpenChat(approvedClaim.id) })
            returnControls()
        }
        return
    }

    val privacyCopy = "To claim, you describe something not visible in the photo. The finder sees your proof; your contact details stay hidden."

    if (item.status == ItemStatus.PENDING_CLAIM) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionNote(
                "Someone has claimed this item.",
                "The finder is checking their proof. If it's yours too, check back soon.",
            )
            Text(privacyCopy, style = AppType.bodySm.copy(color = c.muted))
            SecondaryButton(onPressed = onOpenReport) { Text("Report it lost") }
        }
        return
    }

    val rejected = claim?.status == ClaimStatus.REJECTED
    val reason = claim?.rejectReason ?: ""
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (rejected) {
            ActionNote(
                "Your last claim wasn't approved.",
                if (reason.isEmpty()) "You can try again with a detail only the owner would know."
                else "The finder said: \"$reason\"",
            )
        }
        if (signedIn) {
            PrimaryButton(
                label = if (rejected) "Claim again" else "Claim this item",
                onPressed = onClaim,
            )
        } else {
            PrimaryButton(
                label = "Sign in to claim",
                onPressed = onOpenAuth,
            )
        }
        Text(privacyCopy, style = AppType.bodySm.copy(color = c.muted))
        SecondaryButton(onPressed = onOpenReport) { Text("Report it lost") }
    }
}

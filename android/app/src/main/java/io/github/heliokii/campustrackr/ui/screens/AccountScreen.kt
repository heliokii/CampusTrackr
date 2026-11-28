package io.github.heliokii.campustrackr.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.SubcomposeAsyncImage
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.AppContainer
import io.github.heliokii.campustrackr.data.Account
import io.github.heliokii.campustrackr.data.AccountRepository
import io.github.heliokii.campustrackr.data.Photos
import io.github.heliokii.campustrackr.data.isOfflineError
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.raised
import io.github.heliokii.campustrackr.theme.ThemeSetting
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.ChoiceSheet
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.Note
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.SecondaryButton
import io.github.heliokii.campustrackr.ui.common.SheetFrame
import io.github.heliokii.campustrackr.ui.form.FormError
import io.github.heliokii.campustrackr.ui.signature.Segmented
import io.github.heliokii.campustrackr.ui.signature.Stamp
import kotlinx.coroutines.launch
import java.io.File

/** `/account`: your profile (seen by nobody else), what you've done here, and the theme. */
@Composable
fun AccountScreen(
    container: AppContainer,
    canPop: Boolean,
    onPop: () -> Unit,
    onHome: () -> Unit,
    onOpenHomeScreen: () -> Unit,
    onOpenDesk: () -> Unit,
    onSignedOut: () -> Unit,
    onDeleted: () -> Unit,
    onToast: (String) -> Unit,
    load: suspend () -> Account = { container.account.loadAccount() },
    upload: suspend (ByteArray) -> String = { container.account.uploadAvatar(it) },
    photoUrl: suspend (String) -> String = { container.account.avatarUrl(it) },
    delete: suspend () -> Unit = { container.account.deleteAccount() },
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val themeMode by container.settings.themeMode.collectAsState()

    var account by remember { mutableStateOf<Account?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var avatarPathLoaded by remember { mutableStateOf<String?>(null) }
    var uploading by remember { mutableStateOf(false) }
    var showPhotoSource by remember { mutableStateOf(false) }
    var showDeleteSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    suspend fun refresh(pull: Boolean) {
        if (!pull && account == null) loading = true
        runCatching { load() }
            .onSuccess { loaded ->
                account = loaded
                loading = false
                refreshing = false
                if (loaded.avatarPath != avatarPathLoaded) {
                    avatarPathLoaded = loaded.avatarPath
                    avatarUrl = loaded.avatarPath?.let { path -> runCatching { photoUrl(path) }.getOrNull() }
                }
            }
            .onFailure {
                loading = false
                refreshing = false
            }
    }

    LaunchedEffect(Unit) {
        refresh(pull = false)
    }

    fun handleAvatarUri(uri: Uri?) {
        if (uri == null) return
        uploading = true
        scope.launch {
            var problem: String? = null
            val bytes = Photos.compressPhoto(context, uri, side = 512)
            if (bytes == null) {
                problem = "Couldn't use that photo. Try another one."
            } else {
                try {
                    val path = upload(bytes)
                    avatarPathLoaded = path
                    avatarUrl = runCatching { photoUrl(path) }.getOrNull()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } catch (_: Throwable) {
                    problem = "Couldn't save the photo. Check your connection and try again."
                }
            }
            uploading = false
            if (problem != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToast(problem)
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        handleAvatarUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (saved && uri != null) handleAvatarUri(uri)
    }

    fun signOut() {
        scope.launch {
            onSignedOut()
            val err = container.auth.signOut()
            if (err != null) onToast(err)
        }
    }

    AppScaffold(
        title = "Account",
        canPop = canPop,
        onPop = onPop,
        onHome = onHome,
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch { refresh(pull = true) }
        },
    ) {
        when {
            loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(c.tint2, RoundedCornerShape(AppRadius.lg))
                        .semantics { contentDescription = "Loading" },
                )
            }
            account == null -> {
                Note(
                    title = "Couldn't load your account.",
                    body = "Check your connection and try again.",
                    action = {
                        PrimaryButton(
                            label = "Try again",
                            onPressed = { scope.launch { refresh(pull = false) } },
                        )
                    },
                )
            }
            else -> {
                val acc = account!!
                ProfileCard(
                    account = acc,
                    avatarUrl = avatarUrl,
                    busy = uploading,
                    onChangePhoto = { showPhotoSource = true },
                )
                StatsRow(account = acc)
                if (acc.staff) {
                    SecondaryButton(
                        onPressed = onOpenDesk,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            painter = painterResource(LucideR.drawable.lucide_ic_archive),
                            contentDescription = null,
                            tint = c.ink,
                            modifier = Modifier.size(18.dp),
                        )
                        Text("Open the security desk")
                    }
                }
            }
        }

        Text(
            text = "Theme",
            style = AppType.title.copy(color = c.ink),
            modifier = Modifier
                .padding(top = 4.dp)
                .semantics { heading() },
        )
        Segmented(
            labels = listOf("System", "Light", "Dark"),
            value = ThemeSetting.entries.indexOf(themeMode),
            onChanged = { idx ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch { container.settings.setThemeMode(ThemeSetting.entries[idx]) }
            },
        )
        Text(
            text = "System follows your phone. The choice stays on this phone.",
            style = AppType.bodySm.copy(color = c.muted),
        )
        InkTextButton(onPressed = onOpenHomeScreen) {
            Text("About CampusTrackr")
        }
        SecondaryButton(onPressed = ::signOut) {
            Text("Sign out")
        }
        InkTextButton(onPressed = { showDeleteSheet = true }) {
            Text("Delete account")
        }
    }

    if (showPhotoSource) {
        ChoiceSheet(
            title = "Profile photo",
            options = listOf("camera" to "Take a photo", "gallery" to "Choose from gallery"),
            selected = null,
            onPick = { src ->
                showPhotoSource = false
                if (src == "camera") {
                    runCatching {
                        val dir = File(context.cacheDir, "photos").apply { mkdirs() }
                        val file = File.createTempFile("avatar_", ".jpg", dir)
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    }.onFailure {
                        onToast("Couldn't open the camera. Check that CampusTrackr may use it in your phone's settings.")
                    }
                } else {
                    runCatching {
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }.onFailure {
                        onToast("Couldn't open your photos. Check that CampusTrackr may use them in your phone's settings.")
                    }
                }
            },
            onDismiss = { showPhotoSource = false },
        )
    }

    if (showDeleteSheet) {
        DeleteAccountSheet(
            delete = delete,
            onDismiss = { deleted ->
                showDeleteSheet = false
                if (deleted) onDeleted()
            },
        )
    }
}

@Composable
private fun ProfileCard(
    account: Account,
    avatarUrl: String?,
    busy: Boolean,
    onChangePhoto: () -> Unit,
) {
    val c = LocalAppColors.current
    val name = account.name.trim()
    val hasPhoto = avatarUrl != null || account.avatarPath != null
    val shape = RoundedCornerShape(AppRadius.lg)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .raised(c, shape)
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(c.tint2)
                .border(1.5.dp, c.ink, CircleShape)
                .clickable(enabled = !busy, role = Role.Button, onClick = onChangePhoto)
                .semantics {
                    contentDescription = when {
                        busy -> "Saving photo"
                        hasPhoto -> "Change profile photo"
                        else -> "Add a profile photo"
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = c.ink)
            } else if (avatarUrl != null) {
                SubcomposeAsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clearAndSetSemantics { },
                    error = {
                        Text(AccountRepository.initials(name), style = AppType.title.copy(color = c.ink))
                    },
                )
            } else {
                Text(
                    text = AccountRepository.initials(name),
                    style = AppType.title.copy(color = c.ink),
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(name.ifEmpty { "No name yet" }, style = AppType.title.copy(color = c.ink))
            if (account.email.isNotEmpty()) {
                Text(account.email, style = AppType.bodySm.copy(color = c.text))
            }
            Stamp("Only you see this", small = true, color = c.muted)
        }
    }
}

@Composable
private fun StatsRow(account: Account) {
    val c = LocalAppColors.current

    @Composable
    fun StatCard(n: Int, label: String, one: String, modifier: Modifier = Modifier) {
        Column(
            modifier = modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(AppRadius.lg))
                .background(c.tint)
                .semantics(mergeDescendants = true) {
                    contentDescription = "$n ${if (n == 1) one else label.lowercase()}"
                }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = n.toString().padStart(2, '0'),
                style = AppType.ticketNumber.copy(color = c.ink, fontFeatureSettings = "tnum"),
                modifier = Modifier.clearAndSetSemantics { },
            )
            Stamp(label, small = true, color = c.muted, modifier = Modifier.clearAndSetSemantics { })
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatCard(account.reports, "Reports filed", "report filed", Modifier.weight(1f))
        StatCard(account.returned, "Items returned", "item returned", Modifier.weight(1f))
        StatCard(account.claims, "Claims made", "claim made", Modifier.weight(1f))
    }
}

@Composable
private fun DeleteAccountSheet(
    delete: suspend () -> Unit,
    onDismiss: (deleted: Boolean) -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun confirm() {
        busy = true
        error = null
        scope.launch {
            try {
                delete()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismiss(true)
            } catch (e: Throwable) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                busy = false
                error = when {
                    AccountRepository.deskAccountRefused(e) ->
                        "Desk accounts are removed by the campus security office. Ask them to close this one."
                    isOfflineError(e) -> "Couldn't delete the account. Check your connection and try again."
                    else -> "Couldn't delete the account. Try again later."
                }
            }
        }
    }

    SheetFrame(onDismiss = { if (!busy) onDismiss(false) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Gutter, end = Gutter, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = "Delete your account?",
                style = AppType.title.copy(color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Your profile, reports, claims, chats and photos are deleted from CampusTrackr, and you are signed out. Claims you're waiting on are withdrawn. This can't be undone.",
                style = AppType.bodyUi.copy(color = c.text),
            )
            error?.let { FormError(it) }
            PrimaryButton(
                label = "Delete my account",
                busy = busy,
                busyLabel = "Deleting…",
                onPressed = ::confirm,
            )
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                InkTextButton(onPressed = if (busy) null else { { onDismiss(false) } }) {
                    Text("Cancel")
                }
            }
        }
    }
}

package io.github.heliokii.campustrackr.ui.form

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.data.Photos
import io.github.heliokii.campustrackr.theme.AppColors
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.inset
import io.github.heliokii.campustrackr.ui.common.ChoiceSheet
import io.github.heliokii.campustrackr.ui.signature.dashedBorder
import kotlinx.coroutines.launch
import java.io.File

/** DESIGN.md photo dropzone: dashed while empty, solid once it holds photos. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoField(
    label: String,
    help: String,
    photos: List<ByteArray>,
    max: Int,
    onAdd: (ByteArray) -> Unit,
    onRemove: (Int) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showSourceSheet by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun processUri(uri: Uri?) {
        if (uri == null) return
        busy = true
        scope.launch {
            val bytes = Photos.compressPhoto(context, uri)
            busy = false
            if (bytes == null) {
                onError("Couldn't use that photo. Try another one.")
            } else {
                onAdd(bytes)
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        processUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (saved && uri != null) processUri(uri)
    }

    fun launchCamera() {
        runCatching {
            val dir = File(context.cacheDir, "photos").apply { mkdirs() }
            val file = File.createTempFile("capture_", ".jpg", dir)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            onError("Couldn't open the camera. Check that CampusTrackr may use it in your phone's settings.")
        }
    }

    fun launchGallery() {
        runCatching {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure {
            onError("Couldn't open your photos. Check that CampusTrackr may use them in your phone's settings.")
        }
    }

    val full = photos.size >= max
    val shape = RoundedCornerShape(AppRadius.lg)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = AppType.bodyUiStrong.copy(color = c.ink),
            modifier = Modifier.semantics { heading() },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(c.page)
                .inset(c, shape)
                .let { m ->
                    if (photos.isEmpty()) m.dashedBorder(color = c.edge, radius = AppRadius.lg)
                    else m.border(1.5.dp, c.edge, shape)
                }
                .padding(12.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                photos.forEachIndexed { i, bytes ->
                    Box {
                        PhotoThumb(bytes = bytes)
                        IconButton(
                            onClick = { onRemove(i) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-4).dp)
                                .size(48.dp)
                                .semantics { contentDescription = "Remove photo ${i + 1}" },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(c.inverse),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(LucideR.drawable.lucide_ic_x),
                                    contentDescription = null,
                                    tint = AppColors.OnInverse,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                if (!full) {
                    val addModifier = Modifier
                        .let { m -> if (photos.isEmpty()) m.fillMaxWidth() else m.width(88.dp) }
                        .defaultMinSize(minHeight = 88.dp)
                        .clip(RoundedCornerShape(AppRadius.md))
                        .clickable(enabled = !busy, role = Role.Button) { showSourceSheet = true }
                        .semantics { contentDescription = if (busy) "Adding photo" else "Add a photo" }
                        .padding(8.dp)
                    Box(modifier = addModifier, contentAlignment = Alignment.Center) {
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = c.ink)
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clearAndSetSemantics { },
                            ) {
                                Icon(
                                    painter = painterResource(LucideR.drawable.lucide_ic_image_plus),
                                    contentDescription = null,
                                    tint = c.ink,
                                    modifier = Modifier.size(24.dp),
                                )
                                if (photos.isEmpty()) {
                                    Text("Add a photo", style = AppType.bodyUiStrong.copy(color = c.ink))
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(help, style = AppType.bodySm.copy(color = c.muted))
    }

    if (showSourceSheet) {
        ChoiceSheet(
            title = "Add a photo",
            options = listOf("camera" to "Take a photo", "gallery" to "Choose from gallery"),
            selected = null,
            onPick = { src ->
                showSourceSheet = false
                if (src == "camera") launchCamera() else launchGallery()
            },
            onDismiss = { showSourceSheet = false },
        )
    }
}

/** An attached photo, 88dp square. */
@Composable
fun PhotoThumb(bytes: ByteArray, modifier: Modifier = Modifier) {
    val bmp = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
    val shape = RoundedCornerShape(AppRadius.md)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(88.dp)
                .clip(shape),
        )
    }
}

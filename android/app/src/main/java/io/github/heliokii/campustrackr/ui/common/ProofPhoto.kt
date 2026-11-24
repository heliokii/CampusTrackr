package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.heliokii.campustrackr.data.ClaimsRepository
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors

/** A claim's proof photo. Lives in a private bucket: signed URL fetched when shown. */
@Composable
fun ProofPhoto(
    path: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalAppColors.current
    var url by remember(path) { mutableStateOf<String?>(null) }
    var failed by remember(path) { mutableStateOf(false) }
    var openViewer by remember { mutableStateOf(false) }

    LaunchedEffect(path) {
        failed = false
        runCatching { ClaimsRepository.proofUrl(path) }
            .onSuccess { url = it }
            .onFailure { failed = true }
    }

    if (failed) {
        Text("Couldn't load the proof photo.", style = AppType.bodySm.copy(color = c.muted), modifier = modifier)
        return
    }

    val shape = RoundedCornerShape(AppRadius.md)
    Box(
        modifier = modifier
            .size(120.dp)
            .clip(shape)
            .background(c.tint2)
            .let { m ->
                val activeUrl = url
                if (activeUrl != null) {
                    m.clickable(role = Role.Button) { openViewer = true }
                        .semantics { contentDescription = "Open proof photo from the claimant" }
                } else {
                    m
                }
            },
    ) {
        url?.let {
            AsyncImage(
                model = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(120.dp),
            )
        }
    }

    if (openViewer && url != null) {
        PhotoViewerDialog(
            urls = listOf(url!!),
            alt = "Proof photo from the claimant",
            onDismiss = { openViewer = false },
        )
    }
}

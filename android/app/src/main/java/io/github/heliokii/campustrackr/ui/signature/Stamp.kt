package io.github.heliokii.campustrackr.ui.signature

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.heliokii.campustrackr.theme.AppType

/** IBM Plex Mono uppercase stamp (DESIGN.md Label). Screen readers get the original case. */
@Composable
fun Stamp(
    text: String,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val style = (if (small) AppType.labelSm else AppType.label).let {
        if (color != Color.Unspecified) it.copy(color = color) else it
    }
    Text(
        text = text.uppercase(),
        style = style,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier.semantics { contentDescription = text },
    )
}

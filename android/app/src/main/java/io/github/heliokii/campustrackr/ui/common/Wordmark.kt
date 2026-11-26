package io.github.heliokii.campustrackr.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors

/** "Campus" in ink, "Trackr" in Found-Tag Orange. Keeps its orange at any size. */
@Composable
fun Wordmark(modifier: Modifier = Modifier, large: Boolean = false) {
    val c = LocalAppColors.current
    val style = (if (large) AppType.wordmark else AppType.wordmarkSm).copy(color = c.ink)
    Text(
        text = buildAnnotatedString {
            append("Campus")
            withStyle(SpanStyle(color = c.accent)) {
                append("Trackr")
            }
        },
        style = style,
        maxLines = 1,
        modifier = modifier,
    )
}

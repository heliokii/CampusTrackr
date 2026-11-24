package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.signature.Stamp

/** DESIGN.md default chip: Paper Tint, ink mono label. The status is always in words. */
@Composable
fun StatusChip(text: String, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    Box(
        modifier = modifier
            .background(c.tint, RoundedCornerShape(AppRadius.sm))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Stamp(text = text, small = true, color = c.ink)
    }
}

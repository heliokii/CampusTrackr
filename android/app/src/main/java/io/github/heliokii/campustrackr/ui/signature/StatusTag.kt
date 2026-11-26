package io.github.heliokii.campustrackr.ui.signature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.theme.AppColors
import io.github.heliokii.campustrackr.theme.LocalAppColors

/** Small tag on item cards: orange for found, ink for lost. The word always says which. */
@Composable
fun StatusTag(lost: Boolean, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    val density = LocalDensity.current
    val shape = tagShape(density, corner = 8.dp, holeX = 9.dp, holeRadius = 2.75.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 24.dp)
            .clip(shape)
            .background(if (lost) c.ink else c.accent)
            .padding(start = 18.dp, top = 2.dp, end = 10.dp, bottom = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Stamp(
            text = if (lost) "Lost" else "Found",
            small = true,
            color = if (lost) c.page else AppColors.OnAccent,
        )
    }
}

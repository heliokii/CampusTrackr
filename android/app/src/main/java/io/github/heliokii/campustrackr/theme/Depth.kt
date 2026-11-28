package io.github.heliokii.campustrackr.theme

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Soft Press (DESIGN.md, Elevation & Depth): a surface lifted off the page by a highlight up-left and a shade
 * down-right. Pressed, it sinks into an [inset] well instead. Put it before `.clip(shape)`, or the clip cuts the shadow.
 */
fun Modifier.raised(c: AppColors, shape: Shape, pressed: Boolean = false, fill: Color = c.page): Modifier =
    if (pressed) {
        background(fill, shape).inset(c, shape)
    } else {
        dropShadow(shape, Shadow(radius = 10.dp, color = c.shadeLight, offset = DpOffset((-4).dp, (-4).dp)))
            .dropShadow(shape, Shadow(radius = 10.dp, color = c.shadeDark, offset = DpOffset(4.dp, 4.dp)))
            .background(fill, shape)
    }

/** A well pressed into the page: fields, tracks, the selected row. Draw the background before it. */
fun Modifier.inset(c: AppColors, shape: Shape): Modifier =
    innerShadow(shape, Shadow(radius = 6.dp, color = c.shadeDark, offset = DpOffset(3.dp, 3.dp)))
        .innerShadow(shape, Shadow(radius = 6.dp, color = c.shadeLight, offset = DpOffset((-3).dp, (-3).dp)))

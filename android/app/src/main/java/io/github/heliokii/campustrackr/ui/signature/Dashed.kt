package io.github.heliokii.campustrackr.ui.signature

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A dashed rounded edge drawn inside the box. Dashed means unfinished (DESIGN.md). */
fun Modifier.dashedBorder(
    color: Color,
    radius: Dp,
    width: Dp = 1.5.dp,
): Modifier = drawWithContent {
    drawContent()
    val strokePx = width.toPx()
    val dash = strokePx * 3f
    val inset = strokePx / 2f
    val r = radius.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f),
        ),
    )
}

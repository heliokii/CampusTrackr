package io.github.heliokii.campustrackr.ui.signature

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

/** Luggage-tag silhouette: corners clipped on the hole side and a punched hole (DESIGN.md Shapes). */
fun tagShape(
    density: Density,
    corner: Dp,
    holeX: Dp,
    holeRadius: Dp,
): Shape {
    val cPx = with(density) { corner.toPx() }
    val hxPx = with(density) { holeX.toPx() }
    val hrPx = with(density) { holeRadius.toPx() }
    return GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        val tag = Path().apply {
            moveTo(cPx, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            lineTo(cPx, h)
            lineTo(0f, h - cPx)
            lineTo(0f, cPx)
            close()
        }
        val hole = Path().apply {
            addOval(Rect(hxPx - hrPx, h / 2f - hrPx, hxPx + hrPx, h / 2f + hrPx))
        }
        val combined = Path.combine(PathOperation.Difference, tag, hole)
        addPath(combined)
    }
}

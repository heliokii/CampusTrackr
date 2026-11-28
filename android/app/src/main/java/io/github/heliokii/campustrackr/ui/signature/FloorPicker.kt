package io.github.heliokii.campustrackr.ui.signature

import android.graphics.Matrix
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.theme.AppColors
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.inset
import io.github.heliokii.campustrackr.theme.raised
import kotlin.math.PI
import kotlin.math.tan

/** Skewed floor slabs, top floor first. [value] null means all floors. */
@Composable
fun FloorPicker(
    levels: Int,
    value: Int?,
    onChanged: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    counts: Map<Int, Int> = emptyMap(),
    label: String = "Floor",
    allowAll: Boolean = true,
) {
    Column(
        modifier = modifier
            .widthIn(max = 240.dp)
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (f in levels downTo 1) {
            val cnt = counts[f] ?: 0
            val spoken = "${Format.ordinal(f)} floor${if (cnt > 0) ", $cnt reports" else ""}"
            FloorSlab(
                text = "${f}F",
                count = cnt,
                selected = value == f,
                spoken = spoken,
                dashed = false,
                onClick = { onChanged(if (value == f) null else f) },
            )
        }
        if (levels > 1 && allowAll) {
            FloorSlab(
                text = "ALL FLOORS",
                count = 0,
                selected = value == null,
                spoken = "All floors",
                dashed = true,
                onClick = { onChanged(null) },
            )
        }
    }
}

private val skewTan = tan(-12.0 * PI / 180.0).toFloat()

private fun skewedRectPath(width: Float, height: Float, cornerRadiusPx: Float): android.graphics.Path =
    android.graphics.Path().apply {
        val inset = kotlin.math.abs(skewTan) * (height / 2f)
        addRoundRect(inset, 0f, width - inset, height, cornerRadiusPx, cornerRadiusPx, android.graphics.Path.Direction.CW)
        val m = Matrix()
        m.setSkew(skewTan, 0f, width / 2f, height / 2f)
        transform(m)
    }

private fun skewedShape(cornerRadiusPx: Float): Shape = androidx.compose.foundation.shape.GenericShape { size, _ ->
    addPath(skewedRectPath(size.width, size.height, cornerRadiusPx).asComposePath())
}

@Composable
private fun FloorSlab(
    text: String,
    count: Int,
    selected: Boolean,
    spoken: String,
    dashed: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalAppColors.current
    val bg = if (selected) c.accent else c.page
    val fg = if (selected) AppColors.OnAccent else c.ink
    val density = LocalDensity.current
    val radiusPx = with(density) { AppRadius.xs.toPx() }
    val shape = skewedShape(radiusPx)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .then(
                when {
                    selected -> Modifier.background(bg, shape).inset(c, shape)
                    dashed -> Modifier.background(bg, shape)
                    else -> Modifier.raised(c, shape)
                },
            )
            .clip(shape)
            .drawBehind {
                if (!dashed || selected) return@drawBehind
                // "All floors" is not one floor: a dashed edge instead of a raised slab
                val strokePx = 1.5.dp.toPx()
                val dashPx = strokePx * 3f
                val path = skewedRectPath(size.width, size.height, radiusPx).asComposePath()
                drawPath(
                    path = path,
                    color = c.edge,
                    style = Stroke(
                        width = strokePx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, dashPx), 0f),
                    ),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = spoken
                this.selected = selected
            }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = AppType.labelSm.copy(color = fg),
                modifier = Modifier.weight(1f),
            )
            if (count > 0) {
                Text(
                    text = "$count",
                    style = AppType.labelSm.copy(color = fg),
                )
            }
        }
    }
}

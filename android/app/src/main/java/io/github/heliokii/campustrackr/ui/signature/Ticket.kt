package io.github.heliokii.campustrackr.ui.signature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.theme.AppColors
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors

/** The proposal's ticket: an orange number block and an ink strip with a perforation. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ticket(
    mark: @Composable () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    count: String? = null,
) {
    val c = LocalAppColors.current
    val density = LocalDensity.current
    val cutPx = with(density) { 50.dp.toPx() }
    val notchPx = with(density) { 6.dp.toPx() }
    val shape = GenericShape { size, _ ->
        val rect = Path().apply { addRect(Rect(0f, 0f, size.width, size.height)) }
        val notches = Path().apply {
            addOval(Rect(cutPx - notchPx, -notchPx, cutPx + notchPx, notchPx))
            addOval(Rect(cutPx - notchPx, size.height - notchPx, cutPx + notchPx, size.height + notchPx))
        }
        addPath(Path.combine(PathOperation.Difference, rect, notches))
    }
    val spoken = if (count != null) "$label, $count" else label

    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(shape)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .fillMaxHeight()
                .background(c.accent)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides AppColors.OnAccent,
                LocalTextStyle provides AppType.ticketNumber.copy(color = AppColors.OnAccent),
            ) {
                mark()
            }
        }
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxHeight()
                .background(c.inverse)
                .drawBehind {
                    val dash = 4.dp.toPx()
                    val stroke = 2.dp.toPx()
                    drawLine(
                        color = c.page,
                        start = Offset(0f, 8.dp.toPx()),
                        end = Offset(0f, size.height - 8.dp.toPx()),
                        strokeWidth = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f),
                    )
                }
                .padding(start = 18.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Stamp(label, color = AppColors.OnInverse)
                if (count != null) Stamp(count, color = c.inverseMuted)
            }
        }
    }
}

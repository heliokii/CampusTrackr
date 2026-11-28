package io.github.heliokii.campustrackr.ui.signature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.theme.AppColors
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors

/** The item's identity card: an orange luggage tag for found items, an ink tag for lost reports. */
@Composable
fun FoundTag(
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    lost: Boolean = false,
) {
    val c = LocalAppColors.current
    val fg = if (lost) c.page else AppColors.OnAccent
    val bg = if (lost) c.ink else c.accent
    val density = LocalDensity.current
    val shape = tagShape(density, corner = 26.dp, holeX = 26.dp, holeRadius = 7.25.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .dropShadow(shape, Shadow(radius = 14.dp, color = c.shadeDark, offset = DpOffset(4.dp, 6.dp)))
            .clip(shape)
            .background(bg)
            .drawBehind {
                drawCircle(
                    color = fg.copy(alpha = 0.22f),
                    radius = 9.5.dp.toPx(),
                    center = Offset(26.dp.toPx(), size.height / 2f),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
            .padding(start = 58.dp, top = 20.dp, end = 22.dp, bottom = 20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            for ((term, value) in rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Stamp(
                        text = term,
                        small = true,
                        color = fg,
                        modifier = Modifier
                            .widthIn(min = 84.dp)
                            .padding(end = 16.dp, top = 3.dp),
                    )
                    Text(
                        text = value,
                        style = AppType.tagValue.copy(color = fg),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

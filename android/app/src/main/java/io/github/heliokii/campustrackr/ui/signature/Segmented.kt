package io.github.heliokii.campustrackr.ui.signature

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.theme.AppMotion
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.inset
import io.github.heliokii.campustrackr.theme.raised

/** DESIGN.md tabs: a raised thumb slides along an inset track (12px track, 3px padding, 9px thumb). */
@Composable
fun Segmented(
    labels: List<String>,
    value: Int,
    onChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    val pad = 3.dp
    val durationMs = AppMotion.duration(AppMotion.OpenMs)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(c.page, RoundedCornerShape(AppRadius.tabs))
            .inset(c, RoundedCornerShape(AppRadius.tabs))
            .padding(pad),
    ) {
        val n = labels.size.coerceAtLeast(1)
        val tabWidth = (maxWidth - pad * (n - 1)) / n
        val thumbOffset by animateDpAsState(
            targetValue = (tabWidth + pad) * value,
            animationSpec = tween(durationMillis = durationMs, easing = AppMotion.HouseEasing),
            label = "segmentedThumb",
        )

        Box(modifier = Modifier.height(IntrinsicSize.Min).fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .raised(c, RoundedCornerShape(AppRadius.md)),
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                labels.forEachIndexed { i, label ->
                    val isSelected = i == value
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(AppRadius.md))
                            .clickable(role = Role.Tab) {
                                if (i != value) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onChanged(i)
                                }
                            }
                            .semantics { selected = isSelected }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            textAlign = TextAlign.Center,
                            style = AppType.bodyUiStrong.copy(color = if (isSelected) c.ink else c.muted),
                        )
                    }
                }
            }
        }
    }
}

package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors

data class NavTab(val iconRes: Int, val label: String)

val BOTTOM_TABS = listOf(
    NavTab(LucideR.drawable.lucide_ic_search, "Browse"),
    NavTab(LucideR.drawable.lucide_ic_map, "Map"),
    NavTab(LucideR.drawable.lucide_ic_square_pen, "Report"),
    NavTab(LucideR.drawable.lucide_ic_inbox, "Activity"),
    NavTab(LucideR.drawable.lucide_ic_messages_square, "Chat"),
)

/** DESIGN.md bottom bar: labeled icons, current tab in ink with a 3px orange bar on top. */
@Composable
fun BottomBar(
    index: Int,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    // shortcut: five labels share 360dp, so their text stops growing at 130% instead of breaking mid-word; raise it
    // if a tab goes or a label gets shorter
    val density = LocalDensity.current
    val labelDensity = Density(density.density, density.fontScale.coerceAtMost(1.3f))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(c.page)
            .drawBehind {
                drawLine(
                    color = c.line,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        BOTTOM_TABS.forEachIndexed { i, tab ->
            val current = i == index
            val color = if (current) c.ink else c.muted
            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 64.dp)
                    .clickable(role = Role.Tab) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTap(i)
                    }
                    .semantics {
                        contentDescription = tab.label
                        selected = current
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(3.dp)
                        .background(if (current) c.accent else Color.Transparent),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Icon(
                    painter = painterResource(tab.iconRes),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier
                        .size(24.dp)
                        .clearAndSetSemantics { },
                )
                // Silenced from a wrapper: the column already speaks the label.
                Box(modifier = Modifier.clearAndSetSemantics { }) {
                    CompositionLocalProvider(LocalDensity provides labelDensity) {
                        Text(
                            text = tab.label,
                            textAlign = TextAlign.Center,
                            style = (if (current) AppType.bodyUiStrong else AppType.bodyUi).copy(fontSize = 13.sp, color = color),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

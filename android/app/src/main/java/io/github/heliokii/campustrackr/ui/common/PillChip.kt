package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.raised

/** DESIGN.md filter chip: a raised pill; picked means an ink fill. */
@Composable
fun PillChip(
    label: String,
    selected: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    menu: Boolean = false,
) {
    val c = LocalAppColors.current
    val fg = if (selected) c.page else c.ink
    val bg = if (selected) c.ink else c.page
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()

    Row(
        modifier = modifier
            .pressScale(interaction)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .raised(c, CircleShape, pressed = pressed, fill = bg)
            .clip(CircleShape)
            .then(if (focused) Modifier.border(2.dp, c.focus, CircleShape) else Modifier)
            .focusable(interactionSource = interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onTap,
            )
            .let { m -> if (menu) m else m.semantics { this.selected = selected } }
            .padding(start = 16.dp, top = 10.dp, end = if (menu) 12.dp else 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = AppType.button.copy(color = fg),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // The weight keeps the chevron in. A scrolling row has no width to share, so a weighted label gets none.
            modifier = if (menu) Modifier.weight(1f, fill = false) else Modifier,
        )
        if (menu) {
            Icon(
                painter = painterResource(LucideR.drawable.lucide_ic_chevron_down),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

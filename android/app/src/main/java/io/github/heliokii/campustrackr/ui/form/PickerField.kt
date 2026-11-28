package io.github.heliokii.campustrackr.ui.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.inset

/** A form value picked from a list or a calendar: label above, ink-edged 48dp button, help or error below. */
@Composable
fun PickerField(
    label: String,
    value: String?,
    placeholder: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int = LucideR.drawable.lucide_ic_chevron_down,
    help: String? = null,
    error: String? = null,
) {
    val c = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val edgeColor = when {
        focused -> c.focus
        error != null -> c.danger
        else -> c.edge
    }
    val edgeWidth = if (focused || error != null) 2.dp else 1.5.dp
    val shape = RoundedCornerShape(AppRadius.md)
    val note = error ?: help

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = AppType.bodyUiStrong.copy(color = c.ink),
            modifier = Modifier.clearAndSetSemantics { },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(shape)
                .background(c.page)
                .inset(c, shape)
                .border(edgeWidth, edgeColor, shape)
                .focusable(interactionSource = interaction)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onTap)
                .semantics { contentDescription = "$label: ${value ?: placeholder}" }
                .padding(start = 14.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = value ?: placeholder,
                style = AppType.bodyUi.copy(color = if (value == null) c.muted else c.ink),
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics { },
            )
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = c.ink,
                modifier = Modifier
                    .size(20.dp)
                    .clearAndSetSemantics { },
            )
        }
        if (note != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                if (error != null) {
                    Icon(
                        painter = painterResource(LucideR.drawable.lucide_ic_circle_alert),
                        contentDescription = null,
                        tint = c.danger,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp),
                    )
                }
                Text(
                    text = note,
                    style = AppType.bodySm.copy(color = if (error != null) c.danger else c.muted),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

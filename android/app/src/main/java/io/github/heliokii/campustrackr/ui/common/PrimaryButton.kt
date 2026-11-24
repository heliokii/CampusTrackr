package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors

/** The one primary action of a form: full width, press feedback, and a spinner while it waits. */
@Composable
fun PrimaryButton(
    label: String,
    onPressed: (() -> Unit)?,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
    busyLabel: String? = null,
) {
    val c = LocalAppColors.current
    val enabled = !busy && onPressed != null
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()

    val fill = when {
        busy -> c.ink
        !enabled -> c.ink.copy(alpha = 0.55f)
        pressed -> c.text
        else -> c.ink
    }
    val onFill = if (busy || enabled) c.page else c.page.copy(alpha = 0.55f)
    val edgeColor = when {
        focused -> c.accent
        busy -> c.ink
        !enabled -> c.ink.copy(alpha = 0.55f)
        pressed -> c.text
        else -> c.ink
    }
    val edgeWidth = if (focused) 2.dp else 1.5.dp
    val shape = RoundedCornerShape(AppRadius.md)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.pressScale(interaction) else Modifier)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(fill)
            .border(edgeWidth, edgeColor, shape)
            .focusable(interactionSource = interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = { onPressed?.invoke() },
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = c.page,
                )
                Text(busyLabel ?: label, style = AppType.button.copy(color = onFill))
            }
        } else {
            Text(label, style = AppType.button.copy(color = onFill))
        }
    }
}

/** Secondary outline button (DESIGN.md: Paper fill, ink text, 1.5px ink edge, hover/press Paper Tint). */
@Composable
fun SecondaryButton(
    onPressed: (() -> Unit)?,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val c = LocalAppColors.current
    val enabled = onPressed != null
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()

    val fill = if (enabled && pressed) c.tint else c.page
    val fg = if (enabled) c.ink else c.ink.copy(alpha = 0.55f)
    val edgeColor = when {
        focused -> c.accent
        enabled -> c.ink
        else -> c.ink.copy(alpha = 0.55f)
    }
    val edgeWidth = if (focused) 2.dp else 1.5.dp
    val shape = RoundedCornerShape(AppRadius.md)

    Row(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .then(if (enabled) Modifier.pressScale(interaction) else Modifier)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(fill)
            .border(edgeWidth, edgeColor, shape)
            .focusable(interactionSource = interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = { onPressed?.invoke() },
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides fg,
            LocalTextStyle provides AppType.button.copy(color = fg),
        ) {
            content()
        }
    }
}

/** Flush ink text action with 48dp minimum touch height. */
@Composable
fun InkTextButton(
    onPressed: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val c = LocalAppColors.current
    val enabled = onPressed != null
    val fg: Color = if (enabled) c.ink else c.muted
    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = { onPressed?.invoke() },
            ),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides fg,
            LocalTextStyle provides AppType.button.copy(color = fg),
        ) {
            content()
        }
    }
}

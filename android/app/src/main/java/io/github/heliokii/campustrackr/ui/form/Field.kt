package io.github.heliokii.campustrackr.ui.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.inset

enum class FieldKind { TEXT, NAME, EMAIL, PASSWORD, NEW_PASSWORD, CODE }

/** Label above, helper or error below (DESIGN.md text input: an inset well with a 3:1 edge). */
@Composable
fun Field(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    kind: FieldKind = FieldKind.TEXT,
    help: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Next,
    onSubmitted: (() -> Unit)? = null,
    maxLines: Int = 1,
) {
    val c = LocalAppColors.current
    val secret = kind == FieldKind.PASSWORD || kind == FieldKind.NEW_PASSWORD
    var hidden by remember { mutableStateOf(true) }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    val borderColor = when {
        error != null -> c.danger
        focused -> c.focus
        else -> c.edge
    }
    val borderWidth = if (error != null || focused) 2.dp else 1.5.dp
    val bg = if (enabled) c.page else c.tint
    val textColor = if (enabled) c.ink else c.muted
    val shape = RoundedCornerShape(AppRadius.md)
    val multiline = maxLines > 1

    val keyboardType = when {
        multiline -> KeyboardType.Text
        kind == FieldKind.EMAIL -> KeyboardType.Email
        kind == FieldKind.CODE -> KeyboardType.Number
        secret -> KeyboardType.Password
        else -> KeyboardType.Text
    }
    val capitalization = if (kind == FieldKind.NAME) KeyboardCapitalization.Words else KeyboardCapitalization.None
    val plain = kind == FieldKind.TEXT || kind == FieldKind.NAME
    val autofillType = when (kind) {
        FieldKind.NAME -> ContentType.PersonFullName
        FieldKind.EMAIL -> ContentType.EmailAddress
        FieldKind.PASSWORD -> ContentType.Password
        FieldKind.NEW_PASSWORD -> ContentType.NewPassword
        FieldKind.CODE -> ContentType.SmsOtpCode
        FieldKind.TEXT -> null
    }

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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (multiline) 96.dp else 48.dp)
                .clip(shape)
                .background(bg)
                .inset(c, shape)
                .border(borderWidth, borderColor, shape),
            contentAlignment = if (multiline) Alignment.TopStart else Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = { raw ->
                    if (kind == FieldKind.CODE) {
                        val digits = raw.filter { it.isDigit() }.take(6)
                        onValueChange(digits)
                    } else {
                        onValueChange(raw)
                    }
                },
                enabled = enabled,
                singleLine = !multiline,
                minLines = if (multiline) 3 else 1,
                maxLines = maxLines,
                interactionSource = interaction,
                visualTransformation = if (secret && hidden) PasswordVisualTransformation() else VisualTransformation.None,
                cursorBrush = SolidColor(c.accent),
                textStyle = (if (kind == FieldKind.CODE) AppType.codeInput else AppType.bodyUi).copy(color = textColor),
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    capitalization = capitalization,
                    autoCorrectEnabled = plain,
                    imeAction = if (multiline) ImeAction.Default else imeAction,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onSubmitted?.invoke() },
                    onSearch = { onSubmitted?.invoke() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = label
                        if (autofillType != null) contentType = autofillType
                        if (error != null) this.error(error)
                    }
                    .padding(
                        start = 14.dp,
                        top = 12.dp,
                        end = if (secret) 52.dp else 14.dp,
                        bottom = 12.dp,
                    ),
            )
            if (secret) {
                IconButton(
                    onClick = { hidden = !hidden },
                    enabled = enabled,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp),
                ) {
                    Icon(
                        painter = painterResource(if (hidden) LucideR.drawable.lucide_ic_eye else LucideR.drawable.lucide_ic_eye_off),
                        contentDescription = if (hidden) "Show password" else "Hide password",
                        tint = c.muted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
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

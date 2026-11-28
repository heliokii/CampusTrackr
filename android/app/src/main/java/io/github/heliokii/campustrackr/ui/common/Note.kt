package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.inset
import io.github.heliokii.campustrackr.ui.signature.dashedBorder

/** Empty and error states: one sentence, one next step. Dashed when nothing is there yet. */
@Composable
fun Note(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    dashed: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val c = LocalAppColors.current
    val shape = RoundedCornerShape(AppRadius.lg)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.page)
            .inset(c, shape)
            .let { m -> if (dashed) m.dashedBorder(color = c.edge, radius = AppRadius.lg) else m }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = AppType.title.copy(fontSize = 18.sp, color = c.ink))
        Text(body, style = AppType.bodyUi.copy(color = c.text))
        if (action != null) {
            Box(modifier = Modifier.padding(top = 8.dp)) {
                action()
            }
        }
    }
}

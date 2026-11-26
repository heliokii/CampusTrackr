package io.github.heliokii.campustrackr.ui.signature

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.theme.AppColors
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors

val RETURN_STEPS = listOf("Reported", "Claimed", "Approved", "Returned")

/** Always four steps; while only one side of a return has confirmed, step 3 names who still has to ("you", "owner", "finder"). */
fun returnSteps(waitingOn: String? = null): List<String> =
    if (waitingOn == null) {
        RETURN_STEPS
    } else {
        RETURN_STEPS.toMutableList().apply { set(2, "${waitingOn.replaceFirstChar { it.uppercase() }} to confirm") }
    }

private enum class StepState { DONE, CURRENT, TODO }

/** Reported, Claimed, Approved, Returned. Dashed until done; Returned turns orange. */
@Composable
fun ReturnPath(step: Int, modifier: Modifier = Modifier, waitingOn: String? = null) {
    val steps = returnSteps(waitingOn)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Return path" },
    ) {
        val vertical = maxWidth < 680.dp
        if (vertical) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                steps.forEachIndexed { i, label ->
                    val state = when {
                        i + 1 < step -> StepState.DONE
                        i + 1 == step -> StepState.CURRENT
                        else -> StepState.TODO
                    }
                    ReturnStep(
                        n = i + 1,
                        label = label,
                        state = state,
                        last = i == steps.lastIndex,
                        vertical = true,
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth()) {
                steps.forEachIndexed { i, label ->
                    val state = when {
                        i + 1 < step -> StepState.DONE
                        i + 1 == step -> StepState.CURRENT
                        else -> StepState.TODO
                    }
                    ReturnStep(
                        n = i + 1,
                        label = label,
                        state = state,
                        last = i == steps.lastIndex,
                        vertical = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReturnStep(
    n: Int,
    label: String,
    state: StepState,
    last: Boolean,
    vertical: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = LocalAppColors.current
    val orange = state == StepState.CURRENT && last
    val faint = c.ink.copy(alpha = 0.35f)
    val lineColor = if (state == StepState.DONE) c.ink else faint
    val dashed = state != StepState.DONE
    val spoken = when (state) {
        StepState.DONE -> "$label, done"
        StepState.CURRENT -> "$label, current step"
        StepState.TODO -> "$label, not yet"
    }

    val connectorModifier = if (last) {
        modifier
    } else {
        modifier.drawBehind {
            val stroke = 2.dp.toPx()
            val dash = stroke * 3f
            val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f) else null
            if (vertical) {
                val x = 20.dp.toPx()
                drawLine(
                    color = lineColor,
                    start = Offset(x, 40.dp.toPx()),
                    end = Offset(x, size.height + 14.dp.toPx()),
                    strokeWidth = stroke,
                    pathEffect = effect,
                )
            } else {
                val y = 20.dp.toPx()
                drawLine(
                    color = lineColor,
                    start = Offset(40.dp.toPx(), y),
                    end = Offset(size.width, y),
                    strokeWidth = stroke,
                    pathEffect = effect,
                )
            }
        }
    }

    val dot: @Composable () -> Unit = {
        val fill = when {
            orange -> c.accent
            state == StepState.CURRENT -> c.ink
            else -> c.page
        }
        val border = when {
            orange -> c.accent
            state == StepState.TODO -> faint
            else -> c.ink
        }
        val numColor = when (state) {
            StepState.CURRENT -> if (orange) AppColors.OnAccent else c.page
            StepState.TODO -> c.muted
            StepState.DONE -> c.ink
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(fill)
                .border(1.5.dp, border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("$n", style = AppType.stepNumber.copy(color = numColor))
        }
    }

    val textStyle = if (state == StepState.TODO) {
        AppType.bodyUi.copy(color = c.muted)
    } else {
        AppType.bodyUiStrong.copy(color = c.ink)
    }

    if (vertical) {
        Row(
            modifier = connectorModifier.semantics { contentDescription = spoken },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.clearAndSetSemantics { }) { dot() }
            Text(label, style = textStyle, modifier = Modifier.clearAndSetSemantics { })
        }
    } else {
        Column(
            modifier = connectorModifier
                .padding(end = 12.dp)
                .semantics { contentDescription = spoken },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(modifier = Modifier.clearAndSetSemantics { }) { dot() }
            Text(label, style = textStyle, modifier = Modifier.clearAndSetSemantics { })
        }
    }
}

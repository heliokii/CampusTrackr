package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.data.SettingsStore
import io.github.heliokii.campustrackr.theme.AppColors
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.common.SecondaryButton
import io.github.heliokii.campustrackr.ui.common.Wordmark
import io.github.heliokii.campustrackr.ui.signature.Stamp
import kotlinx.coroutines.launch

private val HOME_STEPS = listOf(
    "Report" to "The finder or the owner files a report: photo, category, description, and the building and floor.",
    "Match" to "Search in plain words. The app compares meaning, not just keywords, and suggests likely matches.",
    "Claim and return" to "The owner proves the item is theirs. Once the finder approves, a private chat opens to set a safe handover spot on campus.",
)

/** `/home`: the welcome on first launch (proposed), also opened from Account. */
@Composable
fun HomeScreen(
    settings: SettingsStore,
    canPop: Boolean,
    onPop: () -> Unit,
    onLost: () -> Unit,
    onFound: () -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = c.page,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(start = Gutter, top = 8.dp, end = Gutter, bottom = 40.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (canPop) {
                    IconButton(
                        onClick = onPop,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(LucideR.drawable.lucide_ic_arrow_left),
                            contentDescription = "Back",
                            tint = c.ink,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawLine(
                            color = c.ink,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.5.dp.toPx(),
                        )
                    }
                    .padding(bottom = 12.dp),
            ) {
                Stamp("BatStateU Alangilan · CampusTrackr", color = c.muted)
            }

            Spacer(modifier = Modifier.height(28.dp))

            Box(
                modifier = Modifier.semantics {
                    heading()
                    contentDescription = "CampusTrackr"
                },
            ) {
                Box(modifier = Modifier.clearAndSetSemantics { }) {
                    Wordmark(large = true)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = buildAnnotatedString {
                    append("A lost and found that ")
                    withStyle(
                        SpanStyle(
                            background = c.accent.copy(alpha = 0.22f),
                            textDecoration = TextDecoration.Underline,
                        )
                    ) {
                        append("gets things back to their owners.")
                    }
                    append(" Report it, search it in plain words, prove it’s yours, and arrange the return without giving out your number.")
                },
                style = AppType.lead.copy(color = c.ink),
            )

            Spacer(modifier = Modifier.height(28.dp))

            PrimaryButton(
                label = "I lost something",
                onPressed = {
                    scope.launch { settings.markHomeSeen() }
                    onLost()
                },
            )

            Spacer(modifier = Modifier.height(12.dp))

            SecondaryButton(
                onPressed = {
                    scope.launch { settings.markHomeSeen() }
                    onFound()
                },
            ) {
                Text("I found something")
            }

            Spacer(modifier = Modifier.height(48.dp))

            Text(
                text = "How it gets back",
                style = AppType.title.copy(color = c.ink),
                modifier = Modifier.semantics { heading() },
            )

            Spacer(modifier = Modifier.height(20.dp))

            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                HOME_STEPS.forEachIndexed { idx, (title, body) ->
                    val last = idx == HOME_STEPS.lastIndex
                    val faint = c.ink.copy(alpha = 0.35f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .let { m ->
                                if (last) m else m.drawBehind {
                                    val stroke = 2.dp.toPx()
                                    val dash = stroke * 3f
                                    val x = 24.dp.toPx()
                                    drawLine(
                                        color = faint,
                                        start = Offset(x, 52.dp.toPx()),
                                        end = Offset(x, size.height + 20.dp.toPx()),
                                        strokeWidth = stroke,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f),
                                    )
                                }
                            }
                            .semantics(mergeDescendants = true) { },
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (last) c.accent else c.page)
                                .border(1.5.dp, if (last) c.accent else c.ink, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = AppType.stepNumber.copy(color = if (last) AppColors.OnAccent else c.ink),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = title,
                                style = AppType.title.copy(color = c.ink),
                                modifier = Modifier.padding(top = 10.dp),
                            )
                            Text(
                                text = body,
                                style = AppType.bodyUi.copy(color = c.text),
                            )
                        }
                    }
                }
            }
        }
    }
}

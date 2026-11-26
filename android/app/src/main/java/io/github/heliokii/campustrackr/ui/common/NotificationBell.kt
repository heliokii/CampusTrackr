package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.data.AppNotification
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.NotificationKind
import io.github.heliokii.campustrackr.data.NotificationsController
import io.github.heliokii.campustrackr.theme.AppColors
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.signature.Stamp

/** Header bell with DESIGN.md's badge: orange pill with ink count, hidden at zero. */
@Composable
fun NotificationBell(
    controller: NotificationsController,
    onOpenDashboard: () -> Unit,
    onOpenItem: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalAppColors.current
    val items by controller.items.collectAsState()
    val count = items.count { !it.read }
    var open by remember { mutableStateOf(false) }
    var freshIds by remember { mutableStateOf(emptySet<String>()) }

    IconButton(
        onClick = {
            freshIds = items.filter { !it.read }.map { it.id }.toSet()
            controller.markAllRead()
            open = true
        },
        modifier = modifier
            .size(48.dp)
            .semantics {
                contentDescription = if (count == 0) "Notifications" else "Notifications, $count new"
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(LucideR.drawable.lucide_ic_bell),
                contentDescription = null,
                tint = c.ink,
                modifier = Modifier.size(24.dp),
            )
            if (count > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 9.dp, y = (-7).dp)
                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(c.accent)
                        .padding(horizontal = 5.dp)
                        .clearAndSetSemantics { },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (count > 99) "99+" else "$count",
                        style = AppType.labelSm.copy(color = AppColors.OnAccent, lineHeight = 13.sp),
                    )
                }
            }
        }
    }

    if (open) {
        val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.75f).dp
        SheetFrame(onDismiss = { open = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight),
            ) {
                Text(
                    text = "Notifications",
                    style = AppType.title.copy(color = c.ink),
                    modifier = Modifier
                        .padding(start = Gutter, end = Gutter, top = 8.dp, bottom = 12.dp)
                        .semantics { heading() },
                )
                if (items.isEmpty()) {
                    Text(
                        text = "Nothing yet. You'll hear here when someone claims your report, the finder replies to your claim, or a return is confirmed.",
                        style = AppType.bodyUi.copy(color = c.text),
                        modifier = Modifier.padding(start = Gutter, end = Gutter, bottom = 24.dp),
                    )
                } else {
                    LazyColumn(modifier = Modifier.padding(bottom = 16.dp)) {
                        items(items, key = { it.id }) { n ->
                            NotificationRow(
                                notification = n,
                                fresh = n.id in freshIds,
                                onClick = {
                                    open = false
                                    if (n.kind == NotificationKind.CLAIM_RECEIVED) {
                                        onOpenDashboard()
                                    } else {
                                        onOpenItem(n.itemId)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    notification: AppNotification,
    fresh: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalAppColors.current
    val text = AppNotification.notificationText(notification)
    val whenStr = Format.relativeTime(notification.createdAt)
    val spoken = "${if (fresh) "New. " else ""}$text $whenStr."

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .drawBehind {
                if (fresh) {
                    drawLine(
                        color = c.accent,
                        start = Offset(0f, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = 3.dp.toPx(),
                    )
                }
            }
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .padding(horizontal = Gutter, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = text,
            style = (if (fresh) AppType.bodyUiStrong else AppType.bodyUi).copy(color = c.ink),
            modifier = Modifier.clearAndSetSemantics { },
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clearAndSetSemantics { },
        ) {
            if (fresh) Stamp("New", small = true, color = c.accentInk)
            Stamp(whenStr, small = true, color = c.muted)
        }
    }
}

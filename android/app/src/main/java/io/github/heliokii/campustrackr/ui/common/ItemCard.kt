package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.heliokii.campustrackr.data.Claim
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.Item
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.MatchKind
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.theme.raised
import io.github.heliokii.campustrackr.ui.signature.MatchReason
import io.github.heliokii.campustrackr.ui.signature.Stamp
import io.github.heliokii.campustrackr.ui.signature.StatusTag
import io.github.heliokii.campustrackr.ui.signature.matchReasonText

/** One report in a list: thumbnail left, tag, name, place and time right. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemCard(
    item: Item,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    matched: List<String> = emptyList(),
    kind: MatchKind = MatchKind.NONE,
    /** The approved claim on this student's own report (so they are its finder): the card says what the item screen says. */
    claim: Claim? = null,
    /** Off where the card around this one already says the status. */
    showStatus: Boolean = true,
) {
    val c = LocalAppColors.current
    val b = Places.buildingById(item.buildingId)
    val whenStr = Format.relativeTime(item.createdAt)
    // an open, unclaimed report needs no chip: its Lost or Found tag says it
    val status = if (showStatus && item.status != ItemStatus.ACTIVE) {
        ItemsRepository.statusText(item, claim?.status, claim?.waitingOn(item.status, viewerIsFinder = true))
    } else null
    val place = if (b == null) "" else b.abbr.ifEmpty { b.name }
    val reason = matchReasonText(matched, kind, place)
    val spoken = listOfNotNull(
        "${if (item.lost) "Lost" else "Found"}: ${item.name}",
        "${Format.placeLong(b, item.floor)}, $whenStr",
        status,
        reason,
    ).joinToString(". ")

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(AppRadius.lg)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .raised(c, shape, pressed = pressed)
            .clip(shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onTap)
            .semantics { contentDescription = spoken }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ItemPhoto(item = item, size = 88.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics { },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                StatusTag(lost = item.lost)
                status?.let { StatusChip(it) }
            }
            Text(
                text = item.name,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = AppType.title.copy(fontSize = 18.sp, color = c.ink),
            )
            Stamp("${Format.placeShort(b, item.floor)} · $whenStr", small = true, color = c.muted)
            MatchReason(words = matched, kind = kind, place = place)
        }
    }
}

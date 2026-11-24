package io.github.heliokii.campustrackr.ui.signature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.data.MatchKind
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.LocalAppColors

/** Why a result matched the search: `EXACT WORD · tumbler`, `SAME MEANING`, `SAME BUILDING · CICS`. */
@Composable
fun MatchReason(
    words: List<String>,
    kind: MatchKind = MatchKind.NONE,
    place: String = "",
    modifier: Modifier = Modifier,
) {
    val label = matchReasonText(words, kind, place) ?: return
    val c = LocalAppColors.current
    Box(
        modifier = modifier
            .background(c.tint, RoundedCornerShape(AppRadius.sm))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Stamp(
            text = label,
            small = true,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun matchReasonText(words: List<String>, kind: MatchKind, place: String): String? = when {
    words.isNotEmpty() -> "Exact ${if (words.size > 1) "words" else "word"} · ${words.joinToString(", ")}"
    kind == MatchKind.MEANING -> "Same meaning"
    kind == MatchKind.BUILDING -> if (place.isEmpty()) "Same building" else "Same building · $place"
    else -> null
}

package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.data.Item
import io.github.heliokii.campustrackr.theme.AppRadius
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.signature.Stamp

private val categoryIcons = mapOf(
    "ids-cards" to LucideR.drawable.lucide_ic_id_card,
    "electronics" to LucideR.drawable.lucide_ic_laptop,
    "keys" to LucideR.drawable.lucide_ic_key_round,
    "bags" to LucideR.drawable.lucide_ic_backpack,
    "wallets" to LucideR.drawable.lucide_ic_wallet,
    "bottles" to LucideR.drawable.lucide_ic_cup_soda,
    "school-supplies" to LucideR.drawable.lucide_ic_calculator,
    "books-notes" to LucideR.drawable.lucide_ic_book_open,
    "clothing" to LucideR.drawable.lucide_ic_shirt,
    "accessories" to LucideR.drawable.lucide_ic_glasses,
    "personal" to LucideR.drawable.lucide_ic_package,
    "other" to LucideR.drawable.lucide_ic_circle_question_mark,
)

/** The item's first photo, or a quiet placeholder with its category icon. */
@Composable
fun ItemPhoto(
    item: Item,
    modifier: Modifier = Modifier,
    size: Dp? = null,
) {
    val c = LocalAppColors.current
    val large = size == null
    val radius = if (large) AppRadius.lg else AppRadius.md
    val shape = RoundedCornerShape(radius)
    val url = item.photos.firstOrNull()

    val placeholder: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.tint2),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(categoryIcons[item.categoryId] ?: LucideR.drawable.lucide_ic_circle_question_mark),
                    contentDescription = null,
                    tint = c.muted,
                    modifier = Modifier.size(if (large) 48.dp else 32.dp),
                )
                if (large) Stamp("No photo yet", color = c.muted)
            }
        }
    }

    val boxModifier = modifier
        .let { m ->
            if (size == null) m.fillMaxWidth().aspectRatio(if (url == null) 2f else 4f / 3f)
            else m.size(size)
        }
        .clip(shape)
        .border(1.dp, c.ink.copy(alpha = 0.10f), shape)
        .clearAndSetSemantics { }

    Box(modifier = boxModifier) {
        if (url == null) {
            placeholder()
        } else {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { Box(modifier = Modifier.fillMaxSize().background(c.tint2)) },
                error = { placeholder() },
            )
        }
    }
}

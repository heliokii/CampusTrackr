package io.github.heliokii.campustrackr.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.heliokii.campustrackr.R

@Immutable
data class AppColors(
    val page: Color,
    val tint: Color,
    val tint2: Color,
    val ink: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val accentInk: Color,
    val inverse: Color,
    val inverseText: Color,
    val inverseMuted: Color,
    val danger: Color,
    val isDark: Boolean,
) {
    companion object {
        /** Text on Found-Tag Orange is always Harbor Ink in both themes (5.6:1). */
        val OnAccent = Color(0xFF0F1B2D)

        /** Ticket strip text stays white in both themes. */
        val OnInverse = Color(0xFFFFFFFF)

        val Light = AppColors(
            page = Color(0xFFFFFFFF),
            tint = Color(0xFFF1F4F8),
            tint2 = Color(0xFFE3E9F1),
            ink = Color(0xFF0F1B2D),
            text = Color(0xFF2A3647),
            muted = Color(0xFF5B6879),
            line = Color(0xFFD3DAE4),
            accent = Color(0xFFFF5B1F),
            accentInk = Color(0xFFB93A0B),
            inverse = Color(0xFF0F1B2D),
            inverseText = Color(0xFFD5DDE8),
            inverseMuted = Color(0xFFAAB6C6),
            danger = Color(0xFFC0262D),
            isDark = false,
        )

        val Dark = AppColors(
            page = Color(0xFF0F1B2D),
            tint = Color(0xFF1A2940),
            tint2 = Color(0xFF22324A),
            ink = Color(0xFFFFFFFF),
            text = Color(0xFFC9D3E0),
            muted = Color(0xFFAAB6C6),
            line = Color(0xFF33445E),
            accent = Color(0xFFFF5B1F),
            accentInk = Color(0xFFFF7A45),
            inverse = Color(0xFF22324A),
            inverseText = Color(0xFFC9D3E0),
            inverseMuted = Color(0xFFAAB6C6),
            danger = Color(0xFFFF8A80),
            isDark = true,
        )
    }
}

val LocalAppColors = staticCompositionLocalOf { AppColors.Light }

@OptIn(ExperimentalTextApi::class)
object AppType {
    private val ibmPlexMono = FontFamily(
        Font(resId = R.font.ibm_plex_mono_medium, weight = FontWeight.Medium)
    )

    private fun archivoFamily(weight: Int, width: Float): FontFamily = FontFamily(
        Font(
            resId = R.font.archivo,
            weight = FontWeight(weight.coerceIn(100, 900)),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight),
                FontVariation.width(width),
            ),
        )
    )

    private fun archivo(
        sizeSp: Float,
        weight: Int,
        width: Float = 100f,
        height: Float = 1.5f,
        trackingEm: Float = 0f,
        tabular: Boolean = false,
    ): TextStyle = TextStyle(
        fontFamily = archivoFamily(weight, width),
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * height).sp,
        letterSpacing = trackingEm.em,
        fontWeight = FontWeight(weight.coerceIn(100, 900)),
        fontFeatureSettings = if (tabular) "tnum" else null,
    )

    private fun mono(sizeSp: Float, trackingEm: Float): TextStyle = TextStyle(
        fontFamily = ibmPlexMono,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 1.4f).sp,
        letterSpacing = trackingEm.em,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
    )

    val wordmarkSm = archivo(20f, 800, width = 112f, height = 1f, trackingEm = -0.045f)
    val wordmark = archivo(40f, 800, width = 112f, height = 0.88f, trackingEm = -0.045f)
    val pageTitle = archivo(26f, 760, width = 108f, height = 1.1f, trackingEm = -0.025f)
    val title = archivo(20f, 700, width = 104f, height = 1.25f, trackingEm = -0.01f)
    val lead = archivo(18f, 400)
    val bodyUi = archivo(16f, 400)
    val bodyUiStrong = archivo(16f, 600)
    val bodySm = archivo(14f, 400)
    val button = archivo(16f, 600, height = 1.2f)
    val barTitle = archivo(17f, 600, height = 1.2f)
    val tagValue = archivo(15.5f, 600, height = 1.35f)
    val ticketNumber = archivo(21f, 800, width = 120f, height = 1f)
    val stepNumber = archivo(17f, 800, width = 120f, height = 1f, tabular = true)

    val label = mono(12f, 0.08f)
    val labelSm = mono(11f, 0.07f)
    val codeInput = mono(20f, 0.3f)
}

object AppRadius {
    val xs = 5.dp
    val sm = 6.dp
    val md = 9.dp
    val tabs = 12.dp
    val lg = 14.dp
    val search = 16.dp
    val xl = 18.dp
    val xxl = 22.dp
}

object AppMotion {
    val HouseEasing = CubicBezierEasing(0.22f, 0.8f, 0.24f, 1f)
    const val QuickMs = 150
    const val OpenMs = 250

    fun isReduced(context: Context): Boolean = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)

    @Composable
    fun duration(ms: Int): Int {
        val context = LocalContext.current
        return if (isReduced(context)) 0 else ms
    }
}

val Gutter = 16.dp

enum class ThemeSetting { SYSTEM, LIGHT, DARK }

object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node(), DrawModifierNode {
        override fun ContentDrawScope.draw() {
            drawContent()
        }
    }

    override fun hashCode(): Int = -1
    override fun equals(other: Any?): Boolean = other === this
}

@Composable
fun CampusTrackrTheme(
    themeSetting: ThemeSetting = ThemeSetting.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (themeSetting) {
        ThemeSetting.SYSTEM -> isSystemInDarkTheme()
        ThemeSetting.LIGHT -> false
        ThemeSetting.DARK -> true
    }
    val colors = if (dark) AppColors.Dark else AppColors.Light
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = colors.ink,
            onPrimary = colors.page,
            secondary = colors.ink,
            onSecondary = colors.page,
            error = colors.danger,
            onError = colors.page,
            background = colors.page,
            onBackground = colors.text,
            surface = colors.page,
            onSurface = colors.text,
        )
    } else {
        lightColorScheme(
            primary = colors.ink,
            onPrimary = colors.page,
            secondary = colors.ink,
            onSecondary = colors.page,
            error = colors.danger,
            onError = colors.page,
            background = colors.page,
            onBackground = colors.text,
            surface = colors.page,
            onSurface = colors.text,
        )
    }

    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalIndication provides NoIndication,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}

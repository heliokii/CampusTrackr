package io.github.heliokii.campustrackr

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.heliokii.campustrackr.theme.AppColors
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/** WCAG 2.2 AA pairs from DESIGN.md, so a palette change can't quietly drop below them. */
class TokensContrastTest {
    private fun ratio(a: Color, b: Color): Double {
        val x = a.luminance() + 0.05
        val y = b.luminance() + 0.05
        return (max(x, y) / min(x, y)).toDouble()
    }

    private fun check(theme: String, name: String, fg: Color, bg: Color, min: Double) {
        val r = ratio(fg, bg)
        assertTrue("$theme $name is %.2f:1, needs %.1f:1".format(r, min), r >= min)
    }

    private fun checkTheme(theme: String, c: AppColors) {
        for ((surface, bg) in listOf("page" to c.page, "tint" to c.tint, "tint2" to c.tint2)) {
            check(theme, "ink on $surface", c.ink, bg, 4.5)
            check(theme, "text on $surface", c.text, bg, 4.5)
            check(theme, "muted on $surface", c.muted, bg, 4.5)
        }
        for ((surface, bg) in listOf("page" to c.page, "tint" to c.tint)) {
            check(theme, "accentInk on $surface", c.accentInk, bg, 4.5)
            check(theme, "danger on $surface", c.danger, bg, 4.5)
            check(theme, "edge on $surface", c.edge, bg, 3.0)
            check(theme, "focus on $surface", c.focus, bg, 3.0)
        }
        check(theme, "page on ink (primary button)", c.page, c.ink, 4.5)
        check(theme, "inverseText on inverse", c.inverseText, c.inverse, 4.5)
        check(theme, "inverseMuted on inverse", c.inverseMuted, c.inverse, 4.5)
        check(theme, "OnInverse on inverse", AppColors.OnInverse, c.inverse, 4.5)
        check(theme, "OnAccent on accent", AppColors.OnAccent, c.accent, 4.5)
    }

    @Test fun lightPalettePassesAa() = checkTheme("light", AppColors.Light)

    @Test fun darkPalettePassesAa() = checkTheme("dark", AppColors.Dark)
}

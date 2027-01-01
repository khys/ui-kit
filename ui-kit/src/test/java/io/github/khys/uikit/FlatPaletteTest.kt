package io.github.khys.uikit

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class FlatPaletteTest {
    private fun luminance(c: Color): Double {
        fun f(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * f(c.red) + 0.7152 * f(c.green) + 0.0722 * f(c.blue)
    }
    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = max(luminance(a), luminance(b)) to min(luminance(a), luminance(b))
        return (hi + 0.05) / (lo + 0.05)
    }
    @Test fun textIsReadableOnBackgroundAndSurface() {
        for (p in listOf(FlatPalettes.Light, FlatPalettes.Dark, FlatPalettes.CreamLight)) {
            assertTrue(contrast(p.text, p.background) >= 4.5)
            assertTrue(contrast(p.text, p.surface) >= 4.5)
            assertTrue(contrast(p.muted, p.surface) >= 4.5)
            assertTrue(contrast(p.secondaryButtonText, p.secondaryFill) >= 4.5)
        }
    }
}

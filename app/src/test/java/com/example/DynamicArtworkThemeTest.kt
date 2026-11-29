package com.example

import com.example.ui.theme.extractSoftPaletteFromPixels
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicArtworkThemeTest {

    @Test
    fun neonRedArtworkIsNormalizedIntoSoftNonNeonPalette() {
        // Pure neon red #FFFF0000
        val pixels = IntArray(400) { 0xFFFF0000.toInt() }
        val palette = extractSoftPaletteFromPixels(pixels)
        assertNotNull(palette)

        val p = palette!!.primary
        val maxChannel = maxOf(p.red, p.green, p.blue)
        val minChannel = minOf(p.red, p.green, p.blue)
        val saturationApprox = (maxChannel - minChannel) / maxChannel.coerceAtLeast(0.01f)

        assertTrue("Primary red should remain warmest channel", p.red > p.green && p.red > p.blue)
        assertTrue("Primary should stay soft and pastel (minChannel=$minChannel)", minChannel > 0.35f)
        assertTrue("Saturation should stay soft, non-neon ($saturationApprox)", saturationApprox < 0.65f)
    }

    @Test
    fun monochromeArtworkFallsBackToCalmSlatePalette() {
        val pixels = IntArray(400) { 0xFF2B2B2B.toInt() }
        val palette = extractSoftPaletteFromPixels(pixels)
        assertNotNull(palette)
        assertTrue(palette!!.primary.blue >= palette.primary.red)
    }
}

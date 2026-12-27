package com.jarves.mh.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageMagicEditorTest {
    private fun solidGrid(width: Int, height: Int, color: Int): SelectionPixelGrid =
        SelectionPixelGrid(width, height, IntArray(width * height) { color })

    @Test
    fun `magic wand selects only connected matching region`() {
        val white = 0xFFFFFFFF.toInt()
        val red = 0xFFFF0000.toInt()
        val grid = solidGrid(10, 10, white)
        // Paint a 3x3 red square in the center (3..5, 3..5)
        for (y in 3..5) for (x in 3..5) grid.pixels[y * 10 + x] = red
        // Paint a disconnected red pixel in corner (0,0)
        grid.pixels[0] = red

        val mask = magicWandSelect(grid, seedX = 4, seedY = 4, tolerance = 25f, addToExisting = false)
        assertEquals(9, countSelectedPixels(mask))
        assertTrue(mask[4 * 10 + 4])
        assertFalse(mask[0]) // disconnected corner is not selected
        assertFalse(mask[2 * 10 + 4]) // white border is not selected
    }

    @Test
    fun `object select box isolates contrasting foreground object`() {
        val bg = 0xFF8B5A2B.toInt() // wooden table brown
        val fg = 0xFFF5F5F5.toInt() // white raita bowl
        val grid = solidGrid(20, 20, bg)
        for (y in 7..13) for (x in 7..13) grid.pixels[y * 20 + x] = fg

        val mask = objectSelectBox(grid, x0 = 4, y0 = 4, x1 = 16, y1 = 16, addToExisting = false)
        assertTrue(mask[10 * 20 + 10]) // center of object selected
        assertFalse(mask[4 * 20 + 4]) // table corner background excluded
        assertTrue(countSelectedPixels(mask) in 40..60)
    }

    @Test
    fun `paint mask circle adds and erases pixels accurately`() {
        val added = paintMaskCircle(10, 10, centerX = 5, centerY = 5, radius = 2, value = true, existing = null)
        assertTrue(countSelectedPixels(added) > 5)
        assertTrue(added[5 * 10 + 5])

        val erased = paintMaskCircle(10, 10, centerX = 5, centerY = 5, radius = 1, value = false, existing = added)
        assertFalse(erased[5 * 10 + 5])
        assertTrue(countSelectedPixels(erased) < countSelectedPixels(added))
    }
}

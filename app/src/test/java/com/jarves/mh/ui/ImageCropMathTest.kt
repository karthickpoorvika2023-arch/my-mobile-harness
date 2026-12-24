package com.jarves.mh.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCropMathTest {

    @Test
    fun `toPixelBounds maps normalized fractions within image dimensions`() {
        val rect = NormalizedCropRect(left = 0.25f, top = 0.2f, right = 0.75f, bottom = 0.7f)
        val px = rect.toPixelBounds(imageWidth = 1000, imageHeight = 500)
        assertEquals(250, px.left)
        assertEquals(100, px.top)
        assertEquals(500, px.width)
        assertEquals(250, px.height)
    }

    @Test
    fun `clamped enforces minimum size and unit bounds`() {
        val clamped = NormalizedCropRect(left = -0.2f, top = 0.99f, right = -0.1f, bottom = 1.4f)
            .clamped(minSize = 0.1f)
        assertTrue(clamped.left >= 0f)
        assertTrue(clamped.right <= 1f)
        assertTrue(clamped.top >= 0f)
        assertTrue(clamped.bottom <= 1f)
        assertTrue(clamped.width >= 0.099f)
        assertTrue(clamped.height >= 0.099f)
    }

    @Test
    fun `computeFittedImageBounds letterboxes tall portrait image horizontally`() {
        val bounds = computeFittedImageBounds(
            containerWidth = 1000f,
            containerHeight = 1000f,
            imageWidth = 500f,
            imageHeight = 1000f,
        )
        assertEquals(250f, bounds.left, 0.5f)
        assertEquals(0f, bounds.top, 0.5f)
        assertEquals(500f, bounds.width, 0.5f)
        assertEquals(1000f, bounds.height, 0.5f)
    }

    @Test
    fun `computeFittedImageBounds letterboxes wide landscape image vertically`() {
        val bounds = computeFittedImageBounds(
            containerWidth = 1000f,
            containerHeight = 1000f,
            imageWidth = 2000f,
            imageHeight = 1000f,
        )
        assertEquals(0f, bounds.left, 0.5f)
        assertEquals(250f, bounds.top, 0.5f)
        assertEquals(1000f, bounds.width, 0.5f)
        assertEquals(500f, bounds.height, 0.5f)
    }

    @Test
    fun `hitTestCropHandle detects corners edges inside and outside`() {
        val bounds = ImageDisplayBounds(left = 100f, top = 100f, width = 400f, height = 400f)
        val rect = NormalizedCropRect(left = 0.25f, top = 0.25f, right = 0.75f, bottom = 0.75f)
        // Rect in screen px: left=200, top=200, right=400, bottom=400
        assertEquals(
            CropHandle.TOP_LEFT,
            hitTestCropHandle(204f, 202f, rect, bounds, cornerRadiusPx = 30f, edgeSlopPx = 20f),
        )
        assertEquals(
            CropHandle.BOTTOM_RIGHT,
            hitTestCropHandle(396f, 398f, rect, bounds, cornerRadiusPx = 30f, edgeSlopPx = 20f),
        )
        assertEquals(
            CropHandle.LEFT,
            hitTestCropHandle(200f, 300f, rect, bounds, cornerRadiusPx = 30f, edgeSlopPx = 20f),
        )
        assertEquals(
            CropHandle.BOTTOM,
            hitTestCropHandle(300f, 402f, rect, bounds, cornerRadiusPx = 30f, edgeSlopPx = 20f),
        )
        assertEquals(
            CropHandle.INSIDE,
            hitTestCropHandle(300f, 300f, rect, bounds, cornerRadiusPx = 30f, edgeSlopPx = 20f),
        )
        assertNull(
            hitTestCropHandle(10f, 10f, rect, bounds, cornerRadiusPx = 30f, edgeSlopPx = 20f),
        )
    }

    @Test
    fun `dragCropRect moves inside box without resizing or leaving image`() {
        val rect = NormalizedCropRect(left = 0.2f, top = 0.2f, right = 0.6f, bottom = 0.5f)
        val moved = dragCropRect(rect, CropHandle.INSIDE, deltaX = 0.9f, deltaY = -0.5f)
        assertEquals(0.6f, moved.left, 0.001f)
        assertEquals(1.0f, moved.right, 0.001f)
        assertEquals(0.0f, moved.top, 0.001f)
        assertEquals(0.3f, moved.bottom, 0.001f)
        assertNotNull(moved)
    }

    @Test
    fun `dragCropRect prevents corner handle from collapsing below minimum`() {
        val rect = NormalizedCropRect(left = 0.2f, top = 0.2f, right = 0.5f, bottom = 0.5f)
        val dragged = dragCropRect(rect, CropHandle.TOP_LEFT, deltaX = 0.9f, deltaY = 0.9f, minFraction = 0.1f)
        assertEquals(0.4f, dragged.left, 0.001f)
        assertEquals(0.4f, dragged.top, 0.001f)
        assertEquals(0.5f, dragged.right, 0.001f)
        assertEquals(0.5f, dragged.bottom, 0.001f)
    }
}

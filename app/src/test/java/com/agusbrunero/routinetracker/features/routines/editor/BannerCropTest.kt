package com.agusbrunero.routinetracker.features.routines.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BannerCropTest {
    @Test fun portraitCanReachBothEndsButCannotRevealEmptySpace() {
        val crop = BannerCrop(600, 1200)
        assertEquals(500, crop.top)
        assertEquals(200, crop.pixelHeight)
        assertEquals(0, crop.transform(1f, panY = 3f).top)
        assertEquals(1000, crop.transform(1f, panY = -3f).top)
        assertEquals(crop, crop.transform(1f, panX = 2f))
    }

    @Test fun panoramaCanPanSidewaysAndZoomOutToFit() {
        val crop = BannerCrop(1800, 300)
        assertEquals(450, crop.left)
        assertEquals(0, crop.transform(1f, panX = 1f).left)
        assertEquals(900, crop.transform(1f, panX = -1f).left)
        val zoomed = crop.transform(10f, panY = 2f)
        assertEquals(BannerCrop.MAX_ZOOM, zoomed.zoom)
        assertEquals(0, zoomed.top)
        assertEquals(crop, zoomed.transform(0.5f))
    }

    @Test fun pinchKeepsThePixelUnderTheFingers() {
        val start = BannerCrop(900, 600)
        val next = start.transform(2f, pivotX = 0.25f, pivotY = -0.1f)
        assertEquals(start.centerX + start.width / 4, next.centerX + next.width / 4, 0.001f)
        assertEquals(start.centerY - start.width / 10, next.centerY - next.width / 10, 0.001f)
        assertEquals(225, next.transform(2f, panX = 1f).centerX.toInt())
    }

    @Test fun oddAndTinyImagesKeepPositivePixelBounds() {
        for (source in listOf(BannerCrop(1, 1), BannerCrop(2133, 1), BannerCrop(641, 961))) {
            for (zoom in listOf(1f, 1.11f, 4.9f, 5f)) {
                val crop = source.transform(zoom, -10f, -10f)
                assertTrue(crop.pixelWidth > 0 && crop.pixelHeight > 0)
                assertTrue(crop.left in 0..source.sourceWidth - crop.pixelWidth)
                assertTrue(crop.top in 0..source.sourceHeight - crop.pixelHeight)
            }
        }
    }
}

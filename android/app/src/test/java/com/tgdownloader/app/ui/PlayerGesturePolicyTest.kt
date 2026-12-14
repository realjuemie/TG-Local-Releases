package com.tgdownloader.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerGesturePolicyTest {
    @Test fun adaptiveFullscreenRespectsDisplayRotation() {
        assertEquals(false, playerIsLandscape(1080, 1920, 0))
        assertEquals(true, playerIsLandscape(1920, 1080, 0))
        assertEquals(false, playerIsLandscape(1920, 1080, 90))
        assertEquals(false, playerIsLandscape(1920, 1080, -90))
        assertEquals(true, playerIsLandscape(1080, 1920, 270))
        assertEquals(false, playerIsLandscape(1000, 1000, 0))
        assertEquals(null, playerIsLandscape(0, 1080, 0))
    }
    @Test fun fineSliderUsesTenThousandStepsWithoutPercentTruncation() {
        assertEquals(720L, playerSliderPosition(1, 10000, 7_200_000))
        assertEquals(3_600_000L, playerSliderPosition(5000, 10000, 7_200_000))
        assertEquals(0L, playerSliderPosition(-1, 10000, 1000))
        assertEquals(1000L, playerSliderPosition(10001, 10000, 1000))
        assertEquals(0L, playerSliderPosition(100, 0, 1000))
    }
    @Test fun doubleTapUsesThreeNonOverlappingZones() {
        assertEquals(-1, playerTapZone(40f, 300f))
        assertEquals(0, playerTapZone(100f, 300f))
        assertEquals(0, playerTapZone(150f, 300f))
        assertEquals(0, playerTapZone(200f, 300f))
        assertEquals(1, playerTapZone(290f, 300f))
        assertEquals(0, playerTapZone(10f, 0f))
    }
    @Test fun screenDragIsBoundedAndRelativeToTheGestureStart() {
        assertEquals(90_000, playerDragPosition(60_000, 100f, 400f, 600_000))
        assertEquals(0, playerDragPosition(10_000, -400f, 400f, 600_000))
        assertEquals(30_000, playerDragPosition(20_000, 400f, 400f, 30_000))
        assertEquals(60_000, playerDragPosition(60_000, Float.NaN, 400f, 600_000))
        assertEquals(0, playerDragPosition(60_000, 100f, 400f, 0))
    }
}

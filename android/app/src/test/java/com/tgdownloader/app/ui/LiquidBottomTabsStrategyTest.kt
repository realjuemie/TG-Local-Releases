package com.tgdownloader.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LiquidBottomTabsStrategyTest {
    @Test
    fun `android 13 and newer use full liquid rendering`() {
        assertEquals(
            LiquidDockRenderStrategy.FullLiquid,
            liquidDockRenderStrategy(33),
        )
        assertEquals(
            LiquidDockRenderStrategy.FullLiquid,
            liquidDockRenderStrategy(37),
        )
    }

    @Test
    fun `android 12 uses gaussian backdrop rendering`() {
        assertEquals(
            LiquidDockRenderStrategy.Gaussian,
            liquidDockRenderStrategy(31),
        )
        assertEquals(
            LiquidDockRenderStrategy.Gaussian,
            liquidDockRenderStrategy(32),
        )
    }

    @Test
    fun `android 11 and older use render effect free frosted rendering`() {
        assertEquals(
            LiquidDockRenderStrategy.Frosted,
            liquidDockRenderStrategy(30),
        )
        assertEquals(
            LiquidDockRenderStrategy.Frosted,
            liquidDockRenderStrategy(26),
        )
    }
}

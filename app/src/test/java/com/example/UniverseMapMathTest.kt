package com.example

import com.example.data.model.UniverseMapMath
import com.example.data.model.UniverseZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UniverseMapMathTest {

    @Test
    fun clampZoom_boundsWithinMinAndMax() {
        assertEquals(UniverseMapMath.MIN_ZOOM, UniverseMapMath.clampZoom(0.1f), 0.0001f)
        assertEquals(UniverseMapMath.MAX_ZOOM, UniverseMapMath.clampZoom(9.9f), 0.0001f)
        assertEquals(1.4f, UniverseMapMath.clampZoom(1.4f), 0.0001f)
    }

    @Test
    fun clampPan_boundsSymmetrically() {
        val clampedHigh = UniverseMapMath.clampPan(9999f, 1000f, 1f)
        val clampedLow = UniverseMapMath.clampPan(-9999f, 1000f, 1f)
        assertEquals(550f, clampedHigh, 0.001f)
        assertEquals(-550f, clampedLow, 0.001f)
        assertEquals(120f, UniverseMapMath.clampPan(120f, 1000f, 1f), 0.001f)
    }

    @Test
    fun hitTestZone_detectsExactPlanetCenterAndEmptySpace() {
        val cx = 500f
        val cy = 500f
        val radiusScale = 440f
        val mystery = UniverseZone.MYSTERY_DIMENSION
        val tapX = cx + mystery.mapX * radiusScale
        val tapY = cy + mystery.mapY * radiusScale

        assertEquals(
            mystery,
            UniverseMapMath.hitTestZone(tapX, tapY, cx, cy, radiusScale, 0f, 0f, 1f)
        )
        assertNull(
            UniverseMapMath.hitTestZone(cx, cy, cx, cy, radiusScale, 0f, 0f, 1f)
        )
    }

    @Test
    fun zoneFromId_fallsBackToSocialGalaxy() {
        assertEquals(UniverseZone.CREATOR_GALAXY, UniverseZone.fromId("CREATOR_GALAXY"))
        assertEquals(UniverseZone.LIVE_EVENT_GALAXY, UniverseZone.fromId("LIVE_EVENT_GALAXY"))
        assertEquals(UniverseZone.SOCIAL_GALAXY, UniverseZone.fromId("UNKNOWN_ZONE"))
        assertEquals(UniverseZone.SOCIAL_GALAXY, UniverseZone.fromId(null))
        assertEquals(7, UniverseZone.entries.size)
    }
}

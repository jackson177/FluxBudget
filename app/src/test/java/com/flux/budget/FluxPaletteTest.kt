package com.flux.budget

import org.junit.Assert.assertEquals
import org.junit.Test

class FluxPaletteTest {
    @Test fun matchesFluxChannelBlending() {
        assertEquals(0xff18222c.toInt(), tone(0xff101a24.toInt(), 0xff202a34.toInt(), .5f))
        assertEquals(0xff1c1c1e.toInt(), tone(0xff1c1c1e.toInt(), 0xffaabbcc.toInt(), 0f))
        assertEquals(0xffaabbcc.toInt(), tone(0xff1c1c1e.toInt(), 0xffaabbcc.toInt(), 1f))
    }
}

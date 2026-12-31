package com.flux.budget

import org.junit.Test
import org.junit.Assert.*

class DockMetricsTest {
    @Test fun weatherPillGeometryAndIconSelection() {
        for(i in 0..3) assertEquals(64f,fluxPillWidth(i.toFloat()),.001f)
        assertEquals(80f,fluxPillWidth(1.5f),.001f)
        assertTrue(fluxCoversTab(2f,2,100f))
        assertFalse(fluxCoversTab(2f,1,100f))
        assertFalse(fluxCoversTab(1.5f,1,100f))
        assertFalse(fluxCoversTab(1.5f,2,100f))
        assertTrue(fluxCoversTab(1.2f,1,100f))
    }
}

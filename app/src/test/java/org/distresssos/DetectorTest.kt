package org.distresssos

import org.junit.Assert.*
import org.junit.Test

class DetectorTest {
    @Test fun oneSpikeIsIgnored() = assertFalse(Detector().onScore(0.9f, false, 0))

    @Test fun repeatedScreamAlertsOnce() {
        val d = Detector()
        d.onScore(0.9f, false, 0)
        assertTrue(d.onScore(0.9f, false, 1000))
        d.onScore(0.9f, false, 2000)
        assertFalse(d.onScore(0.9f, false, 3000))
    }

    @Test fun mediaNeedsHigherScore() {
        val d = Detector()
        d.onScore(0.5f, true, 0)
        assertFalse(d.onScore(0.5f, true, 1000))
    }
}

package org.distresssos

/** Free fall, then impact, then lying still. Input is acceleration size in g. */
class FallDetector {
    private var freeFall: Long? = null
    private var impact: Long? = null

    fun onSample(g: Float, now: Long): Boolean {
        val hit = impact
        if (hit != null) {
            if (now - hit < 1000) return false          // let the bounce settle
            if (g !in 0.8f..1.2f) { impact = null; return false }  // still moving
            if (now - hit < 6000) return false
            impact = null
            return true
        }
        if (g < 0.4f) freeFall = now
        else if (g > 2.5f && freeFall?.let { now - it < 1000 } == true) {
            impact = now
            freeFall = null
        }
        return false
    }
}

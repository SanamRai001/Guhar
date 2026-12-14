package org.distresssos

/** Decides when sound scores mean distress. No Android code, so it is easy to test. */
class Detector(
    private val threshold: Float = 0.35f,
    private val mediaThreshold: Float = 0.7f,
    private val windowMs: Long = 3000,
    private val cooldownMs: Long = 60_000,
) {
    private val hits = ArrayDeque<Long>()
    private var lastAlert: Long? = null

    fun onScore(scream: Float, mediaPlaying: Boolean, now: Long): Boolean {
        // Be stricter, but never deaf, while the phone plays media.
        if (scream < if (mediaPlaying) mediaThreshold else threshold) return false
        hits.addLast(now)
        while (now - hits.first() > windowMs) hits.removeFirst()
        if (hits.size < 2) return false
        if (lastAlert?.let { now - it < cooldownMs } == true) return false
        lastAlert = now
        hits.clear()
        return true
    }
}

package com.speedguard

import com.speedguard.core.*
import com.speedguard.data.SpeedLimitProvider
import org.junit.Assert.*
import org.junit.Test

class AlertEngineTest {
    /** Feeds 1 Hz fixes; returns events in order. */
    private fun run(e: AlertEngine, limit: Int?, speeds: List<Double>, acc: Float = 5f, t0: Long = 0): List<AlertEvent> =
        speeds.mapIndexedNotNull { i, s -> e.onFix(s, acc, limit, t0 + i * 1000L) }

    @Test fun thresholdIsLimitMinus5ForEveryRoad() {
        val e = AlertEngine()
        for ((limit, thr) in listOf(40 to 35, 60 to 55, 80 to 75, 100 to 95, 120 to 115)) assertEquals(thr.toDouble(), e.threshold(limit), 0.0)
    }
    @Test fun alertFiresExactlyAtLimitMinus5() {
        for (limit in listOf(40, 60, 80, 100, 120)) {
            val e = AlertEngine()
            assertTrue(run(e, limit, List(5) { (limit - 6).toDouble() }).isEmpty())          // 6 below: silent
            val ev = run(e, limit, List(3) { (limit - 5).toDouble() }, t0 = 10_000)           // 5 below: Level 1
            assertEquals(Level.APPROACHING, ev.first().level)
        }
    }
    @Test fun singleNoisyFixDoesNotTrigger() {
        val e = AlertEngine()
        assertTrue(run(e, 80, listOf(70.0, 70.0, 79.0, 70.0, 70.0)).isEmpty())
    }
    @Test fun poorAccuracyFixesAreIgnored() {
        val e = AlertEngine()
        assertTrue(run(e, 80, List(10) { 90.0 }, acc = 60f).isEmpty())
    }
    @Test fun unknownLimitNeverAlerts() {
        val e = AlertEngine()
        assertTrue(run(e, null, List(10) { 200.0 }).isEmpty())
    }
    @Test fun escalationThroughAllThreeLevels() {
        val e = AlertEngine()
        val ev = run(e, 80, listOf(75.0, 75.0, 80.0, 80.0, 82.0, 82.0))
        assertEquals(listOf(Level.APPROACHING, Level.REACHED, Level.EXCEEDED), ev.map { it.level })
    }
    @Test fun noSpamThenRepeatsAfterInterval() {
        val e = AlertEngine(repeatMs = 20_000)
        val ev = run(e, 80, List(45) { 76.0 })             // 45 s above threshold
        assertEquals(3, ev.size)                            // t=1s, 21s, 41s
    }
    @Test fun resetsBelowThresholdAndAlertsAgain() {
        val e = AlertEngine()
        assertEquals(1, run(e, 80, listOf(76.0, 76.0)).size)
        assertTrue(run(e, 80, listOf(60.0, 60.0, 60.0), t0 = 5_000).isEmpty())
        assertEquals(Level.NONE, e.level)
        assertEquals(1, run(e, 80, listOf(76.0, 76.0), t0 = 10_000).size)
    }
    @Test fun roadTransitionUpdatesLimit() {
        val e = AlertEngine()
        run(e, 100, List(3) { 96.0 })                       // approaching on a 100 road
        val after = run(e, 60, List(3) { 96.0 }, t0 = 10_000) // exit to a 60 road at same speed
        assertEquals(Level.EXCEEDED, after.first().level)
    }
    @Test fun customMargin() {
        val e = AlertEngine(marginKmh = 10.0)
        assertTrue(run(e, 80, List(3) { 71.0 }).isEmpty())
        assertEquals(Level.APPROACHING, run(e, 80, List(3) { 70.0 }, t0 = 5_000).first().level)
    }
    @Test fun maxspeedParsing() {
        assertEquals(80, SpeedLimitProvider.parseMaxspeed("80"))
        assertEquals(97, SpeedLimitProvider.parseMaxspeed("60 mph"))
        assertNull(SpeedLimitProvider.parseMaxspeed("signals")); assertNull(SpeedLimitProvider.parseMaxspeed(null))
    }
    @Test fun spokenMessagesMatchSpec() {
        val s = Messages.spoken(AlertEvent(Level.APPROACHING, 75, 80), Units.KMH)
        assertEquals("Attention! You are approaching the speed limit. The road limit is 80 kilometers per hour. Please maintain a safe speed.", s)
    }
}

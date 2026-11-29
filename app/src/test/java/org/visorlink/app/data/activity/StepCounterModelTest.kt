package org.visorlink.app.data.activity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StepCounterModelTest {

    private val day = "2026-11-07"
    private val now = 1_000_000L * 1000

    @Test
    fun `first run starts from zero and takes the counter as baseline`() {
        val sample = StepCounterModel.onSample(
            saved = StepSampleState(),
            bootCount = 12, bootDayKey = day, cumulative = 4321, nowMs = now, dayKey = day
        )
        assertEquals(0, sample.todaySteps)
        assertEquals(4321, sample.state.baseline)
        assertEquals(12, sample.state.bootCount)
    }

    @Test
    fun `same day accumulates delta from baseline`() {
        val saved = StepSampleState(baseline = 1000, bootCount = 12, lastDay = day, lastSteps = 500, lastSampleAt = now)
        val sample = StepCounterModel.onSample(saved, 12, day, 1750, now + 60_000, day)
        assertEquals(1250, sample.todaySteps)
        assertEquals(1750, sample.state.baseline)
    }

    @Test
    fun `counter going down never reduces the day total or lowers baseline`() {
        val saved = StepSampleState(baseline = 1000, bootCount = 12, lastDay = day, lastSteps = 500, lastSampleAt = now)
        val glitch = StepCounterModel.onSample(saved, 12, day, 900, now + 60_000, day)
        assertEquals(500, glitch.todaySteps)
        assertEquals(1000, glitch.state.baseline)
        // После восстановления счётчика до 1200 дельта считается от 1000, а не от 900
        val recovered = StepCounterModel.onSample(glitch.state, 12, day, 1200, now + 120_000, day)
        assertEquals(700, recovered.todaySteps)
    }

    @Test
    fun `new day takes steps since last sample`() {
        val saved = StepSampleState(baseline = 5000, bootCount = 12, lastDay = "2026-11-06", lastSteps = 8000, lastSampleAt = now)
        val sample = StepCounterModel.onSample(saved, 12, day, 6200, now + 3_600_000, day)
        assertEquals(1200, sample.todaySteps)
    }

    @Test
    fun `new day after multi-day gap starts from zero`() {
        val saved = StepSampleState(baseline = 5000, bootCount = 12, lastDay = "2026-11-01", lastSteps = 8000, lastSampleAt = now)
        val sample = StepCounterModel.onSample(saved, 12, day, 25000, now + 5 * 24 * 3_600_000L, day)
        assertEquals(0, sample.todaySteps)
        assertEquals(25000, sample.state.baseline)
    }

    @Test
    fun `reboot today preserves today steps and adds post-boot steps`() {
        val saved = StepSampleState(baseline = 4000, bootCount = 11, lastDay = day, lastSteps = 3000, lastSampleAt = now)
        val sample = StepCounterModel.onSample(saved, 12, day, 900, now + 60_000, day)
        assertEquals(3900, sample.todaySteps)
        assertEquals(12, sample.state.bootCount)
        assertEquals(3900, sample.state.lastSteps)
    }

    @Test
    fun `unsupported bootCount (-1) still accumulates same-day steps`() {
        val first = StepCounterModel.onSample(StepSampleState(), -1, day, 1000, now, day)
        assertEquals(0, first.todaySteps)
        val second = StepCounterModel.onSample(first.state, -1, day, 1450, now + 60_000, day)
        assertEquals(450, second.todaySteps)
    }

    @Test
    fun `reboot before today starts the day from zero`() {
        val yesterday = "2026-11-06"
        val saved = StepSampleState(baseline = 4000, bootCount = 11, lastDay = yesterday, lastSteps = 3000, lastSampleAt = now)
        val sample = StepCounterModel.onSample(saved, 12, yesterday, 900, now, day)
        assertEquals(0, sample.todaySteps)
    }

    @Test
    fun `next threshold walks the ladder`() {
        assertEquals(1000, StepCounterModel.nextThreshold(0))
        assertEquals(3000, StepCounterModel.nextThreshold(1000))
        assertEquals(10000, StepCounterModel.nextThreshold(6001))
        assertNull(StepCounterModel.nextThreshold(10000))
    }

    @Test
    fun `crossed count matches thresholds`() {
        assertEquals(0, StepCounterModel.crossedCount(999))
        assertEquals(2, StepCounterModel.crossedCount(3000))
        assertEquals(4, StepCounterModel.crossedCount(15000))
    }
}

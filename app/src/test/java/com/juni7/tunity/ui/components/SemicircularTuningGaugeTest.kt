package com.juni7.tunity.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class SemicircularTuningGaugeTest {

    @Test
    fun testTickMarkCountAndIntervals() {
        val ticks = (-50..50 step 5).toList()
        assertEquals(21, ticks.size)
        assertEquals(-50, ticks.first())
        assertEquals(50, ticks.last())
        assertEquals(0, ticks[10])

        // Verify uniform 5-cent step
        for (i in 0 until ticks.size - 1) {
            assertEquals(5, ticks[i + 1] - ticks[i])
        }
    }

    @Test
    fun testMajorAndMinorTickClassification() {
        val majorTicks = listOf(-50, -25, 0, 25, 50)
        val allTicks = (-50..50 step 5).toList()

        val classifiedMajor = allTicks.filter { it % 25 == 0 }
        val classifiedMinor = allTicks.filter { it % 25 != 0 }

        assertEquals(majorTicks, classifiedMajor)
        assertEquals(16, classifiedMinor.size)
    }

    @Test
    fun testLinearAngleCalculation() {
        val centerAngle = 270f
        val sweepAngle = 160f
        val deltaAnglePerStep = (5 / 50f) * (sweepAngle / 2f) // 8 degrees per 5 cents

        assertEquals(8f, deltaAnglePerStep, 0.001f)

        fun calculateAngle(cents: Int): Float {
            return centerAngle + (cents / 50f) * (sweepAngle / 2f)
        }

        assertEquals(190f, calculateAngle(-50), 0.001f)
        assertEquals(230f, calculateAngle(-25), 0.001f)
        assertEquals(270f, calculateAngle(0), 0.001f)
        assertEquals(310f, calculateAngle(25), 0.001f)
        assertEquals(350f, calculateAngle(50), 0.001f)

        // Verify linearity across all ticks
        val angles = (-50..50 step 5).map { calculateAngle(it) }
        for (i in 0 until angles.size - 1) {
            assertEquals(8f, angles[i + 1] - angles[i], 0.001f)
        }
    }

    @Test
    fun testInTuneZoneDegreesCoverage() {
        val sweepAngle = 160f
        val inTuneThreshold = 5.0f
        val inTuneZoneDegrees = (inTuneThreshold / 50f) * (sweepAngle / 2f)

        // 5 cents maps to 8 degrees on either side of 270 degrees
        assertEquals(8f, inTuneZoneDegrees, 0.001f)

        val zoneStartAngle = 270f - inTuneZoneDegrees // 262°
        val zoneEndAngle = 270f + inTuneZoneDegrees // 278°

        // -5 cent tick angle
        val tickMinus5Angle = 270f + (-5 / 50f) * 80f // 262°
        // +5 cent tick angle
        val tickPlus5Angle = 270f + (5 / 50f) * 80f // 278°

        assertEquals(zoneStartAngle, tickMinus5Angle, 0.001f)
        assertEquals(zoneEndAngle, tickPlus5Angle, 0.001f)
    }
}

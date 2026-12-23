package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.ui.components.LevelRange
import org.junit.Assert.assertEquals
import org.junit.Test

class LevelControlMathTest {
    private val volume = LevelRange(0, 100, 1)
    private val avSync = LevelRange(0, 300, 10)
    private val bass = LevelRange(-10, 10, 1)

    @Test
    fun trackTapMovesOneStepTowardTheTapInsteadOfJumping() {
        assertEquals(27, volume.tapStep(26, 0.9f))
        assertEquals(25, volume.tapStep(26, 0.1f))
        assertEquals(26, volume.tapStep(26, 0.26f))
        assertEquals(99, volume.tapStep(100, 0.95f))
    }

    @Test
    fun singleStepsRespectLimitsAndBipolarRange() {
        assertEquals(0, volume.stepOnce(0, -1))
        assertEquals(100, volume.stepOnce(100, 1))
        assertEquals(-10, bass.stepOnce(-10, -1))
        assertEquals(10, bass.stepOnce(10, 1))
        assertEquals(5, bass.stepOnce(4, 1))
    }

    @Test
    fun avSyncMovesInTenMillisecondStepsAndHandlesIntermediateDeviceValue() {
        assertEquals(10, avSync.stepOnce(0, 1))
        assertEquals(20, avSync.stepOnce(10, 1))
        assertEquals(0, avSync.stepOnce(10, -1))
        assertEquals(10, avSync.stepOnce(5, 1))
        assertEquals(0, avSync.stepOnce(5, -1))
        assertEquals(0, avSync.dragValue(5, -0.1f))
        assertEquals(300, avSync.dragValue(290, 0.2f))
        assertEquals(0, avSync.dragValue(25, -1f))
    }

    @Test
    fun dragIsRelativeToTheStartingValueAndReachesAnyLevel() {
        assertEquals(26, volume.dragValue(26, 0.003f))
        assertEquals(36, volume.dragValue(26, 0.1f))
        assertEquals(100, volume.dragValue(26, 1f))
        assertEquals(0, volume.dragValue(26, -1f))
        assertEquals(4, bass.dragValue(0, 0.2f))
    }
}

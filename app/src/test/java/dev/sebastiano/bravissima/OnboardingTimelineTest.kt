package dev.sebastiano.bravissima

import androidx.compose.ui.geometry.Size
import dev.sebastiano.bravissima.ui.components.OnboardingTimeline
import dev.sebastiano.bravissima.ui.components.onboardingLedPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingTimelineTest {
    @Test
    fun burstStaysAnchoredToTheLitLedBeforeTheStageMoves() {
        for (size in listOf(Size(320f, 600f), Size(640f, 220f), Size(640f, 960f))) {
            val anchor = checkNotNull(onboardingLedPosition(0.5f, size))
            assertTrue(anchor.x in 0f..size.width && anchor.y in 0f..size.height)
            for (frame in 0..100) {
                val t = frame / 100f
                val burst = OnboardingTimeline.burst(t)
                if (burst <= 0f || burst >= 1f) continue
                assertEquals(1f, OnboardingTimeline.led(t), 0.001f)
                assertEquals(anchor, onboardingLedPosition(t, size))
                assertEquals(0f, OnboardingTimeline.settle(t), 0f)
                assertEquals(0f, OnboardingTimeline.reveal(t), 0f)
            }
        }
    }

    @Test
    fun restingFrameShowsTheHeroPermissionContentAndLed() {
        with(OnboardingTimeline) {
            assertEquals(1f, title(1f), 0f)
            assertEquals(1f, tagline(1f), 0f)
            assertEquals(1f, settle(1f), 0f)
            assertEquals(1f, reveal(1f), 0f)
            assertTrue(led(1f) > 0f)
        }
    }
}

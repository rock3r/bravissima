package dev.sebastiano.bravissima.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Motion bindings from MaterialTheme.motionScheme (Material 3 Expressive). Call sites never
 * use raw tween/spring literals; see docs/ux/design-brief.md and MOTION.md.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object AppMotion {
    @Composable
    fun <T> defaultEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultEffectsSpec()

    @Composable
    fun <T> fastEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastEffectsSpec()

    @Composable
    fun <T> defaultSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultSpatialSpec()

    @Composable
    fun <T> fastSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastSpatialSpec()

    // A single linear clock keeps the camera, physical LED and full-screen burst in sync.
    val onboardingHero = tween<Float>(durationMillis = 480, easing = LinearEasing)
    val onboardingIntro = tween<Float>(durationMillis = 2_720, easing = LinearEasing)
    val scanSweep = tween<Float>(durationMillis = 1_200)
    val onboardingSearchSweep = tween<Float>(durationMillis = 2_400, easing = LinearEasing)

    /** Fast-tier duration for third-party text morphing (matches Material fast effects tier). */
    val textMorphDuration: Duration = 200.milliseconds
}

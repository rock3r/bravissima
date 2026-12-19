package dev.sebastiano.bravissima.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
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

    /** Fast-tier duration for third-party text morphing (matches Material fast effects tier). */
    val textMorphDuration: Duration = 200.milliseconds
}

package dev.sebastiano.bravissima.ui.components

import android.content.Context
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Fence
import com.google.android.filament.Filament
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.Gltfio
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.protocol.discovery.SoundbarModels
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.ui.motion.AppMotion
import dev.sebastiano.bravissima.ui.theme.CommandLedTone
import dev.sebastiano.bravissima.ui.theme.SoundbarPowerLed
import dev.sebastiano.bravissima.ui.theme.SoundbarPowerLedCore
import java.nio.ByteBuffer
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Wireless speakers the soundbar reports as linked in the signed-in gRPC state. */
data class ConnectedSpeakerSystem(
    val soundbarModel: String? = null,
    val subwoofer: Boolean = false,
    val subwoofer2: Boolean = false,
    val rearLeft: Boolean = false,
    val rearRight: Boolean = false,
    val subwooferModel: String? = null,
    val subwoofer2Model: String? = null,
    val rearLeftModel: String? = null,
    val rearRightModel: String? = null,
) {
    val hasAccessories: Boolean get() = subwoofer || subwoofer2 || rearLeft || rearRight

    /** Short accessible summary of the rendered system. */
    fun description(): String = buildString {
        val modelName = soundbarModel?.let { SoundbarModels.identify(it) }
        append("3D view of the ")
        when (modelName?.code) {
            null -> append("soundbar")
            "HT-A9M2", "HT-A9", "HT-A8", "HT-S60", "HT-AX7" -> append(modelName.marketingName)
            else -> append(modelName.marketingName)
        }
        val parts = buildList {
            when (modelName?.code) {
                "HT-A9M2" -> { add("four speakers"); add("control box") }
                "HT-A9" -> { add("four speakers"); add("control box") }
                "HT-A8" -> { add("center speaker"); add("front speakers") }
                "HT-B500", "HT-B600" -> add("subwoofer")
                "HT-S60" -> { add("subwoofer"); add("rear speakers"); add("amplifier") }
                "HT-AX7" -> add("rear speakers")
            }
            if (subwoofer) add("subwoofer")
            if (subwoofer2) add("second subwoofer")
            if (rearLeft) add("left surround")
            if (rearRight) add("right surround")
        }
        if (parts.isNotEmpty()) {
            append(" with ")
            append(parts.joinToString(", "))
        }
        append(". Drag to rotate, double-tap to reset.")
    }

    companion object {
        private fun connected(values: Map<String, GrpcValue>, key: String): Boolean {
            val raw = (values[GrpcCatalog.connectionStatusPath(key)] as? GrpcValue.Text)?.value ?: return false
            return raw == "connected" || raw == "protected"
        }

        private fun modelText(values: Map<String, GrpcValue>, key: String): String? =
            (values[GrpcCatalog.speakerModelPath(key)] as? GrpcValue.Text)?.value
                ?.trim()?.takeIf { it.isNotEmpty() }

        fun fromGrpc(
            values: Map<String, GrpcValue>,
            soundbarModel: String? = null,
        ): ConnectedSpeakerSystem = ConnectedSpeakerSystem(
            soundbarModel = soundbarModel,
            subwoofer = connected(values, "sw"),
            subwoofer2 = connected(values, "sw2"),
            rearLeft = connected(values, "rl"),
            rearRight = connected(values, "rr"),
            subwooferModel = modelText(values, "sw"),
            subwoofer2Model = modelText(values, "sw2"),
            rearLeftModel = modelText(values, "rl"),
            rearRightModel = modelText(values, "rr"),
        )

        val SoundbarOnly = ConnectedSpeakerSystem()
    }
}

private data class Vec3(val x: Float, val y: Float, val z: Float)
private data class CameraShot(
    val yawDeg: Float,
    val pitchDeg: Float,
    val zoom: Float,
    val focusX: Float,
    val focusY: Float,
    val stageFit: Float = 0f,
)
private data class CameraGeometry(
    val eye: Vec3,
    val target: Vec3,
    val aspect: Float,
    val distance: Float,
)
// The bar's front LEDs sit about 2 cm apart: RGB command LED on the left, white power LED right.
private const val COMMAND_LED_X = 0.582f
private const val POWER_LED_X = 0.602f
private const val LED_Y = 0.009f
private const val LED_Z = 0.0575f

private object SceneCamera {
    const val FOV_Y = 30.0

    fun geometry(system: ConnectedSpeakerSystem, aspect: Float, shot: CameraShot): CameraGeometry {
        val aspectNow = aspect.coerceAtLeast(0.1f).toDouble()
        val fovY = FOV_Y
        val horizontalFov = Math.toDegrees(
            2.0 * kotlin.math.atan(kotlin.math.tan(Math.toRadians(fovY / 2.0)) * aspectNow),
        )
        val limitingFov = minOf(fovY, horizontalFov)
        val hasAccessories = system.hasAccessories
        val targetX = if (hasAccessories) 0f else shot.focusX - 0.075f * shot.stageFit
        val targetY = if (hasAccessories) 0.16f else shot.focusY
        val targetZ = if (hasAccessories) -0.27f else 0f
        val radius = if (hasAccessories) 1.13f else 0.68f
        val fit = if (hasAccessories) 0.84f else 0.78f
        // A short, wide setup slot should frame the bar by width, not shrink it to a dot.
        val stageZoom = (1.55f / aspect.coerceAtLeast(1f)).coerceAtLeast(0.42f)
        val distance = (radius / sin(Math.toRadians(limitingFov / 2.0))).toFloat() *
            fit * shot.zoom.coerceAtLeast(0.05f) * lerpFloat(1f, stageZoom, shot.stageFit)
        val yawRad = Math.toRadians(shot.yawDeg.toDouble())
        val pitchRad = Math.toRadians(shot.pitchDeg.toDouble())
        val cosPitch = cos(pitchRad).toFloat()
        val eye = Vec3(
            targetX + distance * cosPitch * sin(yawRad).toFloat(),
            targetY + distance * sin(pitchRad).toFloat(),
            targetZ + distance * cosPitch * cos(yawRad).toFloat(),
        )
        return CameraGeometry(eye, Vec3(targetX, targetY, targetZ), aspectNow.toFloat(), distance)
    }

    fun geometry(rig: SceneRig, aspect: Float, shot: CameraShot): CameraGeometry {
        rig.classicSystem?.let { return geometry(it, aspect, shot) }
        val aspectNow = aspect.coerceAtLeast(0.1f).toDouble()
        val horizontalFov = Math.toDegrees(
            2.0 * kotlin.math.atan(kotlin.math.tan(Math.toRadians(FOV_Y / 2.0)) * aspectNow),
        )
        val limitingFov = minOf(FOV_Y, horizontalFov)
        val distance = (rig.radius / sin(Math.toRadians(limitingFov / 2.0))).toFloat() *
            rig.fit * shot.zoom.coerceAtLeast(0.05f)
        val yawRad = Math.toRadians(shot.yawDeg.toDouble())
        val pitchRad = Math.toRadians(shot.pitchDeg.toDouble())
        val cosPitch = cos(pitchRad).toFloat()
        val eye = Vec3(
            rig.targetX + distance * cosPitch * sin(yawRad).toFloat(),
            rig.targetY + distance * sin(pitchRad).toFloat(),
            rig.targetZ + distance * cosPitch * cos(yawRad).toFloat(),
        )
        return CameraGeometry(eye, Vec3(rig.targetX, rig.targetY, rig.targetZ), aspectNow.toFloat(), distance)
    }

    fun projectPoint(geometry: CameraGeometry, point: Vec3): Pair<Float, Float>? {
        val eye = geometry.eye
        val target = geometry.target
        var fx = target.x - eye.x
        var fy = target.y - eye.y
        var fz = target.z - eye.z
        val fl = kotlin.math.sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-5f)
        fx /= fl; fy /= fl; fz /= fl
        // right = normalize(forward × worldUp), worldUp = (0,1,0)
        var rx = -fz
        var ry = 0f
        var rz = fx
        val rl = kotlin.math.sqrt(rx * rx + rz * rz).coerceAtLeast(1e-5f)
        rx /= rl; rz /= rl
        // up = right × forward
        val ux = ry * fz - rz * fy
        val uy = rz * fx - rx * fz
        val uz = rx * fy - ry * fx
        val vx = point.x - eye.x
        val vy = point.y - eye.y
        val vz = point.z - eye.z
        val z = vx * fx + vy * fy + vz * fz
        if (z <= 0.001f) return null
        val x = vx * rx + vy * ry + vz * rz
        val y = vx * ux + vy * uy + vz * uz
        val tanHalf = kotlin.math.tan(Math.toRadians(FOV_Y / 2.0)).toFloat()
        val ndcX = x / (z * tanHalf * geometry.aspect)
        val ndcY = y / (z * tanHalf)
        return (ndcX * 0.5f + 0.5f) to (0.5f - ndcY * 0.5f)
    }

    fun projectLed(geometry: CameraGeometry, ledX: Float): Pair<Float, Float>? =
        projectPoint(geometry, Vec3(ledX, LED_Y, LED_Z))
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun DrawScope.drawHardwareLed(
    center: Offset,
    radiusPx: Float,
    tone: CommandLedTone,
    brightness: Float,
    glow: Boolean = true,
    glowScale: Float = 2.3f,
) {
    if (brightness <= 0f || radiusPx <= 0f) return
    val b = brightness.coerceIn(0f, 1f)
    if (glow) drawCircle(tone.glow, radiusPx * glowScale, center, alpha = 0.12f * b)
    drawCircle(tone.glow, radiusPx, center, alpha = 0.92f * b)
    drawCircle(tone.core, radiusPx * 0.52f, center, alpha = 0.86f * b)
}

private fun DrawScope.drawHardwareLeds(
    rig: SceneRig,
    geometry: CameraGeometry,
    leds: SceneLedState,
    pairingBlink: Float,
    commandFlash: Float,
    errorBlink: Float,
    pairedFlash: Float,
    reduced: Boolean,
) {
    val canvasWidth = size.width
    val canvasHeight = size.height
    if (canvasWidth <= 0f || canvasHeight <= 0f) return
    val fovHalf = Math.toRadians(SceneCamera.FOV_Y / 2.0)
    val pxPerMeter = canvasHeight / (2f * geometry.distance * kotlin.math.tan(fovHalf).toFloat())
    if (pxPerMeter <= 0f) return
    val statusR = 0.0062f * pxPerMeter
    val batteryR = 0.0037f * pxPerMeter
    fun localWorld(unit: SceneUnit, x: Float, y: Float, z: Float): Vec3 {
        val rad = Math.toRadians(unit.yawDeg.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return Vec3(unit.x + c * x + s * z, unit.y + y, unit.z - s * x + c * z)
    }
    fun project(unit: SceneUnit, x: Float, y: Float, z: Float): Offset? {
        val p = SceneCamera.projectPoint(geometry, localWorld(unit, x, y, z)) ?: return null
        val result = Offset(p.first * canvasWidth, p.second * canvasHeight)
        if (result.x !in -32f..(canvasWidth + 32f) || result.y !in -32f..(canvasHeight + 32f)) return null
        return result
    }
    val pairingB = if (reduced) 1f else pairingBlink
    val errorB = if (reduced) 1f else errorBlink
    for (unit in rig.units) {
        val dims = SceneRigs.dimensions(unit.asset) ?: continue
        val (w, h, d) = dims
        when (unit.role) {
            SceneUnitRole.SOUNDBAR -> {
                if (!leds.soundbarOn) continue
                val ledY = 0.14f * h
                val ledZ = d / 2f + 0.004f
                val powerX = w / 2f - 0.05f
                val commandX = powerX - 0.02f
                val powerPos = project(unit, powerX, ledY, ledZ)
                val commandPos = project(unit, commandX, ledY, ledZ)
                if (powerPos != null) {
                    if (leds.pairing) {
                        drawHardwareLed(powerPos, statusR, CommandLedTone.Blue, pairingB)
                    } else {
                        val tone = if (leds.bluetoothMode) CommandLedTone.Blue else CommandLedTone.White
                        drawHardwareLed(powerPos, statusR, tone, 0.84f)
                        if (commandFlash > 0.01f) {
                            drawHardwareLed(
                                powerPos, statusR * 1.16f, CommandLedTone.White, commandFlash,
                                glowScale = 2.8f,
                            )
                        }
                    }
                }
                if (commandPos != null) {
                    when {
                        leds.pairing -> drawHardwareLed(commandPos, statusR, CommandLedTone.Blue, pairingB)
                        commandFlash > 0.01f ->
                            drawHardwareLed(commandPos, statusR * 1.12f, CommandLedTone.White, commandFlash)
                        pairedFlash > 0.01f ->
                            drawHardwareLed(commandPos, statusR * 1.05f, CommandLedTone.Green, pairedFlash)
                        leds.error ->
                            drawHardwareLed(commandPos, statusR, CommandLedTone.Red, errorB)
                    }
                }
            }
            SceneUnitRole.SUBWOOFER -> {
                val on = when (unit.zone) {
                    SceneLedZone.SUB1 -> leds.subwooferOn
                    SceneLedZone.SUB2 -> leds.subwoofer2On
                    else -> leds.soundbarOn
                }
                val pos = project(unit, 0f, h * 0.14f, d / 2f + 0.004f) ?: continue
                drawHardwareLed(
                    pos, statusR,
                    if (on) CommandLedTone.Green else CommandLedTone.Red,
                    if (on) 0.84f else 0.72f,
                )
            }
            SceneUnitRole.SATELLITE -> {
                val (on, battery) = when (unit.zone) {
                    SceneLedZone.REAR_LEFT -> leds.rearLeftOn to leds.rearLeftBattery
                    SceneLedZone.REAR_RIGHT -> leds.rearRightOn to leds.rearRightBattery
                    else -> leds.soundbarOn to null
                }
                val ledZ = d / 2f + 0.004f
                val statusPos = project(unit, 0f, h * 0.22f, ledZ) ?: continue
                drawHardwareLed(
                    statusPos, statusR,
                    if (on) CommandLedTone.Green else CommandLedTone.Red,
                    if (on) 0.84f else 0.72f,
                )
                if (on) {
                    val count = batteryWhiteLedCount(battery)
                    if (count > 0) {
                        val gap = 0.012f
                        for (index in 0 until count) {
                            val x = (index - (count - 1) / 2f) * gap
                            val pos = project(unit, x, h * 0.12f, ledZ) ?: continue
                            drawHardwareLed(
                                pos, batteryR, CommandLedTone.White, 0.88f,
                                glow = false,
                            )
                        }
                    }
                }
            }
            SceneUnitRole.CONTROL -> Unit
        }
    }
}

/** Fractions of AppMotion.onboardingIntro. Hold the camera still while the LED fires. */
internal object OnboardingTimeline {
    private fun smooth(start: Float, end: Float, progress: Float): Float {
        val t = ((progress - start) / (end - start)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    const val HERO = 0.15f
    fun title(t: Float) = smooth(0f, 0.10f, t)
    fun tagline(t: Float) = smooth(0.05f, HERO, t)
    fun burst(t: Float) = ((t - 0.56f) / 0.17f).coerceIn(0f, 1f)
    fun settle(t: Float) = settleTrack(t)
    fun reveal(t: Float) = smooth(0.90f, 1f, t)
    fun led(t: Float) = smooth(0.46f, 0.48f, t) - smooth(0.50f, 0.52f, t) +
        smooth(0.53f, 0.56f, t) - settle(t)
}

private data class TrackKey(val t: Float, val value: Float)

/**
 * Cubic Hermite camera track. Tangents are C1 across keys and clamp to zero on a held value
 * (the pause before the burst and the final framing), so the camera floats to a stop instead
 * of snapping between eased phases. Different parameters use different key spacing and arcs,
 * which gives the pan a slight dolly/parallax float rather than a rigid rail move.
 */
private fun hermiteTrack(progress: Float, keys: List<TrackKey>): Float {
    if (progress <= keys.first().t) return keys.first().value
    if (progress >= keys.last().t) return keys.last().value
    var index = 0
    while (index < keys.lastIndex - 1 && progress >= keys[index + 1].t) index++
    val a = keys[index]
    val b = keys[index + 1]
    val dt = (b.t - a.t).coerceAtLeast(1e-5f)
    fun tangent(k: Int): Float {
        if (k == 0 || k == keys.lastIndex) return 0f
        if (keys[k - 1].value == keys[k].value || keys[k].value == keys[k + 1].value) return 0f
        return (keys[k + 1].value - keys[k - 1].value) / (keys[k + 1].t - keys[k - 1].t)
    }
    val u = ((progress - a.t) / dt).coerceIn(0f, 1f)
    val u2 = u * u
    val u3 = u2 * u
    val h00 = 2f * u3 - 3f * u2 + 1f
    val h10 = u3 - 2f * u2 + u
    val h01 = -2f * u3 + 3f * u2
    val h11 = u3 - u2
    return h00 * a.value + h10 * dt * tangent(index) +
        h01 * b.value + h11 * dt * tangent(index + 1)
}

private val YawTrack = listOf(
    TrackKey(0.15f, 12.0f), TrackKey(0.24f, 7.4f), TrackKey(0.34f, 1.3f),
    TrackKey(0.43f, -5.2f), TrackKey(0.50f, -8.5f), TrackKey(0.73f, -8.5f),
    TrackKey(0.83f, -14.2f), TrackKey(0.92f, -21.0f), TrackKey(0.975f, -22.0f),
    TrackKey(1.0f, -22.0f),
)
private val PitchTrack = listOf(
    TrackKey(0.15f, 5.8f), TrackKey(0.24f, 7.1f), TrackKey(0.34f, 8.3f),
    TrackKey(0.43f, 8.9f), TrackKey(0.50f, 8.5f), TrackKey(0.73f, 8.5f),
    TrackKey(0.83f, 10.4f), TrackKey(0.92f, 12.5f), TrackKey(0.975f, 13.0f),
    TrackKey(1.0f, 13.0f),
)
private val ZoomTrack = listOf(
    TrackKey(0.15f, 0.305f), TrackKey(0.24f, 0.314f), TrackKey(0.34f, 0.330f),
    TrackKey(0.43f, 0.350f), TrackKey(0.50f, 0.342f), TrackKey(0.73f, 0.342f),
    TrackKey(0.83f, 0.49f), TrackKey(0.92f, 0.87f), TrackKey(0.975f, 1.0f),
    TrackKey(1.0f, 1.0f),
)
private val FocusXTrack = listOf(
    TrackKey(0.15f, -0.58f), TrackKey(0.24f, -0.34f), TrackKey(0.34f, 0.04f),
    TrackKey(0.43f, 0.40f), TrackKey(0.50f, 0.52f), TrackKey(0.73f, 0.52f),
    TrackKey(0.83f, 0.42f), TrackKey(0.92f, 0.12f), TrackKey(0.975f, 0.0f),
    TrackKey(1.0f, 0.0f),
)
private val FocusYTrack = listOf(
    TrackKey(0.15f, 0.014f), TrackKey(0.24f, 0.016f), TrackKey(0.34f, 0.020f),
    TrackKey(0.43f, 0.024f), TrackKey(0.50f, 0.024f), TrackKey(0.73f, 0.024f),
    TrackKey(0.83f, 0.027f), TrackKey(0.92f, 0.031f), TrackKey(0.975f, 0.032f),
    TrackKey(1.0f, 0.032f),
)
private val SettleTrack = listOf(
    TrackKey(0.15f, 0.0f), TrackKey(0.73f, 0.0f), TrackKey(0.84f, 0.42f),
    TrackKey(0.93f, 0.94f), TrackKey(0.97f, 1.0f), TrackKey(1.0f, 1.0f),
)

/** A long ease-in-out settle for the stage move, held at zero through the burst. */
private fun settleTrack(progress: Float): Float = hermiteTrack(progress, SettleTrack).coerceIn(0f, 1f)

private fun onboardingShot(progress: Float): CameraShot = CameraShot(
    yawDeg = hermiteTrack(progress, YawTrack),
    pitchDeg = hermiteTrack(progress, PitchTrack),
    zoom = hermiteTrack(progress, ZoomTrack),
    focusX = hermiteTrack(progress, FocusXTrack),
    focusY = hermiteTrack(progress, FocusYTrack),
    stageFit = settleTrack(progress),
)

internal enum class SearchMotif { NONE, SEARCHING, NOT_FOUND }

private fun onboardingPoint(progress: Float, size: Size, point: Vec3): Offset? {
    if (size.isEmpty()) return null
    val geometry = SceneCamera.geometry(
        ConnectedSpeakerSystem.SoundbarOnly, size.width / size.height, onboardingShot(progress),
    )
    val (x, y) = SceneCamera.projectPoint(geometry, point) ?: return null
    return Offset(x * size.width, y * size.height)
}

/** Project the RGB command LED and the white power LED from the Filament camera. */
internal fun onboardingLedPosition(progress: Float, size: Size): Offset? =
    onboardingPoint(progress, size, Vec3(COMMAND_LED_X, LED_Y, LED_Z))

internal fun onboardingPowerLedPosition(progress: Float, size: Size): Offset? =
    onboardingPoint(progress, size, Vec3(POWER_LED_X, LED_Y, LED_Z))

@Composable
internal fun OnboardingStage(
    progress: () -> Float,
    pulseToken: Int,
    viewport: () -> Rect,
    searchMotif: SearchMotif,
    onReady: () -> Unit,
    modifier: Modifier = Modifier,
    pulseTone: CommandLedTone = CommandLedTone.Green,
) {
    val pal = signalColors(SoundbarState())
    val reduced = rememberReducedMotion()
    val pulse = remember { Animatable(0f) }
    val searchPhase = remember { Animatable(0f) }
    val blink = AppMotion.fastEffects<Float>()
    LaunchedEffect(pulseToken, reduced) {
        if (reduced || pulseToken == 0) {
            pulse.snapTo(0f)
        } else {
            pulse.animateTo(1f, blink)
            pulse.animateTo(0f, blink)
        }
    }
    LaunchedEffect(searchMotif, reduced) {
        if (reduced || searchMotif != SearchMotif.SEARCHING) {
            searchPhase.snapTo(0f)
        } else {
            while (isActive) {
                searchPhase.snapTo(0f)
                searchPhase.animateTo(1f, AppMotion.onboardingSearchSweep)
            }
        }
    }
    Box(modifier.background(pal.bg)) {
        SceneSurface(pal.bg, onReady) { view ->
            val rect = viewport()
            view.setShot(onboardingShot(progress()), rect)
        }
        Canvas(Modifier.fillMaxSize()) {
            val t = progress()
            val rect = viewport()
            if (rect.width <= 0f || rect.height <= 0f) return@Canvas
            val localSize = Size(rect.width, rect.height)
            clipRect(rect.left, rect.top, rect.right, rect.bottom) {
                val settle = OnboardingTimeline.settle(t)
                val radius = 1.7.dp.toPx() * lerpFloat(2.0f, 1f, settle)
                onboardingPowerLedPosition(t, localSize)?.let { p ->
                    val c = Offset(rect.left + p.x, rect.top + p.y)
                    drawCircle(SoundbarPowerLed, radius * 2.2f, c, alpha = 0.05f)
                    drawCircle(SoundbarPowerLed, radius * 0.85f, c, alpha = 0.52f)
                    drawCircle(SoundbarPowerLedCore, radius * 0.42f, c, alpha = 0.72f)
                }
                val brightness = if (reduced) 0f else
                    (OnboardingTimeline.led(t) + pulse.value * 0.8f).coerceIn(0f, 1f)
                if (brightness > 0f) {
                    onboardingLedPosition(t, localSize)?.let { p ->
                        val c = Offset(rect.left + p.x, rect.top + p.y)
                        drawCircle(pulseTone.glow, radius * 2.2f, c, alpha = 0.10f * brightness)
                        drawCircle(pulseTone.glow, radius, c, alpha = 0.88f * brightness)
                        drawCircle(pulseTone.core, radius * 0.55f, c, alpha = 0.78f * brightness)
                    }
                }
                if (searchMotif != SearchMotif.NONE) {
                    val base = onboardingPoint(t, localSize, Vec3(0f, 0.072f, 0f))
                    if (base != null) {
                        val drift = if (searchMotif == SearchMotif.SEARCHING && !reduced) {
                            sin(searchPhase.value * 2.0 * Math.PI).toFloat() * rect.width * 0.12f
                        } else 0f
                        val c = Offset(
                            rect.left + base.x + drift,
                            rect.top + base.y - 20.dp.toPx(),
                        )
                        val alpha = if (searchMotif == SearchMotif.SEARCHING) 1f else 0.62f
                        val ring = 10.5.dp.toPx()
                        val stroke = 2.4.dp.toPx()
                        drawCircle(pal.accent, ring, c, alpha = alpha, style = Stroke(stroke))
                        drawLine(
                            pal.accent,
                            Offset(c.x + ring * 0.70f, c.y + ring * 0.70f),
                            Offset(c.x + ring * 1.72f, c.y + ring * 1.72f),
                            strokeWidth = stroke, cap = StrokeCap.Round, alpha = alpha,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Quiet generic soundbar stage for experimental models that do not have their own Filament
 * model. Avoids pretending another soundbar is a Bar 9.
 */
@Composable
fun GenericSoundbarScene(
    foreground: Color,
    accent: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.semantics {
            role = Role.Image
            contentDescription = description
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth(0.78f).height(54.dp)) {
            val barHeight = size.height * 0.42f
            val top = (size.height - barHeight) / 2f
            drawRoundRect(
                color = foreground.copy(alpha = 0.70f),
                topLeft = Offset(0f, top),
                size = Size(size.width, barHeight),
                cornerRadius = CornerRadius(barHeight * 0.24f),
            )
            drawRoundRect(
                color = foreground.copy(alpha = 0.90f),
                topLeft = Offset(size.width * 0.08f, top + barHeight * 0.16f),
                size = Size(size.width * 0.84f, barHeight * 0.10f),
                cornerRadius = CornerRadius(barHeight * 0.05f),
            )
            val dot = barHeight * 0.085f
            drawCircle(
                accent.copy(alpha = 0.45f), dot * 1.6f,
                Offset(size.width * 0.945f, top + barHeight * 0.68f),
                alpha = 0.12f,
            )
            drawCircle(
                accent, dot,
                Offset(size.width * 0.945f, top + barHeight * 0.68f),
                alpha = 0.35f,
            )
            drawCircle(
                Color.White.copy(alpha = 0.75f), dot * 0.85f,
                Offset(size.width * 0.968f, top + barHeight * 0.68f),
                alpha = 0.6f,
            )
        }
    }
}

/**
 * Interactive Filament scene showing the bar alone or with the subwoofer and rears that the
 * soundbar reports as connected. Assets are the Astra 6.3–modelled GLBs under assets/models.
 */
@Composable
internal fun SoundSystemScene(
    system: ConnectedSpeakerSystem,
    background: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    leds: SceneLedState = SceneLedState.Off,
) {
    var yaw by rememberSaveable { mutableFloatStateOf(-22f) }
    var pitch by rememberSaveable { mutableFloatStateOf(13f) }
    val description = remember(system) { system.description() }
    val reduced = rememberReducedMotion()
    val rig = remember(system) { SceneRigs.build(system) }
    val pairingBlink = remember { Animatable(0f) }
    val commandFlash = remember { Animatable(0f) }
    val errorBlink = remember { Animatable(0f) }
    val pairedFlash = remember { Animatable(0f) }
    var wasPairing by remember { mutableStateOf(false) }
    LaunchedEffect(leds.pairing, reduced) {
        if (reduced) {
            pairingBlink.snapTo(1f)
        } else if (leds.pairing) {
            while (isActive) {
                pairingBlink.animateTo(1f, tween(260))
                pairingBlink.animateTo(0f, tween(340))
            }
        } else {
            pairingBlink.snapTo(0f)
        }
        if (wasPairing && !leds.pairing && leds.soundbarOn && !reduced) {
            pairedFlash.snapTo(1f)
            pairedFlash.animateTo(0f, tween(900))
        }
        wasPairing = leds.pairing
    }
    LaunchedEffect(leds.commandPulse, reduced) {
        if (reduced || leds.commandPulse <= 0) {
            commandFlash.snapTo(0f)
        } else {
            commandFlash.snapTo(1f)
            commandFlash.animateTo(0f, tween(420))
        }
    }
    LaunchedEffect(leds.error, reduced) {
        if (reduced) {
            errorBlink.snapTo(1f)
        } else if (leds.error) {
            while (isActive) {
                errorBlink.animateTo(1f, tween(280))
                errorBlink.animateTo(0f, tween(320))
            }
        } else {
            errorBlink.snapTo(0f)
        }
    }
    Box(
        modifier = modifier
            .semantics {
                role = Role.Image
                contentDescription = description
                stateDescription = "Drag to rotate"
                customActions = listOf(
                    CustomAccessibilityAction("Reset view") {
                        yaw = -22f
                        pitch = 13f
                        true
                    },
                )
            }
            .pointerInput(Unit) {
                var lastTapUpMillis = 0L
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var dragged = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (!dragged) {
                                val now = System.currentTimeMillis()
                                if (now - lastTapUpMillis <= 320L) {
                                    yaw = -22f
                                    pitch = 13f
                                    lastTapUpMillis = 0L
                                } else {
                                    lastTapUpMillis = now
                                }
                            }
                            break
                        }
                        val delta = change.positionChange()
                        if (delta.x != 0f || delta.y != 0f) {
                            dragged = true
                            yaw = (yaw + delta.x * 0.28f).coerceIn(-85f, 85f)
                            pitch = (pitch + delta.y * 0.18f).coerceIn(2f, 38f)
                            change.consume()
                        }
                    }
                }
            },
    ) {
        SceneSurface(background) { view ->
            view.setSystem(system)
            view.setOrbit(yaw, pitch)
        }
        if (rig != null) {
            Canvas(Modifier.fillMaxSize()) {
                val shot = CameraShot(
                    yawDeg = yaw,
                    pitchDeg = pitch,
                    zoom = 1f,
                    focusX = 0f,
                    focusY = if (system.hasAccessories) 0.16f else 0.032f,
                )
                val geometry = SceneCamera.geometry(rig, size.width / size.height, shot)
                drawHardwareLeds(
                    rig = rig,
                    geometry = geometry,
                    leds = leds,
                    pairingBlink = pairingBlink.value,
                    commandFlash = commandFlash.value,
                    errorBlink = errorBlink.value,
                    pairedFlash = pairedFlash.value,
                    reduced = reduced,
                )
            }
        }
    }
}

/** An opaque SurfaceView is black until Filament submits its first frame. */
@Composable
private fun SceneSurface(
    background: Color,
    onReady: () -> Unit = {},
    update: (SoundbarSceneView) -> Unit,
) {
    var ready by remember { mutableStateOf(false) }
    AndroidView(
        factory = { context ->
            SoundbarSceneView(context) {
                ready = true
                onReady()
            }
        },
        update = { view ->
            view.setSceneBackgroundColor(background.toArgb())
            update(view)
        },
        modifier = Modifier.fillMaxSize(),
    )
    if (!ready) Box(Modifier.fillMaxSize().zIndex(1f).background(background))
}

private class SoundbarSceneView(context: Context, private var onFirstFrame: (() -> Unit)?) :
    SurfaceView(context), UiHelper.RendererCallback {
    private var engine: Engine? = null
    private var renderer: Renderer? = null
    private var scene: Scene? = null
    private var view: View? = null
    private var camera: Camera? = null
    private var cameraEntity: Int = 0
    private var indirectLight: IndirectLight? = null
    private var swapChain: SwapChain? = null
    private var uiHelper: UiHelper? = null
    private var materialProvider: UbershaderProvider? = null
    private var assetLoader: AssetLoader? = null
    private var resourceLoader: ResourceLoader? = null
    private val assets = mutableListOf<FilamentAsset>()
    private val lightEntities = mutableListOf<Int>()
    private var system = ConnectedSpeakerSystem.SoundbarOnly
    private var rig: SceneRig = checkNotNull(SceneRigs.build(system))
    private var shot = CameraShot(-22f, 13f, 1f, 0f, 0.032f)
    private var aspect = 1f
    private var viewport: Rect? = null
    private var surfaceWidth = 0
    private var surfaceHeight = 0
    private var backgroundColor = 0xFFECEAE3.toInt()
    private var attached = false
    private var dirty = true
    private var frameScheduled = false
    private var firstFrameFence: Fence? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val choreographer = Choreographer.getInstance()

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            frameScheduled = false
            if (!attached) return
            if (!dirty) return
            dirty = false
            if (!renderFrame(frameTimeNanos)) {
                dirty = true
                requestRender()
            }
        }
    }

    fun setSystem(value: ConnectedSpeakerSystem) {
        if (system == value) return
        system = value
        rig = SceneRigs.build(value) ?: checkNotNull(SceneRigs.build(ConnectedSpeakerSystem.SoundbarOnly))
        reloadModels()
        updateCamera()
        requestRender()
    }

    fun setOrbit(yaw: Float, pitch: Float) {
        val hasAccessories = rig.classicSystem?.hasAccessories ?: system.hasAccessories
        val next = CameraShot(
            yawDeg = yaw,
            pitchDeg = pitch,
            zoom = 1f,
            focusX = 0f,
            focusY = if (hasAccessories) 0.16f else 0.032f,
        )
        if (shot == next && viewport == null) return
        shot = next
        viewport = null
        applyViewport()
        updateCamera()
        requestRender()
    }

    fun setShot(next: CameraShot, nextViewport: Rect? = null) {
        if (shot == next && viewport == nextViewport) return
        shot = next
        viewport = nextViewport
        applyViewport()
        updateCamera()
        requestRender()
    }

    fun setSceneBackgroundColor(color: Int) {
        if (backgroundColor == color) return
        backgroundColor = color
        applyClearColor()
        requestRender()
    }

    private fun initFilament() {
        if (engine != null) return
        Filament.init()
        Gltfio.init()
        val eng = Engine.create()
        engine = eng
        val r = eng.createRenderer()
        renderer = r
        val s = eng.createScene()
        scene = s
        val v = eng.createView()
        view = v
        v.scene = s
        v.antiAliasing = View.AntiAliasing.FXAA
        cameraEntity = eng.entityManager.create()
        val cam = eng.createCamera(cameraEntity)
        camera = cam
        v.camera = cam
        applyClearColor()
        setupLighting(eng, s)
        materialProvider = UbershaderProvider(eng)
        assetLoader = AssetLoader(eng, materialProvider!!, EntityManager.get())
        resourceLoader = ResourceLoader(eng)
        val helper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
        helper.setOpaque(true)
        helper.setRenderCallback(this)
        uiHelper = helper
        helper.attachTo(this)
        loadInitialModels()
    }

    private fun setupLighting(eng: Engine, scene: Scene) {
        // Soft studio-like neutral ambient so the dark graphite hardware keeps readable backs.
        val sh = FloatArray(27)
        sh[0] = 0.40f
        sh[1] = 0.40f
        sh[2] = 0.40f
        val ibl = IndirectLight.Builder()
            .irradiance(3, sh)
            .intensity(130_000f)
            .build(eng)
        indirectLight = ibl
        scene.indirectLight = ibl
        addDirectionalLight(eng, scene, -0.42f, -0.82f, -0.62f, 1.0f, 0.97f, 0.93f, 460_000f)
        addDirectionalLight(eng, scene, 0.72f, -0.30f, -0.55f, 0.92f, 0.95f, 1.0f, 190_000f)
        addDirectionalLight(eng, scene, 0.20f, 0.35f, 0.90f, 1.0f, 0.95f, 0.88f, 260_000f)
    }

    private fun addDirectionalLight(
        eng: Engine,
        scene: Scene,
        dx: Float, dy: Float, dz: Float,
        r: Float, g: Float, b: Float,
        intensity: Float,
    ) {
        val entity = eng.entityManager.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .direction(dx, dy, dz)
            .color(r, g, b)
            .intensity(intensity)
            .castShadows(false)
            .build(eng, entity)
        scene.addEntity(entity)
        lightEntities += entity
    }

    private fun loadInitialModels() {
        reloadModels()
        updateCamera()
    }

    private fun reloadModels() {
        destroyAssets()
        if (engine == null || assetLoader == null || resourceLoader == null || scene == null) return
        // All assets are metres, +Y up, +Z forward, origin at footprint centre on the support plane.
        rig.units.forEach { unit ->
            loadModel(unit.asset, x = unit.x, y = unit.y, z = unit.z, yaw = unit.yawDeg)
        }
        dirty = true
    }

    private fun loadModel(file: String, x: Float, y: Float, z: Float, yaw: Float) {
        val eng = engine ?: return
        val loader = assetLoader ?: return
        val resource = resourceLoader ?: return
        val sc = scene ?: return
        val bytes = runCatching { context.assets.open("models/$file").readBytes() }.getOrNull() ?: return
        val buffer = ByteBuffer.allocateDirect(bytes.size).apply {
            put(bytes)
            rewind()
        }
        val asset = runCatching { loader.createAsset(buffer) }.getOrNull() ?: return
        runCatching { resource.loadResources(asset) }
        asset.releaseSourceData()
        val matrix = FloatArray(16)
        Matrix.setIdentityM(matrix, 0)
        Matrix.translateM(matrix, 0, x, y, z)
        Matrix.rotateM(matrix, 0, yaw, 0f, 1f, 0f)
        val tm = eng.transformManager
        val rootInstance = tm.getInstance(asset.root)
        if (rootInstance != 0) {
            // TransformManager wants the component instance, not the entity id.
            tm.setTransform(rootInstance, matrix)
        }
        sc.addEntities(asset.entities)
        assets += asset
    }

    private fun destroyAssets() {
        val loader = assetLoader ?: return
        val sc = scene
        assets.forEach { asset ->
            runCatching { sc?.removeEntities(asset.entities) }
            runCatching { loader.destroyAsset(asset) }
        }
        assets.clear()
    }

    private fun updateCamera() {
        val cam = camera ?: return
        val rect = viewport
        val effectiveAspect = rect?.let {
            if (it.width > 0f && it.height > 0f) it.width / it.height else aspect
        } ?: aspect
        val geom = SceneCamera.geometry(rig, effectiveAspect, shot)
        if (rect != null && surfaceWidth > 0 && surfaceHeight > 0) {
            // Render into a sub-rectangle via an off-centre custom projection while keeping
            // Filament's viewport full-screen, so its clear colour fills the whole surface.
            val width = rect.width.coerceAtLeast(1f)
            val height = rect.height.coerceAtLeast(1f)
            val matrix = FloatArray(16)
            Matrix.perspectiveM(matrix, 0, SceneCamera.FOV_Y.toFloat(), width / height, 0.05f, 20f)
            val sx = width / surfaceWidth
            val sy = height / surfaceHeight
            val tx = 2f * rect.left / surfaceWidth + sx - 1f
            val ty = 1f - 2f * rect.top / surfaceHeight - sy
            for (column in 0..3) {
                val row0 = matrix[column * 4 + 0]
                val row1 = matrix[column * 4 + 1]
                val row3 = matrix[column * 4 + 3]
                matrix[column * 4 + 0] = sx * row0 + tx * row3
                matrix[column * 4 + 1] = sy * row1 + ty * row3
            }
            cam.setCustomProjection(DoubleArray(16) { matrix[it].toDouble() }, 0.05, 20.0)
        } else {
            cam.setProjection(SceneCamera.FOV_Y, geom.aspect.toDouble(), 0.05, 20.0, Camera.Fov.VERTICAL)
        }
        cam.lookAt(
            geom.eye.x.toDouble(), geom.eye.y.toDouble(), geom.eye.z.toDouble(),
            geom.target.x.toDouble(), geom.target.y.toDouble(), geom.target.z.toDouble(),
            0.0, 1.0, 0.0,
        )
    }

    /** Filament always owns the full fixed-size surface; the animated stage is a camera projection. */
    private fun applyViewport() {
        val v = view ?: return
        if (surfaceWidth <= 0 || surfaceHeight <= 0) return
        v.viewport = Viewport(0, 0, surfaceWidth, surfaceHeight)
    }

    private fun applyClearColor() {
        // ACES tone mapping compresses even the clear colour; pre-compensate so the
        // swap chain matches the Compose surface behind it.
        val r = srgbToLinear(((backgroundColor shr 16) and 0xFF) / 255f) * 1.46f
        val g = srgbToLinear(((backgroundColor shr 8) and 0xFF) / 255f) * 1.60f
        val b = srgbToLinear((backgroundColor and 0xFF) / 255f) * 1.76f
        val rend = renderer ?: return
        val options = rend.clearOptions
        options.setClearColor(r.toDouble(), g.toDouble(), b.toDouble(), 1.0)
        options.clear = true
        options.discard = false
        rend.clearOptions = options
    }

    private fun srgbToLinear(c: Float): Float =
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

    private fun requestRender() {
        if (!attached || frameScheduled) return
        frameScheduled = true
        dirty = true
        choreographer.postFrameCallback(frameCallback)
    }

    private fun renderFrame(frameTimeNanos: Long): Boolean {
        val rend = renderer ?: return false
        val sc = swapChain ?: return false
        val v = view ?: return false
        if (uiHelper?.isReadyToRender != true) return false
        if (rend.beginFrame(sc, frameTimeNanos)) {
            rend.render(v)
            rend.endFrame()
            if (onFirstFrame != null && firstFrameFence == null) {
                // endFrame only submits work. The GL backend may still be compiling shaders.
                firstFrameFence = engine?.createFence()
                engine?.flush()
                checkFirstFrame()
            }
            return true
        }
        return false
    }

    private fun checkFirstFrame() {
        val fence = firstFrameFence ?: return
        if (fence.wait(Fence.Mode.DONT_FLUSH, 0) == Fence.FenceStatus.TIMEOUT_EXPIRED) {
            mainHandler.postDelayed(::checkFirstFrame, 16L)
            return
        }
        engine?.destroyFence(fence)
        firstFrameFence = null
        onFirstFrame?.invoke()
        onFirstFrame = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        initFilament()
        requestRender()
    }

    override fun onDetachedFromWindow() {
        attached = false
        mainHandler.removeCallbacksAndMessages(null)
        choreographer.removeFrameCallback(frameCallback)
        frameScheduled = false
        cleanup()
        super.onDetachedFromWindow()
    }

    private fun cleanup() {
        val eng = engine ?: return
        firstFrameFence?.let { eng.destroyFence(it) }
        firstFrameFence = null
        uiHelper?.let { runCatching { it.detach() } }
        uiHelper = null
        swapChain?.let { runCatching { eng.destroySwapChain(it) } }
        swapChain = null
        destroyAssets()
        runCatching { assetLoader?.destroy() }
        assetLoader = null
        runCatching { resourceLoader?.destroy() }
        resourceLoader = null
        runCatching { materialProvider?.destroy() }
        materialProvider = null
        lightEntities.forEach { entity ->
            runCatching {
                eng.lightManager.destroy(entity)
                eng.entityManager.destroy(entity)
            }
        }
        lightEntities.clear()
        indirectLight?.let { runCatching { eng.destroyIndirectLight(it) } }
        indirectLight = null
        if (cameraEntity != 0) {
            runCatching { eng.destroyCameraComponent(cameraEntity) }
            runCatching { eng.entityManager.destroy(cameraEntity) }
            cameraEntity = 0
        }
        camera = null
        view?.let { runCatching { eng.destroyView(it) } }
        view = null
        renderer?.let { runCatching { eng.destroyRenderer(it) } }
        renderer = null
        scene?.let { runCatching { eng.destroyScene(it) } }
        scene = null
        runCatching { eng.destroy() }
        engine = null
    }

    // UiHelper callbacks
    override fun onNativeWindowChanged(surface: Surface) {
        val eng = engine ?: return
        swapChain?.let { runCatching { eng.destroySwapChain(it) } }
        swapChain = eng.createSwapChain(surface)
        requestRender()
    }

    override fun onDetachedFromSurface() {
        swapChain?.let { sc -> engine?.let { runCatching { it.destroySwapChain(sc) } } }
        swapChain = null
    }

    override fun onResized(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        surfaceWidth = width
        surfaceHeight = height
        aspect = width.toFloat() / height.toFloat()
        applyViewport()
        updateCamera()
        requestRender()
    }
}

package dev.sebastiano.bravissima.ui.components

import android.content.Context
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.Filament
import com.google.android.filament.EntityManager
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
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Wireless speakers the soundbar reports as linked in the signed-in gRPC state. */
data class ConnectedSpeakerSystem(
    val subwoofer: Boolean = false,
    val rearLeft: Boolean = false,
    val rearRight: Boolean = false,
) {
    val hasAccessories: Boolean get() = subwoofer || rearLeft || rearRight

    /** Short accessible summary of the rendered system. */
    fun description(): String = buildString {
        append("3D view of the soundbar")
        val parts = buildList {
            if (subwoofer) add("subwoofer")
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

        fun fromGrpc(values: Map<String, GrpcValue>): ConnectedSpeakerSystem = ConnectedSpeakerSystem(
            subwoofer = connected(values, "sw") || connected(values, "sw2"),
            rearLeft = connected(values, "rl"),
            rearRight = connected(values, "rr"),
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
)
private data class CameraGeometry(
    val eye: Vec3,
    val target: Vec3,
    val aspect: Float,
    val distance: Float,
)
private object SceneCamera {
    const val FOV_Y = 30.0
    private const val LED_X = 0.590f
    private const val LED_Y = 0.009f
    private const val LED_Z = 0.0575f

    fun geometry(system: ConnectedSpeakerSystem, aspect: Float, shot: CameraShot): CameraGeometry {
        val aspectNow = aspect.coerceAtLeast(0.1f).toDouble()
        val fovY = FOV_Y
        val horizontalFov = Math.toDegrees(
            2.0 * kotlin.math.atan(kotlin.math.tan(Math.toRadians(fovY / 2.0)) * aspectNow),
        )
        val limitingFov = minOf(fovY, horizontalFov)
        val hasAccessories = system.hasAccessories
        val targetX = if (hasAccessories) 0f else shot.focusX
        val targetY = if (hasAccessories) 0.16f else shot.focusY
        val targetZ = if (hasAccessories) -0.27f else 0f
        val radius = if (hasAccessories) 1.13f else 0.68f
        val fit = if (hasAccessories) 0.84f else 0.78f
        val distance = (radius / sin(Math.toRadians(limitingFov / 2.0))).toFloat() *
            fit * shot.zoom.coerceAtLeast(0.05f)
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

    fun projectLed(geometry: CameraGeometry): Pair<Float, Float>? {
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
        val vx = LED_X - eye.x
        val vy = LED_Y - eye.y
        val vz = LED_Z - eye.z
        val z = vx * fx + vy * fy + vz * fz
        if (z <= 0.001f) return null
        val x = vx * rx + vy * ry + vz * rz
        val y = vx * ux + vy * uy + vz * uz
        val tanHalf = kotlin.math.tan(Math.toRadians(FOV_Y / 2.0)).toFloat()
        val ndcX = x / (z * tanHalf * geometry.aspect)
        val ndcY = y / (z * tanHalf)
        return (ndcX * 0.5f + 0.5f) to (0.5f - ndcY * 0.5f)
    }
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun onboardingShot(progress: Float): CameraShot {
    val p = progress.coerceIn(0f, 1f)
    return when {
        p < 0.38f -> {
            val k = smoothstep(0f, 1f, p / 0.38f)
            CameraShot(
                yawDeg = lerpFloat(8f, -8f, k),
                pitchDeg = 8f,
                zoom = 0.34f,
                focusX = lerpFloat(-0.52f, 0.50f, k),
                focusY = 0.018f,
            )
        }
        p < 0.69f -> {
            val k = smoothstep(0f, 1f, (p - 0.38f) / 0.31f)
            CameraShot(
                yawDeg = -8f,
                pitchDeg = 8f,
                zoom = lerpFloat(0.34f, 0.31f, k),
                focusX = 0.50f,
                focusY = 0.018f,
            )
        }
        else -> {
            val k = smoothstep(0.69f, 1f, p)
            CameraShot(
                yawDeg = lerpFloat(-8f, -22f, k),
                pitchDeg = lerpFloat(8f, 13f, k),
                zoom = lerpFloat(0.31f, 1f, k),
                focusX = lerpFloat(0.50f, 0f, k),
                focusY = lerpFloat(0.018f, 0.032f, k),
            )
        }
    }
}

/**
 * Persistent onboarding 3D stage: cinematic zoom-out from the right-end command LED on the
 * soundbar, then a settled bottom-of-screen bar with a green LED that blinks on step completion.
 * [progress] is 0..1 for the intro camera/text move (pass 1f after the intro).
 */
@Composable
fun OnboardingStage(
    progress: Float,
    pulseToken: Int,
    modifier: Modifier = Modifier,
    height: Dp? = 140.dp,
    onLedAnchor: ((Float, Float) -> Unit)? = null,
) {
    val pal = signalColors(SoundbarState())
    val reducedMotion = rememberReducedMotion()
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(pulseToken, reducedMotion) {
        if (reducedMotion || pulseToken <= 0) {
            pulse.snapTo(0f)
            return@LaunchedEffect
        }
        pulse.snapTo(0f)
        repeat(2) {
            pulse.animateTo(1f, tween(120, easing = FastOutSlowInEasing))
            pulse.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
        }
    }
    val t = progress.coerceIn(0f, 1f)
    val shot = onboardingShot(t)
    val baseLed = when {
        reducedMotion -> 1f
        t < 0.36f -> 0f
        t < 0.385f -> smoothstep(0.36f, 0.385f, t)
        t < 0.42f -> 1f
        t < 0.445f -> 1f - smoothstep(0.42f, 0.445f, t)
        t < 0.47f -> smoothstep(0.445f, 0.47f, t)
        t < 0.70f -> 1f
        t < 0.90f -> 1f - 0.65f * smoothstep(0.70f, 0.90f, t)
        else -> 0.35f
    }
    val brightness = if (reducedMotion) 1f else (baseLed + pulse.value * 0.85f).coerceIn(0f, 1f)
    val stageModifier = modifier.fillMaxWidth()
        .then(if (height != null) Modifier.height(height) else Modifier.fillMaxSize())
        .background(pal.bg)
        .semantics { contentDescription = "BRAVIA Theatre Bar 9 soundbar" }
    BoxWithConstraints(modifier = stageModifier) {
        val aspect = if (constraints.maxHeight > 0 && constraints.maxWidth > 0) {
            constraints.maxWidth.toFloat() / constraints.maxHeight
        } else {
            2f
        }
        val geometry = SceneCamera.geometry(ConnectedSpeakerSystem.SoundbarOnly, aspect, shot)
        val led = SceneCamera.projectLed(geometry)
        LaunchedEffect(led) {
            if (led != null) onLedAnchor?.invoke(led.first, led.second)
        }
        AndroidView(
            factory = { context -> SoundbarSceneView(context) },
            update = { view ->
                view.setSystem(ConnectedSpeakerSystem.SoundbarOnly)
                view.setSceneBackgroundColor(pal.bg.toArgb())
                view.setShot(shot.yawDeg, shot.pitchDeg, shot.zoom, shot.focusX, shot.focusY)
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (led != null && brightness > 0.01f) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = led.first * size.width
                val cy = led.second * size.height
                if (cx > -size.width * 0.1f && cx < size.width * 1.1f &&
                    cy > -size.height * 0.1f && cy < size.height * 1.1f
                ) {
                    val scale = (1f / shot.zoom.coerceAtLeast(0.2f)).coerceIn(0.8f, 2.4f)
                    val r = 6.dp.toPx() * scale
                    drawCircle(Color(0xFF2FE05A).copy(alpha = 0.15f * brightness), radius = r * 3.6f, center = Offset(cx, cy))
                    drawCircle(Color(0xFF48F573).copy(alpha = 0.42f * brightness), radius = r * 1.9f, center = Offset(cx, cy))
                    drawCircle(Color(0xFFD9FFE2).copy(alpha = 0.96f * brightness), radius = r * 0.68f, center = Offset(cx, cy))
                }
            }
        }
    }
}

/**
 * Interactive Filament scene showing the bar alone or with the subwoofer and rears that the
 * soundbar reports as connected. Assets are the Astra 6.3–modelled GLBs under assets/models.
 */
@Composable
fun SoundSystemScene(
    system: ConnectedSpeakerSystem,
    background: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    var yaw by rememberSaveable { mutableFloatStateOf(-22f) }
    var pitch by rememberSaveable { mutableFloatStateOf(13f) }
    val description = remember(system) { system.description() }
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
        AndroidView(
            factory = { context -> SoundbarSceneView(context) },
            update = { view ->
                view.setSystem(system)
                view.setSceneBackgroundColor(background.toArgb())
                view.setOrbit(yaw, pitch)
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private class SoundbarSceneView(context: Context) : SurfaceView(context), UiHelper.RendererCallback {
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
    private var shot = CameraShot(-22f, 13f, 1f, 0f, 0.032f)
    private var aspect = 1f
    private var backgroundColor = 0xFFECEAE3.toInt()
    private var attached = false
    private var dirty = true
    private var frameScheduled = false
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
        reloadModels()
        updateCamera()
        requestRender()
    }

    fun setOrbit(yaw: Float, pitch: Float) {
        val next = CameraShot(
            yawDeg = yaw,
            pitchDeg = pitch,
            zoom = 1f,
            focusX = 0f,
            focusY = if (system.hasAccessories) 0.16f else 0.032f,
        )
        if (shot == next) return
        shot = next
        updateCamera()
        requestRender()
    }

    fun setShot(yaw: Float, pitch: Float, zoom: Float, focusX: Float, focusY: Float) {
        val next = CameraShot(yaw, pitch, zoom, focusX, focusY)
        if (shot == next) return
        shot = next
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
        val eng = engine ?: return
        val loader = assetLoader ?: return
        val resource = resourceLoader ?: return
        val sc = scene ?: return
        // All assets are metres, +Y up, +Z forward, origin at footprint centre on the support plane.
        loadModel("ht-a9000.glb", x = 0f, y = 0f, z = 0f, yaw = 0f)
        if (system.subwoofer) {
            loadModel("sa-sw5.glb", x = 0f, y = 0f, z = -0.46f, yaw = 0f)
        }
        if (system.rearLeft) {
            loadModel("sa-rs5.glb", x = -0.94f, y = 0f, z = -0.22f, yaw = 18f)
        }
        if (system.rearRight) {
            loadModel("sa-rs5.glb", x = 0.94f, y = 0f, z = -0.22f, yaw = -18f)
        }
        // Keep compiler quiet about unused locals in some code paths.
        if (eng === null || loader === null || resource === null || sc === null) return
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
        val geom = SceneCamera.geometry(system, aspect, shot)
        cam.setProjection(SceneCamera.FOV_Y, geom.aspect.toDouble(), 0.05, 20.0, Camera.Fov.VERTICAL)
        cam.lookAt(
            geom.eye.x.toDouble(), geom.eye.y.toDouble(), geom.eye.z.toDouble(),
            geom.target.x.toDouble(), geom.target.y.toDouble(), geom.target.z.toDouble(),
            0.0, 1.0, 0.0,
        )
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
            return true
        }
        return false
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
        aspect = width.toFloat() / height.toFloat()
        view?.viewport = Viewport(0, 0, width, height)
        updateCamera()
        requestRender()
    }
}

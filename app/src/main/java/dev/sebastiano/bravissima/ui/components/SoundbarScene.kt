package dev.sebastiano.bravissima.ui.components

import android.content.Context
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
    private var yawDeg = -22f
    private var pitchDeg = 13f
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
        if (yawDeg == yaw && pitchDeg == pitch) return
        yawDeg = yaw
        pitchDeg = pitch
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
        val aspectNow = aspect.coerceAtLeast(0.1f)
        val fovY = 30.0
        val horizontalFov = Math.toDegrees(
            2.0 * kotlin.math.atan(kotlin.math.tan(Math.toRadians(fovY / 2.0)) * aspectNow),
        )
        val limitingFov = minOf(fovY, horizontalFov)
        val targetY = if (system.hasAccessories) 0.16f else 0.032f
        val targetZ = if (system.hasAccessories) -0.27f else 0f
        val radius = if (system.hasAccessories) 1.13f else 0.68f
        val distance = (radius / sin(Math.toRadians(limitingFov / 2.0))).toFloat() * (if (system.hasAccessories) 0.84f else 0.78f)
        val yawRad = Math.toRadians(yawDeg.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val cosPitch = cos(pitchRad).toFloat()
        val eyeX = targetZ * 0f + distance * cosPitch * sin(yawRad).toFloat()
        val eyeY = targetY + distance * sin(pitchRad).toFloat()
        val eyeZ = targetZ + distance * cosPitch * cos(yawRad).toFloat()
        cam.setProjection(fovY, aspectNow.toDouble(), 0.05, 20.0, Camera.Fov.VERTICAL)
        cam.lookAt(
            eyeX.toDouble(), eyeY.toDouble(), eyeZ.toDouble(),
            0.0, targetY.toDouble(), targetZ.toDouble(),
            0.0, 1.0, 0.0,
        )
    }

    private fun applyClearColor() {
        // ACES tone mapping compresses even the clear colour; pre-compensate so the
        // swap chain matches the Compose surface behind it.
        val r = srgbToLinear(((backgroundColor shr 16) and 0xFF) / 255f) * 1.42f
        val g = srgbToLinear(((backgroundColor shr 8) and 0xFF) / 255f) * 1.48f
        val b = srgbToLinear((backgroundColor and 0xFF) / 255f) * 1.61f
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

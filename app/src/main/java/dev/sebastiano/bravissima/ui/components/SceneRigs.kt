package dev.sebastiano.bravissima.ui.components

import dev.sebastiano.bravissima.protocol.discovery.SoundbarModels
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal enum class SceneUnitRole { SOUNDBAR, SUBWOOFER, SATELLITE, CONTROL }

internal enum class SceneLedZone { SUB1, SUB2, REAR_LEFT, REAR_RIGHT }

/** One placed GLB unit in a product display scene. Coordinates are metres, +Y up, +Z front. */
internal data class SceneUnit(
    val asset: String,
    val role: SceneUnitRole,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val yawDeg: Float = 0f,
    val zone: SceneLedZone? = null,
)

/**
 * A complete renderable rig for one connected soundbar/product system.
 * [classicSystem] keeps the original Bar 9 camera framing for soundbar-led products;
 * other systems use bounds-derived framing so multi-speaker systems stay in frame.
 */
internal data class SceneRig(
    val modelCode: String,
    val units: List<SceneUnit>,
    val classicSystem: ConnectedSpeakerSystem? = null,
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val targetZ: Float = 0f,
    val radius: Float = 0.68f,
    val fit: Float = 0.84f,
)

/** Runtime selection of the clean-room GLBs in `assets/models`. */
internal object SceneRigs {
    private data class Size(val width: Float, val height: Float, val depth: Float)

    private val sizes: Map<String, Size> = mapOf(
        "ht-a9000.glb" to Size(1.300f, 0.064f, 0.113f),
        "ht-a8000.glb" to Size(1.100f, 0.064f, 0.113f),
        "ht-a7100.glb" to Size(0.950f, 0.064f, 0.125f),
        "ht-a9m2-speaker.glb" to Size(0.289f, 0.306f, 0.129f),
        "ht-a9m2-control.glb" to Size(0.160f, 0.056f, 0.160f),
        "ht-a8.glb" to Size(0.589f, 0.064f, 0.165f),
        "ht-a8-front.glb" to Size(0.160f, 0.337f, 0.165f),
        "ht-b500.glb" to Size(0.900f, 0.064f, 0.100f),
        "ht-b500-sub.glb" to Size(0.192f, 0.388f, 0.400f),
        "ht-b600.glb" to Size(0.950f, 0.064f, 0.110f),
        "ht-b600-sub.glb" to Size(0.210f, 0.388f, 0.388f),
        "ht-s60.glb" to Size(0.907f, 0.064f, 0.090f),
        "ht-s60-sub.glb" to Size(0.275f, 0.388f, 0.388f),
        "ht-s60-rear.glb" to Size(0.106f, 0.216f, 0.098f),
        "ht-s60-amp.glb" to Size(0.175f, 0.052f, 0.175f),
        "ht-s2000.glb" to Size(0.800f, 0.064f, 0.124f),
        "ht-ax7.glb" to Size(0.306f, 0.097f, 0.123f),
        "ht-ax7-rear.glb" to Size(0.122f, 0.039f, 0.122f),
        "ht-a9-speaker.glb" to Size(0.160f, 0.313f, 0.147f),
        "ht-a9-control.glb" to Size(0.150f, 0.052f, 0.150f),
        "sa-sw5.glb" to Size(0.277f, 0.409f, 0.422f),
        "sa-sw3.glb" to Size(0.201f, 0.3825f, 0.402f),
        "sa-sw7.glb" to Size(0.352f, 0.358f, 0.134f),
        "sa-sw8.glb" to Size(0.390f, 0.400f, 0.170f),
        "sa-sw9.glb" to Size(0.390f, 0.400f, 0.350f),
        "sa-rs5.glb" to Size(0.145f, 0.250f, 0.134f),
        "sa-rs3s.glb" to Size(0.100f, 0.187f, 0.100f),
        "sa-rs8.glb" to Size(0.116f, 0.202f, 0.116f),
        "sa-rs9.glb" to Size(0.154f, 0.286f, 0.154f),
    )

    private val classicBarAssets = mapOf(
        "HT-A9000" to "ht-a9000.glb",
        "HT-A8000" to "ht-a8000.glb",
        "HT-A7100" to "ht-a7100.glb",
        "HT-S2000" to "ht-s2000.glb",
    )

    private val fixedRigs: Map<String, List<SceneUnit>> = mapOf(
        "HT-B500" to listOf(
            SceneUnit("ht-b500.glb", SceneUnitRole.SOUNDBAR),
            SceneUnit("ht-b500-sub.glb", SceneUnitRole.SUBWOOFER, z = -0.36f),
        ),
        "HT-B600" to listOf(
            SceneUnit("ht-b600.glb", SceneUnitRole.SOUNDBAR),
            SceneUnit("ht-b600-sub.glb", SceneUnitRole.SUBWOOFER, z = -0.34f),
        ),
        "HT-S60" to listOf(
            SceneUnit("ht-s60.glb", SceneUnitRole.SOUNDBAR),
            SceneUnit("ht-s60-sub.glb", SceneUnitRole.SUBWOOFER, z = -0.36f),
            SceneUnit("ht-s60-rear.glb", SceneUnitRole.SATELLITE, x = -0.72f, z = -0.24f, yawDeg = 18f),
            SceneUnit("ht-s60-rear.glb", SceneUnitRole.SATELLITE, x = 0.72f, z = -0.24f, yawDeg = -18f),
            SceneUnit("ht-s60-amp.glb", SceneUnitRole.CONTROL, x = 0.88f, z = -0.55f),
        ),
        "HT-A9M2" to listOf(
            SceneUnit("ht-a9m2-speaker.glb", SceneUnitRole.SATELLITE, x = -0.68f, z = 0.18f),
            SceneUnit("ht-a9m2-speaker.glb", SceneUnitRole.SATELLITE, x = 0.68f, z = 0.18f),
            SceneUnit("ht-a9m2-speaker.glb", SceneUnitRole.SATELLITE, x = -0.78f, z = -0.45f),
            SceneUnit("ht-a9m2-speaker.glb", SceneUnitRole.SATELLITE, x = 0.78f, z = -0.45f),
            SceneUnit("ht-a9m2-control.glb", SceneUnitRole.CONTROL, z = -0.78f),
        ),
        "HT-A9" to listOf(
            SceneUnit("ht-a9-speaker.glb", SceneUnitRole.SATELLITE, x = -0.72f, z = 0.12f),
            SceneUnit("ht-a9-speaker.glb", SceneUnitRole.SATELLITE, x = 0.72f, z = 0.12f),
            SceneUnit("ht-a9-speaker.glb", SceneUnitRole.SATELLITE, x = -0.82f, z = -0.45f),
            SceneUnit("ht-a9-speaker.glb", SceneUnitRole.SATELLITE, x = 0.82f, z = -0.45f),
            SceneUnit("ht-a9-control.glb", SceneUnitRole.CONTROL, z = -0.80f),
        ),
        "HT-A8" to listOf(
            SceneUnit("ht-a8.glb", SceneUnitRole.SOUNDBAR),
            SceneUnit("ht-a8-front.glb", SceneUnitRole.SATELLITE, x = -0.48f, z = -0.02f),
            SceneUnit("ht-a8-front.glb", SceneUnitRole.SATELLITE, x = 0.48f, z = -0.02f),
        ),
        "HT-AX7" to listOf(
            SceneUnit("ht-ax7.glb", SceneUnitRole.SOUNDBAR),
            SceneUnit("ht-ax7-rear.glb", SceneUnitRole.SATELLITE, x = -0.092f, y = 0.094f),
            SceneUnit("ht-ax7-rear.glb", SceneUnitRole.SATELLITE, x = 0.092f, y = 0.094f),
        ),
    )

    private val allCodes: Set<String> = classicBarAssets.keys + fixedRigs.keys

    /** Resolves a model code, marketing name or regional alias to its canonical catalogue code. */
    fun canonicalModel(model: String?): String? =
        if (model.isNullOrBlank()) "HT-A9000" else SoundbarModels.identify(model)?.code

    fun supports(model: String?): Boolean = canonicalModel(model)?.let { it in allCodes } == true

    fun build(system: ConnectedSpeakerSystem): SceneRig? {
        val code = canonicalModel(system.soundbarModel) ?: return null
        val classicAsset = classicBarAssets[code]
        if (classicAsset != null) {
            val units = mutableListOf(SceneUnit(classicAsset, SceneUnitRole.SOUNDBAR))
            val rearFallback = if (code == "HT-S2000") "sa-rs3s.glb" else "sa-rs5.glb"
            addOptionalSpeakers(
                units = units,
                system = system,
                subZ = -0.46f,
                rearFallback = rearFallback,
            )
            return SceneRig(
                modelCode = code,
                units = units,
                classicSystem = system,
            )
        }
        val base = fixedRigs[code] ?: return null
        val units = base.toMutableList()
        when (code) {
            "HT-A9M2", "HT-A9" -> addOptionalSpeakers(
                units = units,
                system = system,
                subZ = -0.55f,
                allowRears = false,
            )
            "HT-A8" -> addOptionalSpeakers(
                units = units,
                system = system,
                subZ = -0.45f,
            )
            else -> Unit
        }
        return autoFramedRig(code, units)
    }

    private fun addOptionalSpeakers(
        units: MutableList<SceneUnit>,
        system: ConnectedSpeakerSystem,
        subZ: Float,
        allowRears: Boolean = true,
        rearFallback: String = "sa-rs5.glb",
    ) {
        val subModels = buildList {
            if (system.subwoofer) add(resolveSubAsset(system.subwooferModel))
            if (system.subwoofer2) add(resolveSubAsset(system.subwoofer2Model))
        }
        val subPositions = when (subModels.size) {
            1 -> listOf(0f to subZ)
            2 -> listOf(-0.36f to subZ, 0.36f to subZ)
            else -> emptyList()
        }
        subModels.forEachIndexed { index, asset ->
            val (x, z) = subPositions[index]
            units += SceneUnit(
                asset,
                SceneUnitRole.SUBWOOFER,
                x = x,
                z = z,
                zone = if (index == 0) SceneLedZone.SUB1 else SceneLedZone.SUB2,
            )
        }
        if (!allowRears) return
        if (system.rearLeft) {
            units += SceneUnit(
                resolveRearAsset(system.rearLeftModel, rearFallback),
                SceneUnitRole.SATELLITE,
                x = -0.94f, z = -0.22f, yawDeg = 18f,
                zone = SceneLedZone.REAR_LEFT,
            )
        }
        if (system.rearRight) {
            units += SceneUnit(
                resolveRearAsset(system.rearRightModel, rearFallback),
                SceneUnitRole.SATELLITE,
                x = 0.94f, z = -0.22f, yawDeg = -18f,
                zone = SceneLedZone.REAR_RIGHT,
            )
        }
    }

    /** Bounding dimensions in metres for LED placement. */
    internal fun dimensions(asset: String): Triple<Float, Float, Float>? =
        sizes[asset]?.let { Triple(it.width, it.height, it.depth) }

    private fun resolveSubAsset(raw: String?): String = when (normalize(raw)) {
        "SASW3" -> "sa-sw3.glb"
        "SASW5" -> "sa-sw5.glb"
        "SASW7" -> "sa-sw7.glb"
        "SASW8" -> "sa-sw8.glb"
        "SASW9" -> "sa-sw9.glb"
        else -> "sa-sw5.glb"
    }

    private fun resolveRearAsset(raw: String?, fallback: String): String = when (normalize(raw)) {
        "SARS3S" -> "sa-rs3s.glb"
        "SARS5" -> "sa-rs5.glb"
        "SARS8" -> "sa-rs8.glb"
        "SARS9" -> "sa-rs9.glb"
        else -> fallback
    }

    private fun normalize(raw: String?): String =
        raw.orEmpty().uppercase().filter { it.isLetterOrDigit() }

    private fun autoFramedRig(code: String, units: List<SceneUnit>): SceneRig {
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        var maxY = 0f
        for (unit in units) {
            val size = sizes[unit.asset] ?: continue
            val rad = Math.toRadians(unit.yawDeg.toDouble())
            val c = abs(cos(rad)).toFloat()
            val s = abs(sin(rad)).toFloat()
            val halfX = (c * size.width + s * size.depth) * 0.5f
            val halfZ = (s * size.width + c * size.depth) * 0.5f
            minX = minOf(minX, unit.x - halfX)
            maxX = maxOf(maxX, unit.x + halfX)
            minZ = minOf(minZ, unit.z - halfZ)
            maxZ = maxOf(maxZ, unit.z + halfZ)
            maxY = maxOf(maxY, unit.y + size.height)
        }
        if (!minX.isFinite() || !minZ.isFinite()) {
            return SceneRig(modelCode = code, units = units)
        }
        val centerX = (minX + maxX) * 0.5f
        val centerZ = (minZ + maxZ) * 0.5f
        val halfWidth = (maxX - minX) * 0.5f
        val halfDepth = (maxZ - minZ) * 0.5f
        val radius = maxOf(
            halfWidth * 1.20f,
            halfDepth * 1.10f,
            maxY * 1.25f,
            0.25f,
        )
        return SceneRig(
            modelCode = code,
            units = units,
            targetX = centerX,
            targetY = maxY * 0.42f,
            targetZ = centerZ,
            radius = radius,
            fit = 0.84f,
        )
    }
}

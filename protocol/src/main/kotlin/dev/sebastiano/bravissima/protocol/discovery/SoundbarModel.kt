package dev.sebastiano.bravissima.protocol.discovery

/** How far Bravissima's accountless LAN control has been validated for a model. */
enum class ModelSupport(val connectable: Boolean, val rank: Int) {
    /** TCP 33336 controls verified by Bravissima on real hardware. */
    VERIFIED(connectable = true, rank = 0),
    /** Expected to work over TCP 33336, but not tested by Bravissima yet. */
    EXPERIMENTAL(connectable = true, rank = 1),
    /** No usable accountless TCP lane; may work through the signed-in gRPC lane. */
    GRPC_ONLY(connectable = false, rank = 2),
    /** The official app talks to this model over Bluetooth only. */
    BLUETOOTH_ONLY(connectable = false, rank = 3),
    /** Not a known BRAVIA Connect soundbar/home-theatre model. */
    UNKNOWN(connectable = false, rank = 4),
}

data class SoundbarModel(
    val code: String,
    val marketingName: String,
    val support: ModelSupport,
    val aliases: List<String> = emptyList(),
)

/**
 * Public model catalogue for Sony's BRAVIA Connect soundbars and home-theatre systems.
 *
 * Marketing names/codes come from Sony's public "BRAVIA Connect app compatible models"
 * article; transport expectations come from the community device matrix in the MIT
 * bravia-quad-homeassistant project. No Sony binary or asset data is included here.
 */
object SoundbarModels {
    val entries: List<SoundbarModel> = listOf(
        SoundbarModel("HT-A9000", "BRAVIA Theatre Bar 9", ModelSupport.VERIFIED),
        SoundbarModel("HT-A8000", "BRAVIA Theatre Bar 8", ModelSupport.EXPERIMENTAL),
        SoundbarModel("HT-A7100", "BRAVIA Theatre Bar 7", ModelSupport.EXPERIMENTAL),
        SoundbarModel("HT-A9M2", "BRAVIA Theatre Quad", ModelSupport.EXPERIMENTAL),
        // Community-verified TCP model outside the official BRAVIA Connect list.
        SoundbarModel("HT-A9", "BRAVIA Theatre A9", ModelSupport.EXPERIMENTAL),
        SoundbarModel("HT-A8", "BRAVIA Theatre Trio", ModelSupport.GRPC_ONLY),
        SoundbarModel(
            "HT-B500",
            "BRAVIA Theatre Bar 5",
            ModelSupport.BLUETOOTH_ONLY,
            aliases = listOf("HT-BC50", "HT-BD50"),
        ),
        SoundbarModel(
            "HT-B600",
            "BRAVIA Theatre Bar 6",
            ModelSupport.BLUETOOTH_ONLY,
            aliases = listOf("HT-BD60"),
        ),
        SoundbarModel("HT-S60", "BRAVIA Theatre System 6", ModelSupport.BLUETOOTH_ONLY),
        SoundbarModel("HT-S2000", "HT-S2000", ModelSupport.BLUETOOTH_ONLY),
        SoundbarModel("HT-AX7", "HT-AX7", ModelSupport.BLUETOOTH_ONLY),
    )

    private fun normalize(raw: String): String =
        raw.lowercase().filter { it.isLetterOrDigit() }

    /** Matches a model code, marketing name or regional variant alias. */
    fun identify(value: String?): SoundbarModel? {
        val key = value?.let(::normalize)?.takeIf { it.isNotEmpty() } ?: return null
        return entries.firstOrNull { model ->
            normalize(model.code) == key ||
                normalize(model.marketingName) == key ||
                model.aliases.any { normalize(it) == key }
        }
    }

    fun supportFor(value: String?): ModelSupport = identify(value)?.support ?: ModelSupport.UNKNOWN

    /** Human-facing model label for a raw `system.modeltype` code. */
    fun displayName(raw: String?): String? {
        val code = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val model = identify(code) ?: return null
        return "${model.marketingName} ($code)"
    }
}

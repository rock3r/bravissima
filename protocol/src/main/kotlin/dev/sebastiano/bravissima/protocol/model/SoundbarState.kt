package dev.sebastiano.bravissima.protocol.model

enum class LinkPhase { DISCONNECTED, CONNECTING, CONNECTED }

enum class FeatureAvailability { UNKNOWN, AVAILABLE, REFUSED }

/** Last known value + availability for one feature. */
data class FeatureSnapshot(
    val raw: String? = null,
    val value: FeatureValue? = null,
    val availability: FeatureAvailability = FeatureAvailability.UNKNOWN,
    val updatedAtMillis: Long = 0,
) {
    val isAvailable: Boolean get() = availability == FeatureAvailability.AVAILABLE
    val isRefused: Boolean get() = availability == FeatureAvailability.REFUSED
}

/** Immutable snapshot of everything Bravissima knows about the connected soundbar. */
data class SoundbarState(
    val link: LinkPhase = LinkPhase.DISCONNECTED,
    val host: String? = null,
    val features: Map<SoundbarFeature, FeatureSnapshot> = emptyMap(),
    /** True while the device also has an unverified raw feature key outside the catalogue. */
    val pendingWrites: Set<SoundbarFeature> = emptySet(),
    val lastError: String? = null,
    val connectedAtMillis: Long? = null,
    val updatedAtMillis: Long = 0,
) {
    val powerOn: Boolean? get() = features[SoundbarFeature.POWER]?.value?.toggleOnOrNull
    val isUsable: Boolean get() = link == LinkPhase.CONNECTED && lastError == null
    val externalControlOn: Boolean? get() = features[SoundbarFeature.EXTERNAL_CONTROL]?.value?.toggleOnOrNull

    fun snapshot(feature: SoundbarFeature): FeatureSnapshot =
        features[feature] ?: FeatureSnapshot()

    fun supports(feature: SoundbarFeature): Boolean = snapshot(feature).isAvailable

    fun toggle(feature: SoundbarFeature): Boolean? = snapshot(feature).value?.toggleOnOrNull

    fun level(feature: SoundbarFeature): Int? = snapshot(feature).value?.levelOrNull

    fun choice(feature: SoundbarFeature): String? = snapshot(feature).value?.choiceOrNull

    fun text(feature: SoundbarFeature): String? = snapshot(feature).value?.textOrNull
}

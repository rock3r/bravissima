package dev.sebastiano.bravissima.protocol.discovery

/**
 * A soundbar discovered via mDNS `_sonysmarthome._tcp` (same record the official app uses).
 * TXT keys are raw strings from NsdManager's attributes map.
 */
data class DiscoveredSoundbar(
    val instanceName: String,
    val modelName: String,
    val uniqueId: String,
    val host: String?,
    val port: Int?,
    val txt: Map<String, String>,
) {
    val identifiedModelName: String? get() = txt["imName"]?.takeIf { it.isNotBlank() }
    val modelType: String? get() = txt["mNumber"]?.takeIf { it.isNotBlank() }
    val firmware: String? get() = txt["fwVer"]?.takeIf { it.isNotBlank() }
    val ipAddress: String? get() = txt["ipAddr"]?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
    val destination: String? get() = txt["dest"]?.takeIf { it.isNotBlank() }
    val capabilityId: String? get() = txt["capId"]?.takeIf { it.isNotBlank() }
    val friendlyName: String? get() = txt["fName"]?.takeIf { it.isNotBlank() }
    val address: String? get() = ipAddress ?: host?.takeIf { it.isNotBlank() }

    val displayName: String
        get() = friendlyName ?: identifiedModelName ?: modelName

    /** Resolved via the model code in `imName` or the marketing name in the instance name. */
    val model: SoundbarModel?
        get() = SoundbarModels.identify(identifiedModelName) ?: SoundbarModels.identify(modelName)

    val modelSupport: ModelSupport
        get() = model?.support ?: ModelSupport.UNKNOWN

    /** True for verified and experimental TCP-capable models. */
    val isSupportedModel: Boolean
        get() = modelSupport.connectable

    val isExperimentalModel: Boolean
        get() = modelSupport == ModelSupport.EXPERIMENTAL

    companion object {
        const val SERVICE_TYPE = "_sonysmarthome._tcp"
    }
}

object DiscoveryParser {
    /** Parses `BRAVIA Theatre Bar 9-<40 hex unique id>` → (model marketing name, unique id). */
    fun splitInstanceName(instanceName: String): Pair<String, String>? {
        val trimmed = instanceName.trim()
        val dash = trimmed.lastIndexOf('-')
        if (dash <= 0 || dash == trimmed.lastIndex) return null
        val suffix = trimmed.substring(dash + 1)
        if (suffix.length < 16) return null
        if (!suffix.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return trimmed.substring(0, dash) to suffix
    }

    fun fromNsd(
        instanceName: String,
        host: String?,
        port: Int?,
        attributes: Map<String, String>,
    ): DiscoveredSoundbar? {
        val (modelName, uniqueId) = splitInstanceName(instanceName) ?: return null
        val txt = attributes.filterValues { it.isNotBlank() }
        return DiscoveredSoundbar(
            instanceName = instanceName,
            modelName = modelName,
            uniqueId = uniqueId,
            host = host,
            port = port,
            txt = txt,
        )
    }
}

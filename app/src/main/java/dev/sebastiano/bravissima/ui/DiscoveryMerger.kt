package dev.sebastiano.bravissima.ui

import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.discovery.ModelSupport
import dev.sebastiano.bravissima.protocol.discovery.ScannedSoundbar

/** One canonical soundbar result merged from mDNS and a user-initiated subnet scan. */
data class DiscoveryHit(
    val address: String,
    val displayName: String,
    val modelName: String,
    val identifiedModel: String?,
    val firmware: String?,
    val uniqueId: String?,
    val support: ModelSupport,
    val mdnsDevice: DiscoveredSoundbar?,
) {
    val supported: Boolean get() = support.connectable
    val experimental: Boolean get() = support == ModelSupport.EXPERIMENTAL
}

/**
 * Merges mDNS and subnet-scan hits by address so the same soundbar never appears twice as
 * "HT-A9000" and "BRAVIA Theatre Bar 9", preferring the richer mDNS record.
 */
object DiscoveryMerger {
    fun merge(
        discovered: List<DiscoveredSoundbar>,
        scanned: List<ScannedSoundbar>,
    ): List<DiscoveryHit> {
        val byAddress = LinkedHashMap<String, DiscoveryHit>()
        for (device in discovered) {
            val address = device.address?.trim()?.takeIf { it.isNotBlank() } ?: continue
            val model = device.model
            val candidate = DiscoveryHit(
                address = address,
                displayName = device.friendlyName ?: model?.marketingName ?: device.displayName,
                modelName = model?.marketingName ?: device.modelName,
                identifiedModel = device.identifiedModelName ?: model?.code,
                firmware = device.firmware,
                uniqueId = device.uniqueId,
                support = model?.support ?: ModelSupport.UNKNOWN,
                mdnsDevice = device,
            )
            val existing = byAddress[address]
            byAddress[address] = when {
                existing == null -> candidate
                candidate.support.rank < existing.support.rank -> candidate
                candidate.support.rank > existing.support.rank -> existing
                existing.firmware == null && candidate.firmware != null ->
                    existing.copy(firmware = candidate.firmware)
                existing.identifiedModel == null && candidate.identifiedModel != null ->
                    existing.copy(identifiedModel = candidate.identifiedModel)
                else -> existing
            }
        }
        for (found in scanned) {
            val address = found.host.trim().takeIf { it.isNotBlank() } ?: continue
            val model = found.model
            val support = found.modelSupport
            val displayName = model?.marketingName ?: found.modelName
            val identified = if (model != null) found.modelName else null
            val existing = byAddress[address]
            if (existing == null) {
                byAddress[address] = DiscoveryHit(
                    address = address,
                    displayName = displayName,
                    modelName = found.modelName,
                    identifiedModel = identified,
                    firmware = null,
                    uniqueId = null,
                    support = support,
                    mdnsDevice = null,
                )
            } else {
                val preferScan = !existing.supported && support.connectable
                byAddress[address] = existing.copy(
                    displayName = if (preferScan) displayName else existing.displayName,
                    modelName = if (preferScan) found.modelName else existing.modelName,
                    identifiedModel = if (preferScan) {
                        identified ?: existing.identifiedModel
                    } else {
                        existing.identifiedModel ?: identified
                    },
                    support = if (support.rank < existing.support.rank) support else existing.support,
                )
            }
        }
        return byAddress.values.sortedWith(
            compareBy<DiscoveryHit>(
                { !it.supported },
                { it.support.rank },
                { it.displayName.lowercase() },
                { it.address },
            ),
        )
    }
}

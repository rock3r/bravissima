package dev.sebastiano.bravissima.ui

import dev.sebastiano.bravissima.protocol.discovery.DiscoveredSoundbar
import dev.sebastiano.bravissima.protocol.discovery.ScannedSoundbar

/** One canonical soundbar result merged from mDNS and a user-initiated /24 scan. */
data class DiscoveryHit(
    val address: String,
    val displayName: String,
    val modelName: String,
    val identifiedModel: String?,
    val firmware: String?,
    val uniqueId: String?,
    val supported: Boolean,
    val mdnsDevice: DiscoveredSoundbar?,
)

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
            val candidate = DiscoveryHit(
                address = address,
                displayName = device.displayName,
                modelName = device.modelName,
                identifiedModel = device.identifiedModelName,
                firmware = device.firmware,
                uniqueId = device.uniqueId,
                supported = device.isSupportedModel,
                mdnsDevice = device,
            )
            val existing = byAddress[address]
            byAddress[address] = when {
                existing == null -> candidate
                !existing.supported && candidate.supported -> candidate
                existing.supported && !candidate.supported -> existing
                existing.firmware == null && candidate.firmware != null -> candidate
                existing.identifiedModel == null && candidate.identifiedModel != null -> candidate.copy(uniqueId = existing.uniqueId, mdnsDevice = existing.mdnsDevice)
                else -> existing
            }
        }
        for (found in scanned) {
            val address = found.host.trim().takeIf { it.isNotBlank() } ?: continue
            val existing = byAddress[address]
            val supported = found.supported
            if (existing == null) {
                byAddress[address] = DiscoveryHit(
                    address = address,
                    displayName = if (supported) "BRAVIA Theatre Bar 9" else found.modelName,
                    modelName = found.modelName,
                    identifiedModel = if (supported) "HT-A9000" else null,
                    firmware = null,
                    uniqueId = null,
                    supported = supported,
                    mdnsDevice = null,
                )
            } else {
                byAddress[address] = existing.copy(
                    supported = existing.supported || supported,
                    identifiedModel = existing.identifiedModel ?: if (supported) "HT-A9000" else null,
                )
            }
        }
        return byAddress.values.sortedWith(
            compareBy<DiscoveryHit>({ !it.supported }, { it.displayName.lowercase() }, { it.address }),
        )
    }
}

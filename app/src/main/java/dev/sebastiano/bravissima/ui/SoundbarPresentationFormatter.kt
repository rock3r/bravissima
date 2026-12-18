package dev.sebastiano.bravissima.ui

import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.choiceOrNull
import dev.sebastiano.bravissima.protocol.model.levelOrNull
import dev.sebastiano.bravissima.protocol.model.toggleOnOrNull

/** Plain-English presentation for raw device values; no protocol tokens leak into the UI. */
object SoundbarPresentationFormatter {
    fun readOnlyValue(feature: SoundbarFeature, raw: String): String = when (feature) {
        SoundbarFeature.MODEL -> when (raw) {
            "HT-A9000" -> "BRAVIA Theatre Bar 9 (HT-A9000)"
            else -> raw
        }
        SoundbarFeature.DESTINATION -> when (raw.lowercase()) {
            "ce" -> "Europe"
            "us" -> "United States"
            "cn" -> "China"
            "jp" -> "Japan"
            "au" -> "Australia"
            "hk" -> "Hong Kong"
            "tw" -> "Taiwan"
            "kr" -> "South Korea"
            "gb", "uk" -> "United Kingdom"
            else -> raw.uppercase()
        }
        SoundbarFeature.LANGUAGE -> raw.replaceFirstChar { it.uppercase() }
        SoundbarFeature.MANUFACTURER -> raw.replaceFirstChar { it.uppercase() }
        SoundbarFeature.BT_MODE -> when (raw.lowercase()) {
            "rx" -> "Receiver mode"
            "tx" -> "Transmitter mode"
            else -> raw
        }
        SoundbarFeature.NETWORK_MODE -> when (raw.lowercase()) {
            "wireless" -> "Wi-Fi"
            "wired" -> "Wired LAN"
            else -> raw.replaceFirstChar { it.uppercase() }
        }
        SoundbarFeature.NETWORK_DHCP -> if (raw.equals("on", true) || raw == "1") "On" else "Off"
        SoundbarFeature.TIMEZONE -> formatTimeZone(raw)
        SoundbarFeature.TEMPERATURE -> formatTemperature(raw)
        else -> raw
    }

    fun formattedValue(feature: SoundbarFeature, value: FeatureValue?): String? = when (value) {
        is FeatureValue.Toggle -> if (value.on) "On" else "Off"
        is FeatureValue.Level -> "${value.value}${unitFor(feature)}"
        is FeatureValue.Choice -> FeatureLabels.choice(feature, value.value)
        is FeatureValue.Text -> readOnlyValue(feature, value.value)
        null -> null
    }

    fun unitFor(feature: SoundbarFeature): String = when (feature) {
        SoundbarFeature.AV_SYNC -> " ms"
        else -> ""
    }

    fun describeState(feature: SoundbarFeature, value: FeatureValue?): String {
        val label = FeatureLabels.label(feature)
        val formatted = formattedValue(feature, value) ?: return label
        return "$label $formatted"
    }

    fun describeToggle(feature: SoundbarFeature, state: dev.sebastiano.bravissima.protocol.model.SoundbarState): String? {
        val on = state.snapshot(feature).value?.toggleOnOrNull ?: return null
        return describeState(feature, FeatureValue.Toggle(on))
    }

    private fun formatTimeZone(raw: String): String {
        val parts = raw.split('|')
        val zone = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return raw
        val offsetMinutes = parts.getOrNull(1)?.toIntOrNull() ?: return zone
        val sign = if (offsetMinutes >= 0) "+" else "-"
        val abs = kotlin.math.abs(offsetMinutes)
        val hours = abs / 60
        val minutes = abs % 60
        val offset = if (minutes == 0) "UTC$sign$hours" else "UTC$sign$hours:%02d".format(minutes)
        return "$zone ($offset)"
    }

    private fun formatTemperature(raw: String): String {
        val f = Regex("F:(-?\\d+)").find(raw)?.groupValues?.get(1)?.toIntOrNull()
        val c = Regex("C:(-?\\d+)").find(raw)?.groupValues?.get(1)?.toIntOrNull()
        return when {
            c != null && f != null -> "$c °C ($f °F)"
            c != null -> "$c °C"
            f != null -> "$f °F"
            else -> raw
        }
    }
}

package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.ui.SoundbarPresentationFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SoundbarPresentationFormatterTest {
    @Test
    fun formatsRawProtocolTokensAsPlainEnglish() {
        assertEquals("Europe", SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.DESTINATION, "ce"))
        assertEquals("Wi-Fi", SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.NETWORK_MODE, "wireless"))
        assertEquals("Receiver mode", SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.BT_MODE, "rx"))
        assertEquals("Europe/Rome (UTC+1)", SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.TIMEZONE, "Europe/Rome|60"))
        assertEquals("51 °C (123 °F)", SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.TEMPERATURE, "F:123 C:51"))
        assertEquals("Europe/Rome (UTC-3:30)", SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.TIMEZONE, "Europe/Rome|-210"))
        assertEquals("HT-A9000", SoundbarPresentationFormatter.readOnlyValue(SoundbarFeature.MODEL, "HT-A9000").substringAfter("(").trimEnd(')'))
    }

    @Test
    fun formatsLevelsWithUnitsAndNulls() {
        assertEquals("120 ms", SoundbarPresentationFormatter.formattedValue(SoundbarFeature.AV_SYNC, FeatureValue.Level(120)))
        assertEquals("12", SoundbarPresentationFormatter.formattedValue(SoundbarFeature.VOLUME, FeatureValue.Level(12)))
        assertEquals("On", SoundbarPresentationFormatter.formattedValue(SoundbarFeature.NIGHT_MODE, FeatureValue.Toggle(true)))
        assertEquals("Off", SoundbarPresentationFormatter.formattedValue(SoundbarFeature.NIGHT_MODE, FeatureValue.Toggle(false)))
        assertEquals("Europe", SoundbarPresentationFormatter.formattedValue(SoundbarFeature.DESTINATION, FeatureValue.Text("ce")))
        assertNull(SoundbarPresentationFormatter.formattedValue(SoundbarFeature.VOLUME, null))
    }

    @Test
    fun formatsChoicesWithoutLeakingTokens() {
        assertEquals("eARC", SoundbarPresentationFormatter.formattedValue(SoundbarFeature.HDMI_ARC, FeatureValue.Choice("earc")))
        assertEquals("Sound quality", SoundbarPresentationFormatter.formattedValue(SoundbarFeature.BT_CONNECTION_QUALITY, FeatureValue.Choice("prioritysound")))
        assertEquals("Main + Sub", SoundbarPresentationFormatter.formattedValue(SoundbarFeature.DUAL_MONO, FeatureValue.Choice("main_sub")))
    }
}

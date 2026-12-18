package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.model.FeatureCodec
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.model.SoundbarState
import dev.sebastiano.bravissima.protocol.model.levelOrNull
import dev.sebastiano.bravissima.protocol.model.toggleOnOrNull
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureCodecTest {
    @Test
    fun parsesTogglesLevelsChoicesTextAndRefusals() {
        assertEquals(FeatureValue.Toggle(true), FeatureCodec.parse(SoundbarFeature.POWER, "on"))
        assertEquals(FeatureValue.Toggle(false), FeatureCodec.parse(SoundbarFeature.POWER, "off"))
        assertEquals(FeatureValue.Toggle(true), FeatureCodec.parse(SoundbarFeature.VOICE_ENHANCER, "upon"))
        assertEquals(FeatureValue.Toggle(false), FeatureCodec.parse(SoundbarFeature.VOICE_ENHANCER, "upoff"))
        assertNull(FeatureCodec.parse(SoundbarFeature.VOICE_ENHANCER, "on"))

        assertEquals(FeatureValue.Level(24), FeatureCodec.parse(SoundbarFeature.VOLUME, "24"))
        assertNull(FeatureCodec.parse(SoundbarFeature.VOLUME, "NaN"))
        assertEquals(FeatureValue.Choice("auto"), FeatureCodec.parse(SoundbarFeature.DRC, "auto"))
        assertEquals(FeatureValue.Text("HT-A9000"), FeatureCodec.parse(SoundbarFeature.MODEL, "HT-A9000"))
    }

    @Test
    fun refusesErrAndNak() {
        assertTrue(FeatureCodec.isRefusal("ERR"))
        assertTrue(FeatureCodec.isRefusal("nak"))
        assertFalse(FeatureCodec.isRefusal("on"))
        assertNull(FeatureCodec.parse(SoundbarFeature.POWER, "ERR"))
        assertNull(FeatureCodec.parse(SoundbarFeature.VOLUME, "NAK"))
    }

    @Test
    fun encodesWritesWithNumericLevelsAndWireStrings() {
        assertEquals(JsonPrimitive(42), FeatureCodec.encodeJson(SoundbarFeature.VOLUME, FeatureValue.Level(42)))
        assertEquals(JsonPrimitive("on"), FeatureCodec.encodeJson(SoundbarFeature.NIGHT_MODE, FeatureValue.Toggle(true)))
        assertEquals(JsonPrimitive("upoff"), FeatureCodec.encodeJson(SoundbarFeature.VOICE_ENHANCER, FeatureValue.Toggle(false)))
        assertEquals(JsonPrimitive(-3), FeatureCodec.encodeJson(SoundbarFeature.BASS, FeatureValue.Level(-3)))

        // Read-only features never encode a write.
        assertNull(FeatureCodec.encodeJson(SoundbarFeature.MODEL, FeatureValue.Text("x")))
        // Type mismatch is rejected.
        assertNull(FeatureCodec.encodeJson(SoundbarFeature.VOLUME, FeatureValue.Toggle(true)))
    }

    @Test
    fun catalogueHasUniqueWireKeysAndExpectedVerifiedFeatures() {
        val keys = SoundbarFeature.entries.map { it.wireKey }
        assertEquals(keys.size, keys.toSet().size)
        assertNotNull(SoundbarFeature.byWireKey["system.externalcontrol"])
        assertNotNull(SoundbarFeature.byWireKey["audio.virtualizer"])
        assertEquals(41, SoundbarFeature.entries.size)
        assertEquals(
            listOf(SoundbarFeature.DRC, SoundbarFeature.AUTO_VOLUME),
            SoundbarFeature.entries.filter { it.polls }.sortedBy { it.ordinal },
        )
        assertEquals("tv", (SoundbarFeature.INPUT.spec as dev.sebastiano.bravissima.protocol.model.ValueSpec.Choice).selectable.first())
    }

    @Test
    fun stateHelpersReadTypedValues() {
        val state = SoundbarState()
        assertNull(state.powerOn)
        assertNull(state.level(SoundbarFeature.VOLUME))
        val s2 = state.copy(
            features = mapOf(
                SoundbarFeature.POWER to dev.sebastiano.bravissima.protocol.model.FeatureSnapshot("on", FeatureValue.Toggle(true)),
                SoundbarFeature.VOLUME to dev.sebastiano.bravissima.protocol.model.FeatureSnapshot("24", FeatureValue.Level(24)),
            ),
        )
        assertEquals(true, s2.powerOn)
        assertEquals(24, s2.level(SoundbarFeature.VOLUME))
        assertEquals(true, s2.snapshot(SoundbarFeature.POWER).value?.toggleOnOrNull)
        assertNull(s2.snapshot(SoundbarFeature.MUTE).value?.levelOrNull)
    }
}

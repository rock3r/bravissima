package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.discovery.ModelSupport
import dev.sebastiano.bravissima.protocol.discovery.SoundbarModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundbarModelTest {
    @Test
    fun resolvesMarketingNamesCodesAndRegionalAliases() {
        assertEquals("HT-A9000", SoundbarModels.identify("BRAVIA Theatre Bar 9")?.code)
        assertEquals("HT-A9000", SoundbarModels.identify("HT-A9000")?.code)
        assertEquals("HT-A8000", SoundbarModels.identify("ht-a8000")?.code)
        assertEquals("HT-A7100", SoundbarModels.identify("BRAVIA Theatre Bar 7")?.code)
        assertEquals("HT-A9M2", SoundbarModels.identify("BRAVIA Theatre Quad")?.code)
        assertEquals("HT-A8", SoundbarModels.identify("BRAVIA Theatre Trio")?.code)
        assertEquals("HT-B500", SoundbarModels.identify("HT-BC50")?.code)
        assertEquals("HT-B600", SoundbarModels.identify("HT-BD60")?.code)
        assertNull(SoundbarModels.identify("UNKNOWN"))
        assertNull(SoundbarModels.identify(""))
    }

    @Test
    fun classifiesTcpCapableAndBluetoothOnlyModels() {
        assertEquals(ModelSupport.VERIFIED, SoundbarModels.supportFor("HT-A9000"))
        assertTrue(SoundbarModels.supportFor("HT-A9000").connectable)
        for (code in listOf("HT-A8000", "HT-A7100", "HT-A9M2", "HT-A9")) {
            assertEquals(ModelSupport.EXPERIMENTAL, SoundbarModels.supportFor(code))
            assertTrue(code, SoundbarModels.supportFor(code).connectable)
        }
        assertEquals(ModelSupport.GRPC_ONLY, SoundbarModels.supportFor("HT-A8"))
        assertFalse(SoundbarModels.supportFor("HT-A8").connectable)
        for (code in listOf("HT-B500", "HT-BD50", "HT-B600", "HT-S60", "HT-S2000", "HT-AX7")) {
            assertEquals(code, ModelSupport.BLUETOOTH_ONLY, SoundbarModels.supportFor(code))
            assertFalse(code, SoundbarModels.supportFor(code).connectable)
        }
        assertEquals("BRAVIA Theatre Bar 8 (HT-A8000)", SoundbarModels.displayName("HT-A8000"))
        assertNotNull(SoundbarModels.displayName("HT-BC50"))
    }
}

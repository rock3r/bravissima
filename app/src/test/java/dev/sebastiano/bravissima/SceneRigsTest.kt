package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.ui.components.ConnectedSpeakerSystem
import dev.sebastiano.bravissima.ui.components.SceneRigs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneRigsTest {
    private fun text(value: String) = GrpcValue.Text(value)

    @Test
    fun selectsTheVerifiedBar9RigAndAliases() {
        val bar9 = SceneRigs.build(ConnectedSpeakerSystem.SoundbarOnly)!!
        assertEquals("HT-A9000", bar9.modelCode)
        assertEquals(listOf("ht-a9000.glb"), bar9.units.map { it.asset })
        assertNotNull(bar9.classicSystem)

        assertTrue(SceneRigs.supports("HT-A9000"))
        assertTrue(SceneRigs.supports("BRAVIA Theatre Bar 8"))
        assertTrue(SceneRigs.supports("HT-BD50"))
        assertTrue(SceneRigs.supports("HT-BD60"))
        assertFalse(SceneRigs.supports("UNKNOWN-MODEL"))
        assertNull(SceneRigs.build(ConnectedSpeakerSystem(soundbarModel = "UNKNOWN-MODEL")))
    }

    @Test
    fun buildsExperimentalBar8WithSelectedSubsAndRears() {
        val values = mapOf(
            GrpcCatalog.connectionStatusPath("sw") to text("connected"),
            GrpcCatalog.connectionStatusPath("sw2") to text("protected"),
            GrpcCatalog.connectionStatusPath("rl") to text("connected"),
            GrpcCatalog.connectionStatusPath("rr") to text("connected"),
            GrpcCatalog.speakerModelPath("sw") to text("SA-SW3"),
            GrpcCatalog.speakerModelPath("sw2") to text("SA-SW8"),
            GrpcCatalog.speakerModelPath("rl") to text("SA-RS8"),
            GrpcCatalog.speakerModelPath("rr") to text("SA-RS9"),
        )
        val system = ConnectedSpeakerSystem.fromGrpc(values, soundbarModel = "HT-A8000")
        val rig = SceneRigs.build(system)!!
        assertEquals("HT-A8000", rig.modelCode)
        assertTrue(rig.classicSystem != null)
        assertEquals(
            listOf("ht-a8000.glb", "sa-sw3.glb", "sa-sw8.glb", "sa-rs8.glb", "sa-rs9.glb"),
            rig.units.map { it.asset },
        )
        assertEquals(-0.36f, rig.units[1].x, 0f)
        assertEquals(0.36f, rig.units[2].x, 0f)
        assertTrue(system.subwoofer && system.subwoofer2 && system.rearLeft && system.rearRight)
    }

    @Test
    fun quadUsesFourSpeakersControlBoxAndOptionalSubsOnly() {
        val base = SceneRigs.build(ConnectedSpeakerSystem(soundbarModel = "HT-A9M2"))!!
        assertEquals(
            listOf(
                "ht-a9m2-speaker.glb", "ht-a9m2-speaker.glb", "ht-a9m2-speaker.glb",
                "ht-a9m2-speaker.glb", "ht-a9m2-control.glb",
            ),
            base.units.map { it.asset },
        )
        assertNull(base.classicSystem)
        val withAccessory = SceneRigs.build(
            ConnectedSpeakerSystem(
                soundbarModel = "HT-A9M2",
                subwoofer = true,
                subwooferModel = "SA-SW9",
                rearLeft = true,
                rearLeftModel = "SA-RS5",
            ),
        )!!
        assertEquals(6, withAccessory.units.size)
        assertEquals("sa-sw9.glb", withAccessory.units.last().asset)
        assertTrue(withAccessory.targetY > 0f && withAccessory.radius > 0.5f)
    }

    @Test
    fun fixedSystemsIncludeBundledUnits() {
        fun rig(code: String) = SceneRigs.build(ConnectedSpeakerSystem(soundbarModel = code))!!
        assertEquals(listOf("ht-b500.glb", "ht-b500-sub.glb"), rig("HT-B500").units.map { it.asset })
        assertEquals(listOf("ht-b600.glb", "ht-b600-sub.glb"), rig("HT-BD60").units.map { it.asset })
        assertEquals(5, rig("HT-S60").units.size)
        assertEquals(3, rig("HT-AX7").units.size)
        assertEquals(
            listOf("ht-a8.glb", "ht-a8-front.glb", "ht-a8-front.glb"),
            rig("HT-A8").units.map { it.asset },
        )
        assertEquals(listOf("ht-s2000.glb"), rig("HT-S2000").units.map { it.asset })
        val s2000WithRear = SceneRigs.build(
            ConnectedSpeakerSystem(soundbarModel = "HT-S2000", rearLeft = true, rearRight = true),
        )!!
        assertEquals(
            listOf("ht-s2000.glb", "sa-rs3s.glb", "sa-rs3s.glb"),
            s2000WithRear.units.map { it.asset },
        )
    }

    @Test
    fun modelAwareDescriptionNamesTheSystem() {
        val quad = ConnectedSpeakerSystem(
            soundbarModel = "HT-A9M2",
            subwoofer = true,
            subwooferModel = "SA-SW8",
        )
        assertEquals(
            "3D view of the BRAVIA Theatre Quad with four speakers, control box, subwoofer. Drag to rotate, double-tap to reset.",
            quad.description(),
        )
        val bar8 = ConnectedSpeakerSystem(
            soundbarModel = "HT-A8000",
            subwoofer = true,
            subwoofer2 = true,
            rearRight = true,
        )
        assertEquals(
            "3D view of the BRAVIA Theatre Bar 8 with subwoofer, second subwoofer, right surround. Drag to rotate, double-tap to reset.",
            bar8.description(),
        )
    }
}

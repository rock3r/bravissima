package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.protocol.grpc.GrpcValue
import dev.sebastiano.bravissima.ui.components.ConnectedSpeakerSystem
import dev.sebastiano.bravissima.ui.components.grpcUnavailableReasonLabel
import dev.sebastiano.bravissima.ui.components.virtualizerStatusLabel
import dev.sebastiano.bravissima.ui.components.voiceZoomUnavailableReasonLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class AdvancedSoundPresentationTest {
    @Test
    fun voiceZoomReasonsBecomePlainLanguage() {
        assertEquals("Needs a compatible BRAVIA TV", voiceZoomUnavailableReasonLabel("unsupported_tv"))
        assertEquals("Not available for this input", voiceZoomUnavailableReasonLabel("unsupported_input"))
        assertEquals("Not available in this audio mode", voiceZoomUnavailableReasonLabel("unsupported_audiomode"))
        assertEquals("Not available in this picture mode", voiceZoomUnavailableReasonLabel("unsupported_viewmode"))
        assertEquals("Unavailable right now", voiceZoomUnavailableReasonLabel("none"))
        assertEquals("Unavailable right now", voiceZoomUnavailableReasonLabel(null))
    }

    @Test
    fun avSyncAutoExplainsWhenTvCannotDetectLipSync() {
        assertEquals(
            "TV doesn't support automatic lip-sync",
            grpcUnavailableReasonLabel(
                GrpcCatalog.AV_SYNC_HDMI_AUTO_PATH,
                "not_detect_bar_hub_lipsync_tv",
            ),
        )
        assertEquals(
            "Unavailable right now",
            grpcUnavailableReasonLabel(GrpcCatalog.AV_SYNC_HDMI_AUTO_PATH, null),
        )
        assertEquals(
            "Not available for this input",
            grpcUnavailableReasonLabel("sound_setting.dual_mono", "unsupported_input"),
        )
    }

    @Test
    fun connectedSpeakerSystemComesFromConnectionStatuses() {
        val values = mapOf(
            GrpcCatalog.connectionStatusPath("sw") to GrpcValue.Text("connected"),
            GrpcCatalog.connectionStatusPath("rl") to GrpcValue.Text("protected"),
            GrpcCatalog.connectionStatusPath("rr") to GrpcValue.Text("disconnected"),
        )
        val system = ConnectedSpeakerSystem.fromGrpc(values)
        assertEquals(true, system.subwoofer)
        assertEquals(true, system.rearLeft)
        assertEquals(false, system.rearRight)
        assertEquals(
            "3D view of the soundbar with subwoofer, left surround. Drag to rotate, double-tap to reset.",
            system.description(),
        )
        assertEquals(ConnectedSpeakerSystem.SoundbarOnly, ConnectedSpeakerSystem.fromGrpc(emptyMap()))
    }

    @Test
    fun virtualizerReportsVerticalSurroundVsOtherEngines() {
        assertEquals("Active", virtualizerStatusLabel("vertical_surround_engine"))
        assertEquals("Inactive · 360SSM active", virtualizerStatusLabel("360ssm"))
        assertEquals("Inactive · S-Force Pro active", virtualizerStatusLabel("s-force_pro_front_surround"))
        assertEquals("Off", virtualizerStatusLabel("none"))
        assertEquals("—", virtualizerStatusLabel(null))
    }
}

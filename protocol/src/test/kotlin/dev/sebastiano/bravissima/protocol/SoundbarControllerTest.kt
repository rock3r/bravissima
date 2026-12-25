package dev.sebastiano.bravissima.protocol

import dev.sebastiano.bravissima.protocol.model.FeatureAvailability
import dev.sebastiano.bravissima.protocol.model.FeatureValue
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.protocol.transport.DeviceEndpoint
import dev.sebastiano.bravissima.protocol.transport.SoundbarConnectionException
import dev.sebastiano.bravissima.protocol.transport.SoundbarTimeoutException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SoundbarControllerTest {
    private val endpoint = DeviceEndpoint("192.0.2.10")

    private fun baseResponses(): MutableMap<String, String> = mutableMapOf(
        "system.externalcontrol" to "on",
        "main.power" to "on",
        "main.volumestep" to "24",
        "main.mute" to "off",
        "main.input" to "tv",
        "main.bassstep" to "0",
        "main.rearvolumestep" to "0",
        "audio.soundfield" to "off",
        "audio.360ssm" to "on",
        "audio.voiceenhancer" to "upoff",
        "audio.nightmode" to "off",
        "audio.drangecomp" to "auto",
        "audio.aav" to "off",
        "system.modeltype" to "HT-A9000",
        "system.version" to "001.441",
        "network.ipaddress" to "192.0.2.10",
    )

    private fun fakeWith(responses: Map<String, String> = baseResponses()) =
        FakeSoundbarTransport().apply { this.responses.putAll(responses) }

    @Test
    fun connectsProbesAndExposesStateWithoutAccount() = runTest {
        val fake = fakeWith()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        val ok = controller.connect(endpoint)
        assertTrue(ok)
        val state = controller.state.value
        assertEquals(LinkPhase.CONNECTED, state.link)
        assertNull(state.lastError)
        assertEquals(true, state.powerOn)
        assertEquals(24, state.level(SoundbarFeature.VOLUME))
        assertEquals(false, state.toggle(SoundbarFeature.NIGHT_MODE))
        assertEquals("HT-A9000", state.text(SoundbarFeature.MODEL))
        assertEquals("001.441", state.text(SoundbarFeature.FIRMWARE))
        assertEquals("tv", state.choice(SoundbarFeature.INPUT))
        assertEquals(true, state.supports(SoundbarFeature.SOUND_FIELD))
        // Features the device refused during probe are marked REFUSED and not shown as available.
        assertEquals(FeatureAvailability.REFUSED, state.snapshot(SoundbarFeature.HDMI_CEC).availability)
        assertFalse(state.supports(SoundbarFeature.HDMI_CEC))
        // External Control was already on, so no set was issued.
        assertTrue(fake.setCalls.isEmpty())
    }

    @Test
    fun enablesExternalControlWhenOffAndAllowed() = runTest {
        val responses = baseResponses().apply { put("system.externalcontrol", "off") }
        val fake = fakeWith(responses)
        fake.setHandler = { feature, value ->
            if (feature == "system.externalcontrol" && value == JsonPrimitive("on")) {
                fake.responses[feature] = "on"
                "ACK"
            } else {
                "ACK"
            }
        }
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        assertTrue(controller.connect(endpoint, enableExternalControl = true))
        assertEquals(1, fake.setCalls.size)
        assertEquals("system.externalcontrol" to JsonPrimitive("on"), fake.setCalls.single())
        val state = controller.state.value
        assertEquals(true, state.externalControlOn)
        assertEquals(true, state.powerOn)
    }

    @Test
    fun reportsExternalControlOffWhenAutoEnableIsDisallowed() = runTest {
        val fake = fakeWith(baseResponses().apply { put("system.externalcontrol", "off") })
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        val ok = controller.connect(endpoint, enableExternalControl = false)
        assertFalse(ok)
        assertTrue(fake.setCalls.isEmpty())
        val state = controller.state.value
        assertEquals(LinkPhase.CONNECTED, state.link)
        assertEquals(false, state.externalControlOn)
        assertTrue(state.lastError!!.contains("External Control"))
        // Nothing was probed while External Control is off.
        assertTrue(fake.getCalls.none { it == "main.power" })
    }

    @Test
    fun bluetoothPairingSequenceSwitchesInputAndCyclesBluetoothMode() = runTest {
        val fake = fakeWith()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        assertTrue(controller.connect(endpoint, enableExternalControl = false))
        fake.setCalls.clear()
        assertTrue(controller.startBluetoothPairing())
        val calls = fake.setCalls.map { (feature, value) -> feature to value.toString().trim('"') }
        assertEquals(
            listOf(
                "main.input" to "bluetooth",
                "bluetooth.mode" to "Off",
                "bluetooth.mode" to "RX",
            ),
            calls,
        )
    }

    @Test
    fun bluetoothPairingFailureRestoresPreviousInput() = runTest {
        val fake = fakeWith()
        fake.setHandler = { feature, _ ->
            if (feature == "bluetooth.mode") "ERR" else "ACK"
        }
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        assertTrue(controller.connect(endpoint, enableExternalControl = false))
        fake.setCalls.clear()
        assertFalse(controller.startBluetoothPairing())
        val calls = fake.setCalls.map { (feature, value) -> feature to value.toString().trim('"') }
        assertEquals(
            listOf(
                "main.input" to "bluetooth",
                "bluetooth.mode" to "Off",
                "main.input" to "tv",
            ),
            calls,
        )
    }

    @Test
    fun spatial360IsReadOnlyOnFirmware001441() {
        assertFalse(SoundbarFeature.SPATIAL_360.writable)
    }

    @Test
    fun refreshAllDoesNotReEnableExternalControlTurnedOffOnBar() = runTest {
        val fake = fakeWith()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        assertTrue(controller.connect(endpoint, enableExternalControl = false))
        fake.responses["system.externalcontrol"] = "off"
        // Simulate the user intentionally switching External Control off on the soundbar.
        assertFalse(controller.refreshAll())
        assertTrue(fake.setCalls.none { it.first == "system.externalcontrol" })
        assertEquals(false, controller.state.value.externalControlOn)
        assertTrue(controller.state.value.lastError!!.contains("External Control"))
    }

    @Test
    fun optimisticSetConfirmsAndSendsTypedValue() = runTest {
        val fake = fakeWith()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        assertTrue(controller.set(SoundbarFeature.VOLUME, FeatureValue.Level(42)))
        val state = controller.state.value
        assertEquals(42, state.level(SoundbarFeature.VOLUME))
        assertTrue(state.pendingWrites.isEmpty())
        val (feature, value) = fake.setCalls.single()
        assertEquals("main.volumestep", feature)
        assertEquals(JsonPrimitive(42), value)
        assertFalse((value as JsonPrimitive).isString)
    }

    @Test
    fun rollsBackWhenDeviceRefusesWrite() = runTest {
        val fake = fakeWith()
        fake.setHandler = { _, _ -> "ERR" }
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        assertFalse(controller.set(SoundbarFeature.VOLUME, FeatureValue.Level(42)))
        val state = controller.state.value
        assertEquals(24, state.level(SoundbarFeature.VOLUME))
        assertTrue(state.pendingWrites.isEmpty())
        assertNotNull(state.lastError)
        assertTrue(state.lastError!!.contains("refused"))
    }

    @Test
    fun rollsBackWhenWriteTimesOut() = runTest {
        val fake = fakeWith()
        fake.setHandler = { _, _ -> throw SoundbarTimeoutException("timed out") }
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        assertFalse(controller.set(SoundbarFeature.NIGHT_MODE, FeatureValue.Toggle(true)))
        val state = controller.state.value
        assertEquals(false, state.toggle(SoundbarFeature.NIGHT_MODE))
        assertTrue(state.pendingWrites.isEmpty())
        assertTrue(state.lastError!!.contains("did not respond"))
    }

    @Test
    fun writeTimeoutReconcilesWhenDeviceAppliedTheChange() = runTest {
        val fake = fakeWith()
        fake.setHandler = { feature, _ ->
            if (feature == "audio.nightmode") {
                fake.responses[feature] = "on"
            }
            throw SoundbarTimeoutException("timed out")
        }
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        assertTrue(controller.set(SoundbarFeature.NIGHT_MODE, FeatureValue.Toggle(true)))
        val state = controller.state.value
        assertEquals(true, state.toggle(SoundbarFeature.NIGHT_MODE))
        assertTrue(state.pendingWrites.isEmpty())
        assertNull(state.lastError)
        assertTrue(fake.getCalls.contains("audio.nightmode"))
    }

    @Test
    fun notificationsUpdateStateAndCompletePendingWrites() = runTest {
        val fake = fakeWith()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        fake.notify("main.volumestep", "55")
        runCurrent()
        assertEquals(55, controller.state.value.level(SoundbarFeature.VOLUME))
        fake.notify("audio.nightmode", "on")
        runCurrent()
        assertEquals(true, controller.state.value.toggle(SoundbarFeature.NIGHT_MODE))
        // Unknown wire keys are ignored.
        fake.notify("some.unknown.feature", "x")
        runCurrent()
        assertEquals(LinkPhase.CONNECTED, controller.state.value.link)
    }

    @Test
    fun nonNotifyingSettingsAreConfirmedWithGetAfterAck() = runTest {
        val fake = fakeWith()
        fake.setHandler = { feature, _ ->
            if (feature == "audio.drangecomp") fake.responses[feature] = "on"
            "ACK"
        }
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        assertTrue(controller.set(SoundbarFeature.DRC, FeatureValue.Choice("on")))
        assertEquals("on", controller.state.value.choice(SoundbarFeature.DRC))
        // auto, 2 polls, then the post-ack confirmation read
        assertTrue(fake.getCalls.count { it == "audio.drangecomp" } >= 2)
    }

    @Test
    fun pollOnceRefreshesNonNotifyingSettings() = runTest {
        val fake = fakeWith()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        assertEquals("auto", controller.state.value.choice(SoundbarFeature.DRC))
        fake.responses["audio.drangecomp"] = "off"
        fake.responses["audio.aav"] = "on"
        controller.pollOnce()
        assertEquals("off", controller.state.value.choice(SoundbarFeature.DRC))
        assertEquals(true, controller.state.value.toggle(SoundbarFeature.AUTO_VOLUME))
    }

    @Test
    fun toggleFlipsCurrentToggleAndNoopsWhenUnknown() = runTest {
        val fake = fakeWith()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        assertTrue(controller.toggle(SoundbarFeature.NIGHT_MODE))
        assertEquals(true, controller.state.value.toggle(SoundbarFeature.NIGHT_MODE))
        assertEquals(JsonPrimitive("on"), fake.setCalls.last().second)
        // Unsupported/unknown feature cannot be toggled.
        assertFalse(controller.toggle(SoundbarFeature.HDMI_CEC))
    }

    @Test
    fun connectFailureIsReportedAndDoesNotLeaveConnectedState() = runTest {
        val fake = fakeWith()
        fake.connectFailure = SoundbarConnectionException("Could not reach the soundbar")
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        assertFalse(controller.connect(endpoint))
        val state = controller.state.value
        assertEquals(LinkPhase.DISCONNECTED, state.link)
        assertTrue(state.lastError!!.contains("Could not reach"))
        assertTrue(fake.closed)
    }

    @Test
    fun bootstrapTimeoutLeavesLinkDisconnectedForRetry() = runTest {
        val fake = fakeWith()
        fake.getFailure = { feature ->
            if (feature == "system.externalcontrol") SoundbarTimeoutException("slow") else null
        }
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        assertFalse(controller.connect(endpoint))
        assertEquals(LinkPhase.DISCONNECTED, controller.state.value.link)
        assertTrue(controller.state.value.lastError!!.contains("did not respond"))
    }

    @Test
    fun probeToleratesSingleFeatureTimeout() = runTest {
        val fake = fakeWith()
        fake.getFailure = { feature -> if (feature == "main.power") SoundbarTimeoutException("slow") else null }
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        assertTrue(controller.connect(endpoint))
        val state = controller.state.value
        assertEquals(FeatureAvailability.UNKNOWN, state.snapshot(SoundbarFeature.POWER).availability)
        assertEquals(24, state.level(SoundbarFeature.VOLUME))
    }

    @Test
    fun droppedConnectionMarksLinkDisconnected() = runTest {
        val fake = fakeWith()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        fake.drop(SoundbarConnectionException("Connection reset"))
        runCurrent()
        val state = controller.state.value
        assertEquals(LinkPhase.DISCONNECTED, state.link)
        assertNotNull(state.lastError)
    }

    @Test
    fun disconnectClosesTransport() = runTest {
        val fake = fakeWith()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        controller.disconnect()
        assertEquals(LinkPhase.DISCONNECTED, controller.state.value.link)
        assertTrue(fake.closed)
    }

    @Test
    fun rapidLevelWritesAreOptimisticAndStaleNotificationsDoNotFlashBack() = runTest {
        val fake = fakeWith()
        fake.setGate = CompletableDeferred()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)

        val first = launch { controller.set(SoundbarFeature.VOLUME, FeatureValue.Level(25)) }
        runCurrent()
        assertEquals(25, controller.state.value.level(SoundbarFeature.VOLUME))
        assertTrue(SoundbarFeature.VOLUME in controller.state.value.pendingWrites)

        // Second rapid tap applies immediately even though the first wire write is still open.
        val second = launch { controller.set(SoundbarFeature.VOLUME, FeatureValue.Level(26)) }
        runCurrent()
        assertEquals(26, controller.state.value.level(SoundbarFeature.VOLUME))
        assertTrue(SoundbarFeature.VOLUME in controller.state.value.pendingWrites)

        // Stale intermediate notify from the first write is ignored while 26 is pending.
        fake.notify("main.volumestep", "25")
        runCurrent()
        assertEquals(26, controller.state.value.level(SoundbarFeature.VOLUME))

        fake.setGate?.complete(Unit)
        advanceUntilIdle()
        first.join()
        second.join()
        assertEquals(26, controller.state.value.level(SoundbarFeature.VOLUME))
        assertTrue(controller.state.value.pendingWrites.isEmpty())
        assertEquals(26, fake.setCalls.last().second.toString().toInt())
    }

    @Test
    fun rapidToggleReadsOptimisticStateForSecondTap() = runTest {
        val fake = fakeWith()
        fake.setGate = CompletableDeferred()
        val controller = SoundbarController(backgroundScope, { fake }, pollIntervalMs = 0)
        controller.connect(endpoint)
        assertTrue(controller.state.value.toggle(SoundbarFeature.NIGHT_MODE) == false)

        val first = launch { controller.toggle(SoundbarFeature.NIGHT_MODE) }
        runCurrent()
        assertEquals(true, controller.state.value.toggle(SoundbarFeature.NIGHT_MODE))
        val second = launch { controller.toggle(SoundbarFeature.NIGHT_MODE) }
        runCurrent()
        assertEquals(false, controller.state.value.toggle(SoundbarFeature.NIGHT_MODE))

        fake.setGate?.complete(Unit)
        advanceUntilIdle()
        first.join(); second.join()
        assertEquals(false, controller.state.value.toggle(SoundbarFeature.NIGHT_MODE))
        assertEquals(2, fake.setCalls.size)
    }
}

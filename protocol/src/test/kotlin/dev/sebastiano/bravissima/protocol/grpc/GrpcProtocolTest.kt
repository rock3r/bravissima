package dev.sebastiano.bravissima.protocol.grpc

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GrpcProtocolTest {
    private val hmacHex = "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f"
    private val hmacBytes = ByteArray(32) { it.toByte() }

    private fun keyMaterialJson(extra: String = "") = """{"device_id":"device-1","key_id":"key-1","hmac_key":"$hmacHex"$extra}"""

    @Test
    fun parsesUserSuppliedKeysAndExpiryForms() {
        val m = GrpcProtocol.parseKeyMaterial(keyMaterialJson(""","expires_at":1900000000"""))
        assertEquals("device-1", m.deviceId)
        assertEquals("key-1", m.keyId)
        assertArrayEquals(hmacBytes, m.hmacKey)
        assertEquals(1_900_000_000_000L, m.expiresAtMillis)
        assertFalse(m.isExpired(1_800_000_000_000L))
        assertTrue(m.isExpired(1_950_000_000_000L))
        assertEquals("GrpcKeyMaterial(deviceId=device-1, keyId=key-1, expiresAt=1900000000000)", m.toString())
        // Keys must never leak into toString.
        assertFalse(m.toString().contains(hmacHex))

        val iso = GrpcProtocol.parseKeyMaterial(keyMaterialJson(""","expires_at":"2030-01-01T00:00:00Z""""))
        assertEquals(1_893_456_000_000L, iso.expiresAtMillis)
    }

    @Test
    fun encodesAndReloadsFullCredentialBundleWithoutLeakingInToString() {
        val material = GrpcKeyMaterial(
            deviceId = "device-1",
            keyId = "key-1",
            hmacKey = hmacBytes,
            sessionKey = ByteArray(32) { 7 },
            expiresAtMillis = 1_900_000_000_000L,
            accessToken = "access-token-value",
            refreshToken = "refresh-token-value",
            accessTokenExpiresAtMillis = 1_899_999_000_000L,
        )
        val encoded = GrpcProtocol.encodeKeyMaterial(material)
        val parsed = GrpcProtocol.parseKeyMaterial(encoded)
        assertEquals(material.deviceId, parsed.deviceId)
        assertEquals(material.keyId, parsed.keyId)
        assertArrayEquals(material.hmacKey, parsed.hmacKey)
        assertEquals(material.expiresAtMillis, parsed.expiresAtMillis)
        assertEquals("refresh-token-value", parsed.refreshToken)
        assertEquals(material.accessTokenExpiresAtMillis, parsed.accessTokenExpiresAtMillis)
        assertFalse(parsed.toString().contains("token"))
    }

    @Test
    fun rejectsInvalidKeyJson() {
        fun fails(json: String) = runCatching { GrpcProtocol.parseKeyMaterial(json) }.isFailure
        assertTrue(fails("[]"))
        assertTrue(fails("""{"key_id":"k","hmac_key":"$hmacHex"}"""))
        assertTrue(fails("""{"device_id":"d","hmac_key":"$hmacHex"}"""))
        assertTrue(fails("""{"device_id":"d","key_id":"k"}"""))
        assertTrue(fails("""{"device_id":"d","key_id":"k","hmac_key":"${"x".repeat(64)}"}"""))
    }

    @Test
    fun buildsHandshakeAndSignsGetStatesAndExecRequests() {
        val signin = GrpcProtocol.confirmSigninRequest("device-1")
        assertEquals(0x0A, signin[0].toInt())
        assertEquals(32, signin[1].toInt())
        assertArrayEquals(GrpcProtocol.sha256("device-1".toByteArray()), signin.copyOfRange(2, 34))

        val keys = GrpcProtocol.confirmKeysRequest("key-1", hmacBytes)
        assertEquals(0x0A, keys[0].toInt())
        assertTrue(keys.size > 40)

        val random = ByteArray(8) { (it + 1).toByte() }
        val paths = listOf("playback_control.title", "sound_setting.sound_effect")
        val preimage = GrpcProtocol.buildGetStatesPreimage(paths, random, "key-1")
        val get = GrpcProtocol.getStatesWithAuthRequest(paths, random, "key-1", hmacBytes)
        assertTrue(get.takeLast(34).take(2).toByteArray().contentEquals(byteArrayOf(0x12, 0x20)))
        assertArrayEquals(GrpcProtocol.hmacSha256(hmacBytes, preimage), get.takeLast(32).toByteArray())

        val exec = GrpcProtocol.execCommandWithAuthRequest(
            "sound_setting.sound_effect",
            GrpcValue.Text("360SSM"),
            random,
            "key-1",
            hmacBytes,
        )
        assertTrue(exec.isNotEmpty())
        val voidCommand = GrpcProtocol.execCommandWithAuthRequest(
            "speaker_connection_setting.cancel_manuallink",
            GrpcValue.Void,
            random,
            "key-1",
            hmacBytes,
        )
        assertTrue(voidCommand.isNotEmpty())
        assertTrue(GrpcProtocol.parseExecResponse(byteArrayOf(0x08, 0x01)))
        assertFalse(GrpcProtocol.parseExecResponse(byteArrayOf(0x08, 0x00)))
    }

    @Test
    fun parsesStatesResponseAndNotifyDelta() {
        fun varint(v: Long): ByteArray {
            var x = v; val out = ArrayList<Byte>()
            while (x > 0x7FL) { out += ((x.toInt() and 0x7F) or 0x80).toByte(); x = x ushr 7 }
            out += (x.toInt() and 0x7F).toByte(); return out.toByteArray()
        }
        fun fld(n: Int, b: ByteArray) = byteArrayOf(((n shl 3) or 2).toByte()) + varint(b.size.toLong()) + b
        fun s(n: Int, v: String) = fld(n, v.toByteArray())
        fun intEntry(path: String, v: Int): ByteArray = s(1, path) + fld(2, byteArrayOf(0x08) + varint(v.toLong()))
        fun boolEntry(path: String, v: Boolean): ByteArray = s(1, path) + fld(3, byteArrayOf(0x08, if (v) 1 else 0))
        fun textEntry(path: String, v: String): ByteArray = s(1, path) + fld(4, s(1, v))

        val entries = fld(1, intEntry("sound_setting.volume.subwoofer", 4)) +
            fld(1, boolEntry("sound_setting.av_sync.hdmi_auto", true)) +
            fld(1, textEntry("playback_control.title", "Example Track"))
        val response = fld(2, entries) + fld(3, "session-2".toByteArray()) + fld(4, ByteArray(32) { 9 })
        val parsed = GrpcProtocol.parseGetStatesResponse(response)
        assertEquals(GrpcValue.Integer(4), parsed.values["sound_setting.volume.subwoofer"])
        assertEquals(GrpcValue.Bool(true), parsed.values["sound_setting.av_sync.hdmi_auto"])
        assertEquals(GrpcValue.Text("Example Track"), parsed.values["playback_control.title"])
        assertEquals("session-2", parsed.sessionId)

        val deltaInner = s(1, "playback_control.playback_state") + fld(4, s(1, "play"))
        val delta = fld(2, fld(1, fld(1, deltaInner)))
        val notify = GrpcProtocol.parseNotifyMessage(delta)
        assertNotNull(notify)
        assertEquals("playback_control.playback_state", notify!!.first)
        assertEquals(GrpcValue.Text("play"), notify.second)
    }
}

package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.data.GrpcRefreshPolicy
import dev.sebastiano.bravissima.protocol.grpc.GrpcKeyMaterial
import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GrpcRefreshPolicyTest {
    private fun material(expiresAt: Long?, refresh: String? = null) = GrpcKeyMaterial(
        deviceId = "device",
        keyId = "key",
        hmacKey = ByteArray(32) { 1 },
        expiresAtMillis = expiresAt,
        refreshToken = refresh,
    )

    @Test
    fun importedKeysWithoutRefreshTokenNeverRefreshProactively() {
        val now = 1_000_000L
        val soon = now + 30 * 60_000L // inside the 1h buffer
        assertFalse(GrpcRefreshPolicy.shouldRefreshProactively(material(soon, refresh = null), now))
        assertFalse(GrpcRefreshPolicy.shouldRefreshProactively(material(null, refresh = null), now))
    }

    @Test
    fun accountKeysRefreshInsideBufferButNotFarFromExpiry() {
        val now = 1_000_000L
        assertTrue(GrpcRefreshPolicy.shouldRefreshProactively(material(now + 30 * 60_000L, refresh = "r"), now))
        assertTrue(GrpcRefreshPolicy.shouldRefreshProactively(material(now + 60 * 60_000L, refresh = "r"), now))
        assertFalse(GrpcRefreshPolicy.shouldRefreshProactively(material(now + 2 * 3_600_000L, refresh = "r"), now))
    }

    @Test
    fun authRejectionsAreDistinguishedFromTransientFailures() {
        assertTrue(GrpcRefreshPolicy.isAuthRefreshRejection(IOException("Sony Seeds request failed (HTTP 400)")))
        assertTrue(GrpcRefreshPolicy.isAuthRefreshRejection(IOException("Sony Seeds request failed (HTTP 401)")))
        assertTrue(GrpcRefreshPolicy.isAuthRefreshRejection(IOException("invalid_grant")))
        assertFalse(GrpcRefreshPolicy.isAuthRefreshRejection(IOException("timeout")))
        assertFalse(GrpcRefreshPolicy.isAuthRefreshRejection(IOException("Sony Seeds request failed (HTTP 503)")))
    }
}

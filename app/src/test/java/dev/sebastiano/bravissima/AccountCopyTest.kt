package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.data.GrpcCatalog
import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.ui.components.expirySummary
import dev.sebastiano.bravissima.ui.components.sonyAccountSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountCopyTest {
    @Test
    fun importedKeysExpireWithoutPromisingAutoRenewal() {
        val now = 1_000_000L
        val state = GrpcUiState(
            configured = true,
            accountBacked = false,
            connected = true,
            expiresAtMillis = now + 3 * 3_600_000L,
        )
        assertEquals("Expires in 3 h", expirySummary(state, now))
        assertEquals("Expired", expirySummary(state.copy(expiresAtMillis = now - 1), now))
        assertNull(expirySummary(state.copy(expiresAtMillis = null), now))
        assertEquals("Imported keys", sonyAccountSummary(state))
    }

    @Test
    fun pairingAndSpotifyCapabilitiesAreInTheCuratedCatalog() {
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.BLUETOOTH_PAIRING_MODE_PATH))
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.BLUETOOTH_PAIRING_STATUS_PATH))
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.BLUETOOTH_PAIRING_RESULT_PATH))
        assertTrue(GrpcCatalog.allPaths.contains(GrpcCatalog.SPOTIFY_STATUS_PATH))
        assertEquals(GrpcCatalog.Kind.CHOICE, GrpcCatalog.setting(GrpcCatalog.BLUETOOTH_PAIRING_MODE_PATH)?.kind)
        assertEquals(GrpcCatalog.Kind.READONLY, GrpcCatalog.setting(GrpcCatalog.SPOTIFY_STATUS_PATH)?.kind)
    }

    @Test
    fun accountSummaryPrioritisesSignInAndHealthyStates() {
        assertEquals("Not set up", sonyAccountSummary(GrpcUiState()))
        assertEquals("Sign in again", sonyAccountSummary(GrpcUiState(configured = true, reauthRequired = true)))
        assertEquals("Signing in…", sonyAccountSummary(GrpcUiState(signingIn = true)))
        assertEquals(
            "Connected",
            sonyAccountSummary(GrpcUiState(configured = true, accountBacked = true, connected = true)),
        )
        assertEquals(
            "Connection issue",
            sonyAccountSummary(GrpcUiState(configured = true, accountBacked = true, error = "Couldn't renew")),
        )
    }
}

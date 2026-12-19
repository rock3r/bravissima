package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.data.GrpcUiState
import dev.sebastiano.bravissima.ui.components.expirySummary
import dev.sebastiano.bravissima.ui.components.sonyAccountSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

package dev.sebastiano.bravissima.data

import dev.sebastiano.bravissima.protocol.grpc.GrpcKeyMaterial

/** Pure refresh decisions shared by the foreground repository and background worker. */
object GrpcRefreshPolicy {
    const val REFRESH_BUFFER_MS = 3_600_000L

    /**
     * Only credentials backed by a refresh token can renew themselves. Imported session keys
     * without one must stay usable until they actually expire instead of failing early.
     */
    fun shouldRefreshProactively(
        material: GrpcKeyMaterial,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val expires = material.expiresAtMillis ?: return false
        return material.refreshToken != null && expires - nowMillis <= REFRESH_BUFFER_MS
    }

    fun isAuthRefreshRejection(error: Throwable): Boolean {
        val message = error.message.orEmpty()
        return message.contains("HTTP 400") ||
            message.contains("HTTP 401") ||
            message.contains("invalid_grant", ignoreCase = true) ||
            message.contains("INVALID_ARGUMENT", ignoreCase = true) ||
            message.contains("UNAUTHENTICATED", ignoreCase = true)
    }
}

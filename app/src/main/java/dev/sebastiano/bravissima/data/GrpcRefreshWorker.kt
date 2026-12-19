package dev.sebastiano.bravissima.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.sebastiano.bravissima.protocol.grpc.GrpcProtocol
import java.util.concurrent.TimeUnit

/** Schedules periodic background refresh of Sony session keys without opening the app. */
object GrpcRefreshScheduler {
    private const val WORK_NAME = "bravissima_grpc_key_refresh"

    fun schedule(context: Context) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            // Refresh every 8h (±2h flex); session keys last ~24h, leaving wide margin even
            // when WorkManager/Doze delays a run.
            val request = PeriodicWorkRequestBuilder<GrpcKeyRefreshWorker>(8, TimeUnit.HOURS, 2, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }

    fun cancel(context: Context) {
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME) }
    }
}

/**
 * Reads the encrypted refresh token, exchanges it for a fresh access token, fetches new
 * session keys and updates the Keystore-encrypted bundle. No secrets are logged.
 */
class GrpcKeyRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val store = GrpcKeyStore(applicationContext)
        val material = store.load() ?: return Result.success()
        val refreshToken = material.refreshToken ?: return Result.success()
        return try {
            val auth = SeedsAuthClient()
            val tokens = auth.refreshTokens(refreshToken)
            val fresh = auth.fetchSessionKeys(tokens.accessToken, material.deviceId, tokens, refreshToken)
            if (!store.saveIfCurrent(material, GrpcProtocol.encodeKeyMaterial(fresh))) {
                // Signed out, forgotten or switched account while the request was in flight.
                return Result.success()
            }
            store.recordRefreshSuccess()
            Result.success()
        } catch (e: Exception) {
            store.recordRefreshFailure()
            // Transient network/Seeds failures retry with backoff; a revoked refresh token
            // cannot be fixed in the background and will surface as "sign in again" on open.
            val revoked = GrpcRefreshPolicy.isAuthRefreshRejection(e)
            if (revoked) Result.success() else if (runAttemptCount < 3) Result.retry() else Result.success()
        }
    }
}

package dev.sebastiano.bravissima.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dev.sebastiano.bravissima.protocol.grpc.GrpcKeyMaterial
import dev.sebastiano.bravissima.protocol.grpc.GrpcProtocol
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Non-secret renewal health metadata shared between the repository and background worker. */
data class RefreshMeta(
    val lastRefreshedAtMillis: Long? = null,
    val lastRefreshFailed: Boolean = false,
)

/** Encrypts the user-supplied gRPC session-keys JSON with an Android Keystore key. */
class GrpcKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _refreshMeta = MutableStateFlow(readRefreshMeta())
    val refreshMeta: StateFlow<RefreshMeta> = _refreshMeta.asStateFlow()

    private val metaListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key == KEY_LAST_REFRESH || key == KEY_LAST_REFRESH_FAILED) {
            _refreshMeta.value = readRefreshMeta()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(metaListener)
    }

    fun hasStoredKeyMaterial(): Boolean = prefs.contains(KEY_MATERIAL)

    fun recordRefreshSuccess(nowMillis: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putLong(KEY_LAST_REFRESH, nowMillis)
            .putBoolean(KEY_LAST_REFRESH_FAILED, false)
            .apply()
    }

    fun recordRefreshFailure() {
        prefs.edit().putBoolean(KEY_LAST_REFRESH_FAILED, true).apply()
    }

    private fun readRefreshMeta(): RefreshMeta = RefreshMeta(
        lastRefreshedAtMillis = prefs.getLong(KEY_LAST_REFRESH, 0L).takeIf { it > 0L },
        lastRefreshFailed = prefs.getBoolean(KEY_LAST_REFRESH_FAILED, false),
    )

    fun save(materialJson: String) = synchronized(storageLock) {
        val normalized = materialJson.trim()
        GrpcProtocol.parseKeyMaterial(normalized) // validate before persisting
        prefs.edit().putString(KEY_MATERIAL, encrypt(normalized)).apply()
    }

    /**
     * Saves a refreshed bundle only if the currently stored credentials are still the same
     * generation that started the refresh. Prevents a background/slow refresh from
     * resurrecting keys after the user signed out, forgot the soundbar, or switched account.
     */
    fun saveIfCurrent(expected: GrpcKeyMaterial, materialJson: String): Boolean = synchronized(storageLock) {
        val current = load() ?: return false
        if (current.keyId != expected.keyId || current.refreshToken != expected.refreshToken) return false
        save(materialJson)
        true
    }

    fun load(): GrpcKeyMaterial? {
        val stored = prefs.getString(KEY_MATERIAL, null) ?: return null
        return runCatching { GrpcProtocol.parseKeyMaterial(decrypt(stored)) }.getOrNull()
    }

    fun savePendingAuth(json: String) {
        prefs.edit().putString(KEY_PENDING_AUTH, encrypt(json)).apply()
    }

    fun loadPendingAuth(): String? {
        val stored = prefs.getString(KEY_PENDING_AUTH, null) ?: return null
        return runCatching { decrypt(stored) }.getOrNull()
    }

    fun clearPendingAuth() {
        prefs.edit().remove(KEY_PENDING_AUTH).apply()
    }

    fun clear() = synchronized(storageLock) {
        prefs.edit()
            .remove(KEY_MATERIAL)
            .remove(KEY_PENDING_AUTH)
            .remove(KEY_LAST_REFRESH)
            .remove(KEY_LAST_REFRESH_FAILED)
            .apply()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val blob = Base64.decode(stored, Base64.NO_WRAP)
        val iv = blob.copyOfRange(0, IV_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(blob.copyOfRange(IV_BYTES, blob.size)).toString(Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFS = "grpc_credentials"
        const val KEY_MATERIAL = "keys_blob"
        const val KEY_PENDING_AUTH = "pending_auth"
        const val KEY_LAST_REFRESH = "last_refresh_at"
        const val KEY_LAST_REFRESH_FAILED = "last_refresh_failed"
        const val ALIAS = "bravissima_grpc_keys"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        val storageLock = Any()
    }
}

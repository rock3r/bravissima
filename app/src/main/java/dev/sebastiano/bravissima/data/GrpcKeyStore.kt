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

/** Encrypts the user-supplied gRPC session-keys JSON with an Android Keystore key. */
class GrpcKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasStoredKeyMaterial(): Boolean = prefs.contains(KEY_MATERIAL)

    fun save(materialJson: String) {
        val normalized = materialJson.trim()
        GrpcProtocol.parseKeyMaterial(normalized) // validate before persisting
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(normalized.toByteArray(Charsets.UTF_8))
        val blob = cipher.iv + encrypted
        prefs.edit().putString(KEY_MATERIAL, Base64.encodeToString(blob, Base64.NO_WRAP)).apply()
    }

    fun load(): GrpcKeyMaterial? {
        val stored = prefs.getString(KEY_MATERIAL, null) ?: return null
        return runCatching {
            val blob = Base64.decode(stored, Base64.NO_WRAP)
            val iv = blob.copyOfRange(0, IV_BYTES)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(blob.copyOfRange(IV_BYTES, blob.size)).toString(Charsets.UTF_8)
            GrpcProtocol.parseKeyMaterial(plain)
        }.getOrNull()
    }

    fun clear() {
        prefs.edit().remove(KEY_MATERIAL).apply()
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
        const val ALIAS = "bravissima_grpc_keys"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
    }
}

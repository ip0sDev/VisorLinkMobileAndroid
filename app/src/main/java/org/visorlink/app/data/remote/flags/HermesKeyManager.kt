package org.visorlink.app.data.remote.flags

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import android.util.Base64
import android.util.Log
import org.visorlink.app.BuildConfig
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec

class HermesKeyManager {

    companion object {
        private const val ALIAS = "hermes_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    }

    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply {
            load(null)
        }
    }

    fun hasKey(): Boolean {
        return keyStore.containsAlias(ALIAS)
    }

    fun generatePublicKeyPem(): String {
        try {
            if (!keyStore.containsAlias(ALIAS)) {
                if (BuildConfig.DEBUG) Log.d("HermesKey", "Alias $ALIAS not found, generating new key pair...")
                val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
                fun buildSpec(strongBox: Boolean) = KeyGenParameterSpec.Builder(
                    ALIAS, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
                ).setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                    .setDigests(KeyProperties.DIGEST_SHA256)
                    .setIsStrongBoxBacked(strongBox)
                    .build()

                try {
                    kpg.initialize(buildSpec(strongBox = true))
                    kpg.generateKeyPair()
                } catch (e: StrongBoxUnavailableException) {
                    if (BuildConfig.DEBUG) Log.i("HermesKey", "StrongBox unavailable, falling back to TEE", e)
                    kpg.initialize(buildSpec(strongBox = false))
                    kpg.generateKeyPair()
                } catch (e: java.security.ProviderException) {
                    if (BuildConfig.DEBUG) Log.i("HermesKey", "StrongBox provider error, falling back to TEE", e)
                    kpg.initialize(buildSpec(strongBox = false))
                    kpg.generateKeyPair()
                }
                if (BuildConfig.DEBUG) Log.d("HermesKey", "Key pair generated successfully.")
            }

            val publicKey = keyStore.getCertificate(ALIAS).publicKey
            val pubKeyBase64 = Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
            return buildString {
                append("-----BEGIN PUBLIC KEY-----\n")
                pubKeyBase64.chunked(64).forEach { append(it).append("\n") }
                append("-----END PUBLIC KEY-----\n")
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e("HermesKey", "Error generating/obtaining public key", e)
            throw e
        }
    }

    fun signPayload(deviceId: String, timestamp: Long, nonce: String): String =
        signString("$deviceId$timestamp$nonce")

    /**
     * Подпись произвольной канонической строки ключом устройства (SHA256withECDSA, DER).
     * Используется отчётами об активности: тот же ключ, что и для /api/v1/config.
     */
    fun signString(payload: String): String {
        val privateKey = keyStore.getKey(ALIAS, null) as PrivateKey

        val signature = Signature.getInstance("SHA256withECDSA")
        signature.initSign(privateKey)
        signature.update(payload.toByteArray(Charsets.UTF_8))
        val sigBytes = signature.sign()

        return Base64.encodeToString(sigBytes, Base64.NO_WRAP)
    }
}

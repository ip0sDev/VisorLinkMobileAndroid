package org.visorlink.app.utils

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.spec.ECGenParameterSpec

/**
 * Сборщик 3-слойной телеметрии целостности Android-устройства для серверной функции `verifyDeviceIntegrity`:
 *   1. Сырой Play Integrity API токен (через уже подключённую транзитивно библиотеку Play Integrity);
 *   2. Цепочка X.509 сертификатов Hardware Key Attestation (AndroidKeyStore + серверный nonce);
 *   3. Сигналы среды (vendor patch, пропы кастомных прошивок Evolution X / LineageOS, fingerprint, bootloader).
 */
object DeviceIntegrityCollector {

    private const val TAG = "IntegrityCollector"
    private const val CLOUD_PROJECT_NUMBER = 18511020064L
    private const val ATTESTATION_ALIAS = "vl_tmp_integrity_attestation"

    private val CUSTOM_ROM_PROP_KEYS = listOf(
        "ro.evolution.version",
        "ro.evolution.build.version",
        "ro.evolution.display.version",
        "ro.lineage.version",
        "ro.lineage.display.version",
        "ro.crdroid.version",
        "ro.pixelos.version",
        "ro.derpfest.version",
        "ro.cherish.version",
        "ro.aospa.version",
        "ro.rising.version",
        "ro.voltage.version",
        "ro.modversion",
    )

    /**
     * Слой 1: Запрос сырого токена Play Integrity с привязкой к одноразовому серверному `nonce`.
     * Использует рефлексию к `com.google.android.play.core.integrity.*`, чтобы не добавлять
     * новых прямых зависимостей в build.gradle.kts (библиотека уже включена в firebase-appcheck-playintegrity).
     */
    suspend fun requestPlayIntegrityToken(context: Context, nonce: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val factoryCls = Class.forName("com.google.android.play.core.integrity.IntegrityManagerFactory")
            val createMethod = factoryCls.getMethod("create", Context::class.java)
            val manager = createMethod.invoke(null, context.applicationContext)

            val reqCls = Class.forName("com.google.android.play.core.integrity.IntegrityTokenRequest")
            val builder = reqCls.getMethod("builder").invoke(null)
            val builderCls = builder.javaClass
            builderCls.getMethod("setCloudProjectNumber", Long::class.javaPrimitiveType)
                .invoke(builder, CLOUD_PROJECT_NUMBER)
            builderCls.getMethod("setNonce", String::class.java)
                .invoke(builder, nonce)
            val request = builderCls.getMethod("build").invoke(builder)

            val reqTokenMethod = manager.javaClass.getMethod("requestIntegrityToken", reqCls)
            @Suppress("UNCHECKED_CAST")
            val task = reqTokenMethod.invoke(manager, request) as Task<Any>
            val response = task.await()
            response.javaClass.getMethod("token").invoke(response) as? String
        }.onFailure { e ->
            Log.w(TAG, "Play Integrity raw token request failed: ${e.message}")
        }.getOrNull()
    }

    /**
     * Слой 2: Hardware Key Attestation — генерирует временный EC-ключ в AndroidKeyStore
     * с одноразовым серверным `nonce`, возвращает цепочку DER-сертификатов в Base64 и удаляет ключ.
     */
    suspend fun collectKeyAttestationChain(nonce: String): List<String>? = withContext(Dispatchers.IO) {
        val ks = runCatching {
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        }.getOrNull() ?: return@withContext null

        val challengeBytes = nonce.toByteArray(Charsets.UTF_8)
        try {
            if (ks.containsAlias(ATTESTATION_ALIAS)) ks.deleteEntry(ATTESTATION_ALIAS)
            generateAttestationKey(challengeBytes, useStrongBox = true)
                ?: generateAttestationKey(challengeBytes, useStrongBox = false)
                ?: return@withContext null

            val chain = ks.getCertificateChain(ATTESTATION_ALIAS) ?: return@withContext null
            chain.map { cert -> Base64.encodeToString(cert.encoded, Base64.NO_WRAP) }
        } catch (e: Exception) {
            Log.w(TAG, "Key Attestation failed: ${e.message}")
            null
        } finally {
            runCatching { if (ks.containsAlias(ATTESTATION_ALIAS)) ks.deleteEntry(ATTESTATION_ALIAS) }
        }
    }

    private fun generateAttestationKey(challenge: ByteArray, useStrongBox: Boolean): Boolean? {
        return runCatching {
            val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
            val builder = KeyGenParameterSpec.Builder(ATTESTATION_ALIAS, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setAttestationChallenge(challenge)
            if (useStrongBox) {
                builder.setIsStrongBoxBacked(true)
            }
            kpg.initialize(builder.build())
            kpg.generateKeyPair()
            true
        }.getOrNull()
    }

    /** Слой 3: Эвристики среды (версии патчей, пропы кастомных прошивок, бренд/fingerprint, bootloader). */
    fun collectDeviceSignals(): Map<String, Any?> {
        val customRomValues = CUSTOM_ROM_PROP_KEYS.mapNotNull { key ->
            getSystemProperty(key)?.takeIf { it.isNotBlank() }?.let { "$key=$it" }
        }
        return mapOf(
            "securityPatch" to Build.VERSION.SECURITY_PATCH.orEmpty(),
            "vendorPatch" to (getSystemProperty("ro.vendor.build.security_patch") ?: ""),
            "sdkInt" to Build.VERSION.SDK_INT,
            "brand" to Build.BRAND.orEmpty(),
            "manufacturer" to Build.MANUFACTURER.orEmpty(),
            "model" to Build.MODEL.orEmpty(),
            "device" to Build.DEVICE.orEmpty(),
            "fingerprint" to Build.FINGERPRINT.orEmpty(),
            "display" to Build.DISPLAY.orEmpty(),
            "tags" to Build.TAGS.orEmpty(),
            "verifiedBootState" to (getSystemProperty("ro.boot.verifiedbootstate") ?: ""),
            "flashLocked" to (getSystemProperty("ro.boot.flash.locked") ?: ""),
            "customRomProps" to customRomValues,
        )
    }

    private fun getSystemProperty(key: String): String? = runCatching {
        val cls = Class.forName("android.os.SystemProperties")
        val get = cls.getMethod("get", String::class.java, String::class.java)
        (get.invoke(null, key, "") as? String)?.trim()?.ifEmpty { null }
    }.getOrNull()
}

package com.fersaiyan.cyanbridge.simple.medicines

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Her medicine list, only on this phone: one file encrypted with an Android Keystore key
 * (AES-GCM). Never synced, never sent anywhere; Gemini only sees the list inside a question about
 * a medicine box she is holding.
 */
object MedicineStore {
    private const val KEY_ALIAS = "joaninha_medicines_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private val lock = Any()

    private fun file(context: Context) = File(context.applicationContext.filesDir, "joaninha/medicines.enc")

    fun all(context: Context): List<Medicine> = synchronized(lock) {
        val f = file(context)
        if (!f.exists()) return emptyList()
        runCatching {
            val bytes = f.readBytes()
            val ivLength = bytes[0].toInt()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(1, 1 + ivLength)))
            Medicines.decode(String(cipher.doFinal(bytes.copyOfRange(1 + ivLength, bytes.size)), Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    fun find(context: Context, id: String): Medicine? = all(context).firstOrNull { it.id == id }

    fun add(context: Context, name: String, strength: String?, dose: String?, times: List<String>): Medicine {
        val medicine = Medicine(UUID.randomUUID().toString(), name, strength, dose, times.sorted())
        synchronized(lock) { write(context, all(context) + medicine) }
        return medicine
    }

    fun remove(context: Context, id: String) = synchronized(lock) { write(context, all(context).filterNot { it.id == id }) }

    private fun write(context: Context, list: List<Medicine>) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val sealed = cipher.doFinal(Medicines.encode(list).toByteArray(Charsets.UTF_8))
        val f = file(context)
        f.parentFile?.mkdirs()
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeBytes(byteArrayOf(iv.size.toByte()) + iv + sealed)
        tmp.renameTo(f)
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }
}

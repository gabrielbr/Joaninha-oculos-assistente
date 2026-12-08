package com.fersaiyan.cyanbridge.simple.medicines

import android.content.Context
import com.fersaiyan.cyanbridge.simple.SealedFile
import java.util.UUID

/**
 * Her medicine list, only on this phone, in a [SealedFile]. Never synced, never sent anywhere;
 * Gemini only sees the list inside a question about a medicine box she is holding.
 */
object MedicineStore {
    private val sealed = SealedFile("joaninha/medicines.enc", "joaninha_medicines_v1")

    fun all(context: Context): List<Medicine> = sealed.read(context)?.let(Medicines::decode).orEmpty()

    fun find(context: Context, id: String): Medicine? = all(context).firstOrNull { it.id == id }

    fun add(context: Context, name: String, strength: String?, dose: String?, times: List<String>): Medicine {
        val medicine = Medicine(UUID.randomUUID().toString(), name, strength, dose, times.sorted())
        sealed.update(context) { old -> Medicines.encode(old?.let(Medicines::decode).orEmpty() + medicine) }
        return medicine
    }

    fun remove(context: Context, id: String) =
        sealed.update(context) { old -> Medicines.encode(old?.let(Medicines::decode).orEmpty().filterNot { it.id == id }) }
}

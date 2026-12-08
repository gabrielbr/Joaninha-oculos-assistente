package com.fersaiyan.cyanbridge.simple.bills

import android.content.Context
import com.fersaiyan.cyanbridge.simple.SealedFile
import java.time.LocalDate
import java.util.UUID

/** The bills she asked to be reminded of, only on this phone, in a [SealedFile]. Never sent anywhere. */
object BillStore {
    private val sealed = SealedFile("joaninha/bills.enc", "joaninha_bills_v1")

    /** Saved bills not yet past due; older ones are dropped as they are read. */
    fun all(context: Context, today: LocalDate = LocalDate.now()): List<Bill> =
        Bills.current(sealed.read(context)?.let(Bills::decode).orEmpty(), today)

    fun add(context: Context, payee: String, amountCents: Long?, due: LocalDate): Bill {
        val bill = Bill(UUID.randomUUID().toString(), payee, amountCents, due)
        sealed.update(context) { old -> Bills.encode(Bills.current(old?.let(Bills::decode).orEmpty(), LocalDate.now()) + bill) }
        return bill
    }

    fun remove(context: Context, id: String) =
        sealed.update(context) { old -> Bills.encode(old?.let(Bills::decode).orEmpty().filterNot { it.id == id }) }
}

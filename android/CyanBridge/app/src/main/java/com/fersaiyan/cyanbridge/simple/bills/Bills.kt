package com.fersaiyan.cyanbridge.simple.bills

import com.fersaiyan.cyanbridge.simple.medicines.Medicines
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** A bill she asked to be reminded of. Amount in centavos. */
data class Bill(val id: String, val payee: String, val amountCents: Long?, val due: LocalDate)

/** What Gemini read on the paper (as printed); null when it could not read it clearly. */
data class PrintedBill(
    val kind: Kind,
    val payee: String?,
    val amountCents: Long?,
    val due: LocalDate?,
    val digitLine: String?,
    /** Short, calm Portuguese sentences about things that look different from a normal bill. */
    val odd: List<String>,
) {
    enum class Kind { BOLETO, PIX, OTHER }
}

/** What the bar code or digit line of a boleto says. */
data class BoletoCode(val amountCents: Long?, val due: LocalDate?)

/** What a Pix QR code says. */
data class PixCode(val payee: String?, val city: String?, val amountCents: Long?)

/**
 * Pure logic for Contas: reading boleto codes and Pix codes, the facts she hears, the odd signs
 * the codes themselves show, and the bill reminder times. Nothing here pays or moves money.
 */
object Bills {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Reminders: the day before and on the day, at this time. */
    val REMINDER_TIME: LocalTime = LocalTime.of(9, 0)

    // ---- Boleto ---------------------------------------------------------------------------

    /**
     * A boleto's printed digit line (47 digits, bank boleto; 48, utility "convênio") or its bar
     * code (44 digits). Returns null unless every check digit is right, so a misread number never
     * becomes a fact she hears.
     */
    fun boleto(raw: String, today: LocalDate): BoletoCode? {
        val d = raw.filter(Char::isDigit)
        return when {
            d.length == 47 -> bankLine(d, today)
            d.length == 48 && d[0] == '8' -> utilityLine(d)
            d.length == 44 && d[0] == '8' -> utilityBarcode(d)
            d.length == 44 -> bankBarcode(d, today)
            else -> null
        }
    }

    private fun bankLine(d: String, today: LocalDate): BoletoCode? {
        val fields = listOf(0 to 9, 10 to 20, 21 to 31)
        if (fields.any { (from, dv) -> mod10(d.substring(from, dv)) != d[dv].digitToInt() }) return null
        val barcode = d.substring(0, 4) + d[32] + d.substring(33, 47) + d.substring(4, 9) + d.substring(10, 20) + d.substring(21, 31)
        return bankBarcode(barcode, today)
    }

    private fun bankBarcode(b: String, today: LocalDate): BoletoCode? {
        if (bankDv(b.removeRange(4, 5)) != b[4].digitToInt()) return null
        val factor = b.substring(5, 9).toInt()
        val cents = b.substring(9, 19).toLong()
        return BoletoCode(amountCents = cents.takeIf { it > 0 }, due = dueFromFactor(factor, today))
    }

    private fun utilityLine(d: String): BoletoCode? {
        val ref = d[2]
        val blocks = (0 until 4).map { d.substring(it * 12, it * 12 + 11) to d[it * 12 + 11].digitToInt() }
        if (blocks.any { (block, dv) -> utilityDv(block, ref) != dv }) return null
        return utilityBarcode(blocks.joinToString("") { it.first })
    }

    private fun utilityBarcode(b: String): BoletoCode? {
        val ref = b[2]
        if (utilityDv(b.removeRange(3, 4), ref) != b[3].digitToInt()) return null
        // Reference 6 and 8 carry the amount in reais; 7 and 9 carry something else.
        val cents = if (ref == '6' || ref == '8') b.substring(4, 15).toLong().takeIf { it > 0 } else null
        return BoletoCode(amountCents = cents, due = null)
    }

    private fun utilityDv(digits: String, ref: Char) = if (ref == '6' || ref == '7') mod10(digits) else utilityMod11(digits)

    internal fun mod10(digits: String): Int {
        var sum = 0
        digits.reversed().forEachIndexed { i, c ->
            val p = c.digitToInt() * (if (i % 2 == 0) 2 else 1)
            sum += p / 10 + p % 10
        }
        return (10 - sum % 10) % 10
    }

    private fun bankDv(digits: String): Int {
        var sum = 0
        digits.reversed().forEachIndexed { i, c -> sum += c.digitToInt() * (2 + i % 8) }
        val dv = 11 - sum % 11
        return if (dv == 0 || dv == 10 || dv == 11) 1 else dv
    }

    private fun utilityMod11(digits: String): Int {
        var sum = 0
        digits.reversed().forEachIndexed { i, c -> sum += c.digitToInt() * (2 + i % 8) }
        val rest = sum % 11
        return if (rest == 0 || rest == 1) 0 else 11 - rest
    }

    /**
     * The due-date factor counts days from 1997-10-07 and started again at 1000 on 2025-02-22.
     * Of the dates it can mean, the one closest to today is the bill's.
     */
    internal fun dueFromFactor(factor: Int, today: LocalDate): LocalDate? {
        if (factor < 1000) return null
        val old = LocalDate.of(1997, 10, 7).plusDays(factor.toLong())
        val new = LocalDate.of(2025, 2, 22).plusDays(factor - 1000L)
        return listOf(old, new).minBy { kotlin.math.abs(ChronoUnit.DAYS.between(today, it)) }
    }

    // ---- Pix ------------------------------------------------------------------------------

    /** A Pix QR code (BR Code). Null unless it is a Pix code with a correct checksum. */
    fun pix(payload: String): PixCode? {
        val text = payload.trim()
        if (text.length < 8 || !text.startsWith("000201")) return null
        val crcAt = text.lastIndexOf("6304")
        if (crcAt < 0 || crcAt + 8 != text.length) return null
        if (crc16(text.substring(0, crcAt + 4)) != text.substring(crcAt + 4).uppercase()) return null
        val fields = tlv(text) ?: return null
        val isPix = (26..51).any { id -> fields["%02d".format(id)]?.let { tlv(it)?.get("00")?.equals("br.gov.bcb.pix", ignoreCase = true) } == true }
        if (!isPix) return null
        return PixCode(
            payee = fields["59"]?.trim()?.takeIf { it.isNotEmpty() },
            city = fields["60"]?.trim()?.takeIf { it.isNotEmpty() },
            amountCents = fields["54"]?.let(::centsOf),
        )
    }

    private fun tlv(text: String): Map<String, String>? {
        val out = LinkedHashMap<String, String>()
        var i = 0
        while (i < text.length) {
            if (i + 4 > text.length) return null
            val id = text.substring(i, i + 2)
            val len = text.substring(i + 2, i + 4).toIntOrNull() ?: return null
            if (i + 4 + len > text.length) return null
            out[id] = text.substring(i + 4, i + 4 + len)
            i += 4 + len
        }
        return out
    }

    /** CRC16-CCITT (0x1021, start 0xFFFF), as four upper-case hex digits. */
    internal fun crc16(text: String): String {
        var crc = 0xFFFF
        for (b in text.toByteArray(Charsets.UTF_8)) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) { crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1 }
            crc = crc and 0xFFFF
        }
        return "%04X".format(crc)
    }

    // ---- Gemini's reading -----------------------------------------------------------------

    /** "152.30", "152,30", "R$ 1.234,56", 152.3 → centavos. */
    fun centsOf(raw: String): Long? {
        var s = raw.replace("R$", "").replace(" ", "").trim()
        if (s.isEmpty()) return null
        if (s.contains(',')) s = s.replace(".", "").replace(',', '.')
        val value = s.toBigDecimalOrNull() ?: return null
        if (value.signum() <= 0) return null
        return value.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).toLong()
    }

    fun parsePrinted(reply: String): PrintedBill? {
        val o = Medicines.jsonPart(reply) as? JsonObject ?: return null
        val kind = when (o.text("kind")?.lowercase()) {
            "boleto" -> PrintedBill.Kind.BOLETO
            "pix" -> PrintedBill.Kind.PIX
            else -> PrintedBill.Kind.OTHER
        }
        val amount = (o["amount"] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull?.let(::centsOf)
        return PrintedBill(
            kind = kind,
            payee = o.text("payee"),
            amountCents = amount,
            due = o.text("due_date")?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            digitLine = o.text("digit_line")?.filter(Char::isDigit)?.takeIf { it.length >= 44 },
            odd = (o["odd"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.replace("!", ".")?.trim()?.takeIf(String::isNotEmpty) }.orEmpty().take(3),
        )
    }

    private fun JsonObject.text(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() && it.lowercase() != "null" }

    // ---- What she hears -------------------------------------------------------------------

    /** The facts to read, preferring the codes over the printed text when the codes are valid. */
    data class Reading(val kind: PrintedBill.Kind, val payee: String?, val amountCents: Long?, val due: LocalDate?, val odd: List<String>)

    fun combine(printed: PrintedBill?, boleto: BoletoCode?, pix: PixCode?): Reading {
        val kind = when {
            boleto != null -> PrintedBill.Kind.BOLETO
            pix != null && printed?.kind != PrintedBill.Kind.BOLETO -> PrintedBill.Kind.PIX
            else -> printed?.kind ?: PrintedBill.Kind.OTHER
        }
        val odd = mutableListOf<String>()
        val codeAmount = boleto?.amountCents ?: pix?.amountCents
        val printedAmount = printed?.amountCents
        if (codeAmount != null && printedAmount != null && codeAmount != printedAmount) {
            odd += "O valor no código é ${spokenMoney(codeAmount)}, diferente do valor escrito, ${spokenMoney(printedAmount)}."
        }
        val codeDue = boleto?.due
        if (codeDue != null && printed?.due != null && codeDue != printed.due) {
            odd += "A data no código é ${spokenDate(codeDue, null)}, diferente da data escrita."
        }
        odd += printed?.odd.orEmpty()
        return Reading(
            kind = kind,
            payee = pix?.payee ?: printed?.payee,
            amountCents = codeAmount ?: printedAmount,
            due = codeDue ?: printed?.due,
            odd = odd.distinct().take(3),
        )
    }

    /** 15230 → "152 reais e 30 centavos"; 100 → "1 real"; 50 → "50 centavos". */
    fun spokenMoney(cents: Long): String {
        val reais = cents / 100
        val c = cents % 100
        val r = when (reais) { 0L -> ""; 1L -> "1 real"; else -> "$reais reais" }
        val ct = when (c) { 0L -> ""; 1L -> "1 centavo"; else -> "$c centavos" }
        return listOf(r, ct).filter(String::isNotEmpty).joinToString(" e ").ifEmpty { "0 reais" }
    }

    private val MONTHS = listOf("janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")

    /** "15 de dezembro"; with the year when it is not this year; "hoje" / "amanhã" when [today] is given. */
    fun spokenDate(date: LocalDate, today: LocalDate?): String {
        if (today != null) {
            if (date == today) return "hoje"
            if (date == today.plusDays(1)) return "amanhã"
        }
        val day = if (date.dayOfMonth == 1) "1º" else date.dayOfMonth.toString()
        val base = "$day de ${MONTHS[date.monthValue - 1]}"
        return if (today != null && date.year == today.year) base else "$base de ${date.year}"
    }

    /** The sentences she hears after Joaninha reads a bill. */
    fun spokenReading(r: Reading, today: LocalDate): List<String> = buildList {
        val what = when (r.kind) {
            PrintedBill.Kind.BOLETO -> "É um boleto"
            PrintedBill.Kind.PIX -> "É um código Pix"
            PrintedBill.Kind.OTHER -> "Parece uma conta"
        }
        add(if (r.payee != null) "$what para ${r.payee}." else "$what. Não consegui ler para quem é.")
        add(if (r.amountCents != null) "Valor: ${spokenMoney(r.amountCents)}." else "Não consegui ler o valor.")
        when {
            r.due == null -> if (r.kind != PrintedBill.Kind.PIX) add("Não consegui ler a data de vencimento.")
            r.due.isBefore(today) -> add("Venceu ${onDate(r.due, today)}.")
            else -> add("Vence ${onDate(r.due, today)}.")
        }
        r.odd.forEach { add("Uma coisa diferente: ${it.trimEnd('.')}.") }
        add(ASK_FAMILY)
    }

    internal fun onDate(date: LocalDate, today: LocalDate): String {
        val words = spokenDate(date, today)
        return if (words == "hoje" || words == "amanhã") words else "dia $words"
    }

    const val ASK_FAMILY = "Antes de pagar, peça para alguém da família conferir."

    /** "Enel, 152 reais e 30 centavos, vence amanhã." */
    fun reminderLine(b: Bill, today: LocalDate): String = buildString {
        append(b.payee)
        b.amountCents?.let { append(", ${spokenMoney(it)}") }
        append(", vence ${onDate(b.due, today)}.")
    }

    fun spokenList(bills: List<Bill>, today: LocalDate): String = when {
        bills.isEmpty() -> "Você não tem contas salvas."
        else -> (if (bills.size == 1) "Você tem 1 conta salva. " else "Você tem ${bills.size} contas salvas. ") +
            bills.sortedBy { it.due }.joinToString(" ") { reminderLine(it, today) }
    }

    // ---- Reminders ------------------------------------------------------------------------

    /** Bills still worth keeping: due today or later. */
    fun current(bills: List<Bill>, today: LocalDate) = bills.filterNot { it.due.isBefore(today) }

    /** The next reminder moment after [now]: the day before and the day itself, at [REMINDER_TIME]. */
    fun nextReminder(bills: List<Bill>, now: LocalDateTime): LocalDateTime? = bills
        .flatMap { listOf(it.due.minusDays(1), it.due) }
        .map { it.atTime(REMINDER_TIME) }
        .filter { it.isAfter(now) }
        .minOrNull()

    /** The bills a reminder at [at] is about. */
    fun dueAt(bills: List<Bill>, at: LocalDate) = bills.filter { it.due == at || it.due == at.plusDays(1) }

    // ---- Storage format -------------------------------------------------------------------

    fun encode(list: List<Bill>): String = buildJsonObject {
        put("version", 1)
        put("bills", buildJsonArray {
            list.forEach { b ->
                add(buildJsonObject {
                    put("id", b.id)
                    put("payee", b.payee)
                    b.amountCents?.let { put("amount_cents", it) }
                    put("due", b.due.toString())
                })
            }
        })
    }.toString()

    fun decode(text: String): List<Bill> = runCatching {
        json.parseToJsonElement(text).jsonObject["bills"]!!.jsonArray.map { e ->
            val o = e.jsonObject
            Bill(
                id = o["id"]!!.jsonPrimitive.content,
                payee = o["payee"]!!.jsonPrimitive.content,
                amountCents = (o["amount_cents"] as? JsonPrimitive)?.longOrNull,
                due = LocalDate.parse(o["due"]!!.jsonPrimitive.content),
            )
        }
    }.getOrDefault(emptyList())
}

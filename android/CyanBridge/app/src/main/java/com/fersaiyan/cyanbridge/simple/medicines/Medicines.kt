package com.fersaiyan.cyanbridge.simple.medicines

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * One medicine on her list, as printed on the prescription. [dose] is the instruction exactly as
 * written ("tomar 1 comprimido pela manhã"); Joaninha reads it back, it never makes one up.
 */
data class Medicine(
    val id: String,
    val name: String,
    val strength: String?,
    val dose: String?,
    /** Reminder times she said, "HH:mm", sorted. */
    val times: List<String>,
)

/** A medicine Gemini read on a prescription, before she confirms it. */
data class PrescriptionItem(val name: String, val strength: String?, val dose: String?, val unclear: Boolean)

/** Pure logic for "Meus remédios": parsing, spoken Portuguese, yes/no, reminder times. Tested on the JVM. */
object Medicines {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    // ---- Gemini answers -------------------------------------------------------------------

    /** The JSON object or array inside a model reply (models sometimes wrap it in ``` fences or text). */
    internal fun jsonPart(reply: String): JsonElement? {
        val start = reply.indexOfFirst { it == '{' || it == '[' }
        val end = reply.indexOfLast { it == '}' || it == ']' }
        if (start < 0 || end <= start) return null
        return runCatching { json.parseToJsonElement(reply.substring(start, end + 1)) }.getOrNull()
    }

    /** `{"medicines":[{"name","strength","dose","unclear"}]}` → items; null when the reply is not that shape. */
    fun parsePrescription(reply: String): List<PrescriptionItem>? {
        val root = jsonPart(reply) ?: return null
        val list = when (root) {
            is JsonArray -> root
            is JsonObject -> root["medicines"] as? JsonArray ?: return null
            else -> return null
        }
        return list.mapNotNull { element ->
            val o = element as? JsonObject ?: return@mapNotNull null
            val name = o.text("name")
            PrescriptionItem(
                name = name ?: "",
                strength = o.text("strength"),
                dose = o.text("dose"),
                unclear = name.isNullOrBlank() || (o["unclear"] as? JsonPrimitive)?.booleanOrNull == true,
            )
        }
    }

    /** `{"times":["08:00","20:00"]}` → valid, sorted, distinct "HH:mm"; empty when none could be read. */
    fun parseTimes(reply: String): List<String> {
        val root = jsonPart(reply) ?: return emptyList()
        val list = when (root) {
            is JsonArray -> root
            is JsonObject -> root["times"] as? JsonArray ?: return emptyList()
            else -> return emptyList()
        }
        return list.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.let(::normalizeTime) }.distinct().sorted()
    }

    /** "8:00", "08:00", "8h", "20h30" → "HH:mm"; null if not a time of day. */
    fun normalizeTime(raw: String): String? {
        val m = Regex("""^\s*(\d{1,2})\s*(?:[:hH]\s*(\d{2})?)?\s*$""").find(raw) ?: return null
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].ifEmpty { "0" }.toInt()
        if (h !in 0..23 || min !in 0..59) return null
        return "%02d:%02d".format(h, min)
    }

    private fun JsonObject.text(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() && it.lowercase() != "null" }

    // ---- Her answers ----------------------------------------------------------------------

    enum class Answer { YES, NO, UNCLEAR }

    /** "Sim", "está certo", "isso mesmo" → YES; "não", "errado" → NO. "Não" wins over a yes word. */
    fun yesOrNo(heard: String?): Answer {
        val words = heard?.lowercase()?.let { Regex("[\\p{L}]+").findAll(it).map { m -> m.value }.toList() }.orEmpty()
        if (words.isEmpty()) return Answer.UNCLEAR
        val no = setOf("não", "nao", "errado", "errada", "negativo", "nunca")
        val yes = setOf("sim", "certo", "certa", "isso", "correto", "correta", "pode", "exato", "exatamente", "ok", "claro", "confirmo", "tá", "está", "beleza")
        return when {
            words.any { it in no } -> Answer.NO
            words.any { it in yes } -> Answer.YES
            else -> Answer.UNCLEAR
        }
    }

    // ---- Spoken Portuguese ----------------------------------------------------------------

    /** "08:00" → "8 da manhã", "12:00" → "meio-dia", "20:30" → "8 e meia da noite". */
    fun spokenTime(time: String): String {
        val t = LocalTime.parse(time)
        val h = t.hour
        val m = t.minute
        if (m == 0 && h == 12) return "meio-dia"
        if (m == 0 && h == 0) return "meia-noite"
        val h12 = when { h == 0 -> 12; h > 12 -> h - 12; else -> h }
        val minutes = when (m) { 0 -> ""; 30 -> " e meia"; else -> " e $m" }
        val period = when (h) {
            in 0..4 -> " da madrugada"
            in 5..11 -> " da manhã"
            12 -> ""
            in 13..17 -> " da tarde"
            else -> " da noite"
        }
        val hourWord = if (h == 12) "meio-dia" else if (h == 0) "meia-noite" else "$h12"
        return hourWord + minutes + period
    }

    /** "às 8 da manhã, ao meio-dia e à 1 da tarde" */
    fun spokenTimes(times: List<String>): String = joinPt(times.map { time ->
        val words = spokenTime(time)
        when {
            words.startsWith("meio-dia") -> "ao $words"
            words.startsWith("meia-noite") || words.startsWith("1 ") || words == "1" -> "à $words"
            else -> "às $words"
        }
    })

    fun joinPt(parts: List<String>): String = when (parts.size) {
        0 -> ""
        1 -> parts[0]
        else -> parts.dropLast(1).joinToString(", ") + " e " + parts.last()
    }

    /** "Losartana 50 mg" — strength units are spoken by the voice engine. */
    fun spokenName(name: String, strength: String?): String = listOfNotNull(name, strength).joinToString(" ")

    fun spokenItem(item: PrescriptionItem): String = buildString {
        append(spokenName(item.name, item.strength))
        append(". ")
        if (item.dose != null) append("Na receita está escrito: ${item.dose.trimEnd('.')}.")
        else append("Não consegui ler como tomar.")
    }

    fun spokenList(list: List<Medicine>): String = when {
        list.isEmpty() -> "Você ainda não tem remédios salvos."
        else -> buildString {
            append(if (list.size == 1) "Você tem 1 remédio. " else "Você tem ${list.size} remédios. ")
            list.forEach { m ->
                append(spokenName(m.name, m.strength))
                if (m.times.isNotEmpty()) append(", ${spokenTimes(m.times)}")
                append(". ")
            }
        }.trim()
    }

    fun reminderLine(m: Medicine): String = buildString {
        append("Hora do remédio: ${spokenName(m.name, m.strength)}.")
        if (m.dose != null) append(" Na receita está escrito: ${m.dose.trimEnd('.')}.")
    }

    // ---- Reminder times -------------------------------------------------------------------

    /** The next moment after [now] at which any of [times] falls. */
    fun nextOccurrence(times: List<String>, now: LocalDateTime): LocalDateTime? = times
        .mapNotNull { runCatching { LocalTime.parse(it) }.getOrNull() }
        .map { t -> now.toLocalDate().atTime(t).let { if (it.isAfter(now)) it else it.plusDays(1) } }
        .minOrNull()

    // ---- Storage format -------------------------------------------------------------------

    fun encode(list: List<Medicine>): String = buildJsonObject {
        put("version", 1)
        put("medicines", buildJsonArray {
            list.forEach { m ->
                add(buildJsonObject {
                    put("id", m.id)
                    put("name", m.name)
                    m.strength?.let { put("strength", it) }
                    m.dose?.let { put("dose", it) }
                    put("times", JsonArray(m.times.map(::JsonPrimitive)))
                })
            }
        })
    }.toString()

    fun decode(text: String): List<Medicine> = runCatching {
        json.parseToJsonElement(text).jsonObject["medicines"]!!.jsonArray.map { e ->
            val o = e.jsonObject
            Medicine(
                id = o["id"]!!.jsonPrimitive.content,
                name = o["name"]!!.jsonPrimitive.content,
                strength = o.text("strength"),
                dose = o.text("dose"),
                times = (o["times"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.let(::normalizeTime) }.orEmpty(),
            )
        }
    }.getOrDefault(emptyList())
}

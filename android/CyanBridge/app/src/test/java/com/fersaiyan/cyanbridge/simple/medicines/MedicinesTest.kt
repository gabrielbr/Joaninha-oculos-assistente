package com.fersaiyan.cyanbridge.simple.medicines

import com.fersaiyan.cyanbridge.simple.medicines.Medicines.Answer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MedicinesTest {
    @Test
    fun readsThePrescriptionJsonEvenInsideFences() {
        val reply = """
            ```json
            {"medicines":[
              {"name":"Losartana","strength":"50 mg","dose":"tomar 1 comprimido pela manhã","unclear":false},
              {"name":"Sinvas...","strength":null,"dose":null,"unclear":true},
              {"name":"","strength":"10 mg","dose":"1x ao dia"}
            ]}
            ```
        """.trimIndent()
        val items = Medicines.parsePrescription(reply)!!
        assertEquals(3, items.size)
        assertEquals(PrescriptionItem("Losartana", "50 mg", "tomar 1 comprimido pela manhã", unclear = false), items[0])
        assertTrue("marked unclear by the model", items[1].unclear)
        assertTrue("no name is always unclear", items[2].unclear)
        assertNull(Medicines.parsePrescription("Desculpe, não consigo ver."))
        assertEquals(emptyList<PrescriptionItem>(), Medicines.parsePrescription("{\"medicines\":[]}"))
    }

    @Test
    fun readsOnlyRealTimes() {
        assertEquals(listOf("08:00", "20:00"), Medicines.parseTimes("{\"times\":[\"20:00\",\"8:00\",\"08:00\"]}"))
        assertEquals(listOf("06:00", "14:00", "22:00"), Medicines.parseTimes("[\"6h\",\"14h\",\"22:00\"]"))
        assertEquals(emptyList<String>(), Medicines.parseTimes("{\"times\":[\"25:00\",\"de manhã\"]}"))
        assertEquals(emptyList<String>(), Medicines.parseTimes("não sei"))
        assertEquals("20:30", Medicines.normalizeTime("20h30"))
    }

    @Test
    fun understandsSimAndNao() {
        assertEquals(Answer.YES, Medicines.yesOrNo("Sim"))
        assertEquals(Answer.YES, Medicines.yesOrNo("isso mesmo, está certo"))
        assertEquals(Answer.NO, Medicines.yesOrNo("não"))
        assertEquals(Answer.NO, Medicines.yesOrNo("Não está certo não"))
        assertEquals(Answer.UNCLEAR, Medicines.yesOrNo("hum"))
        assertEquals(Answer.UNCLEAR, Medicines.yesOrNo(null))
    }

    @Test
    fun saysTimesTheWayPeopleDo() {
        assertEquals("8 da manhã", Medicines.spokenTime("08:00"))
        assertEquals("meio-dia", Medicines.spokenTime("12:00"))
        assertEquals("2 da tarde", Medicines.spokenTime("14:00"))
        assertEquals("8 e meia da noite", Medicines.spokenTime("20:30"))
        assertEquals("meia-noite", Medicines.spokenTime("00:00"))
        assertEquals("às 8 da manhã, ao meio-dia e à 1 da tarde", Medicines.spokenTimes(listOf("08:00", "12:00", "13:00")))
    }

    @Test
    fun remindersReadTheDoseAsPrinted() {
        val m = Medicine("1", "Losartana", "50 mg", "tomar 1 comprimido pela manhã.", listOf("08:00"))
        assertEquals("Hora do remédio: Losartana 50 mg. Na receita está escrito: tomar 1 comprimido pela manhã.", Medicines.reminderLine(m))
        val line = Medicines.spokenList(listOf(m))
        assertTrue(line.startsWith("Você tem 1 remédio."))
        assertFalse("never an exclamation", '!' in line)
    }

    @Test
    fun findsTheNextReminder() {
        val now = LocalDateTime.of(2026, 12, 8, 21, 0)
        assertEquals(LocalDateTime.of(2026, 12, 9, 8, 0), Medicines.nextOccurrence(listOf("08:00", "20:00"), now))
        assertEquals(LocalDateTime.of(2026, 12, 8, 22, 0), Medicines.nextOccurrence(listOf("08:00", "22:00"), now))
        assertNull(Medicines.nextOccurrence(emptyList(), now))
    }

    @Test
    fun storageRoundTrips() {
        val list = listOf(Medicine("a", "Losartana", "50 mg", null, listOf("08:00", "20:00")), Medicine("b", "AAS", null, "1 ao dia", emptyList()))
        assertEquals(list, Medicines.decode(Medicines.encode(list)))
        assertEquals(emptyList<Medicine>(), Medicines.decode("lixo"))
    }

    @Test
    fun promptsNeverAdvise() {
        val prompt = MedicineGemini.identifyPrompt(listOf(Medicine("a", "Losartana", "50 mg", null, emptyList())))
        assertTrue("Losartana 50 mg" in prompt)
        assertTrue("Never say whether she should take it" in prompt)
        assertTrue("unclear" in MedicineGemini.PRESCRIPTION_PROMPT)
    }
}

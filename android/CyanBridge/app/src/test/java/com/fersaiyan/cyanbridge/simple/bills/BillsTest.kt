package com.fersaiyan.cyanbridge.simple.bills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class BillsTest {
    private val today = LocalDate.of(2026, 12, 8)

    // Vectors made by a separate script from the Febraban rules, not by this code.
    private val bankBarcode = "00192129300000152300000002345678901234567890"
    private val bankLine = "00190.00009 02345.678904 12345.678903 2 12930000015230"

    @Test
    fun bankBoletoGivesAmountAndDueDateOnlyWhenEveryCheckDigitIsRight() {
        val expected = BoletoCode(15230, LocalDate.of(2025, 12, 12))
        assertEquals(expected, Bills.boleto(bankLine, today))
        assertEquals(expected, Bills.boleto(bankBarcode, today))
        // One misread digit anywhere: no facts from the code.
        assertNull(Bills.boleto(bankLine.replaceFirst("02345", "02346"), today))
        assertNull(Bills.boleto(bankBarcode.replaceRange(30, 31, "9"), today))
        assertNull(Bills.boleto("123", today))
    }

    @Test
    fun utilityBoletoCarriesTheAmountWhenItSaysSo() {
        assertEquals(BoletoCode(15230, null), Bills.boleto("826800000018523000000001000000000000000000000000", today))
        assertEquals(BoletoCode(15230, null), Bills.boleto("82680000001523000000000000000000000000000000", today))
        assertEquals(BoletoCode(9999, null), Bills.boleto("828000000001999912345671890123456785901234567894", today))
        assertNull(Bills.boleto("826800000018523000000001000000000000000000000001", today))
    }

    @Test
    fun dueFactorRestartedIn2025() {
        assertEquals(LocalDate.of(2025, 2, 22), Bills.dueFromFactor(1000, today))
        assertEquals(LocalDate.of(2025, 2, 21), Bills.dueFromFactor(9999, LocalDate.of(2025, 2, 1)))
        assertNull(Bills.dueFromFactor(0, today))
    }

    @Test
    fun pixCodeFromTheCentralBankManual() {
        val payload = "00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-4266554400005204000053039865802BR" +
            "5913Fulano de Tal6008BRASILIA62070503***63041D3D"
        assertEquals(PixCode("Fulano de Tal", "BRASILIA", null), Bills.pix(payload))
        assertNull(Bills.pix(payload.replace("Fulano", "Fulana")))
        assertNull(Bills.pix("https://example.com"))
        assertEquals("1D3D", Bills.crc16(payload.dropLast(4)))
    }

    @Test
    fun pixAmountIsRead() {
        val body = "00020126330014br.gov.bcb.pix0111123456789015204000053039865406152.305802BR5905Maria6009SAO PAULO6304"
        val payload = body + Bills.crc16(body)
        assertEquals(PixCode("Maria", "SAO PAULO", 15230), Bills.pix(payload))
    }

    @Test
    fun moneyAndDatesAreSaidPlainly() {
        assertEquals("152 reais e 30 centavos", Bills.spokenMoney(15230))
        assertEquals("1 real", Bills.spokenMoney(100))
        assertEquals("50 centavos", Bills.spokenMoney(50))
        assertEquals("1 real e 1 centavo", Bills.spokenMoney(101))
        assertEquals(15230L, Bills.centsOf("R$ 152,30"))
        assertEquals(123456L, Bills.centsOf("1.234,56"))
        assertEquals(15230L, Bills.centsOf("152.3"))
        assertNull(Bills.centsOf("abc"))
        assertEquals("hoje", Bills.spokenDate(today, today))
        assertEquals("amanhã", Bills.spokenDate(today.plusDays(1), today))
        assertEquals("15 de dezembro", Bills.spokenDate(LocalDate.of(2026, 12, 15), today))
        assertEquals("1º de janeiro de 2027", Bills.spokenDate(LocalDate.of(2027, 1, 1), today))
    }

    @Test
    fun codesWinAndDifferencesAreMentioned() {
        val printed = PrintedBill(PrintedBill.Kind.BOLETO, "Enel", 15000, LocalDate.of(2026, 12, 15), null, emptyList())
        val reading = Bills.combine(printed, BoletoCode(15230, LocalDate.of(2026, 12, 15)), null)
        assertEquals(15230L, reading.amountCents)
        assertEquals(1, reading.odd.size)
        assertTrue(reading.odd[0].contains("152 reais e 30 centavos"))
        val spoken = Bills.spokenReading(reading, today)
        assertEquals("É um boleto para Enel.", spoken[0])
        assertEquals("Vence dia 15 de dezembro.", spoken[2])
        assertEquals(Bills.ASK_FAMILY, spoken.last())
    }

    @Test
    fun geminiReplyIsParsed() {
        val reply = "```json\n{\"kind\":\"pix\",\"payee\":\"Maria\",\"amount\":\"80,00\",\"due_date\":null,\"digit_line\":null,\"odd\":[\"O nome é de uma pessoa.\"]}\n```"
        val p = Bills.parsePrinted(reply)!!
        assertEquals(PrintedBill.Kind.PIX, p.kind)
        assertEquals(8000L, p.amountCents)
        assertNull(p.due)
        assertEquals(listOf("O nome é de uma pessoa."), p.odd)
    }

    @Test
    fun remindersTheDayBeforeAndOnTheDayAtNine() {
        val bill = Bill("a", "Enel", 15230, LocalDate.of(2026, 12, 15))
        assertEquals(LocalDateTime.of(2026, 12, 14, 9, 0), Bills.nextReminder(listOf(bill), today.atTime(10, 0)))
        assertEquals(LocalDateTime.of(2026, 12, 15, 9, 0), Bills.nextReminder(listOf(bill), LocalDateTime.of(2026, 12, 14, 9, 0)))
        assertNull(Bills.nextReminder(listOf(bill), LocalDateTime.of(2026, 12, 15, 9, 0)))
        assertEquals(listOf(bill), Bills.dueAt(listOf(bill), LocalDate.of(2026, 12, 14)))
        assertEquals(emptyList<Bill>(), Bills.current(listOf(bill), LocalDate.of(2026, 12, 16)))
        assertEquals("Enel, 152 reais e 30 centavos, vence amanhã.", Bills.reminderLine(bill, LocalDate.of(2026, 12, 14)))
        assertEquals(listOf(bill), Bills.decode(Bills.encode(listOf(bill))))
    }
}

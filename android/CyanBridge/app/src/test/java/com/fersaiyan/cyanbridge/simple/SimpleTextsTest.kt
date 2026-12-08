package com.fersaiyan.cyanbridge.simple

import com.fersaiyan.cyanbridge.ai.vision.ImageQuestionDefaults
import com.fersaiyan.cyanbridge.ai.vision.ImageQuestionPromptResolver
import com.fersaiyan.cyanbridge.ai.vision.ImageQuestionSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleTextsTest {
    @Test
    fun statusSaysTheMostImportantProblemFirst() {
        assertEquals("Óculos desconectados", SimpleTexts.status(connected = false, battery = 80, online = false))
        assertEquals("Sem internet", SimpleTexts.status(connected = true, battery = 80, online = false))
        assertEquals("Óculos conectados", SimpleTexts.status(connected = true, battery = null, online = true))
        assertEquals("Óculos conectados · bateria fraca, 15%", SimpleTexts.status(connected = true, battery = 15, online = true))
        assertEquals("Óculos conectados · bateria 80%", SimpleTexts.status(connected = true, battery = 80, online = true))
    }

    @Test
    fun everyImagePromptCarriesTheLowVisionGuidance() {
        val settings = ImageQuestionSettings("pt-BR", ImageQuestionDefaults.questionForLanguage("pt-BR"), usesBuiltInDefault = true)
        val prompt = ImageQuestionPromptResolver.resolve(settings, userQuestion = "Que remédio é esse?").text
        assertTrue(prompt.startsWith("Que remédio é esse?"))
        assertTrue(ImageQuestionDefaults.LOW_VISION_GUIDANCE in prompt)
        assertTrue(ImageQuestionDefaults.LOW_VISION_GUIDANCE in ImageQuestionDefaults.spokenQuestionInstruction("pt-BR"))
    }

    /** Voice rules from brand/01 Brand/voice.md: no exclamation marks, pet names or tech jargon in what she hears. */
    @Test
    fun everyPhraseFollowsTheVoiceGuide() {
        val banned = listOf("querida", "meu bem", "app", "aplicativo", "bluetooth", "erro", "falha", "conexão",
            "processando", "carregando", "inicializando", "modelo", "urgente", "perigo", "golpe", "fraude", "cuidado")
        val phrases = listOf(SimpleTexts::class.java, com.fersaiyan.cyanbridge.simple.medicines.MedicineFlow.Texts::class.java,
            com.fersaiyan.cyanbridge.simple.bills.BillFlow.Texts::class.java, VoiceSteps::class.java,
            com.fersaiyan.cyanbridge.simple.bills.Bills::class.java, com.fersaiyan.cyanbridge.simple.setup.SetupTexts::class.java,
            PendingReminders::class.java)
            .flatMap { it.declaredFields.toList() }
            .filter { it.type == String::class.java && java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .onEach { it.isAccessible = true }
            .map { it.get(null) as String } +
            listOf(ImageQuestionDefaults.questionForLanguage("pt-BR"))
        assertTrue(phrases.size > 10)
        for (phrase in phrases) {
            assertFalse("No exclamation marks: $phrase", '!' in phrase)
            val words = Regex("[\\p{L}]+").findAll(phrase.lowercase()).map { it.value }.joinToString(" ", " ", " ")
            banned.forEach { assertFalse("Banned word '$it' in: $phrase", " $it " in words) }
        }
    }

    /** v0.1.10: she hears where she is in a prescription, and how a reminder ends. */
    @Test
    fun progressAndReminderPhrases() {
        assertTrue(com.fersaiyan.cyanbridge.simple.medicines.MedicineFlow.Texts.position(2, 4) == "Remédio 2 de 4")
        assertTrue(VoiceSteps.STOP.startsWith("Parar"))
        assertTrue(PendingReminders.TAKEN == "Já tomei" && PendingReminders.PAID == "Já paguei")
    }

    /** v0.1.11: the last answer can be heard again for a few minutes, then it is gone. */
    @Test
    fun lastAnswerStaysFreshForAFewMinutes() {
        LastAnswer.record("Uma caneca azul.", now = 1_000L)
        assertTrue(LastAnswer.fresh(now = 1_000L + LastAnswer.KEEP_MS) == "Uma caneca azul.")
        assertTrue(LastAnswer.fresh(now = 1_001L + LastAnswer.KEEP_MS) == null)
        LastAnswer.record("   ", now = 2_000L)
        assertTrue(LastAnswer.answer.value?.text == "Uma caneca azul.")
        LastAnswer.clear()
    }
}

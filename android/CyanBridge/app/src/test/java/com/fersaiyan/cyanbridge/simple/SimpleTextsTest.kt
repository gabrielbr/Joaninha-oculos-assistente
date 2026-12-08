package com.fersaiyan.cyanbridge.simple

import com.fersaiyan.cyanbridge.ai.vision.ImageQuestionDefaults
import com.fersaiyan.cyanbridge.ai.vision.ImageQuestionPromptResolver
import com.fersaiyan.cyanbridge.ai.vision.ImageQuestionSettings
import org.junit.Assert.assertEquals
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
}

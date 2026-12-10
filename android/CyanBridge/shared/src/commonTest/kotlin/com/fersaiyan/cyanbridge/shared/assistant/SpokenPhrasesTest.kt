package com.fersaiyan.cyanbridge.shared.assistant

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SpokenPhrasesTest {
    @Test
    fun fixedLinesSpeakPortugueseInAPortugueseApp() {
        assertEquals(
            "Não ouvi a pergunta. Tente de novo, falando depois do sinal.",
            SpokenPhrases.localize(SpokenQuestionFlow.NOT_HEARD, "pt-BR"),
        )
        assertTrue(SpokenPhrases.localize("${SpokenQuestionFlow.MODEL_ERROR_PREFIX}: boom", "pt").startsWith("O modelo do celular"))
    }

    @Test
    fun otherLanguagesAndAnswersAreLeftAlone() {
        assertEquals(SpokenQuestionFlow.NOT_HEARD, SpokenPhrases.localize(SpokenQuestionFlow.NOT_HEARD, "en-US"))
        assertEquals("A caixa diz Losartana 50 mg.", SpokenPhrases.localize("A caixa diz Losartana 50 mg.", "pt-BR"))
        assertEquals(SpokenPhrases.NO_ANSWER_SOURCE_PT, SpokenPhrases.noAnswerSource("pt-BR"))
    }
}

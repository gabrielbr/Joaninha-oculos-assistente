package com.fersaiyan.cyanbridge.ai.setup

import com.fersaiyan.cyanbridge.shared.ai.OpenAiCompatible
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnswerSetupTest {
    @Test
    fun picksTheNewestStableFlash() {
        val ids = listOf(
            "models/gemini-2.5-flash", "models/gemini-3.5-flash", "models/gemini-3.5-flash-lite",
            "models/gemini-3.5-pro", "models/gemini-4.0-flash-preview", "models/gemini-flash-latest",
        )
        assertEquals("gemini-3.5-flash", AnswerSetup.pickModel(ids))
    }

    @Test
    fun fallsBackToTheLatestAliasThenAnyPlainFlash() {
        assertEquals("gemini-flash-latest", AnswerSetup.pickModel(listOf("models/gemini-flash-latest", "models/gemini-pro-latest")))
        assertEquals("gemini-9-flash-xl", AnswerSetup.pickModel(listOf("gemini-9-flash-xl", "gemini-9-flash-lite")))
        assertNull(AnswerSetup.pickModel(listOf("models/embedding-001")))
    }

    @Test
    fun geminiRequestsKeepThinkingMinimalAndEnoughTokens() {
        assertEquals("none", OpenAiCompatible.geminiReasoningEffort("gemini-2.5-flash"))
        assertEquals("minimal", OpenAiCompatible.geminiReasoningEffort("models/gemini-3.5-flash"))
        assertEquals("low", OpenAiCompatible.geminiReasoningEffort("gemini-3.5-pro"))
        assertNull(OpenAiCompatible.geminiReasoningEffort("gpt-4o"))

        val payload = OpenAiCompatible.buildChatCompletionPayload(
            model = "gemini-3.5-flash", messages = listOf(mapOf("role" to "user", "content" to "oi")), maxTokens = 8, temperature = 0.7,
        )
        assertEquals("512", payload["max_tokens"]!!.jsonPrimitive.content)
        assertEquals("minimal", payload["reasoning_effort"]!!.jsonPrimitive.content)

        val other = OpenAiCompatible.buildChatCompletionPayload(
            model = "llama3", messages = listOf(mapOf("role" to "user", "content" to "oi")), maxTokens = 8, temperature = 0.7,
        )
        assertEquals("8", other["max_tokens"]!!.jsonPrimitive.content)
        assertNull(other["reasoning_effort"])
    }

    @Test
    fun serverAddressesAreTriedWithAndWithoutV1() {
        assertEquals(
            listOf("http://192.168.0.10:11434/v1/", "http://192.168.0.10:11434/"),
            AnswerSetup.serverCandidates(" 192.168.0.10:11434/ "),
        )
        assertEquals(listOf("https://ai.example.org/v1/"), AnswerSetup.serverCandidates("https://ai.example.org/v1/models"))
        assertEquals(listOf(AnswerSetup.BASE_URL), AnswerSetup.serverCandidates(AnswerSetup.BASE_URL))
        assertEquals(emptyList<String>(), AnswerSetup.serverCandidates("   "))
        assertEquals(emptyList<String>(), AnswerSetup.serverCandidates("meu servidor"))
    }

    @Test
    fun suggestsAServerModelThatReadsImages() {
        assertEquals("qwen2.5vl:7b", AnswerSetup.suggestModel(listOf("llama3.1:8b", "qwen2.5vl:7b")))
        assertEquals("llama3.1:8b", AnswerSetup.suggestModel(listOf("llama3.1:8b", "mistral")))
        assertNull(AnswerSetup.suggestModel(emptyList()))
    }
}

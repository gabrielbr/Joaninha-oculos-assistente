package com.fersaiyan.cyanbridge.simple

import com.fersaiyan.cyanbridge.shared.ai.OpenAiCompatible
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GeminiSetupTest {
    @Test
    fun picksTheNewestStableFlash() {
        val ids = listOf(
            "models/gemini-2.5-flash", "models/gemini-3.5-flash", "models/gemini-3.5-flash-lite",
            "models/gemini-3.5-pro", "models/gemini-4.0-flash-preview", "models/gemini-flash-latest",
        )
        assertEquals("gemini-3.5-flash", GeminiSetup.pickModel(ids))
    }

    @Test
    fun fallsBackToTheLatestAliasThenAnyPlainFlash() {
        assertEquals("gemini-flash-latest", GeminiSetup.pickModel(listOf("models/gemini-flash-latest", "models/gemini-pro-latest")))
        assertEquals("gemini-9-flash-xl", GeminiSetup.pickModel(listOf("gemini-9-flash-xl", "gemini-9-flash-lite")))
        assertNull(GeminiSetup.pickModel(listOf("models/embedding-001")))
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
}

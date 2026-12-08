package com.fersaiyan.cyanbridge.simple

import android.content.Context
import com.fersaiyan.cyanbridge.agent.LocalAgentPrefs
import com.fersaiyan.cyanbridge.ai.router.AiProviderPrefs
import com.fersaiyan.cyanbridge.ai.router.AiProviderType
import com.fersaiyan.cyanbridge.localmodels.remote.RemoteOpenAiPrefs
import com.fersaiyan.cyanbridge.shared.glasses.GlassesAssistantMode
import com.fersaiyan.cyanbridge.shared.settings.AgentProviderType
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Joaninha: every question goes to Google Gemini with the family's own API key, through Gemini's
 * OpenAI-compatible endpoint and the app's existing "remote model server" path. No CyanBridge
 * account, relay or on-device model is involved.
 */
internal object GeminiSetup {
    const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai/"
    const val FALLBACK_MODEL = "gemini-flash-latest"

    sealed interface Result {
        data class Ready(val model: String) : Result
        data object BadKey : Result
        data object NoInternet : Result
        data class Failed(val detail: String) : Result
    }

    fun isConfigured(context: Context): Boolean =
        RemoteOpenAiPrefs.isActive(context) && RemoteOpenAiPrefs.getBaseUrl(context).startsWith(BASE_URL.trimEnd('/')) &&
            RemoteOpenAiPrefs.getApiKey(context).isNotBlank()

    fun currentModel(context: Context): String = RemoteOpenAiPrefs.getModel(context)

    /** Checks [apiKey] with Google, picks the newest Flash model it offers, and switches every question to it. */
    suspend fun saveKey(context: Context, apiKey: String): Result {
        val key = apiKey.trim()
        if (key.isEmpty()) return Result.BadKey
        val listed = withContext(Dispatchers.IO) { listModels(key) }
        val ids = when (listed) {
            is Listed.Ok -> listed.ids
            Listed.Unauthorized -> return Result.BadKey
            Listed.Offline -> return Result.NoInternet
            is Listed.Error -> return Result.Failed(listed.detail)
        }
        val model = pickModel(ids) ?: FALLBACK_MODEL
        apply(context, key, model)
        return Result.Ready(model)
    }

    /** Keeps the key and changes only the model name (a family setting). */
    fun setModel(context: Context, model: String) {
        val name = model.trim().removePrefix("models/")
        if (name.isNotEmpty()) RemoteOpenAiPrefs.setModel(context, name)
    }

    private fun apply(context: Context, key: String, model: String) {
        RemoteOpenAiPrefs.setBaseUrl(context, BASE_URL)
        RemoteOpenAiPrefs.setModel(context, model)
        RemoteOpenAiPrefs.setApiKey(context, key)
        RemoteOpenAiPrefs.setEnabled(context, true)
        // The Local provider in "custom AI" mode is what routes photo and voice questions to the remote server.
        LocalAgentPrefs.setProviderType(context, AgentProviderType.LOCAL_AGENT)
        LocalAgentPrefs.setGlassesAssistantMode(context, GlassesAssistantMode.CUSTOM_AI_PROVIDER)
        AiProviderPrefs.setProvider(context, AiProviderType.LOCAL_MODELS)
    }

    /**
     * The newest stable `gemini-<version>-flash`, else Google's `gemini-flash-latest` alias, else any
     * plain Flash model. Lite, Live, TTS, image and preview variants are skipped.
     */
    internal fun pickModel(ids: List<String>): String? {
        val names = ids.map { it.trim().removePrefix("models/") }
        val stable = Regex("""^gemini-(\d+(?:\.\d+)?)-flash$""")
        names.mapNotNull { name -> stable.matchEntire(name)?.let { name to it.groupValues[1].toDouble() } }
            .maxByOrNull { it.second }
            ?.let { return it.first }
        if (FALLBACK_MODEL in names) return FALLBACK_MODEL
        val skip = listOf("lite", "live", "tts", "image", "audio", "preview", "exp", "embedding")
        return names.filter { "flash" in it && skip.none(it::contains) }.maxOrNull()
    }

    private sealed interface Listed {
        data class Ok(val ids: List<String>) : Listed
        data object Unauthorized : Listed
        data object Offline : Listed
        data class Error(val detail: String) : Listed
    }

    private fun listModels(key: String): Listed {
        val connection = try {
            URL(BASE_URL + "models").openConnection() as HttpURLConnection
        } catch (e: Exception) {
            return Listed.Error(e.message ?: e.javaClass.simpleName)
        }
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Authorization", "Bearer $key")
            val code = connection.responseCode
            when {
                code == 400 || code == 401 || code == 403 -> Listed.Unauthorized
                code !in 200..299 -> Listed.Error("HTTP $code")
                else -> {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val data = JSONObject(body).optJSONArray("data")
                    Listed.Ok(List(data?.length() ?: 0) { data!!.getJSONObject(it).optString("id") })
                }
            }
        } catch (e: java.net.UnknownHostException) {
            Listed.Offline
        } catch (e: java.io.IOException) {
            Listed.Offline
        } catch (e: Exception) {
            Listed.Error(e.message ?: e.javaClass.simpleName)
        } finally {
            connection.disconnect()
        }
    }
}

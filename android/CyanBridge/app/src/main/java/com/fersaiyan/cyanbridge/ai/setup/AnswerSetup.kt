package com.fersaiyan.cyanbridge.ai.setup

import com.fersaiyan.cyanbridge.shared.prefs.set
import com.fersaiyan.cyanbridge.shared.prefs.get
import com.fersaiyan.cyanbridge.shared.prefs.store
import com.fersaiyan.cyanbridge.shared.prefs.AppPrefs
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
 * Joaninha "Quem responde": every question goes to one OpenAI-compatible server through the app's existing
 * "remote model server" path. Usually that is Google Gemini with the family's own API key; for
 * testing without paying, the family can point it at any other OpenAI-compatible server (a
 * computer at home running Ollama, LM Studio, vLLM…) and pick one of the models it lists.
 * No CyanBridge account, relay or on-device model is involved.
 */
object AnswerSetup {
    const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai/"
    const val FALLBACK_MODEL = "gemini-flash-latest"

    sealed interface Result {
        data class Ready(val model: String) : Result
        data object BadKey : Result
        data object NoInternet : Result
        data class Failed(val detail: String) : Result
    }

    fun isConfigured(context: Context): Boolean {
        if (!RemoteOpenAiPrefs.isActive(context) || RemoteOpenAiPrefs.getModel(context).isBlank()) return false
        val base = RemoteOpenAiPrefs.getBaseUrl(context)
        // Gemini always needs the key; another server may be open on the home network.
        return if (isGeminiUrl(base)) RemoteOpenAiPrefs.getApiKey(context).isNotBlank() else base.isNotBlank()
    }

    /** True while questions go to Google Gemini, false for another server. */
    fun usesGemini(context: Context): Boolean = isGeminiUrl(RemoteOpenAiPrefs.getBaseUrl(context))

    fun currentServer(context: Context): String = RemoteOpenAiPrefs.getBaseUrl(context)

    private fun isGeminiUrl(base: String) = base.startsWith(BASE_URL.trimEnd('/'))

    /** What another server answered when asked for its models. */
    sealed interface ServerModels {
        /** [base] is the address that worked, ending in "/", ready to save. */
        data class Ok(val base: String, val ids: List<String>) : ServerModels
        data object NeedsKey : ServerModels
        data object Unreachable : ServerModels
        data object BadAddress : ServerModels
        data class Failed(val detail: String) : ServerModels
    }

    /**
     * Asks an OpenAI-compatible server for its models (GET models). The family can type the
     * address with or without "/v1" and with or without "http://"; both forms are tried.
     */
    suspend fun listServerModels(address: String, apiKey: String): ServerModels = withContext(Dispatchers.IO) {
        val candidates = serverCandidates(address)
        if (candidates.isEmpty()) return@withContext ServerModels.BadAddress
        var last: ServerModels = ServerModels.Unreachable
        for (base in candidates) {
            when (val listed = listModels(base, apiKey.trim())) {
                is Listed.Ok -> return@withContext ServerModels.Ok(
                    base,
                    listed.ids.map { it.trim().removePrefix("models/") }.filter { it.isNotBlank() }.distinct().sorted(),
                )
                Listed.Unauthorized -> return@withContext ServerModels.NeedsKey
                Listed.Offline -> last = ServerModels.Unreachable
                is Listed.Error -> last = ServerModels.Failed(listed.detail)
            }
        }
        last
    }

    /** "192.168.0.10:11434" → ["http://192.168.0.10:11434/v1/", "http://192.168.0.10:11434/"]. */
    internal fun serverCandidates(address: String): List<String> {
        var text = address.trim().trimEnd('/')
        if (text.isEmpty() || text.any(Char::isWhitespace)) return emptyList()
        if (isGeminiUrl(text)) return listOf(BASE_URL)
        if (!text.startsWith("http://", ignoreCase = true) && !text.startsWith("https://", ignoreCase = true)) text = "http://$text"
        text = text.removeSuffix("/models")
        return if (text.endsWith("/v1")) listOf("$text/") else listOf("$text/v1/", "$text/")
    }

    /** A sensible first pick from another server's list: one whose name says it reads images, else the first. */
    internal fun suggestModel(ids: List<String>): String? {
        val visual = listOf("vl", "vision", "llava", "gemma3", "gemma-3", "pixtral", "minicpm-v", "moondream", "4o", "gemini")
        return ids.firstOrNull { id -> id.lowercase().let { name -> visual.any(name::contains) } } ?: ids.firstOrNull()
    }

    /** The models of the server in use now (Gemini or another), with its saved key. */
    suspend fun listCurrentModels(context: Context): ServerModels =
        listServerModels(RemoteOpenAiPrefs.getBaseUrl(context), RemoteOpenAiPrefs.getApiKey(context))

    /** The saved key, so the family can keep it when changing only the address. */
    fun currentKey(context: Context): String = RemoteOpenAiPrefs.getApiKey(context)

    /** Switches every question to [model] on the server at [base] (as [listServerModels] returned it). */
    fun saveServer(context: Context, base: String, apiKey: String, model: String) {
        apply(context, base, apiKey.trim(), model.trim())
    }

    fun currentModel(context: Context): String = RemoteOpenAiPrefs.getModel(context)

    /** Checks [apiKey] with Google, picks the newest Flash model it offers, and switches every question to it. */
    suspend fun saveKey(context: Context, apiKey: String): Result {
        val key = apiKey.trim()
        if (key.isEmpty()) return Result.BadKey
        val listed = withContext(Dispatchers.IO) { listModels(BASE_URL, key) }
        val ids = when (listed) {
            is Listed.Ok -> listed.ids
            Listed.Unauthorized -> return Result.BadKey
            Listed.Offline -> return Result.NoInternet
            is Listed.Error -> return Result.Failed(listed.detail)
        }
        val model = pickModel(ids) ?: FALLBACK_MODEL
        apply(context, BASE_URL, key, model)
        return Result.Ready(model)
    }

    /** Keeps the key and changes only the model name (a family setting). */
    fun setModel(context: Context, model: String) {
        val name = model.trim().removePrefix("models/")
        if (name.isNotEmpty()) RemoteOpenAiPrefs.setModel(context, name)
    }

    private fun apply(context: Context, base: String, key: String, model: String) {
        RemoteOpenAiPrefs.setBaseUrl(context, base)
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

    private fun listModels(base: String, key: String): Listed {
        val connection = try {
            URL(base + "models").openConnection() as HttpURLConnection
        } catch (e: Exception) {
            return Listed.Error(e.message ?: e.javaClass.simpleName)
        }
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            if (key.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer $key")
            val code = connection.responseCode
            when {
                code == 401 || code == 403 || (code == 400 && isGeminiUrl(base)) -> Listed.Unauthorized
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

    /** Back to the models on this phone: the remote server stops answering. */
    fun usePhoneModels(context: Context) {
        AppPrefs.AnswerSetup.store(context)[AppPrefs.AnswerSetup.phoneModelsChosen] = true
        RemoteOpenAiPrefs.setEnabled(context, false)
        LocalAgentPrefs.setProviderType(context, AgentProviderType.LOCAL_AGENT)
        AiProviderPrefs.setProvider(context, AiProviderType.LOCAL_MODELS)
    }

    /**
     * True when nobody has been chosen to answer: a server that is not ready, or the phone's
     * models by default (never picked on purpose). The glasses screen then asks to choose.
     */
    fun needsChoice(context: Context): Boolean = when (source(context)) {
        Source.NOT_READY -> true
        Source.PHONE -> !AppPrefs.AnswerSetup.store(context)[AppPrefs.AnswerSetup.phoneModelsChosen]
        else -> false
    }

    /** What answers now, for the Settings card. */
    enum class Source { GEMINI, SERVER, PHONE, NOT_READY }

    fun source(context: Context): Source = when {
        isConfigured(context) && usesGemini(context) -> Source.GEMINI
        isConfigured(context) -> Source.SERVER
        RemoteOpenAiPrefs.isEnabled(context) -> Source.NOT_READY
        else -> Source.PHONE
    }

    sealed interface Test {
        data class Answered(val text: String) : Test
        data class Problem(val detail: String) : Test
    }

    /** Asks the server in use for a one-word reply, so the family sees the real answer or the real error. */
    suspend fun testAnswer(context: Context): Test = withContext(Dispatchers.IO) {
        if (!isConfigured(context)) return@withContext Test.Problem("Nenhum servidor escolhido")
        runCatching {
            com.fersaiyan.cyanbridge.localmodels.remote.RemoteOpenAiClient.chatCompletion(
                context,
                messages = listOf(mapOf("role" to "user", "content" to "Responda apenas: Tudo certo.")),
                maxTokens = 32,
                temperature = 0.0,
            ).trim()
        }.fold(
            onSuccess = { if (it.isBlank()) Test.Problem("Resposta vazia") else Test.Answered(it) },
            onFailure = { Test.Problem(it.message ?: it.javaClass.simpleName) },
        )
    }
}

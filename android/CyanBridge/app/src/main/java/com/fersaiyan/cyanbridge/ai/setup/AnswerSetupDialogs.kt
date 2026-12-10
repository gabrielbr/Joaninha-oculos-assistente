package com.fersaiyan.cyanbridge.ai.setup

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.lifecycleScope
import com.fersaiyan.cyanbridge.ui.dialog.ExpressiveDialogs
import kotlinx.coroutines.launch

/**
 * "Quem responde" from Settings: Gemini with your own key, another OpenAI-compatible server picked from its
 * own list of models, or the models on this phone. Every step says what happened, and "Testar a resposta"
 * shows the real reply or the real error.
 */
object AnswerSetupDialogs {

    fun open(activity: Activity, onChanged: () -> Unit) {
        val entries = listOf(
            Texts.GEMINI to { geminiKey(activity, onChanged) },
            Texts.SERVER to { server(activity, onChanged) },
            Texts.PHONE to {
                AnswerSetup.usePhoneModels(activity)
                onChanged()
                ExpressiveDialogs.alert(activity, title = Texts.TITLE, message = Texts.PHONE_READY, confirm = ExpressiveDialogs.Action(Texts.OK))
                Unit
            },
        )
        ExpressiveDialogs.list(
            activity = activity,
            title = Texts.TITLE,
            message = Texts.MENU_HELP,
            items = entries.map { it.first },
            onSelect = { index -> activity.window.decorView.post { entries[index].second() } },
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
        )
    }

    /** The models of the server in use now (Gemini or another); picking one switches to it. */
    fun chooseModel(activity: Activity, onChanged: () -> Unit) {
        val scope = (activity as? ComponentActivity)?.lifecycleScope ?: return
        scope.launch {
            pickModel(activity, AnswerSetup.listCurrentModels(activity), current = AnswerSetup.currentModel(activity)) { _, model ->
                AnswerSetup.setModel(activity, model)
                onChanged()
            }
        }
    }

    fun test(activity: Activity) {
        val scope = (activity as? ComponentActivity)?.lifecycleScope ?: return
        scope.launch {
            val message = when (val result = AnswerSetup.testAnswer(activity)) {
                is AnswerSetup.Test.Answered -> Texts.testOk(result.text)
                is AnswerSetup.Test.Problem -> Texts.testProblem(result.detail)
            }
            ExpressiveDialogs.alert(activity, title = Texts.TEST, message = message, confirm = ExpressiveDialogs.Action(Texts.OK))
        }
    }

    /** [onDone] runs when the key worked and the person closes the "Pronto" message. */
    fun geminiKey(activity: Activity, onChanged: () -> Unit, onDone: () -> Unit = {}) {
        ExpressiveDialogs.textInput(
            activity = activity,
            title = Texts.GEMINI,
            message = Texts.GEMINI_HELP,
            confirmLabel = Texts.CHECK,
            label = Texts.KEY,
            keyboardType = KeyboardType.Password,
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
            onConfirm = { key ->
                if (key.isBlank()) return@textInput Texts.KEY_EMPTY
                val scope = (activity as? ComponentActivity)?.lifecycleScope ?: return@textInput null
                scope.launch {
                    val result = AnswerSetup.saveKey(activity, key)
                    val message = when (result) {
                        is AnswerSetup.Result.Ready -> Texts.ready(result.model)
                        AnswerSetup.Result.BadKey -> Texts.BAD_KEY
                        AnswerSetup.Result.NoInternet -> Texts.OFFLINE
                        is AnswerSetup.Result.Failed -> Texts.GOOGLE_FAILED + " (" + result.detail + ")"
                    }
                    onChanged()
                    val ok = result is AnswerSetup.Result.Ready
                    ExpressiveDialogs.alert(
                        activity,
                        title = Texts.GEMINI,
                        message = message,
                        confirm = ExpressiveDialogs.Action(Texts.OK, onClick = { if (ok) onDone() }),
                    )
                }
                null
            },
        )
    }

    /** [onDone] runs when a model was picked and the person closes the "Pronto" message. */
    fun server(activity: Activity, onChanged: () -> Unit, onDone: () -> Unit = {}) {
        val current = AnswerSetup.currentServer(activity).takeUnless { AnswerSetup.usesGemini(activity) }.orEmpty()
        ExpressiveDialogs.textInput(
            activity = activity,
            title = Texts.SERVER,
            message = Texts.SERVER_HELP,
            initialText = current,
            label = Texts.ADDRESS,
            keyboardType = KeyboardType.Uri,
            confirmLabel = Texts.NEXT,
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
            onConfirm = { address ->
                if (AnswerSetup.serverCandidates(address).isEmpty()) return@textInput Texts.ADDRESS_EMPTY
                activity.window.decorView.post { serverKey(activity, address.trim(), keepKey = current.isNotEmpty(), onChanged, onDone) }
                null
            },
        )
    }

    private fun serverKey(activity: Activity, address: String, keepKey: Boolean, onChanged: () -> Unit, onDone: () -> Unit) {
        ExpressiveDialogs.textInput(
            activity = activity,
            title = Texts.SERVER_KEY_TITLE,
            message = Texts.SERVER_KEY_HELP,
            initialText = if (keepKey) AnswerSetup.currentKey(activity) else "",
            label = Texts.KEY,
            keyboardType = KeyboardType.Password,
            confirmLabel = Texts.FIND_MODELS,
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
            onConfirm = { key ->
                val scope = (activity as? ComponentActivity)?.lifecycleScope ?: return@textInput null
                scope.launch {
                    pickModel(activity, AnswerSetup.listServerModels(address, key)) { base, model ->
                        AnswerSetup.saveServer(activity, base, key, model)
                        onChanged()
                        ExpressiveDialogs.alert(
                            activity,
                            title = Texts.SERVER,
                            message = Texts.ready(model),
                            confirm = ExpressiveDialogs.Action(Texts.OK, onClick = onDone),
                        )
                    }
                }
                null
            },
        )
    }

    /** What the server answered: its models to pick from (one that reads images pre-picked), or why not. */
    private fun pickModel(
        activity: Activity,
        listed: AnswerSetup.ServerModels,
        current: String = "",
        onPicked: (base: String, model: String) -> Unit,
    ) {
        val problem = when (listed) {
            is AnswerSetup.ServerModels.Ok -> if (listed.ids.isEmpty()) Texts.NO_MODELS else null
            AnswerSetup.ServerModels.NeedsKey -> Texts.NEEDS_KEY
            AnswerSetup.ServerModels.Unreachable -> Texts.UNREACHABLE
            AnswerSetup.ServerModels.BadAddress -> Texts.ADDRESS_EMPTY
            is AnswerSetup.ServerModels.Failed -> Texts.SERVER_FAILED + " (" + listed.detail + ")"
        }
        if (problem != null || listed !is AnswerSetup.ServerModels.Ok) {
            ExpressiveDialogs.alert(activity, title = Texts.MODEL, message = problem, confirm = ExpressiveDialogs.Action(Texts.OK))
            return
        }
        val preferred = current.ifBlank { AnswerSetup.suggestModel(listed.ids).orEmpty() }
        ExpressiveDialogs.singleChoice(
            activity = activity,
            title = Texts.MODEL,
            items = listed.ids,
            initialIndex = listed.ids.indexOf(preferred).coerceAtLeast(0),
            confirm = Texts.USE,
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
            onChosen = { index -> onPicked(listed.base, listed.ids[index]) },
        )
    }

    private object Texts {
        const val TITLE = "Quem responde"
        const val MENU_HELP = "Escolha quem lê as fotos e responde às perguntas feitas nos óculos."
        const val GEMINI = "Gemini, com a sua chave do Google"
        const val SERVER = "Outro servidor compatível com OpenAI"
        const val PHONE = "Modelos neste celular"
        const val PHONE_READY = "Pronto. As perguntas vão para os modelos deste celular. Se ainda não baixou um, baixe em Modelos locais."
        const val GEMINI_HELP = "Crie uma chave em aistudio.google.com (Get API key) e cole aqui. A chave fica só neste celular, criptografada."
        const val KEY = "Chave da API"
        const val KEY_EMPTY = "Cole a chave"
        const val CHECK = "Verificar e salvar"
        const val BAD_KEY = "O Google recusou essa chave. Confira se ela foi copiada inteira."
        const val OFFLINE = "Sem internet. Conecte e tente de novo."
        const val GOOGLE_FAILED = "Não consegui falar com o Google agora."
        const val SERVER_HELP = "Por exemplo Ollama ou LM Studio num computador da casa. Digite o endereço, como 192.168.0.10:11434. Para perguntas com foto, o modelo precisa aceitar imagens."
        const val ADDRESS = "Endereço do servidor"
        const val ADDRESS_EMPTY = "Digite o endereço, por exemplo 192.168.0.10:11434"
        const val SERVER_KEY_TITLE = "Chave do servidor"
        const val SERVER_KEY_HELP = "Se o servidor pede uma chave, cole aqui. Se não pede, deixe em branco."
        const val NEEDS_KEY = "O servidor pediu uma chave, ou recusou a que foi digitada."
        const val UNREACHABLE = "Não encontrei o servidor. Confira o endereço e se o celular está na mesma rede."
        const val SERVER_FAILED = "O servidor respondeu, mas não mostrou os modelos."
        const val NO_MODELS = "O servidor não tem nenhum modelo instalado."
        const val FIND_MODELS = "Procurar modelos"
        const val MODEL = "Escolher o modelo"
        const val NEXT = "Continuar"
        const val USE = "Usar"
        const val TEST = "Testar a resposta"
        const val OK = "OK"
        const val CANCEL = "Cancelar"
        fun ready(model: String) = "Pronto. As perguntas agora vão para $model. Use Testar a resposta para conferir."
        fun testOk(text: String) = "Funcionou. A resposta foi: \"$text\""
        fun testProblem(detail: String) = "Não veio resposta. Motivo: $detail"
    }
}

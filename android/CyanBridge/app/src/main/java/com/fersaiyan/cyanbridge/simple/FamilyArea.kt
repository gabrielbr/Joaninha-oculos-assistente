package com.fersaiyan.cyanbridge.simple

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.lifecycleScope
import com.fersaiyan.cyanbridge.ai.questions.GlassesQuestions
import com.fersaiyan.cyanbridge.shared.prefs.AppPrefs
import com.fersaiyan.cyanbridge.shared.prefs.get
import com.fersaiyan.cyanbridge.shared.prefs.set
import com.fersaiyan.cyanbridge.simple.bills.BillReminders
import com.fersaiyan.cyanbridge.simple.bills.BillStore
import com.fersaiyan.cyanbridge.simple.medicines.MedicineReminders
import com.fersaiyan.cyanbridge.simple.medicines.MedicineStore
import com.fersaiyan.cyanbridge.ui.dialog.ExpressiveDialogs
import kotlinx.coroutines.launch

/**
 * The family (caregiver) area behind a PIN: the few settings she must never need, plus the way
 * into the full app. The PIN is created on first use.
 */
internal object FamilyArea {
    fun open(activity: Activity) {
        val saved = AppPrefs.Simple.caregiverPin[activity]
        if (saved.isEmpty()) {
            ExpressiveDialogs.textInput(
                activity = activity,
                title = Texts.PIN_CREATE_TITLE,
                message = Texts.PIN_CREATE_MESSAGE,
                confirmLabel = Texts.SAVE,
                keyboardType = KeyboardType.NumberPassword,
                dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
                onConfirm = { pin ->
                    if (pin.length < 4 || !pin.all(Char::isDigit)) return@textInput Texts.PIN_TOO_SHORT
                    AppPrefs.Simple.caregiverPin[activity] = pin
                    activity.window.decorView.post { menu(activity) }
                    null
                },
            )
        } else {
            ExpressiveDialogs.textInput(
                activity = activity,
                title = Texts.PIN_TITLE,
                confirmLabel = Texts.OPEN,
                keyboardType = KeyboardType.NumberPassword,
                dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
                onConfirm = { pin ->
                    if (pin != saved) return@textInput Texts.PIN_WRONG
                    activity.window.decorView.post { menu(activity) }
                    null
                },
                neutral = ExpressiveDialogs.Action(Texts.PIN_FORGOT) { activity.window.decorView.post { resetPin(activity) } },
            )
        }
    }

    /**
     * A forgotten PIN: the phone's own screen lock (fingerprint, pattern or code) proves it is the
     * family, then a new PIN is created. Her medicines, bills and settings stay as they are.
     */
    private fun resetPin(activity: Activity) {
        val keyguard = activity.getSystemService(android.app.KeyguardManager::class.java)
        val owner = activity as? ComponentActivity
        if (keyguard == null || owner == null || !keyguard.isDeviceSecure) {
            ExpressiveDialogs.alert(activity, title = Texts.PIN_FORGOT, message = Texts.PIN_NO_SCREEN_LOCK, confirm = ExpressiveDialogs.Action(Texts.OK))
            return
        }
        @Suppress("DEPRECATION")
        val confirm = keyguard.createConfirmDeviceCredentialIntent(Texts.PIN_FORGOT, Texts.PIN_RESET_WHY) ?: return
        var launcher: androidx.activity.result.ActivityResultLauncher<android.content.Intent>? = null
        launcher = owner.activityResultRegistry.register(
            "joaninha_pin_reset",
            androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            launcher?.unregister()
            if (result.resultCode == Activity.RESULT_OK) {
                AppPrefs.Simple.caregiverPin[activity] = ""
                activity.window.decorView.post { open(activity) }
            }
        }
        launcher.launch(confirm)
    }

    private fun menu(activity: Activity) {
        val ready = GeminiSetup.isConfigured(activity)
        val gemini = GeminiSetup.usesGemini(activity)
        val keyLabel = if (ready && gemini) Texts.GEMINI_KEY_CHANGE else Texts.GEMINI_KEY_SET
        val serverLabel = if (ready && !gemini) Texts.SERVER_CHANGE else Texts.SERVER_SET
        val entries = listOf(
            keyLabel to { geminiKey(activity) },
            serverLabel to { server(activity) },
            Texts.MODEL to { chooseModel(activity) },
            Texts.MEDICINES to { medicines(activity) },
            Texts.BILLS to { bills(activity) },
            Texts.VOICE_SPEED to { voiceSpeed(activity) },
            Texts.UPDATE to {
                (activity as? ComponentActivity)?.let { owner ->
                    com.fersaiyan.cyanbridge.update.SelfUpdateController.checkFromFamily(owner) { message ->
                        ExpressiveDialogs.alert(activity, title = Texts.UPDATE, message = message, confirm = ExpressiveDialogs.Action(Texts.OK))
                    }
                }
                Unit
            },
            Texts.FULL_APP to {
                SimpleModeSession.unlock()
                // Updates wait for the family: offer one now that the full app is open.
                (activity as? ComponentActivity)?.let { com.fersaiyan.cyanbridge.update.SelfUpdateController.checkOnLaunch(it) }
                Unit
            },
        )
        ExpressiveDialogs.list(
            activity = activity,
            title = Texts.MENU_TITLE,
            items = entries.map { it.first },
            onSelect = { index -> activity.window.decorView.post { entries[index].second() } },
            dismiss = ExpressiveDialogs.Action(Texts.CLOSE),
        )
    }

    /** What she saved from her prescriptions; the family can remove a wrong one. */
    private fun medicines(activity: Activity) {
        val list = MedicineStore.all(activity)
        if (list.isEmpty()) {
            ExpressiveDialogs.alert(activity, title = Texts.MEDICINES, message = Texts.NO_MEDICINES, confirm = ExpressiveDialogs.Action(Texts.OK))
            return
        }
        ExpressiveDialogs.list(
            activity = activity,
            title = Texts.MEDICINES,
            items = list.map { m ->
                listOfNotNull(m.name, m.strength).joinToString(" ") + " · " +
                    (m.times.joinToString(", ").ifEmpty { Texts.NO_TIMES }) + (m.dose?.let { "\n$it" } ?: "")
            },
            onSelect = { index ->
                val m = list[index]
                activity.window.decorView.post {
                    ExpressiveDialogs.alert(
                        activity = activity,
                        title = Texts.removeTitle(m.name),
                        message = Texts.REMOVE_MESSAGE,
                        dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
                        confirm = ExpressiveDialogs.Action(Texts.REMOVE) {
                            MedicineStore.remove(activity, m.id)
                            MedicineReminders.schedule(activity)
                        },
                    )
                }
            },
            dismiss = ExpressiveDialogs.Action(Texts.CLOSE),
        )
    }

    /** Bills she asked to be reminded of; the family can remove one (paid, or read wrong). */
    private fun bills(activity: Activity) {
        val list = BillStore.all(activity).sortedBy { it.due }
        if (list.isEmpty()) {
            ExpressiveDialogs.alert(activity, title = Texts.BILLS, message = Texts.NO_BILLS, confirm = ExpressiveDialogs.Action(Texts.OK))
            return
        }
        ExpressiveDialogs.list(
            activity = activity,
            title = Texts.BILLS,
            items = list.map { b ->
                b.payee + " · " + (b.amountCents?.let { "R$ %d,%02d".format(it / 100, it % 100) } ?: Texts.NO_AMOUNT) +
                    " · " + "%02d/%02d/%d".format(b.due.dayOfMonth, b.due.monthValue, b.due.year)
            },
            onSelect = { index ->
                val b = list[index]
                activity.window.decorView.post {
                    ExpressiveDialogs.alert(
                        activity = activity,
                        title = Texts.removeTitle(b.payee),
                        message = Texts.REMOVE_BILL_MESSAGE,
                        dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
                        confirm = ExpressiveDialogs.Action(Texts.REMOVE) {
                            BillStore.remove(activity, b.id)
                            BillReminders.schedule(activity)
                        },
                    )
                }
            },
            dismiss = ExpressiveDialogs.Action(Texts.CLOSE),
        )
    }

    /** The family's own Gemini API key; checked with Google before it is used. */
    private fun geminiKey(activity: Activity) {
        ExpressiveDialogs.textInput(
            activity = activity,
            title = Texts.GEMINI_KEY_SET,
            message = Texts.GEMINI_KEY_HELP,
            confirmLabel = Texts.SAVE,
            label = Texts.GEMINI_KEY_LABEL,
            keyboardType = KeyboardType.Password,
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
            onConfirm = { key ->
                if (key.isBlank()) return@textInput Texts.GEMINI_KEY_EMPTY
                val scope = (activity as? ComponentActivity)?.lifecycleScope ?: return@textInput null
                scope.launch {
                    val message = when (val result = GeminiSetup.saveKey(activity, key)) {
                        is GeminiSetup.Result.Ready -> Texts.geminiReady(result.model)
                        GeminiSetup.Result.BadKey -> Texts.GEMINI_BAD_KEY
                        GeminiSetup.Result.NoInternet -> Texts.GEMINI_OFFLINE
                        is GeminiSetup.Result.Failed -> Texts.GEMINI_FAILED + " (" + result.detail + ")"
                    }
                    ExpressiveDialogs.alert(activity, title = Texts.GEMINI_TITLE, message = message, confirm = ExpressiveDialogs.Action(Texts.OK))
                }
                null
            },
        )
    }

    /**
     * Another OpenAI-compatible server (a computer at home running Ollama, LM Studio…), for testing without paying
     * for Gemini: address, then an optional key, then one of the models the server lists.
     */
    private fun server(activity: Activity) {
        val current = GeminiSetup.currentServer(activity).takeUnless { GeminiSetup.usesGemini(activity) }.orEmpty()
        ExpressiveDialogs.textInput(
            activity = activity,
            title = Texts.SERVER_TITLE,
            message = Texts.SERVER_HELP,
            initialText = current,
            label = Texts.SERVER_ADDRESS,
            keyboardType = KeyboardType.Uri,
            confirmLabel = Texts.NEXT,
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
            onConfirm = { address ->
                if (GeminiSetup.serverCandidates(address).isEmpty()) return@textInput Texts.SERVER_ADDRESS_EMPTY
                activity.window.decorView.post { serverKey(activity, address.trim(), keepKey = current.isNotEmpty()) }
                null
            },
        )
    }

    private fun serverKey(activity: Activity, address: String, keepKey: Boolean) {
        ExpressiveDialogs.textInput(
            activity = activity,
            title = Texts.SERVER_KEY_TITLE,
            message = Texts.SERVER_KEY_HELP,
            initialText = if (keepKey) GeminiSetup.currentKey(activity) else "",
            label = Texts.GEMINI_KEY_LABEL,
            keyboardType = KeyboardType.Password,
            confirmLabel = Texts.FIND_MODELS,
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
            onConfirm = { key ->
                val scope = (activity as? ComponentActivity)?.lifecycleScope ?: return@textInput null
                scope.launch {
                    val listed = GeminiSetup.listServerModels(address, key)
                    pickModel(activity, listed) { base, model ->
                        GeminiSetup.saveServer(activity, base, key, model)
                        ExpressiveDialogs.alert(activity, title = Texts.SERVER_TITLE, message = Texts.serverReady(model), confirm = ExpressiveDialogs.Action(Texts.OK))
                    }
                }
                null
            },
        )
    }

    /** The models of the server in use now (Gemini or another); picking one switches to it. */
    private fun chooseModel(activity: Activity) {
        if (!GeminiSetup.isConfigured(activity)) {
            ExpressiveDialogs.alert(activity, title = Texts.MODEL, message = Texts.MODEL_NO_SERVER, confirm = ExpressiveDialogs.Action(Texts.OK))
            return
        }
        val scope = (activity as? ComponentActivity)?.lifecycleScope ?: return
        scope.launch {
            pickModel(activity, GeminiSetup.listCurrentModels(activity), current = GeminiSetup.currentModel(activity)) { _, model ->
                GeminiSetup.setModel(activity, model)
            }
        }
    }

    /** Shows what the server answered: its models to pick from, or why it could not list them. */
    private fun pickModel(
        activity: Activity,
        listed: GeminiSetup.ServerModels,
        current: String = "",
        onPicked: (base: String, model: String) -> Unit,
    ) {
        val problem = when (listed) {
            is GeminiSetup.ServerModels.Ok -> if (listed.ids.isEmpty()) Texts.SERVER_NO_MODELS else null
            GeminiSetup.ServerModels.NeedsKey -> Texts.SERVER_NEEDS_KEY
            GeminiSetup.ServerModels.Unreachable -> Texts.SERVER_UNREACHABLE
            GeminiSetup.ServerModels.BadAddress -> Texts.SERVER_ADDRESS_EMPTY
            is GeminiSetup.ServerModels.Failed -> Texts.SERVER_FAILED + " (" + listed.detail + ")"
        }
        if (problem != null || listed !is GeminiSetup.ServerModels.Ok) {
            ExpressiveDialogs.alert(activity, title = Texts.MODEL, message = problem, confirm = ExpressiveDialogs.Action(Texts.OK))
            return
        }
        ExpressiveDialogs.singleChoice(
            activity = activity,
            title = Texts.MODEL,
            items = listed.ids,
            initialIndex = listed.ids.indexOf(current.ifBlank { GeminiSetup.suggestModel(listed.ids).orEmpty() }).coerceAtLeast(0),
            confirm = Texts.USE,
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
            onChosen = { index -> onPicked(listed.base, listed.ids[index]) },
        )
    }

    /** Three speeds; picking one applies it and speaks a sample so the family hears it. */
    private fun voiceSpeed(activity: Activity) {
        val speaker = GlassesQuestions.get(activity).speaker
        val current = AppPrefs.Simple.speechRate[activity]
        val initial = SPEEDS.indices.minBy { kotlin.math.abs(SPEEDS[it].second - current) }
        ExpressiveDialogs.singleChoice(
            activity = activity,
            title = Texts.VOICE_SPEED,
            items = SPEEDS.map { it.first },
            initialIndex = initial,
            confirm = Texts.SAVE,
            dismiss = ExpressiveDialogs.Action(Texts.CANCEL),
            onChosen = { index ->
                speaker.setSpeechRate(SPEEDS[index].second)
                speaker.speak(SimpleTexts.VOICE_SAMPLE, languageTag = SimpleTexts.LANGUAGE, utteranceId = null)
            },
        )
    }

    private val SPEEDS = listOf(
        "Bem devagar" to 0.7f,
        "Devagar (recomendado)" to 0.85f,
        "Normal" to 1.0f,
    )

    private object Texts {
        const val MENU_TITLE = "Área da família"
        const val GEMINI_TITLE = "Gemini"
        const val GEMINI_KEY_SET = "Configurar a chave do Gemini"
        const val GEMINI_KEY_CHANGE = "Trocar a chave do Gemini"
        const val GEMINI_KEY_LABEL = "Chave da API"
        const val GEMINI_KEY_HELP =
            "Crie uma chave em aistudio.google.com (Get API key), num projeto com faturamento ativo, e cole aqui. " +
                "A chave fica guardada só neste celular, criptografada."
        const val GEMINI_KEY_EMPTY = "Cole a chave"
        const val GEMINI_BAD_KEY = "O Google recusou essa chave. Confira se ela foi copiada inteira."
        const val GEMINI_OFFLINE = "Sem internet. Conecte e tente de novo."
        const val GEMINI_FAILED = "Não consegui falar com o Google agora."
        const val MODEL = "Escolher o modelo"
        const val MODEL_NO_SERVER = "Primeiro configure a chave do Gemini ou outro servidor."
        const val SERVER_SET = "Usar outro servidor"
        const val SERVER_CHANGE = "Trocar o servidor"
        const val SERVER_TITLE = "Outro servidor"
        const val SERVER_HELP =
            "Qualquer servidor compatível com a API da OpenAI, como Ollama ou LM Studio num computador da casa. " +
                "Digite o endereço, por exemplo 192.168.0.10:11434. Para ler fotos, o modelo precisa aceitar imagens."
        const val SERVER_ADDRESS = "Endereço do servidor"
        const val SERVER_ADDRESS_EMPTY = "Digite o endereço, por exemplo 192.168.0.10:11434"
        const val SERVER_KEY_TITLE = "Chave do servidor"
        const val SERVER_KEY_HELP = "Se o servidor pede uma chave, cole aqui. Se não pede, deixe em branco."
        const val SERVER_NEEDS_KEY = "O servidor pediu uma chave, ou recusou a que foi digitada."
        const val SERVER_UNREACHABLE = "Não encontrei o servidor. Confira o endereço e se o celular está na mesma rede."
        const val SERVER_FAILED = "O servidor respondeu, mas não mostrou os modelos."
        const val SERVER_NO_MODELS = "O servidor não tem nenhum modelo instalado."
        const val FIND_MODELS = "Procurar modelos"
        const val NEXT = "Continuar"
        const val USE = "Usar"
        fun serverReady(model: String) = "Pronto. As perguntas agora vão para $model, no outro servidor."
        const val OK = "OK"
        fun geminiReady(model: String) = "Pronto. As perguntas agora vão para o Gemini ($model)."
        const val VOICE_SPEED = "Velocidade da voz"
        const val MEDICINES = "Remédios salvos"
        const val NO_MEDICINES = "Nenhum remédio salvo ainda. Ela salva os remédios em Meus remédios, Ler uma receita."
        const val NO_TIMES = "sem lembrete"
        const val BILLS = "Contas salvas"
        const val NO_BILLS = "Nenhuma conta salva. Ela salva em Contas, Ler uma conta, quando pede um lembrete."
        const val NO_AMOUNT = "sem valor"
        const val REMOVE_BILL_MESSAGE = "A conta sai da lista dela e os lembretes dela param."
        const val REMOVE = "Apagar"
        const val REMOVE_MESSAGE = "O remédio sai da lista dela e os lembretes dele param."
        fun removeTitle(name: String) = "Apagar $name?"
        const val UPDATE = "Atualizar a Joaninha"
        const val FULL_APP = "Abrir o app completo"
        const val CLOSE = "Fechar"
        const val PIN_CREATE_TITLE = "Criar PIN da família"
        const val PIN_CREATE_MESSAGE = "Escolha um PIN de 4 números ou mais. Ele abre a área da família."
        const val PIN_TITLE = "PIN da família"
        const val PIN_TOO_SHORT = "Use 4 números ou mais"
        const val PIN_WRONG = "PIN errado"
        const val PIN_FORGOT = "Esqueci o PIN"
        const val PIN_RESET_WHY = "Confirme o bloqueio de tela do telefone para criar um PIN novo."
        const val PIN_NO_SCREEN_LOCK = "Este telefone não tem bloqueio de tela, então não dá para confirmar quem é. Ative o bloqueio de tela nas configurações do telefone e tente de novo."
        const val SAVE = "Salvar"
        const val OPEN = "Abrir"
        const val CANCEL = "Cancelar"
    }
}

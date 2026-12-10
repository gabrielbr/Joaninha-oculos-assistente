package com.fersaiyan.cyanbridge.shared.assistant

/**
 * Portuguese for the fixed English lines the assistant speaks (errors and short cues written as
 * constants upstream). Applied by the speaker just before text-to-speech, so a Portuguese app never
 * says English through the glasses. Answers from a model are left alone.
 */
object SpokenPhrases {
    private val PT = mapOf(
        SpokenQuestionFlow.NOT_HEARD to "Não ouvi a pergunta. Tente de novo, falando depois do sinal.",
        VisionReplyPolicy.ANALYSIS_FAILED to "Não consegui ver a foto. Tente de novo.",
        VisionReplyPolicy.EMPTY_REPLY to "Não veio resposta sobre a foto. Tente de novo daqui a pouco.",
        VisionReplyPolicy.NO_ANSWER to "Não consegui responder sobre a foto. Tente de novo.",
        "I couldn't process that voice question. Please try again." to "Não consegui responder. Tente de novo.",
        "Okay. I'll check what you see." to "Certo. Vou olhar o que você está vendo.",
        "Sorry, what should I do on the phone?" to "Desculpe, o que devo fazer no celular?",
        "Enable Local Agent phone control in CyanBridge settings first." to "Primeiro ligue o controle do celular nos Ajustes da Joaninha.",
        "Unlock your phone before I control it." to "Desbloqueie o celular primeiro.",
        "Complete Tasker and AutoInput setup in CyanBridge Plugins first." to "Primeiro termine a configuração do Tasker em Plugins.",
        "Okay. I'll do that." to "Certo. Vou fazer isso.",
        "I couldn't start phone control." to "Não consegui controlar o celular.",
        "I couldn't search the web: there's no internet connection." to "Não consegui pesquisar: o celular está sem internet.",
        "Connect to HeyCyan over Bluetooth first." to "Primeiro conecte os óculos pelo Bluetooth.",
        "No response received. Denied." to "Não ouvi resposta. Recusado.",
        "The microphone is busy; please ask again" to "O microfone está ocupado. Pergunte de novo.",
        "The microphone is busy; try again" to "O microfone está ocupado. Pergunte de novo.",
        "Android blocked the microphone while Joaninha was in the background. Open Joaninha and ask again." to
            "O Android bloqueou o microfone com a Joaninha fechada. Abra a Joaninha e pergunte de novo.",
    )

    /** Shown and spoken when a question comes in but nobody was chosen to answer it. */
    const val NO_ANSWER_SOURCE_PT =
        "Ainda não escolheram quem responde. Abra a Joaninha no celular e toque em Escolher quem responde."
    const val NO_ANSWER_SOURCE_EN =
        "Nobody is set up to answer yet. Open Joaninha on the phone and tap Choose who answers."

    /** [text] in the app's language when it is one of the fixed lines; otherwise unchanged. */
    fun localize(text: String, languageTag: String?): String {
        val lang = languageTag?.substringBefore('-')?.substringBefore('_')?.lowercase()
        if (lang != "pt") return text
        PT[text.trim()]?.let { return it }
        if (text.startsWith(SpokenQuestionFlow.MODEL_ERROR_PREFIX)) {
            return "O modelo do celular deu erro. Em Ajustes, toque em Quem responde para escolher outro."
        }
        return text
    }

    fun noAnswerSource(languageTag: String?): String =
        if (languageTag?.lowercase()?.startsWith("pt") == true) NO_ANSWER_SOURCE_PT else NO_ANSWER_SOURCE_EN
}

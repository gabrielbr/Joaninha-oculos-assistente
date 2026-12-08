package com.fersaiyan.cyanbridge.simple.setup

/** Copy for the family setup. Voice rules: brand/01 Brand/voice.md (checked by SimpleTextsTest). */
internal object SetupTexts {
    fun stepOf(n: Int, total: Int) = "Passo $n de $total"
    const val BACK = "Voltar"
    const val CONTINUE = "Continuar"
    const val LATER = "Fazer depois"
    const val CANCEL = "Cancelar"
    const val READY = "Pronto."
    const val ALLOW = "Permitir"
    const val ALLOWED = "Permitido."

    const val WELCOME_TITLE = "Vamos preparar a Joaninha"
    const val WELCOME_BODY = "São 8 passos curtos, uns 10 minutos. Você faz quase tudo sozinho. No passo 7, ela precisa estar perto para gravar a voz."
    const val START = "Começar"

    const val GLASSES_TITLE = "Conectar os óculos"
    const val GLASSES_BODY = "Ligue os óculos e deixe perto do telefone. Toque em Procurar os óculos e escolha os óculos dela na lista."
    const val FIND_GLASSES = "Procurar os óculos"
    const val FIND_AGAIN = "Procurar de novo"
    const val BLUETOOTH = "Óculos"
    const val BLUETOOTH_WHY = "O telefone pede permissão para achar e conectar os óculos."

    const val VOICE_TITLE = "Velocidade da voz"
    const val VOICE_BODY = "Escolha a velocidade e ouça um exemplo. A voz sai pelos óculos quando estão conectados. Se sair pelo telefone, confira os óculos e o volume."
    const val HEAR_AGAIN = "Ouvir de novo"
    val SPEEDS = listOf(
        "Bem devagar" to 0.7f,
        "Devagar (recomendado)" to 0.85f,
        "Normal" to 1.0f,
    )

    const val PERMISSIONS_TITLE = "Lembretes e avisos"
    const val PERMISSIONS_BODY = "Para ela falar com a Joaninha e ouvir os lembretes na hora certa, o telefone precisa permitir estas coisas."
    const val MICROPHONE = "Microfone"
    const val MICROPHONE_WHY = "Para ela fazer perguntas falando."
    const val NOTIFICATIONS = "Notificações"
    const val NOTIFICATIONS_WHY = "Para os lembretes de remédios e contas aparecerem."
    const val ALARMS = "Alarmes e lembretes"
    const val ALARMS_WHY = "Para os lembretes tocarem na hora certa."
    const val BATTERY = "Bateria"
    const val BATTERY_WHY = "Para o Android não fechar a Joaninha quando o telefone descansa."

    const val KEY_TITLE = "Quem responde"
    const val KEY_BODY = "A Joaninha usa o Gemini da família para ler remédios, receitas e contas. Crie uma chave em aistudio.google.com, em Get API key, num projeto com faturamento ativo, e cole aqui. A chave fica só neste telefone, criptografada."
    const val KEY_LABEL = "Cole a chave aqui"
    const val KEY_CHANGE_LABEL = "Nova chave, se quiser trocar"
    const val CHECK_KEY = "Verificar e salvar"
    const val KEY_CHECKING = "Verificando com o Google…"
    const val KEY_BAD = "O Google recusou essa chave. Confira se ela foi copiada inteira."
    const val KEY_OFFLINE = "Sem internet. Conecte e tente de novo."
    const val KEY_FAILED = "Não consegui falar com o Google agora. Tente de novo daqui a pouco."
    const val KEY_READY_LABEL = "Chave salva"
    const val KEY_READY_WHY = "Remédios e Contas já podem usar o Gemini."
    fun keyReady(model: String) = "Pronto. A chave funciona com o $model."
    const val AI_GEMINI = "Gemini, do Google"
    const val AI_SERVER = "Outro servidor, para testes"
    const val SERVER_BODY = "Qualquer servidor compatível com a API da OpenAI, como Ollama ou LM Studio num computador da casa. Para ler remédios e contas, ele precisa aceitar fotos."
    const val SERVER_ADDRESS_LABEL = "Endereço, por exemplo 192.168.0.10:11434"
    const val SERVER_KEY_LABEL = "Chave, só se o servidor pedir"
    const val FIND_ON_SERVER = "Procurar no servidor"
    const val SERVER_CHECKING = "Procurando no servidor…"
    const val SERVER_PICK = "Escolha qual usar"
    const val USE_THIS = "Usar este"
    const val SERVER_NEEDS_KEY = "O servidor pediu uma chave, ou recusou a que foi digitada."
    const val SERVER_UNREACHABLE = "Não encontrei o servidor. Confira o endereço e se o telefone está na mesma rede."
    const val SERVER_BAD_ADDRESS = "Digite o endereço do servidor, por exemplo 192.168.0.10:11434."
    const val SERVER_FAILED = "O servidor respondeu, mas não mostrou a lista. Confira o endereço."
    const val SERVER_EMPTY = "O servidor ainda não tem nada instalado para responder."
    const val SERVER_READY_LABEL = "Servidor salvo"
    fun serverReady(name: String) = "As perguntas vão para $name."

    const val PIN_TITLE = "PIN da família"
    const val PIN_BODY = "O PIN abre a área da família, com os ajustes. Ela não vai precisar dele. Use 4 números ou mais."
    const val PIN_LABEL = "PIN"
    const val SAVE_PIN = "Salvar o PIN"
    const val CHANGE_PIN = "Trocar o PIN"
    const val PIN_TOO_SHORT = "Use 4 números ou mais."
    const val PIN_READY = "PIN criado"
    const val PIN_READY_WHY = "Toque em Família, no fim da tela dela, para abrir os ajustes."

    const val HER_VOICE = "A voz dela"
    const val HER_VOICE_BODY = "Peça para ela dizer três frases curtas, perto do telefone. Assim a Joaninha responde só a ela."
    const val HER_VOICE_PRIVACY = "A gravação da voz fica só neste telefone. Dá para apagar depois em Família."
    const val HER_VOICE_DONE = "Pronto. A voz dela está gravada."
    const val HER_VOICE_PENDING = "Salvo. A Joaninha começa a reconhecer a voz dela quando o recurso de voz for instalado."
    const val VOICE_ALLOW_MIC = "Permitir o microfone"
    const val VOICE_AGREE_RECORD = "Concordar e gravar"
    const val VOICE_RECORD = "Gravar a frase"
    const val VOICE_STOP = "Parar de gravar"
    const val VOICE_CHECKING = "Conferindo a frase"
    const val VOICE_SKIP = "Pular por agora"
    const val VOICE_NO_SPEECH = "Não ouvi nada. Tente de novo, mais perto do telefone."
    const val VOICE_TOO_SHORT = "Ficou curta. Diga a frase inteira."
    const val VOICE_CLIPPED = "Ficou alto demais. Afaste um pouco o telefone."
    const val VOICE_INCONSISTENT = "Essa soou diferente. Diga de novo, num lugar quieto."
    const val VOICE_DIDNT_RECORD = "Não consegui gravar agora. Tente de novo."
    /** What she will really ask, so her voice is learnt the way she speaks to the glasses. */
    val VOICE_PHRASES = listOf(
        "Joaninha, o que tem aqui na minha frente?",
        "Que remédio é este que eu estou segurando?",
        "Leia para mim o que está escrito nesta conta.",
    )
    fun phraseOf(n: Int, total: Int) = "Frase $n de $total"
    const val VOICE_READY = "Pronto. A Joaninha vai responder só à voz dela."
    const val HAND_OVER_TITLE = "Pronto para entregar"
    const val HAND_OVER_BODY = "Confira a lista. O que faltar, dá para arrumar depois em Família. Ao entregar, a Joaninha se apresenta para ela."
    const val HAND_OVER = "Entregar para ela"
    const val MISSING_GLASSES = "Falta permitir que o telefone ache os óculos. Sem isso, eles não conectam."
    const val MISSING_REMINDERS = "Falta alguma permissão. Os lembretes podem não tocar na hora."
    const val MISSING_KEY = "Sem isso, Remédios e Contas vão pedir ajuda da família."
    const val MISSING_PIN = "Sem PIN, ele é criado na primeira vez que alguém abrir Família."
    const val MISSING_VOICE = "Opcional. Com a voz gravada, a Joaninha responde só a ela."

    const val GREETING = "Oi. Eu sou a Joaninha, sua ajuda nos óculos. Toque no botão vermelho, O que tem aqui, e eu te conto o que estou vendo."
}

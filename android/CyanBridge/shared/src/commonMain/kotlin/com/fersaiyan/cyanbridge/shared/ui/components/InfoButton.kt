package com.fersaiyan.cyanbridge.shared.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * An "i" next to an option that is not obvious: tapping it explains, in plain words, what the option
 * does and when to use it. 48 dp target; the dialog closes with "Entendi".
 */
@Composable
fun InfoButton(title: String, text: String, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    IconButton(
        onClick = { open = true },
        modifier = modifier.size(48.dp).testTag("info_$title"),
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = "O que é $title?",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                    Text(text, style = MaterialTheme.typography.bodyLarge)
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Entendi") } },
        )
    }
}

/** The explanations behind the "i" buttons. Portuguese, like the rest of Joaninha's own text. */
object InfoTexts {
    const val ANSWER_SOURCE =
        "Os óculos ouvem a pergunta e tiram a foto. Quem pensa na resposta é uma inteligência artificial (IA), " +
            "e aqui você escolhe qual.\n\n" +
            "• Gemini, com a sua chave: a IA do Google. É a melhor escolha para a maioria. Você cria uma chave " +
            "gratuita em aistudio.google.com e cola aqui. Responde rápido, com e sem foto. Precisa de internet.\n\n" +
            "• Outro servidor: uma IA rodando num computador seu, como Ollama ou LM Studio. Para quem já tem um.\n\n" +
            "• Modelos neste celular: a IA roda no próprio celular, sem internet. É mais lenta, ocupa vários GB " +
            "e erra mais.\n\n" +
            "Testar a resposta faz uma pergunta curta e mostra o que voltou, ou o motivo do erro."

    const val ASK =
        "• Por voz: toque, espere o sinal nos óculos e faça a pergunta. A resposta sai no som dos óculos.\n\n" +
            "• Com foto: os óculos tiram uma foto e a IA responde sobre o que você está vendo. Por exemplo: " +
            "\"o que está escrito aqui?\" ou \"que planta é esta?\".\n\n" +
            "As duas usam quem você escolheu em Ajustes, Quem responde."

    const val GEMINI_LIVE =
        "Uma conversa contínua com o Gemini, como uma ligação: você fala quando quiser, ele responde na hora " +
            "e pode olhar pela câmera dos óculos.\n\n" +
            "Diferente de Por voz e Com foto, ela não usa a sua chave nem Quem responde. Ela passa pelo servidor " +
            "do CyanBridge, o projeto em que a Joaninha se baseia, que cria uma conta anônima para este celular. " +
            "O uso gratuito tem limite por dia, e a voz e as imagens passam por esse servidor e pelo Google.\n\n" +
            "Gasta mais bateria e internet. Para perguntas rápidas, Por voz e Com foto bastam."

    const val CONNECTION =
        "• Procurar óculos: procura óculos por perto para conectar pela primeira vez, ou para trocar de óculos. " +
            "Deixe os óculos ligados e perto do celular.\n\n" +
            "• Reconectar: volta a falar com os óculos que já foram conectados antes, quando a conexão caiu.\n\n" +
            "• Desconectar: solta os óculos deste celular até você reconectar."

    const val ADVANCED_AI =
        "Opções para quem gosta de mexer: por onde a pergunta passa (Tasker, o modelo do celular), a " +
            "pergunta que acompanha as fotos e os modelos locais.\n\n" +
            "Se Quem responde já funciona, não precisa mexer aqui."

    const val MEMORY =
        "A Joaninha pode guardar, num cofre criptografado neste celular, o que aprende nas suas conversas, " +
            "para usar nas próximas respostas.\n\n" +
            "• Bloquear o cofre: ninguém usa nem lê o que está guardado até você desbloquear.\n" +
            "• Senha do cofre: opcional, pedida para desbloquear.\n" +
            "• Redefinir: apaga tudo o que foi guardado.\n" +
            "• Excluir captura OCR passiva: apaga o texto que foi lido automaticamente de telas e fotos."

    const val TRANSCRIPTS =
        "Transcrição é o texto do que foi falado nas perguntas e gravações.\n\n" +
            "• Armazenar transcrições: guarda esse texto neste celular.\n" +
            "• Ocultar nomes: esconde nomes de pessoas no texto guardado.\n" +
            "• Incluir transcrição completa nas exportações: a cópia de segurança leva o texto inteiro."

    const val DATA =
        "Fazer uma cópia de segurança de tudo o que a Joaninha guardou neste celular, trazer de volta uma cópia, " +
            "importar conversas do ChatGPT ou do Claude, ou apagar tudo."

    const val ACCESSIBILITY =
        "Letras grandes e telas simples: letras 30% maiores e só o essencial em cada tela. As opções " +
            "avançadas somem até você desligar."

    const val SUPPORT =
        "Respostas para as dúvidas mais comuns e um jeito de mandar um relatório de problema, com os registros " +
            "do app, para quem cuida da Joaninha."

    const val UPDATES =
        "A Joaninha procura versões novas sozinha quando você abre o app. Este botão procura agora. A versão " +
            "nova é baixada do GitHub do projeto e conferida antes de instalar."
}

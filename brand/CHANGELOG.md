# Changelog

## Unreleased
- App v0.1.27: **less on every screen, one clear next step.**
  - Setup, step 1: one button, **Procurar óculos**. It asks for Bluetooth itself, then looks for the glasses. The long Bluetooth text is gone. Step 3 no longer shows the GitHub link.
  - Four tabs: Óculos, Conversas, Mídia, Ajustes. **Plugins** moved to Ajustes → Mostrar opções avançadas.
  - Óculos: no "Status dos óculos" label. Recording from the phone (Foto, Vídeo, Áudio, Quantos arquivos), the live camera and Desconectar moved under "Mostrar controles avançados". "O que cada botão dos óculos faz?" now sits right under Por voz and Com foto.
  - Ajustes shows only the everyday choices: Quem responde, **Letras grandes**, Continuar conversa, Aparência, Idioma, Atualizações and Suporte. Everything else is behind **Mostrar opções avançadas**. One "i" instead of seven.
  - Mídia is called "Fotos e vídeos" and has no back arrow. Conversas is called "Conversas" and lost the palette icon (Aparência is in Ajustes).
- App v0.1.26: **built on CyanBridge 2.6.1**, the newest version of the app Joaninha comes from.
  - New from CyanBridge:
    - Óculos → Câmera has **"O que este botão faz?"**, a guide to the glasses' buttons.
    - Ajustes has **Continuar conversa**: after an answer, a beep and 5 seconds to ask again without "Hey Cyan".
    - "Responder só à minha voz" also works with the translator, captions and Gemini ao vivo.
    - Remind Me notifications come through, even with the phone on silent mode.
    - On-phone AI is faster and runs on 4 GB phones.
    - Fixes for the glasses' sync, the hotspot and pairing.
  - Kept as Joaninha:
    - Setup still asks who answers (Gemini, your server, or later).
    - "Letras grandes e telas simples" stays as it was.
  - Left out on purpose:
    - CyanBridge's **10 free answers a day in the cloud** are off. They would send her questions and photos to CyanBridge's server, through an anonymous account, without the family choosing it. Without someone set to answer, the glasses still say nobody answers yet.
    - CyanBridge's new accessible mode for blind users is not offered: its setup question replaced ours, and it would take over the "Letras grandes" switch.
- App v0.1.25: **actions in the order you use them, and the same spacing everywhere.**
  - Óculos, glasses off: **Procurar óculos** comes first, then "Escolher quem responde". Before, the app asked you to choose who answers before the glasses were even found.
  - Óculos, glasses on: Perguntar and the camera come first. **Desconectar** moved down, just above the advanced controls, so it is no longer the first button you see.
  - While nobody answers questions yet, **Por voz** is a calm button. The only strong button is "Escolher quem responde", the thing to do first.
  - Perguntar, Câmera, the live camera and Conexão are now cards of the same shape, so the screen reads as a list of groups.
  - Margins and gaps use one scale (4, 8, 12, 16, 24, 32 dp): 16 dp around every screen and between cards, on Óculos, Ajustes, Conversas, Plugins, setup and the other screens. Odd values such as 10, 14, 18, 20 and 28 dp are gone.
- App v0.1.24: **a polish pass over every screen.**
  - Óculos: the advanced-controls arrow is no longer red when open, so Por voz stays the only red button. Its label lines up with the rest of the screen. The expert choices now say "Joaninha / Tasker" (no more "Pro"), and the automation button says what it does: "Automação com Gemini ou ChatGPT pelo Tasker".
  - Plugins: the big pink "Descubra automações" banner is gone. With no community plugins, the screen says so instead of showing three empty headings.
  - Mídia: the empty screen has a short title and a line saying what to do, like Conversas. The folder line is a quiet caption, not a box that looked like a search field.
  - Ajustes:
    - the Gemini ao vivo switch, its "i" and its help sit on one line;
    - "Testar a resposta" is now "Testar", so it no longer wraps with bigger text;
    - "Excluir captura OCR passiva" is now "Apagar o texto lido da tela";
    - the source-code answer explains that Joaninha is made from CyanBridge.
  - Aparência: the red accent is called "Joaninha (vermelho)" instead of "Ciano", and the preview text no longer mentions "telas Material 3 migradas".
- App v0.1.23: **Gemini ao vivo is off until the family turns it on, and Óculos says how to ask from the glasses.**
  - Gemini ao vivo is hidden by default: no button on Óculos, no "say Iniciar Live" tip, no Live choice in the no-model box. A question that asks for Live gets the spoken answer "A conversa ao vivo está desligada. A família pode ligar em Ajustes."
  - To turn it on: Ajustes → IA: opções avançadas → **Gemini ao vivo**, with an "i" that explains it uses CyanBridge's server and not your key.
  - Under Perguntar, a hint: "Sem pegar o celular: aperte uma vez o botão dos óculos. Eles tiram uma foto e você pergunta." It goes away after the first question asked from the glasses' button.
  - The advanced AI text no longer promises "Gemini Live grátis" or Pro.
- App v0.1.22: **"i" buttons that explain, and a way to look for updates.**
  - Ajustes has an **Atualizações** card showing the installed version, with **Procurar**. It says when you already have the newest version, or offers the update right there. Before, the app only checked when it opened.
  - A small "i" next to Quem responde, Atualizações, each folded section of Ajustes, and Conexão, Perguntar and Gemini ao vivo on Óculos. Tapping it explains the option in plain Portuguese, with an **Entendi** button.
  - What "i" says about Gemini ao vivo: it is a continuous voice conversation that can see through the glasses. It does **not** use your Gemini key or Quem responde. It goes through the server of CyanBridge (the project Joaninha is built on), which makes an anonymous account for the phone, has a daily free limit, and passes voice and images to that server and to Google.
- App v0.1.21: **small words, one red.**
  - Óculos: the red button is now **Procurar óculos** (was "Examinar").
  - Ajustes: the screen title says Ajustes, like its tab (was "Configurações").
  - "Mostrar controles avançados" is dark ink instead of red, so each screen keeps one red action.
- App v0.1.20: **the last English labels on the main screens, and no more Pro talk.**
  - Plugins: upstream's yellow notice about prize money tied to "Pro users" is gone, and the Tasker section is in Portuguese.
  - Óculos: the live camera preview is "Ver a câmera ao vivo".
  - Suporte: "Preciso de uma assinatura?" now answers that Joaninha is free and where answers come from.
  - Every string on the shared screens now has a Portuguese version (the glasses-customization card is upstream's paid service and can't be reached, so it stays as is).
- App v0.1.19: **finding the glasses, in Portuguese.**
  - Every box and short message while pairing the glasses is now in Portuguese and says Joaninha: "Verificando os óculos…", "Estes óculos não parecem…", "A Joaninha não reconhece estes óculos", "Conectar mesmo assim", the Bluetooth permission reminder, and the MYVU and Meta Ray-Ban notes (shorter, without protocol jargon).
- App v0.1.18: **Modelos locais in Portuguese.**
  - The Modelos locais screen (reached from Quem responde) is translated: Modelo em uso, Desempenho, Como o assistente responde, Modelos recomendados, Opções avançadas, and its buttons and dialogs.
  - Its "Remote model server" form is gone: it was a second way to set what Quem responde → Outro servidor sets, and it showed a saved Gemini key in plain view.
- App v0.1.17: **Portuguese everywhere you look or listen, and no more Pro.**
  - Tapping **Por voz** or **Com foto** before anyone answers now says "Ninguém responde às perguntas ainda" with **Escolher quem responde**, which opens the same choice as Ajustes. Before, an English box sent you to Local Models or to "View Pro plans". Every message in that box is now in Portuguese.
  - The phone's status bar during a question says "Joaninha: respondendo" and what is happening ("Ouvindo a sua pergunta", "Tirando a foto pelos óculos") instead of "CyanBridge AI question".
  - The notification "Answers on this phone need Pro" is now "Ninguém responde às perguntas ainda", and it opens Joaninha instead of a Pro page.
  - Gemini ao vivo's notification is in Portuguese and says Joaninha.
  - A busy or blocked microphone is said in Portuguese through the glasses.
  - The English "What brought you to CyanBridge?" question no longer appears: Joaninha shares no usage data, so the answer went nowhere.
  - Audit: [audits/2026-12-10-v0.1.17-portuguese.md](audits/2026-12-10-v0.1.17-portuguese.md).
- App v0.1.16: **setup asks who answers.**
  - First-run setup is three steps instead of five: connect the glasses, **Quem responde às suas perguntas?**, and **Pronto**.
  - The second step offers **Gemini, com a sua chave**, **Outro servidor** or **Decidir depois**. Gemini and Outro servidor open the same boxes as Ajustes, Quem responde; setup moves on once it works. Before, this step downloaded a phone model nobody had asked for.
  - Gone from setup: the step that pitched plugins and the Pro features, and the voice-profile recording (it stays in Ajustes; without it every voice is answered).
  - The last step says what to do next ("Coloque os óculos e pergunte algo") instead of "explore os recursos".
  - Audit: [audits/2026-12-10-v0.1.16-setup.md](audits/2026-12-10-v0.1.16-setup.md).
- App v0.1.15: **Óculos, connected, says what you can do.**
  - The "Assistente de IA" block is now **Perguntar**, with a red **Por voz** (microphone) and **Com foto** (camera). Before: "Testar voz" and a cut-off "Testar descrição de imagem".
  - Routing choices ("Assistente do telefone / Local / Pro / Tasker"), the wake-word action, the Gemini Live photo delay and the automation setup only show with **Mostrar controles avançados**, and never in large-text mode. Choosing Quem responde already sets the routing.
  - Plainer labels: "Câmera dos óculos" (was Controles de mídia), "Quantos arquivos" (Quantidade), "Saber quando estão no rosto" (Detecção de uso), "Conversar ao vivo com o Gemini", "Trazer fotos e vídeos para o celular" (Sincronizar dados por Wi-Fi), which is no longer red.
  - The welcome screen shows the ladybug instead of upstream's cyan parrot, with glasses and microphone icons, and says what Joaninha does ("Pergunte pelos óculos. Ouça a resposta.") instead of CyanBridge's "Uma ponte inteligente", and the battery step says why it matters in one line.
  - Empty Conversas and Mídia now say what to do: questions from the glasses show up in Conversas; photos arrive with **Trazer fotos e vídeos para o celular**.
- App v0.1.14: **no more silent questions.**
  - Óculos shows a yellow card, **Ninguém responde às perguntas ainda**, until someone is chosen to answer (Gemini, a server of yours, or the phone's models picked on purpose). Its button opens Ajustes, where Quem responde is first.
  - A question asked through the glasses while a server is half set up now gets a spoken reason ("Ainda não escolheram quem responde…") instead of silence.
  - Fixed English lines the glasses spoke (didn't hear you, couldn't read the photo, phone control) now come out in Portuguese. The local-model lines point to Quem responde, and the one about "Joaninha Pro" is gone.
  - Ajustes: dangerous actions (clear data, reset memory) have a red outline and safe ones are dark ink. Before, both were the same red. An open section's arrow is brown, not red. "Provedor de IA" is now "IA: opções avançadas", so it no longer reads like a second Quem responde.
  - Audit: [audits/2026-12-10-v0.1.14-silent-questions.md](audits/2026-12-10-v0.1.14-silent-questions.md).
- App v0.1.13: **a fresh start on the original app.** The app is rebuilt on upstream CyanBridge 2.6.0, keeping only the Joaninha brand (name, colours, icon, splash), self-update, analytics off and the release workflow. Her simplified home, Meus remédios, Contas and the family setup flow are gone. The old app is kept at the release tag `v0.1.12+13`. Why and what changed: [docs/rebuild.md](docs/rebuild.md), audit [audits/2026-12-09-v0.1.13-original-ui.md](audits/2026-12-09-v0.1.13-original-ui.md).
  - **Quem responde** is the first card in Ajustes. It says who answers the questions: Gemini with your key, another OpenAI-compatible server, or models on the phone. When none is ready it says so, with one red **Escolher quem responde** button. **Testar a resposta** asks a short question and shows the real reply or the error, so "the answer never came" can be seen and fixed.
  - Gemini answers no longer come back empty: its thinking no longer uses up the reply's length.
  - No Pro subscription card, and no Pro choice in the provider list.
  - **Óculos:** no moving drawing; no "Classe: Unknown"; the connection card shows **Examinar** and **Reconectar** while the glasses are away, and only a quiet **Desconectar** once they are connected. Section titles are no longer red, and a selected option is brown instead of red: red is kept for the main action.
  - **Letras grandes e telas simples** (Ajustes, Acessibilidade). It is asked once at the first run, to everyone. When on: type 30% larger on top of the phone's own size, no Plugins tab, no advanced controls on Óculos, and Ajustes keeps only Quem responde, Aparência, Idioma, Acessibilidade and Suporte.
  - Copy: English leftovers translated (image question, import buttons, Tasker), "Testar foto" instead of a cut-off label, and the FAQ answer about local models points to the right place. The setup headers say JOANINHA.
- App v0.1.12: **another AI server, for testing without paying for Gemini.**
  - Setup step 5 is now **Quem responde**. Choose "Gemini, do Google" (as before) or "Outro servidor, para testes".
  - For another server, type its address (for example a computer at home running Ollama or LM Studio, `192.168.0.10:11434`) and a key only if it asks for one. **Procurar no servidor** lists what the server can answer with; one that reads photos is already picked. **Usar este** saves it.
  - In Família: **Usar outro servidor** does the same. **Escolher o modelo** now lists the models of the server in use, Gemini included, instead of asking you to type a name.
  - Remédios and Contas need a model that reads photos. Gemini stays the recommended choice for her.
- App v0.1.11: **the rest of the review**.
  - After an answer, a calm **Ouvir de novo** button stays on her home for 3 minutes. It repeats the answer without a new photo.
  - When Joaninha can't remind her of a bill (no due date, no payee, or already due), it now says why and asks her to have the family check. Before, it went quiet.
  - **Esqueci o PIN** in the family PIN dialog: the phone's screen lock confirms, then a new PIN is created. Nothing of hers is lost.
  - Polish:
    - the yellow status card is a deeper amber in dark mode;
    - on the unfolded Fold her buttons are rounded squares instead of circles;
    - the same icon keeps the same shape everywhere;
    - in setup, "Voltar" is no longer red and no longer shows twice on the last step, and the header no longer jumps between steps;
    - the full app's section cards have a thin outline.
  - Joaninha is now "a Joaninha" (feminine) in every Portuguese text, as she calls herself.
- App v0.1.10: **easier moments for her**, from the review of her flows.
  - When a medicine or bill reminder is waiting, her home shows it in large letters, with a red **Já tomei** (or **Já paguei**), **Ouvir de novo** and **Agora não**. Before, the only "Já tomei" was a small button in the notification.
  - While Joaninha reads an answer or talks her through a prescription, a **Parar** button sits under the dots. She hears "Tudo bem, parei." and her buttons come back.
  - Reading a prescription, each medicine starts with "Remédio 2 de 4", also shown on screen.
  - After each photo from the glasses she hears "Foto tirada. Já pode abaixar."
  - Meus remédios and Contas show their name at the top and say it when she opens them.
  - Setup step 7 (her voice) now looks like the other steps, with the three phrases she will really say.
- App v0.1.9: **a calmer full app behind Família.** It now uses the Joaninha colours and name throughout, and it is less cluttered:
  - no Pro or paid features, and no power-user settings (AI provider, memory privacy, transcripts, debug logs);
  - on the glasses screen, no moving drawing at the top, one red button at most, and the assistant controls folded into one row;
  - the bottom bar keeps Óculos, Mídia and Configurações; Conversas and Plugins open from Configurações;
  - her voice profile is now under Configurações → Acessibilidade.

  Settings already saved stay as they were, and her questions still go to Gemini.
- App v0.1.8: **Preparar o Joaninha**, a new first-time setup that replaces the old CyanBridge welcome screens. A family member goes through 8 short steps in Portuguese, in the Joaninha colours:
  1. a welcome screen;
  2. the glasses;
  3. the voice speed, with a sample;
  4. the permissions reminders need;
  5. the Gemini key, checked with Google;
  6. the family PIN;
  7. her voice, so Joaninha answers only to her;
  8. a hand-over screen listing anything still missing.

  On hand-over, Joaninha greets her by voice.
- App v0.1.7: **Contas**. She holds a boleto or a Pix code up to the glasses and hears:
  - who it is for, how much, and when it is due;
  - anything that looks different;
  - a reminder to have the family check before paying.

  She can ask to be reminded the day before and on the due date. Joaninha never pays anything. The family can see and delete saved bills in Família → Contas salvas.
- App v0.1.6: **Meus remédios**. She can:
  - ask "Que remédio é este?" with a box;
  - read her prescription and confirm each medicine and its times by voice;
  - hear her list;
  - get spoken reminders that repeat until "Já tomei".

  The list stays encrypted on the phone. The family can review and delete medicines in Família → Remédios salvos.
- App v0.1.5 keeps the full app out of her way. While her home is locked:
  - No full-app screen opens over it. That covers setup prompts, notifications, links, the battery guide and the TalkBack welcome.
  - No update or firmware pop-up appears.
  - No English toast messages show.
  - Setup problems become one spoken line: "Isso ainda não está pronto. Peça para alguém da família arrumar."

  The family updates the app from Família, "Atualizar o Joaninha".
- App v0.1.4 wears the brand. It has cream and red colours (ink in dark mode), a calm home screen with one red main button, a yellow status card only when something is off, and four dots while Joaninha listens, thinks or speaks. It also has a new ladybug app icon, and a splash where the spots land one by one.
- Logo chosen: a round ladybug seen from above, with four spots, in ladybug red and ink on cream. The logo kit is in `01 Brand/logo/`.
- Voice guide approved (`01 Brand/voice.md`). The app (v0.1.3) now speaks this way: no tech words, no pet names, no medical or payment advice, and when it can't read something it says so and gives one fix.
- Project started from the Gabriel Product Boilerplate.

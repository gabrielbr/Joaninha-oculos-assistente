# What still needs testing on the phone

## v0.1.27
- [ ] Fresh install, setup step 1: tap **Procurar óculos**. It asks for Bluetooth, then opens the search. With Bluetooth already allowed, it opens the search at once.
- [ ] Four tabs at the bottom. Ajustes → Mostrar opções avançadas → **Plugins** opens the plugins screen.
- [ ] Óculos with the glasses on: Perguntar, Fotos e vídeos (only "Trazer fotos e vídeos para o celular") and the advanced switch. Foto, Vídeo and Desconectar appear after "Mostrar controles avançados".
- [ ] "O que cada botão dos óculos faz?" under Por voz opens the button guide.
- [ ] Ajustes: Letras grandes is the second row; "Mostrar opções avançadas" shows IA, Privacidade, Transcrições, Dados, Controles dos óculos and Plugins. With Letras grandes on, the switch is not there.
- [ ] Mídia: no back arrow; system back still leaves. Conversas: no palette icon.

## v0.1.26
- [ ] Óculos → Câmera → **O que este botão faz?**: the guide opens and matches your glasses. Does it say what one press does?
- [ ] Ajustes → **Continuar conversa** on: after an answer, a beep, then ask again without "Hey Cyan".
- [ ] With nobody set to answer, a question from the glasses still says nobody answers yet (no cloud answer, no "teste grátis" offer).
- [ ] Letras grandes on: the app looks as before (four tabs, big text), not a new simplified layout.
- [ ] Setup on a fresh install: same steps as before (Óculos, Quem responde, Pronto).

## v0.1.25
- [ ] Óculos with the glasses off: Procurar óculos is the first button under the status.
- [ ] Óculos with the glasses on: Perguntar is right under the status; Desconectar is near the bottom.
- [ ] Before choosing who answers: Por voz is a sand button, "Escolher quem responde" is the dark one.
- [ ] Scroll Óculos, Ajustes, Conversas and Plugins: the edges line up and the gaps between cards look the same. On the Z Fold open, too.

## v0.1.24
- [ ] Óculos → Mostrar controles avançados → open: the arrow is dark brown, not red.
- [ ] Plugins with no internet: "Nenhum plugin da comunidade apareceu ainda…" instead of empty headings.
- [ ] Mídia with no photos: a title and one line of help; the folder line reads "Pasta no celular: …".
- [ ] Ajustes at the phone's largest font size: "Trocar" and "Testar" fit on one line.

## v0.1.23
- [ ] Óculos: no Gemini ao vivo button. Ajustes → IA: opções avançadas → turn on **Gemini ao vivo** → back on Óculos the button is there.
- [ ] With it off, ask the glasses "vamos conversar ao vivo": she says the live chat is off.
- [ ] The hint under Perguntar: press the glasses' button **once**. Does it take a photo and ask what you want to know? Afterwards the hint is gone. If one press does something else on your glasses, tell me which press does it.

## v0.1.22
- [ ] Ajustes → Atualizações → **Procurar**: on the newest version it says "A Joaninha está atualizada"; with Wi-Fi off it says to check the internet.
- [ ] Tap each "i" (Quem responde, Atualizações, the Ajustes sections, Óculos → Conexão, Perguntar, Gemini ao vivo): the text opens, reads well in large type, and **Entendi** closes it.
- [ ] TalkBack reads each "i" as "O que é …?".

## v0.1.19
- [ ] Óculos → Procurar óculos, tap your glasses: "Verificando os óculos…" and "Conectando como HeyCyan." in Portuguese.

## v0.1.18
- [ ] Ajustes → Quem responde → Modelos neste celular, then open Modelos locais: everything in Portuguese, no "Remote model server".

## v0.1.17
- [ ] With nobody chosen, tap **Por voz**: the box is in Portuguese and **Escolher quem responde** opens the choice.
- [ ] During a question, pull down the status bar: "Joaninha: respondendo".
- [ ] A fresh install does not ask "What brought you to CyanBridge?".

## v0.1.16
- [ ] **Fresh install (or clear app data):** setup shows 3 steps. On step 2 pick Gemini, paste the key, see "Pronto", tap OK: you land on the last step. Then Óculos has no yellow card.
- [ ] On step 2 pick **Decidir depois**: Óculos shows the yellow card.
- [ ] A wrong key on step 2 keeps you on the step with the reason.

## v0.1.15
- [ ] **Perguntar:** with the glasses connected, tap **Por voz** and ask something; then **Com foto**. Both answer through the glasses.
- [ ] Open **Mostrar controles avançados**: the routing chips and the wake-word choice are there.

## v0.1.14
- [ ] **Fresh state:** with nobody chosen, Óculos shows the yellow card; its button opens Ajustes; after choosing and coming back, the card is gone.
- [ ] **Half-set-up server:** choose "Outro servidor" and cancel halfway, then ask through the glasses: do they say "Ainda não escolheram quem responde…" in Portuguese?
- [ ] **Spoken errors in Portuguese:** ask nothing after the signal and listen for "Não ouvi a pergunta…".

## v0.1.13 (rebuild): do these first
The items further down test the v0.1.12 app, which was removed. Keep them for history.
- [ ] **First run:** "Prefere letras grandes?" shows once. Answer Sim, then check the type is larger, Plugins is gone, and Ajustes is short. Turn it off in Ajustes, Acessibilidade.
- [ ] **Quem responde:** choose Gemini with the key, then **Testar a resposta**: does "Tudo certo" come back? Repeat with a server on the home Wi-Fi (Ollama or LM Studio) and its model list.
- [ ] **A real question through the glasses** after the test passes: voice and photo. If no answer comes, note what Testar a resposta says.
- [ ] **Óculos:** disconnected shows Procurar óculos and Reconectar; connected shows only Desconectar.
- [ ] **Self-update** from v0.1.12 to v0.1.13: the app updates and opens without crashing (old settings remain on the phone but are not used).

Nothing below has been tried on a real phone yet. Each item came from an audit: screenshots and unit tests can't check it. Do them on her Samsung A15 with the HeyCyan glasses unless the item says otherwise, then tick the box, note what happened, and link a fix if one is needed.

_Last updated: v0.1.13+14._

## Before she uses it
- [ ] **Setup end to end** (v0.1.8 and v0.1.10): all 8 steps in order.
  - Refuse Bluetooth once, enter a wrong Gemini key once, and try a PIN that is too short.
  - Step 7: record her three phrases. Note whether "Pular por agora" and "Voltar" behave.
- [ ] **Hand-over greeting:** after "Entregar para ela", does she hear "Oi. Eu sou a Joaninha…" through the glasses?
- [ ] **Do Not Disturb** (v0.1.6): with the phone on silent, does a medicine reminder still sound and speak? If not, allow Joaninha in Do Not Disturb and write the steps in setup.

## Her home
- [ ] **Light and dark** (v0.1.4): the home, the splash and the four dots in motion. Check the yellow "Sem internet" card in dark mode.
- [ ] **On the Z Fold:** the home on the cover screen and the inner screen (2 × 2 grid), and what happens when the phone is unfolded mid-question.
- [ ] **Status changes are spoken:** glasses off and on, Wi-Fi off and on, and the battery falling under 20%.
- [ ] **"Falar com o Gemini"** (v0.1.9 flow review, item 8): when Google's assistant closes, where does she land? Joaninha, the launcher, or somewhere else?

## Questions and answers
- [ ] **"O que tem aqui?"** Time from the tap to the first word. Is the wait with no Parar (until the answer starts) acceptable for her?
- [ ] **Parar while an answer is read** (v0.1.10): does the speech stop at once, and do her buttons come back?
- [ ] **Parar during a sim/não question** (v0.1.10, F2): does the microphone stop at once, or keep listening until its 8–10 s window ends? If it keeps listening, the recogniser must be cancelled too.
- [ ] **Photo cue** (v0.1.10): is "Foto tirada. Já pode abaixar." heard before the reading starts, and does it come at the right moment?

## New in v0.1.11
- [ ] **Ouvir de novo:**
  - After "O que tem aqui?", does the button appear and repeat the same answer?
  - Is it gone after 3 minutes?
- [ ] **A bill with no visible due date:** does she hear why there is no reminder?
- [ ] **Esqueci o PIN:**
  - The phone's fingerprint or code opens a "create PIN" dialog, and her medicines and bills are still there afterwards.
  - On a phone without a screen lock, the message asks to turn one on.
- [ ] **Dark mode:** the amber status card no longer glares.

## New in v0.1.12
- [ ] **Another server in setup:** on the home Wi-Fi, type the computer's address (Ollama: port 11434). Does Procurar no servidor list its models, with one that reads photos picked?
- [ ] **A wrong address**, and the phone on mobile data: is "Não encontrei o servidor" shown?
- [ ] **With a local model that reads photos:** "O que tem aqui?", a prescription and a boleto. Are the answers good enough for testing, and how long do they take?
- [ ] **Família → Escolher o modelo:** the list shows the server's models, and picking one is used on the next question.
- [ ] **Back to Gemini:** Família → Configurar a chave do Gemini switches every question back.

## Meus remédios
- [ ] **Ler uma receita with 3 or 4 medicines:**
  - Does she hear "Remédio 2 de 4" and see it under the dots?
  - How long does the whole conversation take?
  - Where does she get lost?
- [ ] **Saying the times:** "oito da manhã", "às 20h", "de 8 em 8 horas". Which are understood?
- [ ] **Que remédio é este** with a real box, in normal kitchen light.

## Reminders
- [ ] **The reminder card** (v0.1.10):
  - When the alarm sounds, does she find the card with "Já tomei" on her home?
  - After tapping it, does the notification go away and the repeating stop?
- [ ] **Agora não:** does the card return at the next repeat, 10 minutes later?
- [ ] **After a restart:** do the alarms still ring after the phone restarts, and after an app update?
- [ ] **A bill reminder:** do 9:00 the day before and on the due day both show the card with "Já paguei"?

## Contas
- [ ] **A real boleto on paper:** payee, amount and date read correctly. Are the odd signs, if any, said calmly?
- [ ] **A Pix code on another phone's screen** (v0.1.7): can the glasses photograph it?

## The family's side
- [ ] **Família → PIN → full app:** the glasses screen connected and disconnected, with the Assistente de IA row folded (v0.1.9).
- [ ] **Configurações → Acessibilidade → her voice:** re-record a phrase there (step 7 no longer lets you redo one, v0.1.10 F3).
- [ ] **The relock:** after 10 minutes away, the family area locks again.

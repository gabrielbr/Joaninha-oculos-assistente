# Flow · First-time setup (Preparar o Joaninha)

**Actor:** a family member, holding her phone, with her nearby for the last step.
**Job story:** When I install Joaninha on her phone, I want to set up everything she needs in one sitting, so I can hand the phone over and know it works.
**Success:**
- glasses paired;
- voice heard through the glasses;
- the permissions reminders need are granted;
- the Gemini key works;
- the PIN is set;
- the phone is handed over on her home screen with a spoken greeting.

**Context:** done once, at home, unhurried, maybe 10 minutes. The family member can see; she can't. Decisions made by Gabriel (2026-12-08): the family sets up, then hands over; the Joaninha brand, in Portuguese; these steps.

```mermaid
flowchart TD
  entry([First launch from the launcher<br/>setup not done]) --> w[1 Boas-vindas]
  w --> g[2 Óculos<br/>Bluetooth asked here]
  g -- Procurar os óculos --> scan[Scanner] -- connected --> g
  g --> v[3 Voz<br/>speed + sample]
  v --> p[4 Lembretes e avisos<br/>microphone, notifications, alarms, battery]
  p --> k[5 Quem responde<br/>Gemini key, or another server]
  k -- key checked / server listed --> k
  k --> pin[6 PIN da família]
  pin --> me[7 A voz dela<br/>3 phrases, she repeats]
  me --> h[8 Entregar<br/>summary of anything missing]
  h -- Entregar para ela --> home([Her home + spoken greeting])
  g -. Depois .-> v
  k -. Depois .-> pin
  me -. Depois .-> h
```

| # | Step | Main action (red) | Other | States |
|---|---|---|---|---|
| 1 | Boas-vindas: what it is, ~10 min, she'll be needed at step 7 | Começar | — | — |
| 2 | Óculos | Procurar os óculos (asks for Bluetooth first) | Continuar | Bluetooth refused: say why it is needed, button opens the app's settings |
| 3 | Voz: three speeds, plays a sample | Ouvir um exemplo | Continuar | No glasses audio: sample plays on the phone; text says to check the glasses volume |
| 4 | Lembretes e avisos: a row per permission, each with why | Continuar | Permitir (per row) | Each row shows "Pronto" when granted; refreshed when coming back from Settings |
| 5 | Quem responde (since v0.1.12): two radio rows, Gemini or "Outro servidor, para testes". Gemini: paste field. Other server: address, optional key, then the list the server offers, one that reads photos already picked | Verificar e salvar (Gemini) · Procurar no servidor, then Usar este (server) · Continuar once saved | Fazer depois | Gemini: checking, ready (model named), bad key, offline. Server: searching, needs a key, not found (same network?), bad address, empty list, saved ("As perguntas vão para …"). Input is kept on error |
| 6 | PIN da família: 4+ digits | Salvar o PIN | — | Too short: inline message. Already set: "PIN já criado", Continuar |
| 7 | A voz dela: since v0.1.10 in the same frame as the other steps. Three phrases she will really say ("Joaninha, o que tem aqui na minha frente?"…), a done row per phrase, results in words | Permitir o microfone / Concordar e gravar / Gravar a frase / Parar de gravar / Continuar | Pular por agora | Listening, conferindo, too short, too loud, sounded different, didn't record, done |
| 8 | Entregar: what's ready and what's missing, in plain words | Entregar para ela | Voltar | Missing key: "Remédios e Contas vão pedir a família" |

**Rules applied**
- Permissions are asked in context, with the reason: Bluetooth at step 2; microphone, notifications, alarms and battery at step 4, because reminders depend on them.
- Every step but 8 can be left for later. The hand-over screen lists what is still missing, so nothing is silently skipped.
- Back works on every step; the system back gesture goes one step back.
- Nothing is asked twice. Values already set (key, PIN, speed) show as done.
- The hardest step, the key, sits in the middle, not last. The end is a calm hand-over with her greeting (peak-end rule).
- If setup is left halfway, it starts again at step 1 next time, with finished steps already showing "Pronto".

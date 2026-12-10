# Roadmap

Ideas and planned work. When something ships, move it into the docs.

## Shipped
- v0.1.6 · Meus remédios: see [meus-remedios.md](meus-remedios.md).
- v0.1.7 · Contas: see [contas.md](contas.md).
- v0.1.8 · First-time setup: see [flows/setup.md](flows/setup.md).
- v0.1.9 · The full app behind Família, decluttered: see [family-app.md](family-app.md).
- v0.1.10 · Her flows, from the v0.1.9 flow review: reminder card on her home, Parar, "Remédio 2 de 4", the photo cue, step 7 in the setup frame, titles on Meus remédios and Contas. See [flows/her-flows.md](flows/her-flows.md).
- v0.1.12 · Another OpenAI-compatible server (Ollama, LM Studio…) in setup step 5 and in Família, with the server's model list to pick from. See [ai-server.md](ai-server.md).
- v0.1.27 · Full UX flow audit: one action in setup step 1, four tabs, Óculos and Ajustes cut to the everyday choices with the rest behind one switch. See [../audits/2026-12-10-v0.1.27-ux-flow-audit.md](../audits/2026-12-10-v0.1.27-ux-flow-audit.md).
- v0.1.26 · Merged upstream CyanBridge 2.6.1 (button guide, Continuar conversa, faster local AI); free cloud and the accessible mode left off.
- v0.1.25 · Action order (connect → choose who answers → ask; Desconectar lower) and one spacing scale (`JoaninhaSpace`).
- v0.1.24 · Polish pass: one red per screen on Óculos, Plugins and Mídia empty states, plain labels.
- v0.1.23 · Gemini ao vivo off by default (switch in Ajustes → IA); one-tap glasses hint under Perguntar.
- v0.1.22 · Atualizações → Procurar in Ajustes; "i" explanations on Ajustes sections and on Óculos (Conexão, Perguntar, Gemini ao vivo).
- v0.1.21 · Procurar óculos, Ajustes title, advanced toggle in ink.
- v0.1.20 · Last English labels on the main screens; Pro prize notice and Pro FAQ answer removed.
- v0.1.19 · Pairing dialogs in Portuguese.
- v0.1.18 · Modelos locais in Portuguese, without the duplicate server form.
- v0.1.17 · Portuguese in every dialog, notification and spoken error around a question; no Pro page or install survey.
- v0.1.16 · Setup asks Quem responde and is three steps: no starter-model download, plugin pitch or voice recording on first run.
- v0.1.15 · Óculos says what you can do: **Perguntar** (Por voz, Com foto), expert routing behind advanced controls, plainer camera labels, and empty Conversas and Mídia say what to do.
- v0.1.14 · No silent questions: a yellow card on Óculos until someone answers, a spoken reason when a server is half set up, Portuguese for every fixed spoken line, clearer dangerous buttons. See [rebuild.md](rebuild.md).
- v0.1.13 · Rebuilt on upstream 2.6.0: Quem responde with a real test, a calmer Óculos, and Letras grandes e telas simples. Her simplified app (v0.1.4 to v0.1.12) was removed. See [rebuild.md](rebuild.md).
- v0.1.11 · Ouvir de novo after an answer, a reason when a bill gets no reminder, PIN reset with the phone's screen lock, and the polish list from the v0.1.9 UI review. Phone tests still to do: [phone-tests.md](phone-tests.md).

## Next
- Bring back what she used most, one at a time and only after a test on the phone: reading a medicine box or a bill could become prompts on top of "O que tem aqui?" rather than separate screens.
- A usability session with her (v0.1.9 flow review, item 9): "O que tem aqui?" on a household object, a real boleto, and answering a medicine reminder. Watch, don't help.
- Parar for "O que tem aqui?" while it is still thinking: today Parar shows only while the answer is read, because a photo question already sent cannot be called back.
- Meus remédios follow-ups: an optional family check of a scanned prescription (declined for v0.1.6, see decision 0003); letting her say "Já tomei" aloud instead of tapping (the same for "Já paguei").

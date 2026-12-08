# Quem responde: Gemini or another server

Since v0.1.12 the family chooses where her questions go: Google Gemini with the family's own key (recommended), or any other server that speaks the OpenAI API. The second option is for testing without paying for Gemini.

## Where
- **Setup, step 5 "Quem responde".** Two radio rows. Gemini shows the key field, as before. "Outro servidor, para testes" shows the address, an optional key, and **Procurar no servidor**.
- **Família.** "Configurar a chave do Gemini", "Usar outro servidor" (address, then key, then the list) and "Escolher o modelo" (the list of the server in use, Gemini included).

## How the address is read
The family can type `192.168.0.10:11434`, `http://pc.local:1234/v1` or a full `…/v1/models` URL. Joaninha adds `http://` when missing and tries `<address>/v1/models`, then `<address>/models`. The address that answered is saved. Plain HTTP is allowed (the app already permits cleartext for the glasses).

## Which one is picked
The list comes from the server's `GET /models`. A model whose name suggests it reads images (vl, vision, llava, gemma3, pixtral, minicpm-v, moondream…) is picked first; the family can choose another. Medicines, bills and "O que tem aqui?" send photos, so a text-only model cannot read them.

## What does not change
- Everything goes through the same remote-server path as Gemini; nothing else is turned on.
- The key, when there is one, is stored encrypted on the phone, like the Gemini key.
- When the phone has no Portuguese speech recogniser, short spoken answers are transcribed by the server in use. Another server may not accept audio; then that transcription returns nothing, as when no answer was heard. Not tested on a phone yet.

## Results the family can see
| Case | Text |
|---|---|
| Server not reached | Não encontrei o servidor. Confira o endereço e se o telefone está na mesma rede. |
| Server wants a key | O servidor pediu uma chave, ou recusou a que foi digitada. |
| Answer without a list | O servidor respondeu, mas não mostrou a lista. Confira o endereço. |
| Empty list | O servidor ainda não tem nada instalado para responder. |
| Saved | As perguntas vão para *name*. |

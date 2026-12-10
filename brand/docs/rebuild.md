# The v0.1.13 rebuild

_Shipped in v0.1.13. Audit: [../audits/2026-12-09-v0.1.13-original-ui.md](../audits/2026-12-09-v0.1.13-original-ui.md)._

## Why
Tested on the phone, v0.1.12 felt broken: questions got no answer, and the screens were confusing. Rather than patch the simplified app further, the app starts again from upstream CyanBridge 2.6.0 (commit `38195394`), the version this project forked.

## What was kept
- The brand: name, colours (`theme/JoaninhaColors.kt`), icon, splash, notification icon, and everything in `brand/`.
- Plumbing: self-update from GitHub releases, analytics off, the release and signing-check workflows.
- The Gemini fix: Gemini's thinking no longer uses up `max_tokens` (`shared/ai/OpenAiCompatible.kt`).
- The OpenAI-compatible server option, moved from the old setup into Ajustes (`ai/setup/AnswerSetup.kt`, `AnswerSetupDialogs.kt`).

## What was removed
Her simplified home, Meus remédios, Contas, the PIN-protected Família area and the 8-step family setup. Their docs (meus-remedios.md, contas.md, family-app.md, flows/) describe v0.1.12 and earlier; the code is at the tag `v0.1.12+13`.

## Who it is for now
An adult who uses the glasses, with an option for low vision: **Letras grandes e telas simples**.

## Quem responde (Ajustes)
The first card in Ajustes. It shows who answers and whether that is ready.
- **Escolher quem responde** (red, when nothing is ready) or **Trocar**: Gemini with your Google key, another OpenAI-compatible server (address, optional key, then a model from the server's list; one that reads photos is pre-picked), or models on the phone.
- **Testar a resposta** sends "Responda apenas: Tudo certo." and shows the reply or the error.
- **Escolher o modelo** appears when a server or Gemini is in use.
- Models on the phone count as not ready until one is downloaded (Plugins, Local Agent).

## Letras grandes e telas simples
State: `shared/ui/theme/LargeTextMode.kt`, stored with the existing vision-assistance choice (on the device only, never synced).
- Asked once at the first run to everyone (`VisionAssistancePreferences.shouldOfferLargeText`). With a screen reader on, "Sim" is pre-selected. iOS keeps the screen-reader-only offer.
- When on, the theme multiplies the phone's font scale by 1.3, the bottom bar hides Plugins, Óculos hides the advanced controls, and Ajustes shows only Quem responde, Aparência, Idioma, Acessibilidade and Suporte.
- Turn it off in Ajustes, Acessibilidade.

## Óculos
- No ASCII drawing in the status card.
- The class chip only when the glasses report a class.
- Connection: **Procurar óculos** (red; "Examinar" before v0.1.21) and **Reconectar** while disconnected; a neutral **Desconectar** when connected.
- Section titles in ink, not red; selected options in the brown secondary colour.

## v0.1.14: no silent questions
- `AnswerSetup.needsChoice` is true when a server is half set up, or when the phone's models are only the default (never picked in Quem responde). Óculos then shows the yellow card (`GlassesDashboardUiState.answerSetupNeeded`, refreshed on resume).
- Picking "Modelos neste celular" stores `joaninha_answer_setup/phone_models_chosen`, so the card stops asking.
- With a half-set-up server, every question entry point (buttons, wake word, photo button) speaks `SpokenPhrases.noAnswerSource` and stops.
- `SpokenPhrases.localize` turns the fixed English lines into Portuguese inside the speaker, just before speech. Model answers are untouched.

## v0.1.15: Perguntar
- `GlassesAssistantControls` shows only the two ways to ask (Por voz, red; Com foto) and Gemini Live when available. The mode chips, wake-word routing, Live photo delay and automation setup need `advancedExpanded` and large text off.
- The sync button is neutral, so the connected screen has one red action.

## v0.1.16: setup asks who answers
- `OnboardingFeatureDestination` has three steps: glasses (0), answer source (1), done (2). The starter-model download, the optional-features step and the voice-enrollment step are gone from first run.
- Step 1 calls `AnswerSetupDialogs.geminiKey` or `.server` with an `onDone` that runs when the person closes the "Pronto" message, so setup only moves on once an answer source works. On failure they stay on the step.
- The voice profile is still in Ajustes (`VoiceEnrollmentDestination.intent`).

## v0.1.17: Portuguese everywhere
- `AssistantSetupDestination.PRO_SUBSCRIPTION` is replaced by `ANSWER_SETUP`, which opens `AnswerSetupDialogs.open`. Nobody chosen, an unsupported phone or a lapsed Pro route all lead there; download progress and failures still open Modelos locais.
- `ProOfferNotice` keeps its name but opens `MainActivity` with Portuguese text.
- `SpokenPhrases` covers the microphone-busy and background-blocked lines.
- The acquisition survey only shows when analytics sharing is on (off by default).

## v0.1.18: Modelos locais
- `LocalModelsConfigureScreen` strings are Portuguese literals, like the rest of the Joaninha-specific UI. The remote-server card is removed from the screen (state and actions stay, unused), because `AnswerSetup` writes the same `RemoteOpenAiPrefs`.

## v0.1.19: pairing in Portuguese
- `DeviceBindDestination` dialogs and toasts are Portuguese literals. The scan screen (`DeviceBindScreen`) already used translated resources.

## v0.1.20: last labels
- Missing `values-pt-rBR` entries added (`strings_extra`, new `strings_plugin_ecosystems`, `device_bind_pair_meta`). Not translated: `strings_glasses_customization` (only on the Pro screen, which no longer has an entry point in normal use) and the Mentra/MemoMind app strings (other glasses brands).
- `CommunityPluginsScreen` no longer shows `plugins_future_notice`.

## Explanations and updates (v0.1.22)
- **Atualizações** in Ajustes shows the version and has **Procurar**, which checks GitHub at once (the same check that runs on launch) and says the result: newer version offered, already up to date, or no internet.
- **"i" buttons** (`InfoButton`, texts in `InfoTexts`) open a short plain-Portuguese explanation. They sit on Quem responde, Atualizações, the folded Ajustes sections, and on Óculos next to Conexão, Perguntar and Gemini ao vivo. They are never on the red action.
- **Gemini ao vivo is not ours.** It gets a token from upstream's CyanBridge relay (anonymous account, daily free limit), not from the Gemini key in Quem responde. Its "i" says so.

## Gemini ao vivo off by default; glasses hint (v0.1.23)
- `AppPrefs.Main.geminiLiveEnabled` (false). `GeminiLiveGate` is checked by:
  - the Óculos button and its image-delay control;
  - the voice tip and the no-model dialog's Live choice;
  - `GeminiLiveQuestions.startNow` and `launch`: the decision model's [live] route speaks `GeminiLiveGate.OFF_LINE` instead;
  - `shouldUseForQuestions`.
- `AppPrefs.Main.glassesButtonUsed` turns true at the first hardware AI-photo press (`ImageQuestionCapture`). Until then, Óculos shows the one-tap hint under Perguntar.
- The owner chose "one click", because the glasses' photo press already starts a whole question: it takes the photo, then asks what you want to know.


## Action order and spacing (v0.1.25)
- `GlassesDashboardScreen` order: status → Conexão (only while disconnected) → answer setup → transfer → plugin shortcut → Perguntar → Câmera → live preview → Conexão (only while connected, with Desconectar) → advanced controls.
- `DashboardSection` is the one card container on Óculos (surfaceVariant, extraLarge shape, 16 dp padding, 8 dp between rows).
- Por voz is Neutral while `answerSetupNeeded`, so the setup button is the only strong action.
- `ui/theme/JoaninhaSpace.kt` holds the spacing scale from the design system (4, 8, 12, 16, 24, 32), plus `screen` (16 dp around, 24 at the bottom), `screenWithFab` (96 at the bottom), `gap` (16) and `card` (16). Off-scale paddings in shared UI were snapped to the nearest step (5→4, 6→8, 10→12, 14/18/20→16, 22/28→24). `/pro/` and `/ascii/` are untouched.

## Upstream CyanBridge 2.6.1 (v0.1.26)
- Merged `upstream/main` (47611819, versionCode 43) into ours. 40 files conflicted. Rules used:
  - String files: Joaninha wording wins, upstream's new strings are added.
  - Setup (`OnboardingFeatureDestination`, `WelcomeDestination`): ours, because the Joaninha setup asks Quem responde instead of choosing a model. `VisionAssistanceScreen` (deleted upstream) is kept for the large-text question.
  - Screens: upstream's structure plus our spacing scale; Ajustes keeps our order and gains `FollowUpsCard`; Óculos gains the controls guide inside the camera card.
- **Free cloud off.** `FreeCloudRoute.active` and `loadDeferred` return false (`JOANINHA_FREE_CLOUD_OFF`). The weak-phone screen and its Settings line are not shown, because they offer free cloud. Turning it on later is one constant, plus a family-facing switch like Gemini ao vivo.
- **Accessible mode decoupled.** Upstream's `AccessibleMode.isOn` read the same stored flag as `LargeTextMode`. It now needs a usage purpose too (blind or low vision), which only upstream's setup question sets, and Joaninha doesn't ask it.
- Upstream's onboarding moved its texts to shared resources and deleted the app ones. Our setup still reads `R.string.onboarding_*`, so those strings (including the four button labels) are kept in app resources.
- New visible pt strings say "Joaninha" instead of CyanBridge (firmware offer, plugin voices, Remind Me, notifications). Strings for the accessible mode and for free cloud are unreachable and left as upstream wrote them.
- Upstream's build downloads its patched LiteRT-LM AAR from their GitHub release (sha256-checked).

## Flow audit (v0.1.27)
- `CyanBridgeBottomBar`: Plugins is always hidden (four tabs). The route still exists; Ajustes → opções avançadas opens it with `AppDestination.PLUGINS`.
- `GlassesDashboardScreen`: `expertCamera = advancedExpanded && !LargeTextMode.enabled` gates the phone-side capture rows and the live preview. The connected Conexão card (Desconectar) needs `advancedExpanded` too. The controls guide is a `TextButton` in `GlassesAssistantControls`.
- `SettingsScreen`: everyday rows first, then a `showMore` toggle (hidden in large text) for media sync, IA, Privacidade, Transcrições, Dados, Controles dos óculos and Plugins. The Acessibilidade section is now a plain `AccessibilityContent` card. Only Quem responde keeps an `info`.
- Setup step 1: the Bluetooth `PermissionCard` is replaced by `FindGlassesButton`, which calls the permission request when Bluetooth is missing (the destination opens the scanner once granted). `showOpenSourceContribution` is false. The details strings for steps 1 and 3 are blank, so no details card is drawn.
- `SyncedMediaGalleryScreen` has no navigation icon. `ChatListScreen` and `NotesChatsScreen` (chats tab) have no appearance icon.

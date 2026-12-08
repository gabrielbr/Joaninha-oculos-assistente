# Joaninha Design System

_Stage 4. Keep this outline. Every value lives in `tokens.json`; this file explains how to use it._

## 1. Character

_Strategy approved by Gabriel, 2026-12-08 (Stage 2)._

- **The one idea:** *Uma ajuda sempre perto* (help that's always close).
- **Tagline:** *Pergunte. Eu te conto.* (Ask. I'll tell you.)
- **Positioning:** Para quem enxerga pouco: pergunte em voz alta sobre o que está à sua frente (remédios, contas, cartas) e ouça uma resposta curta e gentil. Simples como um botão, sempre por perto.
- **Three words:** calm and clear · warm and caring · cheerful.
- **Personality (this, not that):**
  - **Calm, not slow:** unhurried tone and pacing, but it answers quickly and never makes her wait without saying so.
  - **Warm, not sugary:** kind like a relative; no baby talk, no "querida", no exclamation marks.
  - **Cheerful, not childish:** a touch of joy (colour, the ladybug), never cartoon or toy-like.
- **Never implies:**
  - **Not a doctor:** it reads boxes, leaflets and her prescription; it never diagnoses or advises beyond them.
  - **Not a bank:** it copies a verified Pix or boleto code; it never pays or promises a payment is safe.
  - **Not always right:** it says when it isn't sure; it never sounds certain about what it couldn't see.
- **Never looks like:** hospital or clinical · childish cartoon · tech gadget · small grey text.

## 2. Voice
Full guide: [`01 Brand/voice.md`](../01%20Brand/voice.md). In short: answer first, short sentences, *você*, everyday words. Never pet names, tech jargon, alarm words, medical advice or money promises. When unsure, say so and give one fix. No exclamation marks. Enforced by `SimpleTextsTest.everyPhraseFollowsTheVoiceGuide`.

## 3. Logo
Files and rules: [`01 Brand/logo/`](../01%20Brand/logo/README.md). A circular ladybug seen from above with four spots, plus a Google Sans Flex wordmark. Clear space is one spot's width. Minimum sizes: 16 px for the mark alone, 120 px wide for the full logo. Never redraw, recolour, outline or stretch it.

## 4. Colour
Values live in `tokens.json`. The app follows the phone's light or dark mode. Rough proportions: 60% ground, 30% ink and sand, at most 10% red.

| Token | Light | Dark | Material 3 role | Use | Contrast |
|---|---|---|---|---|---|
| ground | #FFF7EC | #16110F | background, surface | page | n/a |
| sand | #F1E4D3 | #2B221E | surfaceContainerHigh, secondaryContainer | calm buttons, status card when fine | n/a |
| ink | #1E1512 | #FFF7EC | onBackground, onSurface | text, logo | 16.9 / 17.6:1 |
| ink-muted | #574842 | #D2C3B8 | onSurfaceVariant, outline | secondary text, 2 dp button outlines | 8.2 / 10.9:1 |
| accent | #C8331E | #FF7A66 | primary | **one** main action per screen, the dots | 5.0 / 7.3:1 |
| on-accent | #FFFFFF | #16110F | onPrimary | text on red | 5.3 / 7.3:1 |
| attention | #FFD54F | #FFD54F | tertiaryContainer | status card when glasses or internet are off | ink on it 12.7:1 |
| ok | #1E7A3C | #7FD99A | n/a | the small "all fine" dot | 4.3 / 9.1:1 |

**Rule of one:** red marks the single main thing on a screen ("O que tem aqui?" on the home screen) and the dots. Red never means a problem; a problem is yellow plus words.

## 5. Typography
Text in the app uses the phone's font through the Material 3 Expressive typescale (Gabriel's choice). Google Sans Flex appears only inside the logo files. Sizes for her: body at least 20 sp, status 26 sp, buttons 30 sp emphasized, waiting word 40 sp. Text is never grey on grey and never below 4.5:1.

## 6. Grid & space
The scale is 4, 8, 12, 16, 24, 32, 48. Screens use 16 dp padding and 16 dp gaps. Touch targets are at least 56 dp. The home screen is one column on a phone or the Fold's cover screen, and a 2 × 2 grid at 600 dp or wider.

## 7. Graphic device
The ladybug's four spots, used as a status indicator: listening, thinking, speaking, done. They appear only while she waits and on the splash, always with a big word and a spoken cue. Full spec: [`01 Brand/device/`](../01%20Brand/device/README.md).

## 8. Imagery
None. The app has no photos or illustrations, only the ladybug and the icons. Never use stock photos of elderly people, pills or hospitals.

## 9. Icons
Material Symbols, filled, 44 dp, inside a 72 dp Material Expressive shape tile (Cookie9Sided, Pill, Clover4Leaf, Sunny). Icons always sit next to a word and are never used alone.

## 10. Components
- **Main button (one per screen):** a red fill with white or ink text, 30 sp. On the home screen this is "O que tem aqui?".
- **Calm button:** a sand fill, ink text and a 2 dp ink-muted outline. Each one has its own icon shape.
- **Status card:** sand with a green dot when all is fine; yellow with ink text when something is off. Tap it to hear the status. It is a polite live region for TalkBack.
- **Waiting card (the dots):** a big word plus four dots. It replaces the buttons while Joaninha listens, thinks or speaks.
- **Família link:** a text button in ink-muted, bottom right, at least 56 dp tall.

## 11. Production
The Android source of the scheme is `app/.../simple/JoaninhaTheme.kt`, which mirrors `tokens.json` (change both together). Launcher icon: adaptive vector, with the ladybug on cream plus a monochrome layer for themed icons. Splash: Android 12+ splash with the animated spots.

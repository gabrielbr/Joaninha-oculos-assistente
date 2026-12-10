# Product: Joaninha

_For apps and websites (Stage 1). Agents and the impeccable skill read this as the product context._

> **Since v0.1.13** the app is the original CyanBridge with the Joaninha brand, for an adult who uses the glasses, with an optional **Letras grandes e telas simples** mode for low vision ([docs/rebuild.md](docs/rebuild.md)). The simplified home, Meus remédios and Contas described below were removed; the rules under "must never do" still hold.

- **Who uses it:** one older adult in Brazil with low vision. She can't read small print or see details; she hears well. A family caregiver sets the app up and changes settings behind a PIN.
- **The job they hire it for:** *When I can't see something clearly (a medicine box, a bill, a letter, the room), I want to ask out loud and hear a short answer, so I can manage on my own.* Also: know which medicine to take and whether she already took it; read a bill and copy its Pix or boleto code for her bank app; hand off to Gemini on her phone (WhatsApp, calls).
- **Where and how:** at home, mostly; phone held in one hand or lying on a table; glasses on. Often she won't look at the screen at all: the glasses' button and speech carry most of it. When she does look, it's at arm's length with poor vision. Short, frequent uses through the day.
- **The one goal the home screen serves:** start the right help in one tap ("O que tem aqui?", "Meus remédios", "Contas", "Falar com o Gemini"), and know at a glance or by ear whether the glasses are ready.
- **Success looks like (a measure):** she uses it on her own, daily, without calling family for help with the app itself. Checked in a weekly chat with her (Gabriel, 2026-12-08).
- **What it must never do or claim:**
  - never invent a medicine dose or give medical advice beyond what the box, leaflet or her prescription says;
  - never pay anything: it only copies a verified Pix or boleto code; she confirms in her bank app;
  - no analytics; her medicines, dose log and photos stay on the phone except the photo or question sent to Gemini for an answer;
  - no technical words, model names or settings in her view.
- **Platforms:** Android (minSdk 29). Samsung A15 (her phone); tested on a Samsung foldable.
- **Brand commitments:** see `02 Design System/README.md` (these are the brief, not findings).

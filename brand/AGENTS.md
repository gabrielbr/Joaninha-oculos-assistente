# Working in this repo (for agents)

Joaninha: one paragraph on what it is and who it's for. Read [README.md](README.md) first.

This project follows the Gabriel Product Boilerplate playbook (PLAYBOOK.md in that repo).

## Brand rules
1. **The one idea:** *Uma ajuda sempre perto.* Tagline: *Pergunte. Eu te conto.* It never implies it is a doctor, a bank, or always right.
2. **Voice and copy:** follow `01 Brand/voice.md`. Brazilian Portuguese, *você*, answer first, short sentences. No pet names, jargon, alarm words, medical advice, money promises or exclamation marks. Action buttons start with a verb. Never invent data.
3. **Tokens:** every colour, size, radius and duration comes from `02 Design System/tokens.json`, mirrored in `JoaninhaTheme.kt`. No literal colours in screens.
4. **Type:** the phone's font through the Material 3 Expressive typescale. Body at least 20 sp, buttons 30 sp.
5. **Logo:** use the files in `01 Brand/logo/` only; never retype or redraw. Clear space is one spot's width; the mark alone at 16 px or more.
6. **Graphic rule:** the four dots, as a status indicator only, while she waits and on the splash.
7. **Texture and motion:** honour reduced motion with static frames. Nothing that carries meaning is animated only; there is always a word and a spoken cue.
8. **Components and layout:** one red main action per screen; calm sand buttons for the rest. Targets at least 56 dp. One column on a phone, a 2 × 2 grid at 600 dp or wider.
9. **Before you finish, check:** contrast in light and dark, colour never alone (red is never "problem"), targets of 56 dp or more, copy against the voice, and the audit file written.

## Working with the person
- **Guide with questions.** Use the agent's question tool when it has one (`AskUserQuestion` in Claude Code); otherwise ask in chat with numbered options.
- **Keep rounds small:** at most four questions, 2–4 options each, the recommended one first with a one-line reason.
- **Ask, don't invent.** Facts and brand values come from the person or a named source.
- **End every turn with the next step:** one question or one clear action.
- **Stop-and-ask items** (see "Product law") always go through a question; never assume a yes.

## Design work
Every new or changed screen, flow, page or asset is designed with, and audited against, the skills in `.claude/skills/`, in this order:
1. ux-user-flows
2. impeccable
3. graphic-design-fundamentals
4. less-is-more

The audit goes in `audits/YYYY-MM-DD-<version>-<topic>.md`. Fix P0 and P1 before merging. Never claim a skill was used without loading it.

## How changes go in
- Work on a branch and open a PR. Merge when checks are green and reviews are resolved; then release.
- **Docs on every change.** A change without its docs isn't done. Update: README, CHANGELOG (plain words), `docs/<feature>.md`, `docs/roadmap.md`, `docs/decisions/`.
- Never skip or loosen a test to get green.

## Product law
- **Data:** what may never leave the device or the account.
- **Claims:** what the product must never claim (medical, financial, outcomes).
- **Stop and ask before:** deploying, sending messages, moving money, deleting data, renaming ids.

## Before you push
```sh
# replace with this project's real commands
<token check>  &&  <unit tests>  &&  <lint>  &&  <build>  &&  <screenshot tests>
```

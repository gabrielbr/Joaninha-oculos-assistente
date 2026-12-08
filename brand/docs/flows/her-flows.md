# Her flows, as built in v0.1.11

Mapped from the code (`app/.../simple/`). The setup flow is in [setup.md](setup.md). Findings are in [the v0.1.9 flow review](../../audits/2026-12-08-v0.1.9-user-flows-review.md); v0.1.10 fixed the ones marked below ([audit](../../audits/2026-12-08-v0.1.10-her-flows.md)).

**Actor:** her, an older woman with low vision who uses the HeyCyan glasses and her Samsung A15.
**Context:** at home, often alone, sometimes interrupted. She reads poorly and depends on hearing. Every flow is spoken; the screen backs it up.

## 0. Home and the gate every action passes

```mermaid
flowchart TD
  open([Opens Joaninha]) --> rem{A reminder not answered yet?}
  rem -- yes --> card[Reminder card, see §5]
  rem -- no --> home[Home: status card + 4 buttons]
  home -- taps status card --> sayStatus[Status read aloud] --> home
  home -- taps an action --> busy{Conversation running?}
  busy -- yes --> ignored[Nothing happens] --> home
  busy -- no --> glasses{Glasses connected?}
  glasses -- no --> off[Says: ligue os óculos e tente de novo] --> home
  glasses -- yes --> net{Internet?}
  net -- no --> noNet[Says: sem internet, tente daqui a pouco] --> home
  net -- yes --> key{Family's Gemini key set? *}
  key -- no --> family[Says: peça para a família arrumar] --> home
  key -- yes --> run[[Run the flow]]
  home -- Família --> pin[PIN dialog] -- right PIN --> menu[Família menu]
  pin -- Cancelar or wrong PIN --> home
  pin -- Esqueci o PIN --> lock{Phone screen lock confirmed?}
  lock -- yes --> newPin[Create a new PIN; her data kept] --> menu
  lock -- no or no lock set --> home
```
\* The key check applies to Meus remédios and Contas. "O que tem aqui?" does not check it.

Meus remédios and Contas open their own buttons under a title with the name of the place, said aloud when she enters (v0.1.10).

## 1. "O que tem aqui?"
| # | State | She | Joaninha | Notes |
|---|---|---|---|---|
| 1 | Home | Taps the red button | Gate (§0); the four dots replace the buttons | |
| 2 | Thinking | Waits | Takes a photo from the glasses, asks Gemini | |
| 3 | Speaking | Listens | Reads the answer; the dots say "Respondendo" | **Parar** under the dots stops it (v0.1.10) |
| 4 | Done | | The buttons come back, with a calm **Ouvir de novo** on top for 3 minutes (v0.1.11) | Ends where it started |

## 2. Meus remédios → "Ler uma receita"
```mermaid
flowchart TD
  s([Taps Ler uma receita]) --> hold[Says: segure a receita... vou tirar uma foto]
  hold --> photo{Photo within 30 s?}
  photo -- no --> np([Says: não consegui tirar a foto]) 
  photo -- yes --> read[Says: vou ler a receita; Gemini reads]
  read --> any{Clear items?}
  any -- none, some unclear --> ask([Says: peça ajuda para a família])
  any -- none --> retry([Says: aproxime, mais luz, tente de novo])
  any -- yes --> found[Says: achei N remédios]
  found --> item[Next item]
  item --> dup{Already saved?}
  dup -- yes --> skip[Says: já está na sua lista] --> nextQ
  dup -- no --> ok{Está certo? sim/não, asked twice}
  ok -- no or unclear --> notSaved[Says: não vou salvar esse] --> nextQ
  ok -- sim --> times{Que horas? 2 tries, each confirmed}
  times -- understood --> saved[Saved + reminders set] --> nextQ
  times -- not understood --> savedNo[Saved without reminder; ask the family] --> nextQ
  nextQ{More items?} -- yes --> item
  nextQ -- no --> done([Says: terminei a receita])
```
After the photo she hears "Foto tirada. Já pode abaixar." With 4 medicines this conversation runs for several minutes. Since v0.1.10 each item starts with "Remédio 2 de 4", shown under the dots too, and **Parar** under the dots ends the conversation ("Tudo bem, parei."); medicines already confirmed stay saved. There is still no "repete".

## 3. Meus remédios → "Que remédio é este?" and "Ouvir minha lista"
- **Que remédio é este:** "segure a caixa…", then the photo, then Gemini compares the box with her list and answers. There is one answer and no follow-up.
- **Ouvir minha lista:** reads every saved medicine with its times.

## 4. Contas → "Ler uma conta"
```mermaid
flowchart TD
  s([Taps Ler uma conta]) --> hold[Says: segure a conta...]
  hold --> photo{Photo within 30 s?}
  photo -- no --> np([Says: não consegui tirar a foto])
  photo -- yes --> read[Phone reads codes; Gemini reads print]
  read --> bill{A bill?}
  bill -- no --> nb([Says: não achei uma conta, tente de novo])
  bill -- yes --> say[Reads payee, amount, due date, odd signs, ask the family]
  say --> due{Due date known, not past, payee known?}
  due -- no date --> noDue([Says: não consegui ver o vencimento... peça para a família conferir])
  due -- past --> past([Says: já venceu, não vou colocar lembrete])
  due -- no payee --> noPayee([Says: não consegui ver para quem é...])
  due -- yes --> dup{Already saved?}
  dup -- yes --> already([Says: já está na sua lista])
  dup -- no --> want{Quer que eu te lembre? sim/não}
  want -- no --> nr([Says: não vou lembrar dessa])
  want -- sim --> set([Says: vou te lembrar dia X, às 9])
```

## 5. Reminders (medicine and bill)
```mermaid
flowchart TD
  alarm([Alarm time]) --> speak[Phone and glasses speak the reminder]
  speak --> notif[Notification: Hora do remédio, action Já tomei]
  notif -- taps the small Já tomei action --> stop([Reminder stops])
  notif -- taps the notification body --> app[Opens her home] --> card[Reminder card: the text, red Já tomei, Ouvir de novo, Agora não]
  card -- Já tomei --> stop
  card -- Ouvir de novo --> card
  card -- Agora não --> hidden[Home buttons; the card comes back at the next repeat]
  notif -- nothing --> repeat{Fewer than 3 repeats?}
  repeat -- yes, every 10 min --> speak
  repeat -- no --> quiet([Stops; the notification stays])
```
Bills follow the same flow with "Já paguei", at 9:00 the day before and on the due day. The card appears whenever a Joaninha reminder is still in the notification shade, however she opens the app; a medicine comes before a bill.

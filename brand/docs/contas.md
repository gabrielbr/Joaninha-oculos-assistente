# Contas

_v0.1.7, 2026-12-08. Choices made by Gabriel in chat: read boletos and Pix codes; mention things that look different; remind her of the due date. See [decision 0004](../00%20Brief/decisions/0004-bills.md)._

Joaninha never pays and never moves money. It only reads aloud.

## What she can do
Tapping **Contas** on her home opens three big buttons:

| Button | What happens |
|---|---|
| **Ler uma conta** (red) | She holds a boleto or a Pix QR code up to the glasses. Joaninha says who it is for, how much, and when it is due, and mentions anything that looks different. It always ends with "Antes de pagar, peça para alguém da família conferir." If there is a due date, it asks whether she wants a reminder. |
| **Ouvir minhas contas** | Joaninha says each saved bill, how much, and when it is due. |
| **Voltar** | Back to the home screen. |

## Where the facts come from
1. **The codes first, read on the phone.**
   - A boleto's bar code or its printed number line gives the amount and the due date.
   - A Pix QR code gives the name of who receives the money, and the amount when the code has one.

   These are used only when every check digit or checksum is right, so a misread number is never said as fact.
2. **Then Gemini reads the paper**: who receives the money, the amount, the due date and the number line. Anything it can't read clearly is left out, and Joaninha says so ("Não consegui ler o valor.").

## Things that look different
Joaninha says "Uma coisa diferente: …" for at most three of these:
- The amount or the due date in the code is different from what is printed. The phone checks this itself.
- Things Gemini clearly sees on the paper:
  - the receiver's name differs between parts of the paper;
  - the amount or date looks handwritten, covered or edited;
  - a company bill pays to a person;
  - an unusual way to pay is asked for.

It describes what it sees. It never says a bill is or isn't a scam, and it never uses alarm words.

## Reminders
If she says "sim", the bill is saved and Joaninha speaks a reminder at 9 in the morning, the day before and on the due date. Each bill gets its own notification with **Já paguei**, which takes it off her list. While it shows, her home shows it too, with a red **Já paguei**, **Ouvir de novo** and **Agora não** (v0.1.10). Bills past their due date are dropped automatically. When Joaninha can't see the due date or who the bill is for, or the bill has already expired, it says so and asks her to have the family check, instead of going quiet (v0.1.11).

## For the family
Família → **Contas salvas** lists every saved bill with its amount and date. Tap one to delete it.

## Privacy
Saved bills (who, how much, when) are stored only on the phone, encrypted with an Android Keystore key. Gemini sees the photo while reading it; the photo is deleted right after. The codes are read on the phone.

## Needs
Reading a bill needs the glasses connected, internet, and the family's Gemini key. Reminders work offline.

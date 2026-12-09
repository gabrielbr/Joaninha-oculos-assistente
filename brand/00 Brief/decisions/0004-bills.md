# 0004 · Contas: read boletos and Pix, mention odd signs, remind on the due date

- **Date:** 2026-12-08
- **Status:** decided by Gabriel (chat)

## Decision
- Joaninha reads boletos and Pix QR codes: who receives the money, how much, and when it is due. It never pays.
- It mentions things that look different (Gabriel chose this over the more cautious "always ask the family" only). It still always ends with "Antes de pagar, peça para alguém da família conferir."
- After she says "sim", it saves the bill on the phone, encrypted. It reminds her the day before and on the due date, at 9 in the morning, until she taps "Já paguei".

## Trade-off accepted
Mentioning odd signs can cause false worry, and silence can feel like approval. Mitigations:
- The phone itself checks the codes against the printed amount and date; these are facts, not judgement.
- Gemini may only describe concrete things it sees, never judges a bill, and uses no alarm words.
- The ask-the-family line closes every reading, odd signs or not.

## Library
ZXing core (Apache 2.0) reads the QR and bar codes on the phone.

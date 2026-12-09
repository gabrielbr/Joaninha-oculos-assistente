# Meus remédios

_v0.1.6, 2026-12-08. Choices made by Gabriel in chat: both box reading and reminders; she scans the prescription herself and confirms by voice; she says the times; reminders are spoken on the phone and in the glasses and repeat; the list stays only on the phone. See [decision 0003](../00%20Brief/decisions/0003-medicines.md)._

## What she can do
Tapping **Meus remédios** on her home opens four big buttons:

| Button | What happens |
|---|---|
| **Que remédio é este?** (red) | She holds a box up to the glasses. Joaninha says its name and strength, reads the dose only if it is printed, and says whether it is on her list. |
| **Ler uma receita** | She holds the prescription up. Joaninha reads each medicine aloud ("Losartana 50 mg. Na receita está escrito: tomar 1 comprimido pela manhã. Está certo?"). If she says yes, it asks "Que horas você toma Losartana?", confirms the times, saves the medicine and sets the reminders. |
| **Ouvir minha lista** | Joaninha says every saved medicine and its times. |
| **Voltar** | Back to the home screen. |

## While she waits
After each photo she hears "Foto tirada. Já pode abaixar." Reading a prescription with more than one medicine, each one starts with "Remédio 2 de 4", also shown under the dots. **Parar** under the dots ends the conversation at any time; what she already confirmed stays saved (v0.1.10).

## Reminders
At each time, the phone sounds and Joaninha says: "Hora do remédio: Losartana 50 mg. Na receita está escrito: … Quando tomar, toque em Já tomei no telefone." Speech goes through the glasses when they are the phone's audio device. While the reminder is showing, her home shows it too, large, with a red **Já tomei**, **Ouvir de novo** and **Agora não** (v0.1.10). If she doesn't tap **Já tomei** on the notification or on her home, it repeats every 10 minutes, at most 3 times. Alarms are set again after a restart, a clock change or an app update.

## Safety rules
- Nothing is saved unless she says "sim". Anything unclear counts as no.
- Medicines Gemini couldn't read clearly are never offered; she is told to ask the family.
- Doses are read exactly as printed. Joaninha never says whether to take something.
- A medicine saved without times has no reminder; she is told to ask the family.

## For the family
Família → **Remédios salvos** lists every medicine with its times and dose text. Tap one to delete it, which also stops its reminders.

## Privacy
The list is stored only on the phone, encrypted with an Android Keystore key. Gemini sees the prescription photo while reading it, and the list names when she asks "Que remédio é este?". The photos are deleted after reading.

## Needs
Glasses connected, internet, and the family's Gemini key. Reminders work offline.

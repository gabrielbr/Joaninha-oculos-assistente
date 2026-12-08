# 0003 · Meus remédios: she scans and confirms by voice

- **Date:** 2026-12-08
- **Status:** decided by Gabriel (chat)

## Decision
- The first version does both: it identifies a box and gives spoken reminders.
- She scans her prescription herself. Joaninha reads each medicine back and saves it only after she says "sim". No family check is required.
- She says the reminder times by voice, and Joaninha confirms them.
- Reminders are spoken on the phone and in the glasses, and repeat every 10 minutes (at most 3 times) until "Já tomei".
- A box that is not on her list is read, and Joaninha says it is not on the list.
- The list lives only on the phone.

## Trade-off accepted
A misread prescription confirmed by her could produce a wrong reminder. Mitigations:
- read-back with the dose as printed;
- unclear items are never offered;
- a no or an unclear answer saves nothing;
- the family can review and delete in Família → Remédios salvos.

The recommended family confirmation step was declined; revisit if errors show up.

# Graphic device: the dots

_Approved direction from Gabriel, 2026-12-08: the dots show status; they appear only while she waits and on the splash screen._

The ladybug's four spots are Joaninha's one graphic device. They carry meaning (what Joaninha is doing), so they are never decoration.

## States
| State | Word on screen | Dots | Motion |
|---|---|---|---|
| Listening | Pode falar | Four filled dots in a soft wave | Size 65–100%, 1.2 s wave (mic level may drive it later) |
| Thinking | Um momento | Dots fill one by one, then start again | 400 ms per dot, loop |
| Speaking | Respondendo | All four filled | Gentle breathing, 1.6 s cycle |
| Done | Pronto | Four empty rings | Fade out after 1 s |

Frames: `dots-<state>-<frame>-<light|dark>.svg`. Board: `../JOA_Stage3_Dots_04.png`.

## Splash
The ladybug's spots land one by one, 120 ms apart (`splash-0.svg` … `splash-4.svg`).

## Rules
- **Never alone:** always with the big word on screen and a spoken cue. Colour and motion never carry the meaning by themselves.
- **Where:** only the waiting states (listening, thinking, speaking) and the splash. Not on the home screen, not in the Família area, not as decoration.
- **Colour:** filled dots use the accent (`#C8331E` light, `#FF7A66` dark), and rings use ink or cream. That gives 5.0:1 and 7.3:1 against the background.
- **Size:** each dot is at least 24 dp across, with a gap of at least 16 dp.
- **Reduced motion:** with Android's "remove animations" on, show a static state (thinking = two filled, two empty) and the full ladybug at once on the splash.
- **Count:** always four, like the logo.

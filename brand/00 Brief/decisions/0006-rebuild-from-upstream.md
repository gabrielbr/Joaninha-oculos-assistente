# 0006 · Rebuild from upstream CyanBridge 2.6.0

- **Date:** 2026-12-09
- **Decided by:** Gabriel, in chat
- **Status:** accepted

## Context
Tested on the phone, v0.1.12 felt broken: answers never came and the screens were confusing.

## Decision
Start again from upstream 2.6.0. Keep the brand and the plumbing (self-update, analytics off, release workflow). Drop her simplified home, Meus remédios, Contas, Família and the setup flow. Audience: a general adult, with an option for large type and simple screens. History is kept: the old app is at the tag `v0.1.12+13`, and main moves forward with a normal commit, no force push.

## Consequences
Medicine and bill features are gone until rebuilt and tested on the phone. See [docs/rebuild.md](../../docs/rebuild.md).

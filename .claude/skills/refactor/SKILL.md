---
name: refactor
description: Takes a change the user asks for by hand (refactor, fix, design tweak) through the same ticket, review, build and pull request gates as planned tasks. Use when the user asks to make a change that is not a card in the plan, never for a question about the code or a request to only explain or suggest.
argument-hint: "<what to change>"
model: claude-sonnet-5-6
effort: medium
---
Requested change: $ARGUMENTS

`$H` is the main checkout, the first entry of `git worktree list`.

1. Find the code it touches and say in 3 to 6 lines what will change and what will not. Ask only if two readings would lead to different results.
2. Take the next free id in the `P9-xx` range from `$H/.revamp/state/board.md`.
3. Write the card in `$H/.revamp/plan/99-manual.md`, with every field of the card template in `$H/.revamp/plan/00-START-HERE.md`: `Depends:` (task ids or `-`), `Skills:` (`build-feature` for screens and `core/ui`, `build-data-layer` for data modules, `write-tests` whenever tests change, else `none`), `Tests:`, Goal, Owns, Read first, Steps, Tests, Done when. If behaviour must stay the same and no test covers it, the first step adds that test.
4. Add its board row: `| P9-01 | <title> | - | `99-manual.md` | open | |`.
5. Run the card with the `run-wave` skill, giving it the card id; it gets its own `APPAND` ticket, branch and pull request. Every code change, however small, is made by an `implementer` agent and reviewed by the `reviewer` agent. You don't edit app code yourself.

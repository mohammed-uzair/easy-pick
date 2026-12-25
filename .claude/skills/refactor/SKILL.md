---
name: refactor
description: Takes a change the user asks for by hand (refactor, fix, design tweak) through the same ticket, review, build and pull request gates as every other change. Use when the user asks to make a change that has no ticket yet, never for a question about the code or a request to only explain or suggest.
argument-hint: "<what to change>"
model: claude-sonnet-5-6
effort: medium
---
Requested change: $ARGUMENTS

`$H` is the main checkout, the first entry of `git worktree list`.

1. Find the code it touches and say in 3 to 6 lines what will change and what will not. Ask only if two readings would lead to different results.
2. Check it against `$H/.claude/docs/decisions.md` and `$H/.claude/docs/product.md`. A conflict goes to the user first.
3. Search the backlog for the same topic, then create one ticket in project `APPAND` with every section of the format in `$H/.claude/docs/tickets.md`. Skills to name in it: `build-feature` for screens and `core/ui`, `build-data-layer` for data modules, `write-tests` whenever tests change. If behaviour must stay the same and no test covers it, the first step adds that test.
4. Run it with the `run-ticket` skill. Every code change, however small, is made by an `implementer` agent and reviewed by the `reviewer` agent. You don't edit app code yourself.

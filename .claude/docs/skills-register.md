# Skill register

A skill is created only after its row here answers questions 1 to 3 and 5. After writing it, `.claude/bin/skill-check.py` answers question 4, and a trial run on the model that will use it answers whether it works.

1. Right place? Rules that always apply go to the project rules, facts to a page in `.claude/docs`, a single piece of work to a ticket. Only a repeated procedure becomes a skill.
2. Worth it? What goes wrong without it, how often is it used, and could a script or a linter do it instead?
3. Does it scale? It points to compiled code and to checks that fail the build. It doesn't restate what the model already knows.
4. Lean and well formed? The check passes.
5. Precise? Every command, file and API it names exists, and the expected result is stated.

No skill sets `disable-model-invocation`: skills are picked by their description, so one that changes things says there that the user must ask for it.

| Skill | Goes wrong without it | Used |
|---|---|---|
| `run-ticket` | Agents collide, skip the review, or merge unreviewed work | every ticket |
| `pr-review` | Reviews drift into style opinions, miss the ticket, or approve an older commit | twice for each ticket |
| `refactor` | Changes asked for in chat go around the gates | every change without a ticket |
| `show-status` | State is guessed from memory | often |
| `update-dependencies` | Monday updates pile up or break the build | weekly |
| `build-feature` | Navigation 3 and current Compose APIs get invented; every screen gets another shape | every screen |
| `build-data-layer` | A refresh deletes picks, cancellation is swallowed, exceptions reach the screen | every data change |
| `write-tests` | Tests that check mocks and can't fail | every ticket with code |
| `run-app` | Each agent invents its own way to start an emulator and tap | every check on a device |

Looked at and not made a skill: service set-up (done once, facts in `.claude/docs/services.md`), releases (same page), new modules (rare, the build says what is missing), one skill each for navigation, MVI and design (every screen needs all of them, so they are references of `build-feature`).

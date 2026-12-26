---
name: pr-review
description: Reviews one ticket's branch before its pull request is opened, or the open pull request, and gives APPROVED or CHANGES. Use when a ticket branch is ready for a pull request or a pull request needs a review.
argument-hint: "pre-pr <ticket> <branch> <base> | pr <number> <ticket>"
model: claude-sonnet-5-6
effort: medium
---
Review: $ARGUMENTS

`$H` is the main checkout, the first entry of `git worktree list`. Branch, ticket and merge rules: "Tickets, branches and pull requests" in the project rules.

**Never** edit, commit, push, check out, switch, merge or build: no `verify.sh` or Gradle. CI and the coordinator build. Write only comment and scratch files in the scratchpad, never repository files. Read files at the reviewed commit with `git show <head>:<path>`.

## 1. Collect
- **Ticket:** the "Files" and "Done when" sections from your prompt. Without them, say so and don't approve.
- **pre-pr:** `git fetch origin`, `head=$(git rev-parse <branch>)`, `base` is `origin/<base>`. Uncommitted work in the branch's worktree is a finding.
- **pr:** `gh pr view <n> --json title,body,baseRefName,headRefName,headRefOid,comments,mergeable`, then `gh pr checks <n>`, `git fetch origin <baseRefName> pull/<n>/head`. `head` is `headRefOid`, `base` is `origin/<baseRefName>`.
- **Diff:** `git diff --stat <base>...<head>`, `git diff <base>...<head>`, `git log <base>..<head>`. Open every changed file in full.

## 2. Check
A finding needs a file, a line and a concrete way it goes wrong.
- **Ticket:** every acceptance line is met. Nothing in the diff is outside the ticket.
- **Correctness:** errors, empty states, cancellation, process death, rotation, double taps, offline. Compare with `$H/.claude/docs/product.md`, `$H/.claude/docs/data-and-sync.md` and `$H/.claude/docs/decisions.md`.
- **Tests:** they fail if the behaviour breaks. No test of a constant or a mock.
- **Weakened checks:** a new `@Suppress`, a new or grown baseline, a deleted test, `@Ignore`, a looser assertion, a lower coverage minimum, a higher screenshot threshold, a disabled rule or a golden image recorded again without an asked-for change is `CHANGES` unless the ticket asks for it.
- **Project rules:** the code rules in `$H/.claude/CLAUDE.md`, the module rules in `$H/.claude/docs/architecture.md`, MVI and theme tokens, strings from resources, content descriptions, 48dp targets.
- **Docs:** changed behaviour, endpoints, tables or rules also change their page in `.claude/docs` or `docs/`.
- **Lock files:** a dependency or version change comes with its changed `*.lockfile` files.
- **Screenshots:** a visible UI change comes with new images under `src/test/screenshots/`. Open each one; a wrong or unexplained image is a finding.
- **Stack:** `git log --merges <base>..<head>` is empty. The base is `main` or the branch of a ticket this one depends on or shares lock files with. The branch merges into its base without conflicts; being behind the base is not a finding, because CI tests the merged result. The diff repeats none of the parent's work.
- **CI (pr only):** a failed check is `CHANGES`; name the check. A pending one is noted, not a finding.

## 3. Public repository
Run `$H/.claude/bin/guard.sh range <base> <head>`. It must pass.
Run `$H/.claude/bin/guard.sh protected <base> <head>`. What it lists only the owner may publish: name the files in your answer as "Owner must read", and check that no hook, guard rule or permission got weaker.
Branch name, commit messages, code, docs, images, PR title, body and comments must not contain: AI assistant, vendor or model names or wording that suggests one; the former brand or other project names; secrets; home folder paths; real customer names. `.claude/` may name tools and models, nothing else from that list.
Put the title and body (the draft, if your prompt has one) and the existing comments in a temporary file and run `$H/.claude/bin/guard.sh text <file>`. Name it after the ticket: other reviewers use the same scratchpad. The `text` check misses secrets and home paths: look for those yourself.

## 4. Verdict
- `APPROVED`: correct, meets the ticket, all checks pass. Optional ideas don't block.
- `CHANGES`: each finding as `file:line`, what goes wrong, what to do instead. Only real problems: no guesses, praise or style taste the formatter doesn't enforce.

**pre-pr:** return the verdict, the head commit and the findings. Post nothing.

**pr:** GitHub doesn't let an account approve its own pull request, so post a comment, never `gh pr review`. Write it to a temporary file, pass `guard.sh text` on it, then `gh pr comment <n> --body-file <file>`:

```
Review: APPROVED | CHANGES
Commit: <full head sha>
<findings, one per line, or "No findings.">
CI: passed | pending | failed (<check>)
```

The comment is public: write it as a plain code review and don't say who or what wrote it. Never quote a secret. Read `headRefOid` again just before posting; if it moved, review the new commits first. A verdict counts only for the commit it names: any later push makes it stale.

The coordinator, not the reviewer, merges.

## PR title and body
Title: `<ticket>: <what changes in the app>`, imperative, at most 72 characters.

```
## What
<the change, in one to three sentences>

## Why
<the problem it solves>

## Checks
- <acceptance line>: <test or file that shows it>

Stacked on #<number> (only for a stacked PR)
```

No trailers, footers or tool signatures. In pre-pr mode, include a title and body in your answer if the prompt has no draft.

## Opening a pull request

The coordinator opens it (`run-ticket`, step 4). Check an existing one with `gh pr view <n> --json assignees` and fix a missing creator with `gh pr edit <n> --add-assignee @me`.

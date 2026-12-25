---
name: review-task
description: Reviews a finished task branch against its plan card and gives APPROVED or CHANGES. Use when a task is ready for review or the user asks to review a task id.
argument-hint: "<task-id>"
model: claude-sonnet-5-6
effort: medium
---
Task under review: $ARGUMENTS

`$H` is the main checkout, the first entry of `git worktree list`.

1. Read the task card, and find its ticket and branch in `$H/.revamp/state/tickets.md` and `git worktree list`.
2. Follow the `pr-review` skill in `pre-pr` mode (or `pr` mode if the pull request is open), with the card's "Done when" lines as acceptance criteria.
3. Also check the card: nothing outside its "Owns" list changed, and behaviour matches the feature spec section it names.

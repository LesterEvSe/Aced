# Aced: instructions for agents

An offline Android app for practising English exams: exact theory from books, then tasks. Everything is decided in [PLAN.md](PLAN.md).

## Before you work

1. Read Progress in `PLAN.md`, then the current step in section 11 and the sections it names.
2. Before you read or change code, read `docs/architecture.md`. It says which files a task needs.
3. For tasks read [docs/task-guide.md](docs/task-guide.md), for theory [docs/theory-guide.md](docs/theory-guide.md), for screens [docs/design.md](docs/design.md).

## Rules that must not be broken

- **Theory is copied from a book word for word.** Never write or complete it from memory. Your own words go only into `simple`, `simple_uk` and `rule`.
- **Every task is proved by a place in a book.** If the text does not prove it, there is no task.
- **The only exception is words**: meanings, examples and tasks of single words (list `words`) and gaps of exam sets may be written by a model. Another model that does not see the answers checks all of them. If they contradict a book, the book wins.
- **Text from books never gets into this repository**: not into `bank/`, code, tests, documents, commit messages or pull requests. It belongs in `content/`, which is a link to a private repository.
- The app has no `INTERNET` permission.
- Attempts are never edited or deleted.
- Do not add features, screens or libraries that are not in the plan.
- If something is unclear, ask. Do not guess.

## Code

Kotlin that a person can read at a glance: small files with one purpose, clear names, one thing on a line, a blank line between logical parts, few comments. Logic goes into `:core` with tests, without Android.

## Finish

- While working run only the tests of the changed part: `scripts/check.sh core` or `scripts/check.sh app`. Run the full `scripts/check.sh` once before the commit. Say plainly what was not tested.
- Commit messages: `type(scope): description`, see section 2 of the plan. If Claude helped, the last line is `Co-Authored-By: Claude <noreply@anthropic.com>`.

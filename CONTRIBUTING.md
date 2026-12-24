# Contributing

You can help with tasks or with code. For a bigger change, open an issue first. [PLAN.md](PLAN.md) says what is planned, and features that are not in it are not added.

## Never send text from a book

The books are copyrighted. Their text must not get into this repository: not into tasks, code, tests, documents or commit messages. A book sentence with a few changed words is still a book sentence.

## Tasks

1. Read the [task guide](docs/task-guide.md). It has the format, the rules for a good task and prompts for language models.
2. Put the file into `bank/<module>/`, for example `bank/b2-first/conditionals-01.json`.
3. Let somebody who did not make the tasks solve them without seeing the answers. Write in `checked_by` who did it.
4. Run `scripts/check.sh`. It names every wrong task and the reason.
5. In the pull request, say which books prove the answers and how many tasks were deleted during the check.

## Code

1. Prepare the computer as in the [README](README.md), then read [docs/architecture.md](docs/architecture.md).
2. Write code that a person understands at a glance: small files with one purpose, clear names, few comments.
3. Put logic into `core`, with tests. The numbers in the tests come from section 10 of the plan, not from the output of the code.
4. Run `scripts/check.sh`.
5. If you changed a package, a table, a format or a rule, update `docs/architecture.md` in the same commit.

Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/), for example `fix(core): count let's as two words`. The types and scopes are in section 2 of the plan.

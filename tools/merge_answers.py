"""Adds the answers that all blind solvers found, but the task file does not list.

python3 tools/merge_answers.py TASKS.json claude=SOLVED.json gemini=SOLVED.json
python3 tools/merge_answers.py TASKS.json claude=... gemini=... --apply --skip ID ID

The first form only shows them. Read the list: if the book decides against an answer,
name the task after --skip. --apply changes the file and writes the solvers into "checked_by".
It stops if a solver left out a task or has a different answer, because then a person must decide.
"""

import argparse
import json
import sys
from pathlib import Path

from compare_answers import find_problems, listed_answers, normalise


def read_solved(argument):
    name, _, path = argument.partition("=")
    solved = json.loads(Path(path).read_text(encoding="utf-8"))

    return name, {task["id"]: task for task in solved}


def find_blockers(tasks, solvers):
    blockers = []

    for name, solved in solvers.items():
        for task in tasks:
            problems = find_problems(task, solved.get(task["id"]))
            serious = {"not solved", "different answer"} & set(problems)
            blockers += [f"{task['id']}: {problem} ({name})" for problem in serious]

    return blockers


def find_common(task, solvers):
    """The answers of the first solver that all others have too."""
    known = {normalise(answer) for answer in listed_answers(task)}
    first, *others = [solved[task["id"]]["answers"] for solved in solvers.values()]
    others = [{normalise(answer) for answer in answers} for answers in others]
    common = []

    for answer in first:
        plain = normalise(answer)

        if plain not in known and all(plain in answers for answers in others):
            known.add(plain)
            common.append(answer.replace("'", "’").rstrip("."))

    return common


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tasks", type=Path)
    parser.add_argument("solvers", nargs="+", help="NAME=SOLVED.json, at least two")
    parser.add_argument("--apply", action="store_true")
    parser.add_argument("--skip", nargs="*", default=[])
    args = parser.parse_args()

    bank = json.loads(args.tasks.read_text(encoding="utf-8"))
    solvers = dict(read_solved(argument) for argument in args.solvers)
    blockers = find_blockers(bank["exercises"], solvers)

    if len(solvers) < 2:
        parser.error("two different solvers are needed")

    if blockers:
        sys.exit("\n".join(blockers))

    for task in bank["exercises"]:
        common = find_common(task, solvers)

        if not common:
            continue

        is_skipped = task["id"] in args.skip or "accepted" not in task
        print(f"{task['id']}: {'left out' if is_skipped else 'add'} {common}")

        if not is_skipped:
            task["accepted"] += common

    if args.apply:
        names = [name for name in solvers if name not in bank["checked_by"]]
        bank["checked_by"] += names
        text = json.dumps(bank, ensure_ascii=False, indent=2)
        args.tasks.write_text(text + "\n", encoding="utf-8")
        print(f"Saved, checked by {', '.join(bank['checked_by'])}")


if __name__ == "__main__":
    main()

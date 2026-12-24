"""Compares the answers of a blind solver with the answers in a task file.

python3 tools/compare_answers.py TASKS.json SOLVED.json

SOLVED.json is a list of tasks with "id", "answers" and "doubt".
The report has only ids and reasons, no text of the tasks.
The exit code is 1 if a task needs a decision.
"""

import argparse
import json
import sys
from pathlib import Path

# The rules of section 5.1 in PLAN.md, in this order.
CONTRACTIONS = [
    ("won't", "will not"),
    ("can't", "cannot"),
    ("can not", "cannot"),
    ("shan't", "shall not"),
    ("n't", " not"),
    ("'re", " are"),
    ("'ve", " have"),
    ("'ll", " will"),
]


def normalise(answer):
    text = answer.replace("’", "'").replace("‘", "'")
    text = " ".join(text.lower().split())

    if text.endswith((".", "!", "?")):
        text = text[:-1].rstrip()

    for short, full in CONTRACTIONS:
        text = text.replace(short, full)

    words = ["i am" if word == "i'm" else word for word in text.split()]
    return " ".join(words)


def listed_answers(task):
    if task["type"] == "choice":
        return [task["answer"]]

    return task["accepted"]


def find_problems(task, solved):
    if solved is None:
        return ["not solved"]

    listed = {normalise(answer) for answer in listed_answers(task)}
    found = {normalise(answer) for answer in solved["answers"]}
    problems = []

    if not listed & found:
        problems.append("different answer")
    elif found - listed:
        problems.append("one more answer")

    if solved["doubt"]:
        problems.append("doubt")

    return problems


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tasks", type=Path)
    parser.add_argument("solved", type=Path)
    args = parser.parse_args()

    tasks = json.loads(args.tasks.read_text(encoding="utf-8"))["exercises"]
    solved_list = json.loads(args.solved.read_text(encoding="utf-8"))
    solved_by_id = {solved["id"]: solved for solved in solved_list}

    unknown_ids = solved_by_id.keys() - {task["id"] for task in tasks}
    undecided = 0

    for task in tasks:
        problems = find_problems(task, solved_by_id.get(task["id"]))

        if problems:
            undecided += 1
            print(f"{task['id']}: {', '.join(problems)}")

    for unknown_id in sorted(unknown_ids):
        print(f"{unknown_id}: not in the task file")

    print(f"{len(tasks)} tasks, {len(tasks) - undecided} agreed, {undecided} to decide")

    if undecided or unknown_ids or not tasks:
        sys.exit(1)


if __name__ == "__main__":
    main()

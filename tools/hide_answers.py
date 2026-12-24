"""Makes a copy of a task file for solving without the answers.

python3 tools/hide_answers.py TASKS.json BLIND.json

Only the fields listed here are copied, so a new field can never reveal an answer.
"""

import argparse
import json
from pathlib import Path

FILE_FIELDS = ["schema", "bank_id", "module"]
CONTEXT_FIELDS = ["id", "title", "text"]
TASK_FIELDS = [
    "id",
    "topic",
    "type",
    "prompt",
    "options",
    "keyword",
    "gap",
    "context_id",
    "gap_no",
]


def keep(source, fields):
    return {field: source[field] for field in fields if field in source}


def hide_answers(bank):
    blind = keep(bank, FILE_FIELDS)

    if "contexts" in bank:
        blind["contexts"] = [keep(context, CONTEXT_FIELDS) for context in bank["contexts"]]

    blind["exercises"] = [keep(task, TASK_FIELDS) for task in bank["exercises"]]
    return blind


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tasks", type=Path)
    parser.add_argument("blind", type=Path)
    args = parser.parse_args()

    bank = json.loads(args.tasks.read_text(encoding="utf-8"))
    blind = hide_answers(bank)

    text = json.dumps(blind, ensure_ascii=False, indent=2)
    args.blind.parent.mkdir(parents=True, exist_ok=True)
    args.blind.write_text(text + "\n", encoding="utf-8")

    print(f"{len(blind['exercises'])} tasks without answers: {args.blind}")


if __name__ == "__main__":
    main()

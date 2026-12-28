"""Joins the theory and task files of one exam into one file for the app.

    python3 tools/join_files.py content/b2-first aced-books.json

The folder has the folders "theory" and "tasks" with JSON files, see docs/book-file.md.
The tasks that are named in its file "retired.json" are left out, and the app stops showing them.
"""

import json
import sys
from pathlib import Path


def read_files(folder):
    paths = sorted(folder.glob("*.json"))

    if not paths:
        sys.exit(f"There are no JSON files in {folder}")

    return [json.loads(path.read_text(encoding="utf-8")) for path in paths]


def join_lists(files, name):
    joined = []

    for file in files:
        joined += file.get(name, [])

    return joined


def check_unique(items, name):
    """The app would reject every item with a repeated name."""
    seen = set()

    for item in items:
        if item[name] in seen:
            sys.exit(f'"{item[name]}" is there twice')

        seen.add(item[name])


def read_retired(folder, tasks):
    path = folder / "retired.json"

    if not path.exists():
        return []

    retired = json.loads(path.read_text(encoding="utf-8"))["retired"]
    known = {task["id"] for task in tasks}
    unknown = sorted(set(retired) - known)

    if unknown:
        sys.exit(f"retired.json names tasks that do not exist: {unknown}")

    return sorted(set(retired))


def find_common_checkers(files):
    """Only those who checked every file, so that the new file does not promise too much."""
    checkers = set(files[0]["checked_by"])

    for file in files:
        checkers &= set(file["checked_by"])

    return sorted(checkers)


def join(folder):
    theory_files = read_files(folder / "theory")
    task_files = read_files(folder / "tasks")

    modules = {file["module"] for file in theory_files + task_files}

    if len(modules) != 1:
        sys.exit(f"The files belong to different exams: {sorted(modules)}")

    pages = join_lists(theory_files, "theory")
    contexts = join_lists(task_files, "contexts")
    tasks = join_lists(task_files, "exercises")

    check_unique(pages, "topic")
    check_unique(contexts, "id")
    check_unique(tasks, "id")

    retired = read_retired(folder, tasks)
    shown = [task for task in tasks if task["id"] not in retired]

    module = modules.pop()

    joined = {
        "schema": 1,
        "bank_id": f"{module}-books",
        "module": module,
        "made_by": "book",
        "checked_by": find_common_checkers(task_files),
        "theory": pages,
        "contexts": contexts,
        "exercises": shown,
    }

    # An empty list would be a mistake for the app.
    if retired:
        joined["retired"] = retired

    return joined


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)

    folder = Path(sys.argv[1])
    target = Path(sys.argv[2])

    joined = join(folder)
    target.write_text(json.dumps(joined, ensure_ascii=False), encoding="utf-8")

    pages = len(joined["theory"])
    tasks = len(joined["exercises"])
    retired = len(joined.get("retired", []))
    size = target.stat().st_size // 1024

    print(f"{target}: {pages} theory pages, {tasks} tasks, {retired} retired, {size} KB")
    print("This file has text from books. It is only for you.")


if __name__ == "__main__":
    main()

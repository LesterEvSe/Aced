"""Lets Gemini solve a task file without the answers.

python3 tools/ask_gemini.py BLIND.json SOLVED.json --model MODEL
python3 tools/ask_gemini.py --list-models

BLIND.json is made by hide_answers.py. The key is read from the file .env in the project folder: GEMINI_API_KEY=...
With the free plan Google may read and use what is sent, so only the tasks are sent:
no answers, no book, no topic, and numbers instead of the ids.
"""

import argparse
import json
import sys
import time
import urllib.error
import urllib.request
from datetime import date
from pathlib import Path

ENV_FILE = Path(__file__).resolve().parent.parent / ".env"
KEY_NAME = "GEMINI_API_KEY"
SERVER = "https://generativelanguage.googleapis.com/v1beta"
SENT_FIELDS = ["type", "prompt", "options", "keyword", "gap", "gap_no"]

# The free plan allows few requests per minute, and the server is sometimes too busy.
BUSY_CODES = (429, 503)
WAITS_IN_SECONDS = [20, 40, 60, 120, 240]

PROMPT = """You are a strict Cambridge examiner solving a test. You do not get the answers, and some tasks may be bad.

For each task give:
- "id"
- "answers": every answer that is fully correct in standard British English, the best one first
- "doubt": empty, or one sentence on why the task is unclear, has several meanings or is not natural English

Do not guess what the author wanted. If two answers are correct, list both.

____ is the gap. An answer has only the words for the gap.
[[...]] marks a mistake. An answer has the words that replace the marked words.
Words in brackets are a hint: put a verb in brackets into the right form and do not add a subject.
A task with "text" belongs to the gap {{gap_no}} in this text.
In a "kwt" task complete "gap" so that it means the same as "prompt". Use "keyword" unchanged and 2 to 5 words.
In a "choice" task an answer is the exact text of an option.

TASKS
"""

REPLY_SCHEMA = {
    "type": "array",
    "items": {
        "type": "object",
        "properties": {
            "id": {"type": "string"},
            "answers": {"type": "array", "items": {"type": "string"}},
            "doubt": {"type": "string"},
        },
        "required": ["id", "answers", "doubt"],
    },
}


def read_key():
    lines = ENV_FILE.read_text(encoding="utf-8").splitlines() if ENV_FILE.exists() else []

    for line in lines:
        name, _, value = line.partition("=")

        if name.strip() == KEY_NAME and value.strip():
            return value.strip().strip("\"'")

    sys.exit(f"Write {KEY_NAME}=... into {ENV_FILE}. Git ignores this file")


def call(path, body=None):
    headers = {"x-goog-api-key": read_key(), "Content-Type": "application/json"}
    data = None if body is None else json.dumps(body).encode("utf-8")
    request = urllib.request.Request(f"{SERVER}/{path}", data=data, headers=headers)

    for wait in [*WAITS_IN_SECONDS, None]:
        try:
            with urllib.request.urlopen(request, timeout=300) as response:
                return json.load(response)
        except urllib.error.HTTPError as error:
            if error.code not in BUSY_CODES or wait is None:
                sys.exit(f"Gemini answered {error.code}: {error.read().decode('utf-8', 'replace')[:600]}")
        except urllib.error.URLError as error:
            sys.exit(f"No connection to Gemini: {error.reason}")

        print(f"Gemini is busy, next try in {wait} seconds", file=sys.stderr)
        time.sleep(wait)


def list_models():
    for model in call("models?pageSize=200").get("models", []):
        print(model["name"].removeprefix("models/"))


def prepare_tasks(bank):
    """Returns the tasks as they are sent, and the real id for each number."""
    texts = {context["id"]: context["text"] for context in bank.get("contexts", [])}
    tasks = []
    ids = {}

    for number, exercise in enumerate(bank["exercises"], start=1):
        task = {"id": str(number)}
        task.update({field: exercise[field] for field in SENT_FIELDS if field in exercise})

        if "context_id" in exercise:
            task["text"] = texts[exercise["context_id"]]

        tasks.append(task)
        ids[str(number)] = exercise["id"]

    return tasks, ids


def read_text(reply):
    parts = []

    for step in reply.get("steps", []):
        content = step.get("content", [])

        if step.get("type") != "model_output" or not isinstance(content, list):
            continue

        parts += [part["text"] for part in content if part.get("type") == "text"]

    if not parts:
        sys.exit(f"The reply has no text. Its fields: {sorted(reply)}, status: {reply.get('status')}")

    return "".join(parts)


def solve(bank, model):
    tasks, ids = prepare_tasks(bank)
    body = {
        "model": model,
        "input": PROMPT + json.dumps(tasks, ensure_ascii=False, indent=1),
        "store": False,
        "response_format": {"type": "text", "mime_type": "application/json", "schema": REPLY_SCHEMA},
    }
    solved = json.loads(read_text(call("interactions", body)))
    numbers = [task["id"] for task in solved]

    if sorted(numbers) != sorted(ids):
        sys.exit(f"Gemini solved {len(set(numbers))} of {len(ids)} tasks, nothing was saved")

    return [{**task, "id": ids[task["id"]]} for task in solved]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("blind", type=Path, nargs="?")
    parser.add_argument("solved", type=Path, nargs="?")
    parser.add_argument("--model")
    parser.add_argument("--list-models", action="store_true")
    args = parser.parse_args()

    if args.list_models:
        list_models()
        return

    if not (args.blind and args.solved and args.model):
        parser.error("BLIND.json, SOLVED.json and --model are needed")

    bank = json.loads(args.blind.read_text(encoding="utf-8"))
    solved = solve(bank, args.model)

    text = json.dumps(solved, ensure_ascii=False, indent=2)
    args.solved.write_text(text + "\n", encoding="utf-8")

    print(f"{len(solved)} tasks solved by {args.model} on {date.today()}: {args.solved}")


if __name__ == "__main__":
    main()

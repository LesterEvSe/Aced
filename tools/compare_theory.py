"""Checks that every string of a theory file is on its page of the book.

python3 tools/compare_theory.py THEORY.json PAGES_FOLDER

PAGES_FOLDER is made by book_pages.py. The exit code is 1 if a string is missing.
"""

import argparse
import json
import re
import sys
from pathlib import Path


def normalise(text):
    text = text.replace("ﬀ", "ff")
    return " ".join(text.split())


def read_page(folder, page):
    reading_order = (folder / f"p{page}.txt").read_text(encoding="utf-8")
    layout = (folder / f"p{page}.layout.txt").read_text(encoding="utf-8")

    return [normalise(reading_order), normalise(layout)]


def block_strings(block):
    kind = block["kind"]

    if kind == "text":
        return [block["text"]]

    if kind in ("words", "examples", "wrong"):
        return block["items"]

    if kind == "table":
        strings = list(block["columns"])
        for row in block["rows"]:
            strings.extend(row)
        return strings

    raise ValueError(f"unknown kind of block: {kind}")


def is_on_page(string, versions):
    wanted = normalise(string.replace("**", ""))

    if not wanted:
        return False

    # Without this a string with a cut last word would still be found.
    start = r"(?<!\w)" if wanted[0].isalnum() else ""
    end = r"(?!\w)" if wanted[-1].isalnum() else ""
    pattern = re.compile(start + re.escape(wanted) + end)

    return any(pattern.search(version) for version in versions)


def check_section(section, folder):
    versions = read_page(folder, section["page"])
    checked = 0
    missing = []

    for block in section["blocks"]:
        for string in block_strings(block):
            checked += 1
            if not is_on_page(string, versions):
                missing.append(string)

    return checked, missing


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("theory", type=Path)
    parser.add_argument("pages", type=Path)
    args = parser.parse_args()

    data = json.loads(args.theory.read_text(encoding="utf-8"))
    total = 0
    total_missing = 0

    for page in data["theory"]:
        for section in page["sections"]:
            checked, missing = check_section(section, args.pages)
            total += checked
            total_missing += len(missing)

            for string in missing:
                print(f"MISSING {section['source']}, page {section['page']}: {string!r}")

    print(f"{total} strings checked, {total_missing} missing")

    if total == 0 or total_missing > 0:
        sys.exit(1)


if __name__ == "__main__":
    main()

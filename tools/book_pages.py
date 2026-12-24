"""Copies pages of a book exactly, once in reading order and once with the layout.

python3 tools/book_pages.py BOOK.pdf OUTPUT_FOLDER --pages 34-35 40 --offset 12
"""

import argparse
import subprocess
from pathlib import Path


def parse_pages(parts):
    pages = []

    for part in parts:
        first, _, last = part.partition("-")
        last = last or first
        pages.extend(range(int(first), int(last) + 1))

    return pages


def copy_page(pdf, pdf_page, target, options):
    command = ["pdftotext", "-enc", "UTF-8", *options]
    command += ["-f", str(pdf_page), "-l", str(pdf_page)]
    command += [str(pdf), str(target)]

    subprocess.run(command, check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("pdf", type=Path)
    parser.add_argument("output", type=Path, help="a private folder, never this repository")
    parser.add_argument("--pages", nargs="+", required=True, help="printed pages: 34-35 40")
    parser.add_argument("--offset", type=int, default=0, help="PDF page minus printed page")
    args = parser.parse_args()

    args.output.mkdir(parents=True, exist_ok=True)
    pages = parse_pages(args.pages)

    for page in pages:
        pdf_page = page + args.offset

        copy_page(args.pdf, pdf_page, args.output / f"p{page}.txt", [])
        copy_page(args.pdf, pdf_page, args.output / f"p{page}.layout.txt", ["-layout"])

    print(f"Copied {len(pages)} pages to {args.output}")


if __name__ == "__main__":
    main()

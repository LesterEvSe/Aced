# Your own file with theory and tasks

Aced comes without the theory and the exercises of the books. They are protected by copyright, so they are not in this repository, in the app or in a release. Everybody makes this file from their own books, for themselves, and does not share it.

This page describes the way from a book to the file. It has no text from the books.

## The parts of the work

| Step | What happens | Where the rules are |
|---|---|---|
| 1. Copy | The text of a page is taken exactly as it is printed. A scan is copied twice, by two readers who do not see each other's copy, and a script compares every letter | [theory-guide.md](theory-guide.md) |
| 2. Theory | The copy is put into sections. A script searches for every string in the book again. Own explanations stand separately | [theory-guide.md](theory-guide.md) |
| 3. Parts | A big topic is divided into parts of about 5 minutes | [theory-guide.md](theory-guide.md#parts) |
| 4. Tasks | Exercises become tasks that the app can check. The answers come from the key of the book, and every task names the section that proves it | [task-guide.md](task-guide.md) |
| 5. Check | Another model solves the tasks without seeing the answers. A script lists every difference | [task-guide.md](task-guide.md) |
| 6. Join | All files are joined into one JSON file | below |

## Tools

- `tools/book_pages.py` copies the text of pages from a PDF.
- `tools/compare_theory.py` searches for every string of the theory in the book.
- `tools/hide_answers.py` makes a file without answers for step 5.
- `tools/ask_gemini.py` lets Gemini solve such a file. It sends only the sentences of the tasks.
- `tools/compare_answers.py` compares these answers with the key.
- `tools/merge_answers.py` adds an answer that all these solvers found and the file does not list.

## One file

Theory and tasks can be in one file, with one `schema` and one `module`:

```json
{
  "schema": 1,
  "bank_id": "my-books",
  "module": "b2-first",
  "made_by": "book",
  "checked_by": ["book-key"],
  "theory": [],
  "contexts": [],
  "exercises": []
}
```

How to load it: [How to use Aced](how-to-use.md).

Keep the file and everything made from the book in a private place. The folder `content/` is ignored by git for this reason.

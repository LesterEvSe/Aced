# Your own file with theory and tasks

Aced comes without the theory and the exercises of the books. They are protected by copyright, so they are not in this repository, in the app or in a release. Everybody makes this file from their own books, for themselves, and does not share it.

This page describes the way from a book to the file. It has no text from the books.

## Make the file and load it

You have finished theory and task files in `content/b2-first/`. How they are made is described [below](#from-a-book-to-the-task-files).

**1. Make one file.** In the folder of the project:

```sh
python3 tools/join_files.py content/b2-first content/aced-books.json
```

It prints the number of theory pages and tasks. If a name is there twice, it says which one and writes nothing.

To take a task out of the app, do not only delete it from its file: an import never deletes anything. Write its `id` into `content/b2-first/retired.json`:

```json
{ "reason": "Can be solved without the grammar", "retired": ["some-task-01"] }
```

The task stays in its file, but the script leaves it out, and Aced stops showing it. To bring it back, delete the `id` from the list and load the new file.

**2. Copy it to the phone.** Connect the phone with a cable, choose "File transfer" on the phone, and copy `aced-books.json` into its folder **Download**. A cable is better than a messenger, because the text of the books stays with you.

**3. Load it in Aced.** Open **Settings**, press **Import a file** and choose `aced-books.json` in **Download**.

**4. Read the result.** Aced shows the number of new tasks, updated tasks and theory pages. **Not imported** appears only if something was wrong, with the reason for each task. All messages are explained in [How to use Aced](how-to-use.md#load-files).

After that Aced has its own copy, and you can delete the file from the phone. If you change something in the task files, do the four steps again: tasks are updated, and your answers stay.

## From a book to the task files

| Step | What happens | Where the rules are |
|---|---|---|
| 1. Copy | The text of a page is taken exactly as it is printed. A scan is copied twice, by two readers who do not see each other's copy, and a script compares every letter | [theory-guide.md](theory-guide.md) |
| 2. Theory | The copy is put into sections. A script searches for every string in the book again. Own explanations stand separately | [theory-guide.md](theory-guide.md) |
| 3. Parts | A big topic is divided into parts of about 5 minutes | [theory-guide.md](theory-guide.md#parts) |
| 4. Tasks | Exercises become tasks that the app can check. The answers come from the key of the book, and every task names the section that proves it | [task-guide.md](task-guide.md) |
| 5. Check | Another model solves the tasks without seeing the answers. A script lists every difference | [task-guide.md](task-guide.md) |
| 6. Join | All files are joined into one JSON file | [above](#make-the-file-and-load-it) |

## Tools

- `tools/book_pages.py` copies the text of pages from a PDF.
- `tools/compare_theory.py` searches for every string of the theory in the book.
- `tools/hide_answers.py` makes a file without answers for step 5.
- `tools/ask_gemini.py` lets Gemini solve such a file. It sends only the sentences of the tasks.
- `tools/compare_answers.py` compares these answers with the key.
- `tools/join_files.py` makes the one file for the app.
- `tools/merge_answers.py` adds an answer that all these solvers found and the file does not list.

## What stands in the file

Theory and tasks together, with one `schema` and one `module`:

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

Keep the file and everything made from the book in a private place. The folder `content/` is ignored by git for this reason.

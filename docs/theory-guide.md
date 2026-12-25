# How theory gets into the app

**Theory comes only from books, word for word.** Nobody rewrites it, and no model writes it from memory. A simpler explanation is welcome, but it stands below the original, looks different and is called "In simple words".

The text of the books is copyrighted. It is kept in `content/`, which is a separate **private** repository of a person who has the books. This public repository ignores that folder. Book text is never in a pull request, in a shared app file or on a website.

## Books

| Id | Book | Text | Answers | PDF page |
|---|---|---|---|---|
| `murphy5` | Raymond Murphy, *English Grammar in Use*, 5th edition | real text | yes, from PDF page 348 | printed page + 12 |
| `destination-b2` | Malcolm Mann, Steve Taylore-Knowles, *Destination B2: Grammar & Vocabulary* | scan | yes | printed page + 1 |
| `evans-fce2` | Virginia Evans, *FCE Use of English 2*, Student's Book | scan | no, they are in the Teacher's Book | printed page + 1 |

Use Murphy first. Use a scan only for what Murphy does not have: inversion (`destination-b2:27`, `evans-fce2:12`), word formation, collocations.

## Format

One file for one topic: `content/<module>/theory/<topic>.json`. The sentences in this example are invented, `example-book` does not exist. It is also the test fixture `core/src/test/resources/sample-theory.json`.

```json
{
  "schema": 1,
  "module": "b2-first",
  "theory": [
    {
      "topic": "verb-patterns",
      "sections": [
        {
          "title": "Verb + -ing",
          "source": "example-book:12A",
          "page": 34,
          "blocks": [
            { "kind": "text", "text": "Some verbs take the -ing form." },
            { "kind": "words", "items": ["enjoy", "finish", "avoid"] },
            { "kind": "examples", "items": ["My sister enjoys **painting** old chairs.", "Have you finished **packing**?"] },
            { "kind": "wrong", "items": ["not enjoys to paint"] },
            { "kind": "table", "columns": ["-ing", "to"], "rows": [["stop talking", "stop to talk"]] }
          ],
          "simple": "Learn these verbs together with -ing, as one phrase.",
          "simple_uk": "stop talking: припинити говорити. stop to talk: зупинитися, щоб поговорити."
        }
      ]
    }
  ]
}
```

| Field | Rule |
|---|---|
| `title` | A short label for the list of sections. It may be your own |
| `source`, `page` | Where the text is. `page` is the number printed on the page |
| `blocks` | Only exact text of the book, in the order of the book. `**` marks the grammar form and is the only thing that may be added |
| `parts` | Optional, next to `sections`. See below |
| `simple`, `simple_uk` | Your own words, optional. `simple_uk` only where a difference is easy to miss |

- A part may be left out, for example a caption of a picture. Then the text before and after it are separate blocks. Never join them or repair the grammar between them.
- Do not mix two books in one section. Make two sections.

### Parts

A big topic is divided into parts of about 5 minutes. `parts` stands next to `sections`:

```json
"parts": [
  { "title": "Verbs that take -ing", "sources": ["example-book:12A", "example-book:12B"] }
]
```

- Every section belongs to exactly one part. The order of the parts is the order of learning, and inside a part the sections keep the order of the page.
- A part has 300 to 900 words and at least 10 tasks where this is possible. Usually it is one unit of the book. Join smaller pieces with the neighbour that fits best.
- `title` is a short name in your own words. It says what the user will be able to use, not the number of the unit.
- The first `source` of a part is its name in the database, so do not change it later.
- Every `source` stands only once in a topic. If a page has several sections, the second one gets `#2`, the third one `#3`: `example-book:p34`, `example-book:p34#2`. The app does not show this number. Tasks use the same `source` as the section that proves them.

## How to be sure that it is exact

1. **Real text (Murphy):** a script copies the page from the PDF. After the file is made, a second script takes every string in `blocks`, removes `**` and searches for it on the named page. One missing string is an error.
2. **Scans:** two independent readings of the page picture, each without seeing the other. A script compares them letter by letter. Every difference is checked in the picture at a higher resolution.
3. A person reads each finished page once, next to the book.

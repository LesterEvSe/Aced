# How to make tasks

This guide is for people and for language models. It describes the task files of Aced and how to make tasks that are really correct. The app grows by loading such files, so a good file is worth more than a big one.

- The books are the only source of truth. How their text gets into the app: [theory-guide.md](theory-guide.md)
- Why things are done this way: [PLAN.md](../PLAN.md)

## Where files go

| Folder | Repository | Contains |
|---|---|---|
| `bank/<module>/` | this one, public | Tasks that are generated or written by hand. They are part of the app |
| `content/<module>/tasks/` | a separate **private** one | Tasks copied from books. They are loaded into the app from a file |

Both use the same format. A task with `"origin": "book"` in `bank/` is an error, because books are copyrighted. Changing a few words of a book sentence does not make it yours: write a new sentence.

One file has one topic and up to 60 tasks. Its name is `<topic>-<number>.json`, for example `conditionals-02.json`.

## Format

This example is also the test fixture `core/src/test/resources/sample-bank.json`.

```json
{
  "schema": 1,
  "bank_id": "sample",
  "module": "b2-first",
  "made_by": "person",
  "checked_by": ["claude", "gemini"],
  "contexts": [
    {
      "id": "sample-text-1",
      "title": "Release day",
      "text": "Our team decided {{1}} the release, because nobody felt like {{2}} through the night."
    }
  ],
  "exercises": [
    {
      "id": "sample-01",
      "topic": "verb-patterns",
      "type": "choice",
      "prompt": "We can't afford ____ another car this year.",
      "options": ["to buy", "buying", "buy", "to buying"],
      "answer": "to buy",
      "rule": "afford + to + infinitive",
      "source": "murphy5:54A",
      "origin": "generated"
    },
    {
      "id": "sample-02",
      "topic": "verb-patterns",
      "type": "gap",
      "prompt": "She admitted ____ (break) the window.",
      "accepted": ["breaking", "having broken"],
      "rule": "admit + -ing",
      "source": "murphy5:53A",
      "origin": "generated"
    },
    {
      "id": "sample-03",
      "topic": "wish-unreal",
      "type": "gap",
      "prompt": "I'd rather you [[don't]] tell anyone yet.",
      "accepted": ["didn't"],
      "rule": "would rather + another person + past simple",
      "source": "murphy5:59D",
      "origin": "generated"
    },
    {
      "id": "sample-04",
      "topic": "prep-ing",
      "type": "kwt",
      "prompt": "I am excited about seeing you soon.",
      "keyword": "FORWARD",
      "gap": "I am ____ you soon.",
      "accepted": ["looking forward to seeing"],
      "rule": "look forward to + -ing: тут to є прийменником",
      "source": "murphy5:60C",
      "origin": "generated"
    },
    {
      "id": "sample-05",
      "topic": "verb-patterns",
      "type": "gap",
      "context_id": "sample-text-1",
      "gap_no": 1,
      "prompt": "(postpone)",
      "accepted": ["to postpone"],
      "rule": "decide + to + infinitive",
      "source": "murphy5:54A",
      "origin": "generated"
    },
    {
      "id": "sample-06",
      "topic": "verb-patterns",
      "type": "gap",
      "context_id": "sample-text-1",
      "gap_no": 2,
      "prompt": "(work)",
      "accepted": ["working"],
      "rule": "feel like + -ing",
      "source": "murphy5:62A",
      "origin": "generated"
    }
  ]
}
```

### The file

| Field | Required | Meaning |
|---|---|---|
| `schema` | yes | Always 1 |
| `bank_id` | yes | Name of this set of tasks. Lowercase letters, digits and hyphens |
| `module` | yes | The exam, for example `b2-first`. Its topics and formats are in `bank/<module>/module.json` |
| `made_by` | yes | `person`, `book`, or the name of the model |
| `checked_by` | yes | Who solved **every** task in this file and agreed with the answers: `book-key`, `claude`, `gemini`, `person`. An empty list means that nobody did |
| `contexts` | no | Texts with several gaps |
| `exercises` | yes | The tasks |
| `retired` | no | The ids of old tasks that Aced should not show any more. Their answers stay |

### A task

| Field | Required | Meaning |
|---|---|---|
| `id` | yes | Unique. Lowercase letters, digits and hyphens. Never reuse an old one: the app keeps the history of answers by `id` |
| `topic` | yes | One of the topics of the module |
| `type` | yes | The format: `choice`, `gap` or `kwt` (key word transformation) |
| `prompt` | yes | See below |
| `options`, `answer` | `choice` | 2 to 5 different options. `answer` is the exact text of one of them |
| `accepted` | `gap`, `kwt` | All correct answers. The first one is shown as the main answer |
| `keyword`, `gap` | `kwt` | The key word, and the second sentence with one `____` |
| `context_id`, `gap_no` | no | Link to a text and to its `{{n}}` marker. Always used together |
| `rule` | yes | One line on why the answer is right, in your own words. English, or Ukrainian where a difference is easy to miss |
| `source` | yes | The place in a book that proves the answer: `<book>:<unit><part>`, for example `murphy5:53A`, `destination-b2:17`, or `<book>:p<page>` for lists, for example `destination-b2:p198`. If the page has several sections in the theory, `#2` or `#3` names the second or third one: `destination-b2:p198#2` |
| `origin` | yes | `book`, `generated` or `manual` |
| `copied_from` | `book` | The exercise in the book, for example `murphy5:53.2/4` |

### Prompts

- `choice` and `gap` without a text: exactly one `____`, or for `gap` exactly one `[[...]]`.
- `[[...]]` marks a mistake. The user types the replacement for the marked words.
- Words in brackets are put into the right form: `(break)` becomes *breaking* or *to break*. The user does not add a subject.
- **No hints about the form.** The exam has none, so never name a tense or a form in brackets, and never offer the small words to choose from: write `(go)`, not `(go; past simple or past continuous)`, and `____`, not `____ (in, at or on)`. If more than one form is correct without a hint, put all of them into `accepted`.
- A note stays only if nobody can find the answer without it: the word itself (`fast or quick`), a meaning, or `positive or negative`.
- If only a few words fit a gap, list all of them in `accepted`. If the list has no end, as in *She refused ____.*, write the verb in brackets. For a task from a book the verb comes from the key.
- With a text: `prompt` is a short hint and has no marker.
- `kwt`: `prompt` is the first sentence. Every accepted answer has the key word unchanged and is 2 to 5 words long. A contraction is two words, but `can't` is one.

The app compares answers without looking at capital letters, extra spaces and the last full stop. It understands `don't` and `do not` as the same, but not `'d` and `'s`, because they can mean different things. So list both `I'd rather stay` and `I would rather stay`.

## What makes a task good

1. **The book proves it.** Read the part of the book named in `source`. If it does not say what the task needs, there is no task.
2. **One correct answer, or all of them are listed.** Try every other tense, modal verb, article and contraction in the gap. If something else also fits, add it to `accepted` or add words that exclude it.
3. **The sentence decides, not a guess.** The words around the gap must show time, person and meaning. *She ____ (live) here for years* is bad: *has lived*, *has been living* and *had lived* all fit.
4. **Wrong options are wrong because of the grammar.** In `choice` every other option breaks a rule that you can name. "Sounds strange" is not a rule, and neither is "has another meaning". If somebody can choose the answer without knowing the topic, it is not a task for a grammar topic. In a vocabulary topic the meaning may decide.
5. **A `kwt` keeps the meaning.** Nothing is added or lost between the two sentences, including time, negation and who does it.
6. **B2 level.** Common words, natural sentences, at most about 20 words.
7. **Different from the others.** New situations and verbs, not the same sentence with another name.
8. **Neutral.** No real people, politics, religion or private data.
9. **Nothing from later topics.** The answer needs only grammar of its own topic and of the topics before it in `module.json`. *Oleh ____ (paint) the fence when his boss called* needs the past continuous, so it cannot stand in a topic about the present.

## How to be sure

A program can prove that a file is well formed. **No program can prove that a grammar answer is the only correct one.** What works is several independent solvers who do not see the answers: a doubtful task gets different answers from them. This makes mistakes rare, not impossible, so the app also has the buttons "My answer is also correct" and "This exercise is broken".

| Step | Who | What | A task goes on if |
|---|---|---|---|
| 1. Make | Model A or a person | Writes tasks from the text of the book with prompt 1 | the maker solved it again and got the same answer |
| 2. Format | The program | All rules from "Format" | there are no errors |
| 3. Solve blind | Model B, then model C from another company | Solve the tasks **without** `answer`, `accepted`, `rule` and `source`, with prompt 2 | the answer is in `accepted`, and the solver found no other correct answer |
| 4. Judge | Model B or C | Gets every task where somebody disagreed, together with the text of the book, prompt 3 | the book clearly supports one side |
| 5. Decide | A person | Only tasks that are still doubtful | the person agrees. Otherwise delete the task |

- The maker never checks its own tasks in steps 3 and 4. Start a new chat for every role.
- Tasks from a book with an answer key: the key replaces step 1, all other steps stay. Copying mistakes happen too.
- If in doubt, delete. Ten sure tasks are better than thirty doubtful ones.
- Write in `checked_by` only who really solved all tasks that are left in the file.

## Prompts

Replace the parts in `<...>`. The app makes prompt 1 by itself on the **New tasks** screen.

### 1. Make tasks

```text
You write grammar tasks for the exam <exam>. Accuracy matters more than quantity.

The ONLY source of truth is the text between BOOK and END. Do not use any rule that is not in it.
If the text is not enough for <number> tasks, make fewer.

BOOK <source, for example murphy5:53A>
<exact text of this part of the book>
END

Make <number> tasks. Topic: <topic id>. Formats: <formats>.
Write new sentences. Do not copy sentences from the text and do not repeat these: <existing prompts>

<the format rules of these formats and one correct example>

Rules for every task:
- "source" names the part of the text that proves the answer.
- Exactly one answer is correct, or "accepted" lists every correct one, with contractions and full forms.
- The sentence itself must exclude other tenses and meanings.
- In "choice", you can name the rule that each wrong option breaks.
- The answer needs no grammar that the text does not explain.
- B2 vocabulary, at most 20 words, no real people.

Before you answer, test yourself:
1. Cover the answers and solve every task again as a student.
2. For each gap, try at least three other forms. If one also fits, fix the task.
3. Delete every task you are not completely sure about.

Reply with one JSON file only, without any other text.
```

### 2. Solve without the answers

```text
You are a strict Cambridge examiner solving a test. You do not get the answers, and some tasks may be bad.

For each task give:
- "id"
- "answers": every answer that is fully correct in standard British English, the best one first
- "doubt": empty, or one sentence on why the task is unclear, has several meanings or is not natural English

Do not guess what the author wanted. If two answers are correct, list both.
Reply with one JSON list only.

<tasks without answer, accepted, rule and source>
```

### 3. Judge a disagreement

```text
Two solvers disagree about a grammar task. Decide only from the text of the book.

BOOK <source>
<exact text>
END

TASK <the full task>
OTHER ANSWER <the answer of the solver and the doubt>

Reply with one of these words and one sentence that quotes the text:
KEEP - only the listed answers are correct
ADD - the other answer is also correct and must be added to "accepted"
DELETE - the text does not decide it, or the task is unclear
```

## Before you send a contribution

1. The file is in `bank/<module>/` and has no text from a book.
2. `scripts/check.sh` passes.
3. `checked_by` names at least one solver who is not the maker.
4. The pull request says which books you used and how many tasks were deleted during the check.

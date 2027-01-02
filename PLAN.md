# Aced: plan

An offline Android app for people who prepare for English exams. First you read the rule exactly as it is in the book, then you practise it. The app checks the answers, shows how strong each topic is, and decides what to practise next. It grows by loading files with new tasks.

The name means "got a top mark". *Ace* is also the Ukrainian word «ас», an expert, so the first two letters of the logo are green. The name is always written in English letters, because people search for it, and GitHub and Android accept nothing else in their names.

This file is the full plan: decisions, rules and steps. If something here is wrong, change the plan first and the code second.

## Progress

**Next:** version 0.4.0, steps 12d to 12k: all grammar and vocabulary of B2, so well that this part of the Ukrainian exam ЄВІ is solved without a mistake. Steps 13 to 15 come after it.

- [x] Step 0. Plan, design, guides, work rules
- [x] Step 1. Project skeleton, scripts, data, import
- [x] Step 2. Answer checking
- [x] Step 3. Topic strength, grades, repetition, choice of tasks
- [x] Step 4. Books: theory and tasks for block 1. *The user reads the theory while learning and reports anything that looks wrong*
- [x] Step 5. Screens for learning
- [x] Step 6. New tasks with a language model
- [x] Step 7. Backup and restore
- [x] Step 8. Statistics
- [x] Step 9. Reminders
- [x] Step 9b. Small parts and automatic learning.
- [x] Step 10. Phone and first release. *Version 0.1.0 is published and on the phone (26 December)*
- [x] Step 11. Books: all other topics. *Done on 27 December 2026: everything from Murphy, all units, reviews and both progress tests of Destination B2, and inversion from Evans. The rest of Evans is left out: it has no key and repeats the same topics. Together with step 12 there are 7,739 tasks. All were solved by a second model without the answers; for about 125 tasks in 12 shared texts it could see answers of other gaps, so there this check was weaker. The check with Gemini covers a part and can go on later*
- [x] Step 12. Close the gaps of B2: 48 more units of Murphy. *26 December: 8 new topics and 8 more units in old topics, 1,525 tasks, all solved by a second model without the answers, the key was never wrong. Gemini's check follows*
- [x] Step 12b. A path that fits the user: level test, tests with grades, groups with names. *The update from 0.2.0 was tested with 783 answers, nothing was lost (27 December)*
- [x] Step 12c. Fairer tasks. *28 December 2026, after 330 answers of the user: 63 choices that need no grammar are taken out, "have and have got" stands after the past and the perfect, two new rules in the task guide. Version 0.3.2*
- [ ] Step 12d. Blocks and the new file format
- [ ] Step 12e. The checker
- [ ] Step 12f. Learning words
- [ ] Step 12g. Irregular verbs, spelling, links in the theory
- [ ] Step 12h. Words of B1 and B2
- [ ] Step 12i. ЄВІ practice
- [ ] Step 12j. Screens
- [ ] Step 12k. Everything together, version 0.4.0
- [ ] Step 13. Reading and whole exam parts
- [ ] Step 14. The exam C1 Advanced
- [ ] Step 15. Show that it is C1

Update this section at the end of every step.

## 1. Decisions

| Question | Decision |
|---|---|
| Goal | The paper *Reading and Use of English*, up to a confident C1. The way there is in steps 11 to 15. Writing and listening are not planned |
| Theory | Only from books, word for word. A simpler explanation stands below it and looks different. The only change allowed in copied text: a mention of a place that the app does not have is taken out |
| Words | The one exception: meanings, examples and tasks of single words are written by one model and checked by another that does not see the answers. If they contradict a book, the book wins |
| Tasks | Made only from what the books say. Every task names the place in the book that proves its answer |
| First tasks | Copied from the books, because they have answer keys. Generated ones come later |
| Copyright | Book text and tasks from books are kept in a private repository, in the ignored folder `content/`. The public one has the app and our own tasks |
| Growth | Tasks, theory and exams are files, not code. A new topic or exam needs no change in the code, only a new task format does |
| Precision | One model makes a task, others solve it without seeing the answer: Claude and Gemini. The user decides the rest |
| Look | Only a dark theme, see [docs/design.md](docs/design.md) |
| Language | English. Ukrainian only where a difference is easy to miss |
| Statistics | From correctly solved tasks. A topic gets weaker if it is not practised |
| Grades | ECTS letters for every topic, from the last 50 answers. Mastered from A, which is 90%. Percentages are rounded down |
| Licence | MIT for the code and our own tasks |

## 2. How the work goes

1. One step at a time, in the order of section 11. Step 4 may run next to steps 2 and 3.
2. Build only what this plan asks for. Section 12 lists later ideas: keep the design open for them, but write no code for them.
3. If something is unclear or contradictory, ask the user. Do not guess.
4. Write the tests of section 10 before or together with the code.
5. After each step: run `scripts/check.sh`, update Progress, commit, and give a short report on what works, what does not, and what was not tested on a real phone.
6. `docs/architecture.md` is created in step 1. It says where things are, what must stay true and which files a change touches. Update it in the same commit as the code.

### Commits

Messages follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/): `type(scope): description`, in lower case, without a full stop. One commit for one purpose.

- Types: `feat`, `fix`, `docs`, `test`, `refactor`, `build`, `chore`, and `content` for task files.
- Scopes: `core`, `app`, `bank`, `tools`. The scope is optional.
- Claude helps with every commit of this project, so each of them ends with this line:

```text
Co-Authored-By: Claude <noreply@anthropic.com>
```

The user pushes. Commits are signed, never turn that off.

## 3. Technical limits

- Kotlin, Jetpack Compose, Room, WorkManager, kotlinx.serialization. The versions and the scripts come from the user's project MusicApp: JDK 21, Gradle 9.9.4, Android Gradle Plugin 9.5.3, Kotlin 2.5.0.
- App ID `app.aced`. Never change it: Android would see a different app without your history.
- `minSdk 26`. Phone layout, portrait.
- Two modules:
  - `:core`: plain Kotlin without Android. Reading and checking of files, task formats, answer checking, strength, repetition, choice of tasks, prompts. The clock and the random generator are passed in, so tests always give the same result.
  - `:app`: screens, Room, files, notifications.
- No server, accounts, analytics or ads. The merged manifest must not contain the `INTERNET` permission.
- It must build from the command line: `scripts/install.sh`.
- Text of the interface is in `strings.xml`. Code, comments and commits are in English.
- "Day" always means the local date on the phone.

### Folders

| Folder | Contains |
|---|---|
| `core`, `app` | The two modules |
| `bank/<module>/` | `module.json` and our own tasks. Built into the app |
| `content/` | A separate private repository: theory and tasks from books, Gemini reports. The public one ignores it |
| `tools` | Python scripts for books and checks. They run on the computer, not in the app |
| `scripts` | Setup, install, check, release |
| `docs` | Design, guides, architecture |

## 4. Content

The formats and the rules for good content are in two guides. They are part of this plan:

- [docs/task-guide.md](docs/task-guide.md): the format of tasks, what makes a task good, how several models check it, ready prompts.
- [docs/theory-guide.md](docs/theory-guide.md): exact text from books, its format, how it is checked.

### 4.1 Modules

A module is one exam. `bank/b2-first/module.json` describes the first one:

```json
{
  "schema": 1,
  "module": "b2-first",
  "name": "B2 First",
  "books": [
    { "id": "murphy5", "title": "English Grammar in Use, 5th edition", "author": "Raymond Murphy" }
  ],
  "types": ["choice", "gap", "kwt"],
  "kwt_words": { "min": 2, "max": 5 },
  "open_at_start": ["present-tenses"],
  "blocks": [{ "id": "grammar", "name": "Grammar" }],
  "groups": [{ "id": "ing-to", "name": "-ing and to", "block": "grammar" }],
  "topics": [
    { "id": "verb-patterns", "name": "Verb + -ing / to", "group": "ing-to", "start": 0, "sources": ["murphy5:53", "destination-b2:17"] }
  ]
}
```

Topics are read from this file and are not written in the code. Version 1 has one module, so there is no screen for choosing one, but every task, theory page and attempt stores its module.

A *block* is a big part of the exam with its own path, progress and start button: Grammar and Vocabulary, later Reading. Every group belongs to one block. A topic can move to another group: its id and the ids of its tasks and parts stay, so its history stays too.

### 4.2 Task formats

Each format is one class in `:core` with one interface: check the fields, check an answer, explain a wrong answer, give the format rules for the prompt with an example. In `:app` it has one piece of screen. A new format is added in these two places and nowhere else.

### 4.3 Import

- Three ways: the system file picker, "Share" or "Open with" from another app, and **Paste** for the reply of a language model. Other apps may send JSON as `text/plain` or `application/octet-stream`, so look at the content, not at the MIME type. In pasted text, ignore everything around the JSON, such as a code fence.
- The app recognises tasks and theory by the content of the file. One file may have both, with one `schema` and one `module`. Then a mistake on one side does not stop the other. The reply of a language model with theory in it is refused.
- Check each task separately. Import the good ones, and list every rejected one with its `id` and the reason.
- Reject a task if a required field is missing, the topic, the format or the text is unknown, the prompt breaks the guide, `source` is not written as in the guide, or its `id` repeats inside the file.
- For `kwt` also reject it if an accepted answer does not have the key word as a whole word, or has the wrong number of words (counting rules in 5.2).
- Theory is imported only as a whole page. A page with an unknown topic or an unknown kind of block is rejected.
- If the file is not valid JSON or `schema` is not 1, import nothing and say why.
- An existing `id` updates the task and keeps its history. A theory page replaces the old page of that topic.
- A file can have a list `retired` with the ids of tasks that Aced should not show any more, because an import deletes nothing. The attempts at them stay, and they count for the topic, the statistics and the streak, but not for the result of a part. A task that comes with a later file is back.
- **Share tasks and theory** in Settings makes one file with everything of this exam and opens the share menu of Android. It has tasks from language models too, but no answers, disputes or settings. Another Aced imports it like any file.
- Before every import from a file the app keeps a copy of all tasks and theory, the last three different ones. **Previous versions** in Settings brings one back with a normal import: replaced tasks and pages return, later tasks and all answers stay.
- After an import, a topic or a part that was not in the app before has the mark "New" until the user opens it for the first time. The first import into an empty app marks nothing.
- The tasks of `bank/` are built into the app. They are imported at the first start and again after an update that changed them.

**One file, six lists.** A file for the import has any of these lists. New tasks, words and exams need no update of the app.

| List | Contains |
|---|---|
| `theory` | Pages of theory, one for each topic |
| `exercises` | Tasks |
| `texts` | Longer texts with gaps, used by tasks. In old files the list is called `contexts`, and that is still read |
| `words` | Words, each with its tasks, see below |
| `exams` | Sets in the format of an exam: a name and the ids of its texts in order. Their gaps are ordinary tasks with a topic |
| `retired` | Ids of tasks that are not shown any more |

A word has an id, the word, the part of speech, the level, the theme, the meaning, an example, common partners, the Ukrainian translation, and at least two tasks in different sentences: one `choice` and one `gap`. The reader turns them into ordinary tasks of the topic `words`, so answers, disputes, statistics and the backup work as for every task. A word with a mistake in it is rejected whole.

In `content/` the sources are `grammar/<topic>/`, `vocabulary/<theme>/`, `exams/yevi.json`, and later `reading/`. A script joins them into one file.

### 4.4 New tasks with a language model

The app has no internet, so it prepares a prompt and the user takes it to a chat with a model.

1. The screen **New tasks** has two modes:
   - **Auto** (default): the app chooses. Topics: open topics with fewer than 10 unseen tasks, the weakest first, at most three. If there are none, the weakest open topic. Formats: all formats of the module, mixed.
   - **My choice**: the user chooses topics and formats.
   The number of tasks is 10, 20 (default) or 30.
2. **Copy prompt** puts prompt 1 from the task guide on the clipboard. It has the exact text of the theory for these topics as the only source of truth, the rules of the chosen formats, one correct example for each, the allowed `source` values, up to 50 existing sentences to avoid, and the order to solve every task again before answering.
3. If a chosen topic has no theory in the app, there is no prompt for it. The screen says: "Import the theory first".
4. **Paste reply** checks the tasks as in 4.3 and shows them with their answers. The user can remove tasks and then presses **Add**. A task with the same sentence as an existing one is marked and not added.
5. **Copy checking prompt** puts prompt 2 from the guide on the clipboard: the same tasks without answers, for another model. **Paste check** marks every task where the other model gave a different answer or a doubt. These are switched off, and the user decides.

## 5. Answer checking

### 5.1 Comparison

`choice`: the selected option equals `answer`.

`gap` and `kwt`: the answer is correct if it equals any accepted variant after both are normalised:

1. Replace curly apostrophes with `'`.
2. Trim, collapse repeated spaces, convert to lower case.
3. Remove `.`, `!` or `?` at the end.
4. Expand unambiguous contractions: `won't` → `will not`, `can't` → `cannot`, `can not` → `cannot`, `shan't` → `shall not`, other `n't` → ` not`, `'re` → ` are`, `'ve` → ` have`, `'ll` → ` will`, `i'm` → `i am`.
5. Leave `'d` and `'s` as they are, because they are ambiguous. The bank lists such variants explicitly.

There is no tolerance for typing errors: a spelling mistake makes the answer wrong, as in the exam.

### 5.2 Feedback for wrong `kwt` answers

If a `kwt` answer is wrong, show the first reason that applies:

1. The key word is missing or was changed.
2. The answer is not 2 to 5 words long.
3. The answer does not match.

Counting words: split on spaces. A contraction counts as two words, but `can't` counts as one. `'s` counts as a contraction only after a pronoun or after *that, there, here, what, who, where, how, let*. Otherwise it is a possessive and adds nothing.

### 5.3 Answer screen

- Accepted answers, the rule and the name of the topic are never visible before the user answers.
- Turn off autocorrect, suggestions and automatic capitals in the answer field. Otherwise the keyboard fixes the mistakes.
- The action key of the keyboard submits. An empty answer cannot be submitted.
- With a text, the current gap is highlighted and the other gaps look like `(2) ____`. Never show answers to other gaps.
- After the answer, show: correct or wrong, the user's answer, all accepted answers, the rule, a link to the theory section with the same `source`, and **Next**.
- Save the attempt **before** showing the result, so that closing the app loses nothing.

### 5.4 Disputes and bad tasks

After the result the user can press:

- **My answer is also correct** (only after a wrong `gap` or `kwt` answer). The attempt becomes *disputed* and is left out of strength, grade and repetition until it is decided. A list of disputed answers offers *accept* (counts as correct, and the answer is added to `accepted`) and *reject* (counts as wrong).
- **This exercise is broken**. The task is never shown again and all its attempts are left out. A list in the settings can undo this.

## 6. Data

Attempts are a log that only grows. Never edit or delete them. Strength, grades, repetition dates and statistics are calculated from the log, the disputes and the hidden tasks. Calculated values may be stored for speed, but it must be possible to build them again.

An attempt stores: id, time, local date, task id, module, topic, format, mode (`daily` or `series`), the text of the answer, whether it was correct, and the time spent in seconds. From 0.4.0 `mode` can also be `words`, `check` or `exam`. Time counts only while the app is on the screen, up to 300 seconds.

## 7. Learning logic

### 7.1 Rated attempts

An attempt is *rated* if it is the first attempt at that task, or if at least 14 days have passed since the previous attempt at it. Only rated attempts change the accuracy of a topic. This way remembered answers do not raise it.

### 7.2 Strength of a topic

```
accuracy = (sum(w * c) + s + 1) / (sum(w) + 5)        w = 0.5 ^ (n / 30)
memory   = 1                           for the first 7 days, then
           0.5 ^ ((d - 7) / 60)
strength = accuracy * memory
```

- The sums run over the rated attempts of the topic. `c` is 1 for a correct answer and 0 for a wrong one. `n` is the number of newer rated attempts in this topic.
- `s` is the starting value of the topic from section 9.
- `d` is the number of days since the last correct answer in this topic, in any mode, also in a repetition. Without a correct answer, `memory` is 1.

What must always be true: a correct answer never lowers the strength, a wrong answer never raises it, and without practice it never rises. In the first version of this plan old answers lost their weight with time, and a weak topic became "better" without practice.

A topic is *fading* when `memory` is below 0.9, which is from day 17 without a correct answer.

### 7.3 Grade and mastery

The *grade* of a topic is the share of correct answers in its last 50 rated attempts. The letters are the ECTS grades with the borders that many Ukrainian universities use. A+ is not an ECTS grade: it marks the user's goal at the university.

| Grade | From | Correct answers of 50 | Meaning |
|---|---|---|---|
| A+ | 96% | 48 | Mastered, the goal |
| A | 90% | 45 | Mastered |
| B | 82% | 41 | Very good, not mastered yet |
| C | 74% | 37 | Good |
| D | 64% | 32 | Satisfactory, about a pass in B2 First |
| E | 60% | 30 | Just enough |
| FX | 35% | 18 | Not enough, more practice is needed |
| F | below 35% | 17 or fewer | Read the theory again |

- A topic is *mastered* while its grade is A or A+.
- The app always shows the letter with the percentage, for example `A 92`.
- With fewer than 50 rated attempts there is no grade. The app shows how many there are, for example "31 of 50 answers".
- The grade can go down. A correct answer never lowers it, and a wrong answer never raises it.
- While a topic is fading, the app shows "fading" instead of the grade. One correct answer in the topic brings the grade back.
- The grade says how well the user knows a topic. The strength decides what to practise next. They stay separate, because the strength stops at about 92% even if every answer is correct.

**Rounding.** Every percentage in the app is rounded down: 31.9% is shown as 31%. A border counts only when it is fully reached. Calculate shares from whole numbers (`100 * correct / all`), so that a rounding error of the computer cannot take a point away.

A topic *needs new tasks* when it has fewer than 10 unseen tasks.

### 7.4 Repetition

- Steps: 1, 3, 7 and 14 days.
- A wrong answer in any mode puts the task on the first step, due tomorrow.
- A correct answer to a task that is due moves it to the next step. After a correct answer on the 14-day step it leaves repetition.
- A correct answer to a task that is not due changes nothing here.
- At most 30 repetitions per day, the oldest due date first. The rest stay due. Never show how many are waiting: a growing number makes the user quit.

### 7.5 Open topics

The user switches topics on and off in the topic list. Only open topics are used in daily sessions. At the first start the topics from `open_at_start` are open.

### 7.6 Daily session

Only tasks, without theory. The app decides which ones. The user chooses only the size: 10 (default), 30, or no limit. "No limit" gives sets of 10 until the user stops.

For a set of N tasks:

1. *Repetition*: `round(0.2 * N)` tasks that are due.
2. *New*: `round(0.2 * N)` unseen tasks from the open topics of the last group (section 9) that has any unseen tasks.
3. *Weak*: all other places. For each place draw a part of an open topic with a probability proportional to `1 - strength` of the part, then take an unseen task from it. So a forgotten part comes back by itself, and a learned one comes rarely.

If a part cannot be filled, *weak* takes its places. If no unseen tasks are left, use the tasks seen longest ago. No task appears twice in a set. Shuffle the set.

### 7.7 Series 10/10

Here the user decides. They pick the whole topic, open or not, or one or more of its parts, and a format: "Any" (default) or one of them.

- The set has 10 tasks: unseen first, then those seen longest ago. If there are fewer than 10, use all of them.
- If every answer is correct, the series is complete.
- Otherwise the next set has the tasks answered wrongly, filled up to 10 with unseen ones, then with those seen longest ago.
- After three unsuccessful sets in a row, offer the theory page before the next set.

### 7.8 Parts

A topic is too big for one sitting, so its theory is divided into *parts*. One part is about 5 minutes of reading and has its own tasks.

- The theory file lists the parts, see the theory guide. Each section belongs to exactly one part, and a task belongs to the part that has the section with the task's `source`.
- A theory page without a list of parts, or a topic without theory, is one part.
- Usually a part is one unit of Murphy: 300 to 900 words and at least 10 tasks. Smaller pieces are joined with a neighbour.
- A part is *started* when the user is at the end of its theory or has answered a task of it. A new part is one that is not started.
- The *result* of a part is the share of correct answers in its last 20 rated attempts, shown as in 7.3. Before that the app shows the number, for example "12 of 20 answers". A part with fewer than 20 tasks needs only as many answers as it has tasks.
- A part is *learned* while its result is 90% or more and it is not fading. The strength of 7.2 is not used for this: with 20 correct answers in a row it is only 81%.
- To choose what is weak, the strength of 7.2 is calculated for the part from the attempts at its tasks, with the starting value of its topic.
- The user can mark the theory of a part, of several or of a whole topic as *completed* with a checkbox: on Today, at the end of the theory and in the list of parts. Next to it one line says what it does. The same checkbox takes the mark back. Then a session starts with tasks. The mark changes no result: a part is learned only by answers.
- The app shows and saves the present place in a part, as a percentage: 0% at the top, 100% at the end. It goes down when the user goes back, so a swipe to the end by accident does no harm. The time to read is calculated with 120 words a minute. The progress of a topic is the number of its learned parts, for example "4 of 9 parts".

### 7.9 Learning session

The main button on Today. The app decides everything, and the session takes about 15 minutes.

1. *Read*: one part. It always comes first, so the user never has to find out what to learn. It is left out only if the user marked the theory of the part as completed. A part with 90% or more is learned, so it comes back only as repetition. An A in the topic is not enough: it can come from other parts.
2. *Practise*: 10 tasks. 7 are from this part, chosen as in 7.7, and up to 3 from earlier parts of the topic that the user has started, drawn by `1 - strength`. In one part most answers can have the same form, so without them the user would not have to choose. The first part has 10 tasks of its own.
3. *Repeat*: up to 5 tasks. First those that are due (7.4), then tasks from started parts, drawn by `1 - strength` of the part. A learned part gets a place only if no other started part has tasks. If learned parts are fading, 2 of the 5 places are kept for them, the longest without a correct answer first, so that many due tasks cannot push them out. At the first start there is nothing to repeat, and this step is skipped.

Which part is read:

1. A started part of the current topic whose last 10 rated answers are less than 70% correct, or that has fewer than 7 of them, if it still has 5 unseen tasks. So nobody gets stuck in one part.
2. Otherwise the next new part of the current topic.
3. If the current topic has no new part, its *topic test* (7.11) instead of reading and practice. After it the next topic becomes current. After the last topic of a group comes the *block test*.

The current topic is the first topic on the *path* (7.10) that has tasks and is not finished (7.11). If it is closed, the session opens it. When every topic is finished, a session has 15 tasks: up to 5 to repeat, the others from the weakest parts.

The user can stop after any step, and every answer counts. The next session starts with a new choice.

Today has only one button for a session, **Start**. A user who wants to learn only chosen topics has *Only tasks* (7.6) with 10, 30 or no limit and the link to choose topics, and the page of a topic, where every part can be read and practised (7.7).

### 7.10 Path and level test

The *path* is the order in which **Start** teaches the topics. Without a level test it is the order of section 9, from basic to hard: nobody meets the future perfect before the present simple.

The *level test* finds out what the user knows already. Today offers it until it is finished or declined, and Settings starts it again.

- It has 2 tasks of every topic with tasks, from two different parts if possible, unseen first, and gaps before choices, because a choice can be guessed. They come in the order of the path. With all topics this is about 60 tasks.
- It shows no theory. The user can stop at any time and go on later.
- The answers are normal attempts: they count for the goal, the statistics and the strength. But they do not make a part *started*, so a session still begins with the first part of the topic, and a wrong answer is repeated only after its part was started.
- A topic with both answers correct goes to the end of the path. It is not removed, because two correct answers can be luck. All other topics keep their order.
- A topic without a result, for example one that came with a later file, stays in its place.

### 7.11 Tests

A part is small, so the user also needs a check of everything together, with a grade.

| Test | Tasks | When |
|---|---|---|
| Topic | 20 from all its parts, at least one of each | In a session after the last part, or at any time from the topic |
| Block (a group of section 9) | 30 from all its topics, at least two of each | In a session after its last topic, or at any time from **Topics** |

- The places are spread evenly over the parts or topics. Unseen tasks first, then those seen longest ago. With fewer tasks, the test has all of them.
- The result is a letter and a percentage as in 7.3, counted only from this test. Disputed and hidden tasks do not count. The app keeps every result with its date and shows the latest and the best one. A test that was left before the end has no result, but its answers count as always.
- The set result also shows the correct answers of each part or topic, for example "3 of 4", so the user sees what is weak.
- A topic test is passed with an A, 90%: 18 of 20, the same border as for a learned part. Then the topic is finished.
- If it is not passed, the parts with mistakes, at most the three weakest, are taught once more, and then comes a second test with other tasks. After the second test the topic is finished in any case, so nobody gets stuck. Its weak parts come back in the repetition.
- *Fading.* A test result is never changed, but it can get old. While a topic is fading (7.2), its last test shows "fading" next to the grade and the date. A block shows it while at least one of its topics is fading, with the names of these topics. The app then offers the test again. Correct answers in the new test, or in a repetition, end the fading as always.
- A block test holds nothing up. Its mistakes come back in the repetition.
- The grade of a topic (7.3) stays: it is the long view of the last 50 answers, and a test is one day.

### 7.12 Words

Words are learned one by one, always inside a sentence that the app checks. There are no cards to turn over.

- *New word*: the user chooses it in a sentence. After the answer the app shows the word with its meaning, example, partners and translation.
- *Return*: 1, 3, 7, 14 and 30 days after the last correct step. Now the word is typed, in another sentence. Below the sentence stand the meaning and the first letter, because otherwise several words could fit.
- A wrong answer puts the word on the first step, due tomorrow. After a correct answer on the 30-day step the word is *learned*.
- *Words of the day*: first the words that are due, the oldest first and at most 40, then 10 new ones. If 40 are due, no new word comes that day. With 10 new words every day about 60 answers a day would be needed, so in practice the limit gives 6 or 7 new words a day. The app never shows how many words are waiting.
- *Order of new words*: first those that the quick check found unknown, then B1 before B2, and inside a level theme by theme.
- *Quick check*: sets of 20 words that were never asked, each as a choice, with the button "I don't know". A correct answer makes the word *known*: it skips learning and comes back once after 30 days to be typed. A mistake there makes it a new word. The check can be stopped and continued at any time.
- Everything is calculated from the attempts. The modes `words` and `check` say where an answer was given. So the backup has the progress of words without a table of its own.

The topics `phrasal-verbs`, `dep-prepositions`, `collocations`, `word-contrast` and `word-formation` keep their parts, tasks and tests. Their parts are practised in *sets* of about 10 words or expressions: all tasks with the same answer are in the same set. Sets are calculated, never saved.

### 7.13 Two blocks

- Each block has its own path and its own current topic (7.9, 7.10). The level test asks only about Grammar.
- **Start** on Today: the learning session of Grammar (7.9), then the words of the day. The user can stop after any step.
- **Start** of Grammar: only the learning session. **Start** of Vocabulary: the words of the day, then the next set of the current vocabulary topic.

### 7.14 ЄВІ practice

- A set has the texts with gaps of one exam paper. All gaps are answered first, the results come at the end, as in the exam. The result is the number of correct gaps, and the app keeps it with its date.
- Every answer is an attempt at a task of a grammar or vocabulary topic, with the mode `exam`, so it counts there.
- A gap of a set is not used in other practice before the set was solved.

## 8. Screens

The look, sizes and colours are in [docs/design.md](docs/design.md). The bottom bar has Today, Topics, Statistics and Settings.

1. **Today.** *From 0.4.0 the main button also gives the words of the day (7.13).* Answers today out of the daily goal (default 10), the streak, the offer of the level test (7.10), the main button for a learning session (7.9) with its three steps, the name of the part and the checkbox *Completed*, smaller buttons for only tasks (10, 30, no limit) with the names of the open topics and a link to choose them, solved tasks of this week.
2. **Topics.** The name of the exam as a heading, below it the blocks Grammar and Vocabulary, each with its progress and its start button, and next to them ЄВІ practice. Inside a block stand the groups of section 9 with their names, in the order of the path. For each topic: name, grade or the number of answers so far, unseen tasks, the marks "fading" and "needs new tasks", the mark "New" (4.3), a switch for open or closed, the number of learned parts. Each group has the result of its last test and a button for the test. A tap opens the **parts** of the topic: name, minutes to read, how much is read, result, tasks. There the user reads or practises one part, chooses several, or takes the whole topic. A card opens **New tasks**.
3. **Theory.** One part, or the whole topic. A line at the top shows how much is read, and the page opens where the user stopped. For each section: the exact text with the name of the book, unit and page, and below it, clearly different, "In simple words". Links to the sections at the top, a button for a series at the end. If a topic has no theory, the page says so and has a button for the import. While the app has no theory and no tasks at all, Today and Topics show one message with this button, and no topic is marked. Otherwise every topic shows what it is missing: "needs theory", "needs tasks" or both.
4. **Exercise.** See 5.3. Shows the progress within the set. Before the first task of a format the app explains once how it works, with an invented example. A **?** on every task shows this again.
5. **Set result.** Score, and "Next set" or "Finish". Every wrong answer shows the same as the answer screen: all accepted answers, the rule, a link to the theory section and "My answer is also correct", which makes the answer disputed (5.4).
6. **New tasks.** See 4.4.
7. **Statistics.** See 8.1.
8. **Settings.** Import, sharing of tasks and theory, backup and restore, daily goal, reminder times, the level test, disputed answers, hidden tasks, previous versions of tasks and theory.
9. **Vocabulary.** Words learned, in learning and known, for B1 and B2. Start, the quick check, the words by theme with a search, and the vocabulary topics.
10. **A word.** Meaning, example, partners, translation, level and when it comes back. The same view stands under the answer of a word task.
11. **Irregular verbs.** Three forms of each verb, grouped by pattern, with a search and a button for practice. **Spelling** is a page of theory.
12. **ЄВІ practice.** The sets with their latest and best result. Inside a set: the text with gaps, the options of the current gap, the result at the end.

In the theory, a mention of a unit or an appendix that the app has is a link. Back returns to the same place on the page.

### 8.1 Statistics

Statistics are essential. They show solved tasks, so they grow by learning and not by tapping.

- *Solved* is a correct answer. The same task counts once a day.
- An activity calendar like on GitHub for the last 20 weeks. Colour by solved tasks per day: 0, 1–9, 10–29, 30–59, 60 or more. A tap on a day shows solved tasks and all answers.
- Each started topic: its grade, and its strength now and 30 days ago. It can go up and down, and both are shown honestly. Fading topics come first.
- Each format: the share of correct first attempts in the last 30 days.
- The streak, the longest streak, and the number of different tasks ever solved.

The *streak* is the number of days in a row on which the daily goal was met. The goal counts **all** answers, so a hard day with many mistakes does not break it. Every goal is saved with its date: a new goal counts from today, and old days keep the goal that they had. Today does not break it until the day is over.

### 8.2 Reminders

- Up to three per day. Default times: 13:00, 18:00, 21:00. Each can be changed or switched off.
- Send a reminder only if today's goal is not met. When it is met, cancel the others for that day.
- A delay of some minutes is fine, so do not ask for the exact alarm permission.
- They must survive a restart of the phone. Ask for the notification permission on Android 13 and later.
- Some phones stop background work to save battery. The settings screen explains this in one sentence and links to the battery settings of the app.

### 8.3 Backup

- Everything goes into one JSON file: tasks, theory, attempts, disputes, hidden tasks, open topics, reading progress, finished topics, settings and a format version. The file has book text, so the screen says that it is only for you.
- Restoring replaces all data after a confirmation. If the file is invalid, change nothing.

## 9. Topics of B2 First

This table is the source for `bank/b2-first/module.json`. `s` is the starting value for 7.2. Murphy is *English Grammar in Use*, 5th edition. Its unit numbers were checked against the contents page.

The rows stand in the order of the path (7.10): the groups from basic to hard, and the topics inside a group too. A second exam, such as C1 Advanced, gets its own section with its own groups.

| id | Name in the app | s | Group | Murphy units | Destination B2 |
|---|---|---|---|---|---|
| `present-tenses` | Present simple and continuous | 2 | Present and past | 1–4 | Unit 1, p. 6 |
| `tenses` | Present perfect, past simple, past perfect | 2 | Present and past | 5–17 | Unit 1, p. 6; Unit 3, p. 18 |
| `used-to` | used to / would / be used to | 0 | Present and past | 18, 36, 61 | Unit 3, p. 18 |
| `aux-tags-indirect` | Auxiliaries, tags, indirect questions | 1 | Present and past | 49–52 | Unit 19, p. 118 |
| `future-basics` | will, going to, present for the future | 1.5 | Future | 19–23 | Unit 5, p. 30 |
| `future` | Future perfect, future in the past | 1 | Future | 24, 25, 36 | Unit 5, p. 30 |
| `modals` | can, should, have to, requests | 1.5 | Modal verbs | 26, 31, 33–34, 37 | Unit 13, p. 78 |
| `modal-perfect` | must / can't / needn't have | 1 | Modal verbs | 27–30, 32 | Unit 13, p. 78 |
| `countability` | Countable and uncountable nouns | 1.5 | Nouns, articles, pronouns | 69–71, 79 | Unit 7, p. 42 |
| `articles` | Articles | 1 | Nouns, articles, pronouns | 72–78 | Unit 7, p. 42 |
| `quantifiers` | few, little, neither, either | 1 | Nouns, articles, pronouns | 85–91 | Unit 7, p. 42 |
| `pronouns-there-it` | Possessives, myself, there and it | 1.5 | Nouns, articles, pronouns | 80–84 | – |
| `sv-agreement` | Subject and verb agreement | 1 | Nouns, articles, pronouns | 79, 88, 90–91 | – |
| `adjectives-adverbs` | Adjectives and adverbs | 1.5 | Adjectives, adverbs, word order | 98–100, 104, 108 | – |
| `word-order` | Word order, still, yet, even | 1.5 | Adjectives, adverbs, word order | 109–112 | – |
| `so-such-comparatives` | so / such, comparison | 1 | Adjectives, adverbs, word order | 102–103, 105–107 | Unit 11, p. 66 |
| `like-as` | as, like, as if | 1 | Adjectives, adverbs, word order | 116–118 | – |
| `verb-patterns` | Verb + -ing / to | 0 | -ing and to | 53–58, 63, 65, 67–68 | Unit 17, p. 106 |
| `prep-ing` | Preposition + -ing | 1.5 | -ing and to | 60–62, 66 | Unit 17, p. 106 |
| `passive` | Passive | 1 | Passive | 42–45 | Unit 15, p. 94 |
| `causative` | have something done | 0 | Passive | 46 | Unit 15, p. 94 |
| `conditionals` | Conditionals | 1.5 | Conditionals and wishes | 36, 38–40, 115 | Unit 9, p. 54 |
| `wish-unreal` | wish, it's time, would rather | 0.5 | Conditionals and wishes | 35, 39–41, 59 | Unit 25, p. 154; Unit 17, p. 106 |
| `reported` | Reported speech and questions | 1 | Reported speech and longer sentences | 47–48, 50 | Unit 21, p. 130 |
| `relative` | Relative clauses | 2 | Reported speech and longer sentences | 92–97 | Unit 23, p. 142 |
| `linkers` | despite, in case, in order to | 0 | Reported speech and longer sentences | 64, 113–115 | Unit 25, p. 154; Unit 9, p. 54; Unit 17, p. 106 |
| `negatives-inversion` | hardly, not only, inversion | 1 | Reported speech and longer sentences | 101 (only *hardly*) | Unit 27, p. 166; also Evans, Unit 12, p. 198 |
| `time-place` | Prepositions of time and place | 1.5 | Prepositions | 119–128 | Unit 5, p. 30 |
| `dep-prepositions` | Dependent prepositions | 2 | Vocabulary | 129–136 | p. 208 |
| `word-formation` | Word formation | 1.5 | Vocabulary | – | p. 210 |
| `phrasal-verbs` | Phrasal verbs | 1.5 | Vocabulary | 137–145 | p. 198 |
| `collocations` | Collocations | 1.5 | Vocabulary | – | p. 203 |
| `word-contrast` | Words in contrast | 1.5 | Vocabulary | – | p. 186, vocabulary units |

From 0.4.0 the group Vocabulary is the block Vocabulary, all others are the block Grammar. New in Grammar: `irregular-verbs`, after `tenses` (Murphy, Appendix 1), and the page `spelling` (Murphy, Appendix 6), which has only theory and is not on the path.

## 10. Tests

### 10.1 Automatic

**Answer checking**

| Accepted | Input | Expected |
|---|---|---|
| `looking forward to seeing` | ` Looking forward  to seeing.` | correct |
| `looking forward to seeing` | `looking foward to seeing` | wrong |
| `didn't mean to crash` | `did not mean to crash` | correct |
| `didn't` | `didn’t` (curly apostrophe) | correct |
| `cannot stand` | `can't stand` | correct |
| `I'd rather stay` | `I would rather stay` | wrong, because `'d` is not expanded |
| `breaking`, `having broken` | `having broken` | correct |

**Feedback for `kwt`** (key word `FORWARD`, accepted `looking forward to seeing`)

| Input | Reason |
|---|---|
| `excited to be seeing` | key word missing |
| `really looking forward to finally seeing` | not 2 to 5 words |
| `looking forward to see` | does not match |

**Word count**

| Text | Words |
|---|---|
| `didn't mean to crash` | 5 |
| `can't stand` | 2 |
| `Jim's room` | 2 |
| `it's been` | 3 |

**Strength** (`s = 0` unless stated, all answers are first attempts, checked on the day in the table)

| Attempts | Strength |
|---|---|
| none | 0.20 |
| none, `s = 1.5` | 0.50 |
| 10 today, all correct | 0.71 |
| 10 today, correct and wrong in turn, the first one correct | 0.39 |
| 10 correct, the last one 7 days ago | 0.71 |
| 10 correct, the last one 37 days ago | 0.51 |
| 10 correct, the last one 67 days ago | 0.36 |

For 1,000 random histories: one more correct answer never lowers the strength, one more wrong answer never raises it, and a day without practice never raises it.

**Grades** (rated attempts of one topic, practised today)

| Attempts | Grade |
|---|---|
| 49, all correct | none, "49 of 50 answers" |
| 50, of them 50, 48 correct | A+ 100, A+ 96 |
| 50, of them 47, 45 correct | A 94, A 90 |
| 50, of them 44, 41 correct | B 88, B 82 |
| 50, of them 40, 37 correct | C 80, C 74 |
| 50, of them 36, 32 correct | D 72, D 64 |
| 50, of them 31, 30 correct | E 62, E 60 |
| 50, of them 29, 18 correct | FX 58, FX 36 |
| 50, of them 17, 0 correct | F 34, F 0 |
| 60, the first 10 wrong, then 50 correct | A+ 100 |

- After 17 days without a correct answer a topic with an A is shown as fading. After one correct answer the grade is back.
- For 1,000 random histories: one more correct answer never lowers the grade, one more wrong answer never raises it.
- 319 correct answers of 1,000 are shown as 31%, 29 of 100 as 29%, and 2 of 3 as 66%.

**Learning rules**

- A second attempt on the next day is not rated. A second attempt 14 days later is rated.
- A disputed attempt changes neither the strength, the grade nor the repetition. After *accept* it counts as correct.
- A task answered wrongly on 1 March, then correctly on every due date, is due on 2, 5, 12 and 26 March and then leaves repetition.
- With 80 tasks due, at most 30 are given in one day.
- A daily set of 10 with enough material has 2 repetitions, 2 new and 6 weak tasks, without duplicates. With nothing due it still has 10.
- A series with the format `kwt` has only `kwt` tasks.
- A part with 40 tasks and 20 rated attempts, 18 correct, is learned. With 17 correct, or with 19 attempts, it is not. After 17 days without a correct answer it is not learned until the next correct one.
- A part with 12 tasks and 12 rated attempts, 11 correct, is learned.
- The first session has no repetition, then the first part and 10 tasks of it. With 7 correct the second session has the second part, with 6 correct the first part again.
- After the last part comes the topic test. With 18 of 20 the next topic on the path comes, with 17 the parts with mistakes, at most three, and then a second test. After the second one the next topic comes with any result.
- With 10 tasks due and one learned part fading, the repetition has 3 due tasks and 2 of the fading part. Without a fading part it has 5 due ones.
- A block with four topics shows fading from day 17 without a correct answer in one of them, and names it. After one correct answer in that topic it does not. The saved results of the tests stay the same.
- After the topic test of the last topic of a group comes the block test, with at least two tasks of every topic. A test left in the middle gives no result.
- In the repetition of a session a learned part gets a place only if nothing else is left.
- The same task solved three times in one day counts as one solved task and as three answers for the daily goal.

**Files**

- The sample tasks from the task guide import 6 tasks. With `accepted` removed from `sample-02`, 5 are imported and `sample-02` is reported with a reason.
- Importing the same file twice creates no duplicates and keeps the attempts.
- The sample theory from the theory guide is imported. With an unknown kind of block the page is rejected.
- Every file in `bank/` is valid, has only topics and formats of its module, no repeated `id`, and no task with `"origin": "book"`.
- Backup and restore into an empty database gives the same strength, grades, repetition dates and statistics.

**Prompts**

- For every format and for Auto: the prompt has the text of the theory, the rules of the format, the allowed sources and the number of tasks.
- The example inside every prompt passes the import check. So a prompt can never teach a wrong format.
- The checking prompt has no `answer`, `accepted`, `rule` or `source`.
- A reply inside a code fence with text around it is read correctly. A reply with one broken task keeps the others.
- Auto chooses the weakest open topic that needs tasks. A topic without theory gives no prompt.

**Words** (version 0.4.0)

- A word answered correctly on 1 March and then on every due date is due on 2, 5, 12 and 26 March and on 25 April, and is then learned.
- With a mistake on 12 March it is due on 13 March, and then again after 3, 7, 14 and 30 days.
- With 40 words due there is no new word, with 39 due there are 10.
- A correct answer in the quick check makes the word known and due once, 30 days later. A mistake then puts it on the first step.
- The choice and the typed task of a word never have the same sentence.

**Blocks, exams, old files**

- A backup of 0.3.2 restores, and the strength, grades, repetition dates, parts and test results of every topic are the same as before, also in the topics that moved.
- A file with `contexts` and a file with `texts` give the same tasks.
- An exam with an unknown text is rejected and named, the rest of the file is imported.
- Before a set is solved, no other practice gives one of its gaps.
- Every link in the theory leads to a page of the app.

**Simulated student**: with 100%, 80% and 60% correct answers, a student who only presses the start buttons sees every part, every set and every word, and comes to the end.

### 10.2 On the phone

1. Turn on flight mode, import tasks and theory, finish a daily session.
2. In a series, answer one task wrongly. It appears in the next set.
3. Close the app from the list of recent apps in the middle of a set. The answers are saved.
4. Copy a prompt, get a reply from a real model, paste it, add the tasks and solve one.
5. Export a backup, uninstall, install again, restore. The statistics are the same.
6. A reminder comes while the app is closed, and none comes after the daily goal is met.

## 11. Steps

**Step 1. Project skeleton, scripts, data, import.** Gradle project and scripts adapted from MusicApp, `bank/b2-first/module.json`, Room tables, import of tasks and theory, a plain screen with an import button and the number of tasks. README, CONTRIBUTING, `docs/architecture.md`.
*Done when:* `scripts/check.sh` passes, the app starts in the emulator and imports both sample files.

**Step 2. Answer checking.** The interface for formats, the three formats, all rules of section 5.
*Done when:* all tests for answer checking pass.

**Step 3. Topic strength, grades, repetition, choice of tasks.** Section 7 in `:core`.
*Done when:* all tests for strength, grades and learning rules pass.

**Step 4. Books: theory and tasks for block 1.** The tools: copy a page exactly, compare the finished file with the book, hide the answers for blind solving, ask Gemini. Then the theory and all suitable tasks of Murphy and Destination for `verb-patterns` and `prep-ing`, in `content/`. Left out: exercises that need a picture or an own idea.
*Done when:* every string is found in the book, all tasks passed the steps in the task guide, and the user has read both pages.

**Step 5. Screens for learning.** Theme and fonts, Today, Topics, Theory, Exercise, Set result, Settings with import, disputes and hidden tasks.
*Done when:* phone checks 1 to 3 work in the emulator with the real files of step 4.

**Step 6. New tasks with a language model.** Section 4.4.
*Done when:* the tests for prompts pass, and real replies from two different models were imported and checked.

**Step 7. Backup and restore.** Section 8.3.
*Done when:* check 5 works in the emulator.

**Step 8. Statistics.** Section 8.1.
*Done when:* the numbers of a prepared history match a calculation by hand.

**Step 9. Reminders.** Section 8.2. If time runs out, only this step may be left out.
*Done when:* check 6 works in the emulator, also after a restart.

**Step 9b. Small parts and automatic learning.** Sections 7.8 and 7.9, the changed screens of section 8, the parts of all 25 topics in `content/`. The database gets a migration, so the answers from the test version stay.
*Done when:* the tests pass, an old database and an old backup open without a loss, and a first session, a second one and the mixed set at the end of a topic work in the emulator with the real files.

**Step 10. Phone and first release.** The checks of 10.2 on the user's phone, then version 0.1.0. GitHub runs all tests for every pull request and for main. `scripts/release.sh 0.1.0` makes a release: a signed tag, the tests on GitHub, the finished app tried on Android 16, 15 and 14 in the emulator (`scripts/try-app.sh`), the signature, a draft. The user runs the script and publishes the draft. The signing key stays on the user's computer and is never given to GitHub. One APK is for all phones, and it has no text of the books.
*Done when:* the user has used the app for one day.

**Step 11. Books: all other topics.** Block by block, in the order of section 9, the same way as step 4. The user can already learn while this goes on.

**Steps 12 to 15. The way to a confident C1.** Set by the user on 25 December 2026. Before each step the details, new topics and books are agreed with the user.

What the paper has, from the official pages of Cambridge ([B2 First](https://www.cambridgeenglish.org/exams-and-tests/qualifications/first/format/), [C1 Advanced](https://www.cambridgeenglish.org/exams-and-tests/advanced/exam-format/)). Read them again before step 13:

| Kind of task | B2 First, 75 minutes | C1 Advanced, 90 minutes | In Aced |
|---|---|---|---|
| Text with gaps and four options | Part 1 | Part 1 | single gaps and short texts |
| Text with gaps, no options | Part 2 | Part 2 | single gaps and short texts |
| Word formation in a text | Part 3 | Part 3 | single sentences |
| Key word transformation | Part 4 | Part 4, 3 to 6 words | yes |
| Long text with questions | Part 5 | Part 5 | no |
| Four short texts, compared | – | Part 6 | no |
| Text with missing sentences or paragraphs | Part 6, sentences | Part 7, paragraphs | no |
| Find who or where | Part 7 | Part 8 | no |

**Step 12. Close the gaps of B2.** The 48 units of Murphy that were not used at first. They come before the rest of Destination B2, because they close bigger gaps and have real text. The new topics are in the app from 0.2.0 on, their theory and tasks follow in files:

| Topic | Murphy units |
|---|---|
| Present tenses | 1–4 |
| have and have got, in `tenses`, because half of its tasks need the past or the perfect | 17 |
| `tenses`, more parts (done) | 5–6 |
| will, going to, present for the future | 19–23 |
| can, should, have to, requests | 26, 31, 33–34, 37 |
| `verb-patterns`, more parts (done) | 63, 65, 67–68 |
| Possessives, myself, there and it | 80–84 |
| Adjectives and adverbs | 98–100, 104, 108 |
| Word order, still, yet, even | 109–112 |
| as, like, as if | 116–118 |
| Prepositions of time and place | 119–128 |

*Done when:* every unit of Murphy is in a topic or has a written reason why not, and the tasks are checked like in step 4.

**Step 12b. A path that fits the user (0.3.0).** Groups with names instead of block numbers, the order from basic to hard, the level test and the path (7.10), the tests with grades (7.11), the checkbox *Completed* (7.8), the mark "New" (4.3).
*Done when:* on a phone with answers from 0.2.0 nothing is lost after the update. The level test can be stopped and continued, and it changes the path as in 7.10. The user likes the pictures.

**Step 12c. Fairer tasks (0.3.2).** A task needs only the grammar of its own topic and of earlier ones, and the wrong options of a choice are wrong because of the grammar. Tasks that break these rules are moved or retired (4.3).
*Done when:* the update keeps all answers of the user in the emulator, and no retired task is shown.

**Version 0.4.0: steps 12d to 12k.** Steps 12e, 12g, 12h and 12i need no screens and can run next to each other. The pictures of all new and changed screens are shown before step 12j, and that step waits for the user's yes.

**Step 12d. Blocks and the new file format.** Blocks in `module.json`, a path and a current topic for each block (7.13), the lists `texts`, `words` and `exams` (4.3), the database and the backup for them, the new folders in `content/` with the script that joins them.
*Done when:* the tests for blocks and old files in 10.1 pass, a backup of 0.3.2 restores with the same numbers, and the joined file has exactly the same tasks, theory and ids as the present one.

**Step 12e. The checker.** One command, `scripts/check-content.sh`, with the real rules of the app. It reports what is wrong in a file, what is enough, thin or missing for B2, and whether simulated students reach the end. Every grammar point needs theory and at least 20 tasks. Of the B1 words and of the B2 words of the CEFR-J list 95% need an entry and two tasks in different sentences. What code cannot decide is judged by models: whether the list of points is complete, whether the theory explains what the tasks ask, whether tasks and translations are good. New content is judged completely by a model that did not make it and does not see the answers, old content by samples. The verdicts with a short reason stay in `content/`, so the next check looks only at changes.
*Done when:* the command gives a report for the present file, the draft list of grammar points is judged against B2 and the programme of ЄВІ, and every gap is in a list of work.

**Step 12f. Learning words.** The rules of 7.12, 7.13 and 7.14 in `:core`, with the tests of 10.1.
*Done when:* these tests pass and the simulated students learn every word of a test file.

**Step 12g. Irregular verbs, spelling, links in the theory.** Appendix 1 and Appendix 6 of Murphy copied word for word, tasks where the form of the verb is written in a sentence, links instead of mentions.
*Done when:* every irregular verb of the appendix has a task, both pages are compared with the book like in step 4, and the checker finds no mention without a target.

**Step 12h. Words of B1 and B2.** Entries and tasks for the words of the list, in files by theme, and tasks for thin grammar points. Open material may fill gaps that the checker found, if its licence allows it, and the app names the author.
*Done when:* the checker says "enough" for both levels and every grammar point, or the plan names what is thin and why. Everything new was solved by a model that did not make it.

**Step 12i. ЄВІ practice.** At least 10 full sets of gaps in the official format. Official tasks only where that is allowed, the others are generated and say so.
*Done when:* another model solved all sets without the answers, every doubt is settled, every gap has a topic, and everything that the programme asks in grammar and vocabulary is covered.

**Step 12j. Screens.** Today, Topics with blocks, Vocabulary, a word and its tasks, irregular verbs, links in the theory, ЄВІ practice. "New tasks" uses the new format.
*Done when:* the user said yes to the pictures, and the screens in the emulator match them.

**Step 12k. Everything together.** The judging half of the checker for the whole file, the update from 0.3.2, all guides, prompts and `docs/architecture.md`.
*Done when:* in the emulator a real backup of 0.3.2 restores, the new file is imported and every new screen was tried. `scripts/check.sh` passes. The user gets a report with what was not tested, and only has to push, run `scripts/release.sh 0.4.0` and publish.

**Step 13. Reading and whole exam parts.** New formats: a long text with questions, missing sentences or paragraphs, matching. The present formats inside one whole text, as in the exam. A full paper with a timer and a result for each part. The texts come from practice tests with answer keys. A generated text is allowed only for more practice: another model solves it without the answers, and the app shows that it is generated.
*Done when:* a complete B2 paper can be solved in the app, and its result is the same as one counted by hand with the key.

**Step 14. The exam C1 Advanced.** A second exam in `bank/` with its own topics and rules, and a choice of the exam in the app. The progress of B2 stays separate. Theory from books for C1, for example *Advanced Grammar in Use* and *Destination C1 & C2*. The user gets the books, best with real text and with answers.
*Done when:* every topic of the C1 list has theory, parts and checked tasks.

**Step 15. Show that it is C1.** Practice tests that are kept apart and never used for learning.
*Done when:* three C1 papers in a row, never seen before and solved in 90 minutes, have at least 80% correct. This is our own border and stricter than a pass.

The app alone does not make a confident C1. It trains the paper, and real reading of articles and books has to go on next to it.

## 12. Later

- **The rest of ЄВІ**: the block Reading, matching, questions on a long text, and a full paper with a timer. The gaps come in 0.4.0.
- **Adding words from a text**: the user pastes a text, and the app finds the words that are not learned yet.
- **Other exams**, for example ТЗНК and ЄФВВ: a new folder in `bank/` with its topics, a screen for choosing the module, and new formats if the exam needs them. Read the current official programme before planning it. Theory also comes only from books.
- **Tasks without one fixed answer**: exercises of the books that need a picture or your own ideas. They need a new format, because the app cannot compare the answer with a list. Until then they are left out and counted.
- **Checking of own texts with AI**: a model reads a sentence or a longer text and explains the mistakes. The app has no internet, so the first way to try is the same as in 4.4: copy a prompt, paste the reply.
- **Files that overlap**: now the file that is loaded last wins (4.3). A smaller or older theory page can replace a better one without a question, and **Previous versions** brings it back. Later the app shows before the import what is new, the same, changed or smaller, and the user decides about changed tasks and pages.
- **Report for a model**: export recent mistakes and disputed answers, import advice.
- **Results from other places**, such as 8/10 on a website.
- **Mixed series** from two or three topics, and series of 20.
- **A rest day** that protects the streak.

Not planned at all: speaking, listening, flashcards, network calls in the app.

## 13. Risks

| Risk | What we do |
|---|---|
| A task has a second correct answer | Blind solving by two models, "My answer is also correct", "This exercise is broken" |
| A model invents a rule | The prompt has the text of the book, and every task names its source |
| Text of a book gets into the public repository | `content/` is ignored and is a repository of its own. It refuses to be pushed to a place that is not private. Tests reject `"origin": "book"` in `bank/` |
| Mistakes in the text from a scan | Two independent readings, differences checked in the picture |
| The phone stops reminders to save battery | A short explanation and a link to the battery settings |
| The phone is lost | Backup file |

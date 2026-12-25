# Aced: plan

An offline Android app for people who prepare for English exams. First you read the rule exactly as it is in the book, then you practise it. The app checks the answers, shows how strong each topic is, and decides what to practise next. It grows by loading files with new tasks.

The name means "got a top mark". *Ace* is also the Ukrainian word «ас», an expert, so the first two letters of the logo are green. The name is always written in English letters, because people search for it, and GitHub and Android accept nothing else in their names.

This file is the full plan: decisions, rules and steps. If something here is wrong, change the plan first and the code second.

## Progress

**Next:** step 10, the tests on the phone: keyboard, reminders, backup. The book topics of step 11 go on next to it.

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
- [ ] Step 10. Phone and first release. *A test version is on the phone, all files import there*
- [ ] Step 11. Books: all other topics. *All topics from Murphy are made and checked, 22 topics with 3,200 tasks. From Destination B2: units 2, 3, 4, 15 and 17, with reviews 1 and 2. All 24 topics have theory and tasks now, 3,598 tasks together. The user added the topic "Words in contrast" on 25 December, its theory and tasks come next. Left: the other units of Destination B2, Evans*

Update this section at the end of every step.

## 1. Decisions

| Question | Decision |
|---|---|
| Theory | Only from books, word for word. A simpler explanation stands below it and looks different |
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
  "open_at_start": ["verb-patterns", "prep-ing"],
  "topics": [
    { "id": "verb-patterns", "name": "Verb + -ing / to", "block": 1, "start": 0, "sources": ["murphy5:53", "destination-b2:17"] }
  ]
}
```

Topics are read from this file and are not written in the code. Version 1 has one module, so there is no screen for choosing one, but every task, theory page and attempt stores its module.

### 4.2 Task formats

Each format is one class in `:core` with one interface: check the fields, check an answer, explain a wrong answer, give the format rules for the prompt with an example. In `:app` it has one piece of screen. A new format is added in these two places and nowhere else.

### 4.3 Import

- Three ways: the system file picker, "Share" or "Open with" from another app, and **Paste** for the reply of a language model. Other apps may send JSON as `text/plain` or `application/octet-stream`, so look at the content, not at the MIME type. In pasted text, ignore everything around the JSON, such as a code fence.
- The app recognises tasks and theory by the content of the file.
- Check each task separately. Import the good ones, and list every rejected one with its `id` and the reason.
- Reject a task if a required field is missing, the topic, the format or the text is unknown, the prompt breaks the guide, `source` is not written as in the guide, or its `id` repeats inside the file.
- For `kwt` also reject it if an accepted answer does not have the key word as a whole word, or has the wrong number of words (counting rules in 5.2).
- Theory is imported only as a whole page. A page with an unknown topic or an unknown kind of block is rejected.
- If the file is not valid JSON or `schema` is not 1, import nothing and say why.
- An existing `id` updates the task and keeps its history. A theory page replaces the old page of that topic.
- The tasks of `bank/` are built into the app. They are imported at the first start and again after an update that changed them.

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

An attempt stores: id, time, local date, task id, module, topic, format, mode (`daily` or `series`), the text of the answer, whether it was correct, and the time spent in seconds. Time counts only while the app is on the screen, up to 300 seconds.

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

Here the app decides what to learn. The user chooses only the size: 10 (default), 30, or no limit. "No limit" gives sets of 10 until the user stops.

For a set of N tasks:

1. *Repetition*: `round(0.2 * N)` tasks that are due.
2. *New*: `round(0.2 * N)` unseen tasks from the open topics with the highest block number that has any unseen tasks.
3. *Weak*: all other places. For each place draw an open topic with a probability proportional to `1 - strength`, then take an unseen task from it. So a forgotten topic comes back by itself.

If a part cannot be filled, *weak* takes its places. If no unseen tasks are left, use the tasks seen longest ago. No task appears twice in a set. Shuffle the set.

### 7.7 Series 10/10

Here the user decides. They pick any topic, open or not, and a format: "Any" (default) or one of them.

- The set has 10 tasks: unseen first, then those seen longest ago. If there are fewer than 10, use all of them.
- If every answer is correct, the series is complete.
- Otherwise the next set has the tasks answered wrongly, filled up to 10 with unseen ones, then with those seen longest ago.
- After three unsuccessful sets in a row, offer the theory page before the next set.

## 8. Screens

The look, sizes and colours are in [docs/design.md](docs/design.md). The bottom bar has Today, Topics, Statistics and Settings.

1. **Today.** Answers today out of the daily goal (default 10), the streak, buttons for a daily session (10, 30, no limit), the weakest open topic with its theory and a series, solved tasks of this week.
2. **Topics.** By block: name, grade or the number of answers so far, unseen tasks, the marks "fading" and "needs new tasks", a switch for open or closed. A tap opens the theory. A card opens **New tasks**.
3. **Theory.** For each section: the exact text with the name of the book, unit and page, and below it, clearly different, "In simple words". Links to the sections at the top, a button for a series at the end. If a topic has no theory yet, show where to read it in the books.
4. **Exercise.** See 5.3. Shows the progress within the set.
5. **Set result.** Score, the wrong answers with their rules, and "Next set" or "Finish".
6. **New tasks.** See 4.4.
7. **Statistics.** See 8.1.
8. **Settings.** Import, backup and restore, daily goal, reminder times, disputed answers, hidden tasks.

### 8.1 Statistics

Statistics are essential. They show solved tasks, so they grow by learning and not by tapping.

- *Solved* is a correct answer. The same task counts once a day.
- An activity calendar like on GitHub for the last 20 weeks. Colour by solved tasks per day: 0, 1–9, 10–29, 30 or more. A tap on a day shows solved tasks and all answers.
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

- Everything goes into one JSON file: tasks, theory, attempts, disputes, hidden tasks, open topics, settings and a format version. The file has book text, so the screen says that it is only for you.
- Restoring replaces all data after a confirmation. If the file is invalid, change nothing.

## 9. Topics of B2 First

This table is the source for `bank/b2-first/module.json`. `s` is the starting value for 7.2. Murphy is *English Grammar in Use*, 5th edition. Its unit numbers were checked against the contents page.

| id | Name in the app | s | Block | Murphy units | Destination B2 |
|---|---|---|---|---|---|
| `verb-patterns` | Verb + -ing / to | 0 | 1 | 53–58 | Unit 17, p. 106 |
| `prep-ing` | Preposition + -ing | 1.5 | 1 | 60–62, 66 | Unit 17, p. 106 |
| `used-to` | used to / would / be used to | 0 | 2 | 18, 36, 61 | Unit 3, p. 18 |
| `causative` | have something done | 0 | 2 | 46 | Unit 15, p. 94 |
| `passive` | Passive | 1 | 2 | 42–45 | Unit 15, p. 94 |
| `wish-unreal` | wish, it's time, would rather | 0.5 | 3 | 35, 39–41, 59 | Unit 25, p. 154; Unit 17, p. 106 |
| `conditionals` | Conditionals | 1.5 | 3 | 36, 38–40, 115 | Unit 9, p. 54 |
| `modal-perfect` | must / can't / needn't have | 1 | 4 | 27–30, 32 | Unit 13, p. 78 |
| `reported` | Reported speech and questions | 1 | 4 | 47–48, 50 | Unit 21, p. 130 |
| `future` | Future perfect, future in the past | 1 | 4 | 24, 25, 36 | Unit 5, p. 30 |
| `articles` | Articles | 1 | 5 | 72–78 | Unit 7, p. 42 |
| `countability` | Countable and uncountable nouns | 1.5 | 5 | 69–71, 79 | Unit 7, p. 42 |
| `sv-agreement` | Subject and verb agreement | 1 | 5 | 79, 88, 90–91 | – |
| `aux-tags-indirect` | Auxiliaries, tags, indirect questions | 1 | 6 | 49–52 | Unit 19, p. 118 |
| `negatives-inversion` | hardly, not only, inversion | 1 | 6 | 101 (only *hardly*) | Unit 27, p. 166; also Evans, Unit 12, p. 198 |
| `linkers` | despite, in case, in order to | 0 | 7 | 64, 113–115 | Unit 25, p. 154; Unit 9, p. 54; Unit 17, p. 106 |
| `so-such-comparatives` | so / such, comparison | 1 | 7 | 102–103, 105–107 | Unit 11, p. 66 |
| `quantifiers` | few, little, neither, either | 1 | 7 | 85–91 | Unit 7, p. 42 |
| `tenses` | Present perfect, past simple, past perfect | 2 | 8 | 7–16 | Unit 1, p. 6; Unit 3, p. 18 |
| `relative` | Relative clauses | 2 | 8 | 92–97 | Unit 23, p. 142 |
| `dep-prepositions` | Dependent prepositions | 2 | 8 | 129–136 | p. 208 |
| `word-formation` | Word formation | 1.5 | 9 | – | p. 210 |
| `phrasal-verbs` | Phrasal verbs | 1.5 | 10 | 137–145 | p. 198 |
| `collocations` | Collocations | 1.5 | 10 | – | p. 203 |
| `word-contrast` | Words in contrast | 1.5 | 10 | – | p. 186, vocabulary units |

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

**Step 10. Phone and first release.** Signing key, release file, the checks of 10.2 on the user's phone. A check on GitHub that runs the tests for every pull request.
*Done when:* the user has used the app for one day.

**Step 11. Books: all other topics.** Block by block, in the order of section 9, the same way as step 4. The user can already learn while this goes on.

## 12. Later

- **Other exams**, for example the Ukrainian ЄВІ: a new folder in `bank/` with its topics, a screen for choosing the module, and new formats if the exam needs them. Read the current official programme before planning it. Its theory also comes only from books.
- **More formats**: open cloze, word formation with a given word, a text with several choices.
- **Tasks without one fixed answer**: exercises of the books that need a picture or your own ideas. They need a new format, because the app cannot compare the answer with a list. Until then they are left out and counted.
- **Checking of own texts with AI**: a model reads a sentence or a longer text and explains the mistakes. The app has no internet, so the first way to try is the same as in 4.4: copy a prompt, paste the reply.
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

# Architecture

For somebody who sees this code for the first time and wants to change something. It says where things are, what must stay true, what is fragile, and which files a change touches.

- What the app will do, and the reasons: [PLAN.md](../PLAN.md)
- Formats of the files: [task-guide.md](task-guide.md), [theory-guide.md](theory-guide.md)

**Find your task in [Where to change what](#where-to-change-what), then read [What must stay true](#what-must-stay-true) and [Traps](#traps).**

## In short

An offline Android app in Kotlin. It imports files with tasks and theory, checks them, and keeps them in a Room database. It has the screens Today, Topics, Theory, Exercise, Set result and Settings (step 5 of the plan). Statistics, backup and reminders do not exist yet.

```mermaid
flowchart LR
  FILE[File chosen by the user] --> CORE[core: read and check]
  BANK[bank/: exams with topics] --> CORE
  CORE -->|good tasks and pages| DB[(Database)]
  CORE -->|rejected, with reasons| UI[Screen]
  DB -->|number of tasks| UI
  DB <--> STORE[LearningStore]
  STORE -->|overview, theory, disputes| LEARN[Screens]
  STORE <--> PRACTICE[core: Practice]
  PRACTICE -->|question, result| LEARN
```

Two modules:

- `core`: plain Kotlin without Android. All rules are here, so tests run on the computer in seconds.
- `app`: the database, files and screens. It should have as few rules as possible.

## Packages

In `core/src/main/kotlin/app/aced/core`:

| Package | Job | Start reading at |
|---|---|---|
| `content` | Reads the JSON files and checks them | [ContentReader](../core/src/main/kotlin/app/aced/core/content/ContentReader.kt) |
| `format` | The formats of tasks (`choice`, `gap`, `kwt`), what a screen shows of a task, the comparison of answers and the counting of words | [TaskFormat](../core/src/main/kotlin/app/aced/core/format/TaskFormat.kt) |
| `learning` | Calculates the strength and the grade of a topic from the log, and chooses the tasks to practise | [TaskPool](../core/src/main/kotlin/app/aced/core/learning/TaskPool.kt), [TopicHistory](../core/src/main/kotlin/app/aced/core/learning/TopicHistory.kt) |
| `practice` | A running daily session or series: question, answer, result, next set | [Practice](../core/src/main/kotlin/app/aced/core/practice/Practice.kt) |

In `app/src/main/kotlin/app/aced`:

| Package | Job | Start reading at |
|---|---|---|
| (root) | Creates all objects and connects them, by hand | [AppParts](../app/src/main/kotlin/app/aced/AppParts.kt) |
| `data` | Tables, import into the database, everything that the screens read and change, exams from the assets, files of other apps | [LearningStore](../app/src/main/kotlin/app/aced/data/LearningStore.kt), [Importer](../app/src/main/kotlin/app/aced/data/Importer.kt), [Tables](../app/src/main/kotlin/app/aced/data/Tables.kt) |
| `ui` | Compose screens, navigation and the theme | [AcedScreens](../app/src/main/kotlin/app/aced/ui/AcedScreens.kt), [ExerciseScreen](../app/src/main/kotlin/app/aced/ui/ExerciseScreen.kt), [AppTheme](../app/src/main/kotlin/app/aced/ui/AppTheme.kt) |

There is no library for dependency injection. A class gets what it needs in its constructor. New objects are created in `AppParts` and, for screens, in `ui/ViewModels.kt`.

Outside the code: `bank/<module>/module.json` describes an exam, `app/schemas` has the structure of the database, `core/src/test/resources` has the sample files from the guides.

## What a screen uses

A screen talks only to two classes: `AppParts.learning` (a `LearningStore`) and a `Practice` from `AppParts.newPractice(request)`. The import has its own `Importer`. A screen never uses the database or a DAO, and never calculates a strength, a grade or a date itself.

| Screen | Reads | Changes |
|---|---|---|
| Today | `learning.readOverview()`: `answersToday`, `dailyGoal`, `streak`, `solvedThisWeek`, `weakestOpen` | `newPractice(Daily(10))`, `Daily(30)`, `Daily(10, isEndless = true)` for "No limit", `OneTopic(topicId)` for a series |
| Topics | `learning.readOverview().topics`: `topic` with name and block, `grade`, `isFading`, `unseen`, `needsNewTasks`, `isOpen` | `learning.setTopicOpen(topicId, isOpen)` |
| Theory | `learning.readPool().tasks` for the formats that the topic has, so that a series without tasks cannot be started. `learning.readTheory(topicId)`: `sections`, or `places` in the books if there are no sections. `learning.module.findPlace(section.source)` gives the book and the unit, `section.page` the page | `newPractice(OneTopic(topicId, type))`. `type` is null for "Any" or one of `learning.module.types` |
| Exercise, Set result | `practice.state` | the functions of `Practice`, see below |
| Settings | `learning.readDailyGoal()`, `readOpenDisputes()`, `readHiddenTasks()` | `setDailyGoal(goal)`, `acceptDispute(attemptId)`, `rejectDispute(attemptId)`, `showTask(taskId)` |

**Read again.** `LearningStore` does not watch the database. A screen reads again every time it is shown, also after the app comes back from the background, because a new day may have started, and after every own change.

**A grade** is a `TopicGrade`: `Graded` with letter and percent, `Fading`, or `NotEnoughAnswers` with the number for "31 of 50 answers". `isFading` can also be true without a grade. `solvedThisWeek` has the days from Monday to today, so days that have not come are missing in the list.

### A running practice

After every call the screen shows `practice.state`:

| State | The screen shows | What it may call |
|---|---|---|
| `Starting` | Nothing yet | `startSet()` |
| `NoTasks` | A text: no open topic, or no tasks | `startSet()` to look again |
| `Asking` | `question`, `progress` | `answer(text)` |
| `Answered` | `result`, `progress` | `next()`. `dispute()` if `result.canDispute`. `hideTask()` if not `result.isHidden` |
| `SetDone` | `correct` of `all`, `mistakes` with their rules. If `offersTheory`, the theory page before the next set | `startSet()` if `hasNextSet` |

- **A practice belongs in a view model**, so that it survives a rotation. Start every call in `viewModelScope`, on the main thread, and copy `practice.state` into a `MutableStateFlow` after it.
- **A call throws if the database fails**, and the state stays the same. Catch it as `ImportViewModel` does, show a message, and let the user press again. Keep the typed text until the state is `Answered`.
- **Time:** call `onShow()` when the app becomes visible and `onHide()` when it does not. Without `onShow()` every answer has 0 seconds.
- **`Question` is everything that may be shown before the answer.** Do not add a topic, a rule or an id to it, and do not show the topic of a series on this screen.
- **Parts of a prompt:** `Words` is normal text, `Gap` the highlighted place, `OtherGap(2)` is shown as `(2) ____`, `Mistake` are the marked words to replace. If `question.text` is not null, the gap is in the text, and `prompt` is a short hint.
- **After the answer** `result.correctAnswers.first()` belongs in the gap. "Open in the theory page" goes to the topic `result.topic`, to the section whose `source` is equal to `result.source`. If there is none, open the page from the start.
- **Reason of a wrong answer:** `result.wrongReason`. `NO_MATCH` in a `choice` or `gap` needs no text.

### Inside `ui`

- **Navigation** has no library. [Navigator](../app/src/main/kotlin/app/aced/ui/Navigator.kt) keeps the open screens as a list of [Screen](../app/src/main/kotlin/app/aced/ui/Screen.kt). `MainActivity` saves them as text, so they survive the end of the process. A new screen needs a line in `Screen.toText`, in `readScreen` and in `AcedScreens`.
- **Reading screens** use `readWhenShown` in [Reading](../app/src/main/kotlin/app/aced/ui/Reading.kt) and have no view model. They draw their list only when the data is there, otherwise the saved scroll position is lost.
- **View models** exist only where work must go on while the screen is created again: the import and the running practice.
- **A file of another app** (Share, Open with) is read from the intent in [SharedFile](../app/src/main/kotlin/app/aced/SharedFile.kt) and goes to the same `ImportViewModel` as a chosen file.
- **Text of books and tasks** is drawn by `PiecesText` in [BookText](../app/src/main/kotlin/app/aced/ui/BookText.kt): highlights, and no line break inside them.
- **The exercise screen** scrolls the gap into the height that is left above the buttons, also above the keyboard.

## Main flows

**Import.**

1. `SettingsScreen` opens the system file picker, or another app sends a file. `ImportViewModel` gets it, and `ImportScreen` shows the result.
2. `PickedFiles` reads it, up to 20 MB.
3. `ContentReader` checks the outer object and sees by its fields if it has tasks (`exercises`) or theory (`theory`).
4. `readTasks` or `readTheory` reads every item on its own (`readEach`). A bad one becomes `Rejected` with its id and the reason, the others go on. For a task, `TaskReader` checks the common fields, then its `TaskFormat` checks the rest.
5. `Importer` saves everything in one transaction and counts new and updated tasks.

If the whole file is unusable, `ContentReader` throws `BadContentException` and nothing is saved. `FileTooBigException` comes from `PickedFiles`.

**Exams.** Gradle puts the folder `bank/` into the assets of the app. `AssetModules` looks for `<module>/module.json` with the name that stands in the imported file, and `readModule` reads it. So no exam or topic is named in the code. In tests of `core`, `bankModules` reads the same files from the disk.

**Checking an answer.** `findFormat(task.type)` gives the format. `isCorrect` compares the answer with `correctAnswers`: `choice` exactly, `gap` and `kwt` after `normalise`. For a wrong answer `explainWrong` gives a `WrongReason`. `Practice` does this.

**An answer.** `Practice.answer` compares the answer and gives a `NewAttempt` to its `PracticeStore`. Only when the store returns the id, there is an `AnswerResult`. `LearningStore` is the store in the app, `FakeStore` in the tests. A second call while the first one works does nothing.

**An accepted dispute.** The log and the task stay as they are. `judgeAttempts` counts the attempt as correct, and `LearningStore.readTasks` adds the answer to the task with `withUserAnswers`. So a new import cannot remove it. Older attempts with the same answer that were not disputed stay wrong.

**Open topics.** At the first start `topic_switches` is empty, and `LearningStore` writes a row for every topic, open or closed by `open_at_start`. After that only the user changes them. A topic that comes with an update has no row, so it is closed.

**Strength and grade.** `judgeAttempts` leaves out hidden tasks and applies the disputes. `readTopicHistories` takes the whole log and finds the rated attempts of every topic. `strength` and `gradeTopic` calculate from this history. Attempts must be in the order of the log. `readRepetition` goes through the same log and gives the due dates and the tasks for today.

**Choosing tasks.** `TaskPool` has the tasks of one exam that may be shown and the judged log. Make a new one after every set, because it does not change.

- `chooseDailySet` gives the tasks of a daily session: repetitions, new ones from the highest block, and the others from topics drawn by `chooseWeak`. "No limit" is only one set of 10 after another.
- `Series` is one series 10/10. `chooseSet` gives the next tasks. `afterSet` gives the series with its mistakes and failed sets, or marks it as complete.
- `countSolved` counts one day from the judged log, without hidden tasks. `countAnswers` and `countStreak` take the whole log, because the daily goal counts all answers. `readOverview` puts everything for Today and Topics together.

Nothing saves a `Series`: the log does not know where a set begins. If the app is closed, the answers stay and the series starts again.

**Number of tasks.** `AppParts.taskCount` is a Flow, so Settings changes by itself after an import.

## Data

| Table | One row is |
|---|---|
| `tasks` | A task. The key is its id |
| `theory` | The theory page of one topic. The key is module and topic |
| `attempts` | One answer of the user |
| `disputes` | "My answer is also correct" for one attempt: `OPEN`, `ACCEPTED` or `REJECTED` |
| `hidden_tasks` | "This exercise is broken" for one task. Undo deletes the row |
| `topic_switches` | A topic that is open or closed |
| `settings` | A name and a value. Now only `daily_goal`, and without a row it is 10 |

- `details` in `tasks` is JSON with the fields that only this format has, for example `accepted`. Read it with `JsonFields`. A new format needs no new column.
- `sections` in `theory` is JSON as in the theory guide. `readSections` turns it into `TheorySection` objects. The import uses the same function as the check.
- A task that belongs to a longer text has its own copy of this text. So another file with the same `context_id` cannot break it.
- `bank_id`, `made_by` and `checked_by` are required in a file, but the app does not keep them.

## What must stay true

1. **Attempts are a log.** `AttemptDao` can only add and read. Do not add an update or a delete. Everything else about learning must be possible to calculate from this table.
2. **An import never touches attempts.** Tasks are saved with `@Upsert`. `attempts` has no foreign key to `tasks`, so no change of a task can delete history.
3. **An import is one transaction.** If the app is closed in the middle, nothing is saved.
4. **A bad item never stops the good ones, and it always has a reason.** Only a mistake in the outer object stops the whole file.
5. **A theory page is saved as a whole or not at all.** A rejected page does not replace the old one.
6. **No topic id, exam or number of words in the code.** They come from `module.json`. Only tests name them.
7. **`core` has no Android.** The clock, the stopwatch and the random generator are passed in from outside. `AppParts` gives the real ones.
8. **No `INTERNET` permission.** `scripts/check.sh` reads the permissions of the finished release app, because a library can add one.
9. **No text from books in this repository.** `BankTest` rejects a task with `"origin": "book"` and any theory in `bank/`. It cannot recognise copied text, so read what you add.
10. **The app ID is `app.aced`** and never changes. Android would see a different app, without the history.
11. **The attempt is saved before the result exists.** `Practice` has no way to show a result without the id of the attempt.

## Traps

- **JSON without quotes.** `kotlinx.serialization` reads a single word without quotes as valid JSON. So an HTML file is refused with "not a JSON object" and not with "not valid JSON".
- **Repeated ids.** If an id repeats inside a file, all tasks with it are rejected, because nobody can know which one is meant. If it is in the database, the task is updated.
- **`null` is missing.** `JsonFields` treats a field with `null` like a missing one, and a text with only spaces like an empty one.
- **`source` is checked only by its form.** `murphy5:999Z` is accepted. The sample theory names a book that does not exist, so the import must not look for the book. Only the sources in `module.json` must name a known book.
- **Words are counted as in the exam**, see `countWords`: `didn't` is two words, `can't` is one. `'s` is a second word only after a pronoun and a few other words. `hasWord` treats `haven't` as one word, so it does not contain `have`.
- **`'d` and `'s` are never expanded** by `normalise`, because they have two meanings. A task must list both forms in `accepted`.
- **Reasons are English text in `core`**, not in `strings.xml`. They name fields of the file and are also shown by the tests of `bank/`.
- **Gradle and `bank/`.** The tests of `core` name this folder as their input. Without that, Gradle would not run them again after a change there.
- **Samples are used by both modules.** `app` takes the test resources of `core`. They must stay equal to the examples in the guides.
- **A hidden task looks unseen**, because its attempts are left out. So take the tasks from `TaskPool`, which leaves out the task too, and never from the full list.
- **A daily set can be shorter than asked, or empty.** This happens if the open topics have few tasks, or if all others are over the limit of 30 repetitions per day.
- **The order of the log decides which task was seen longest ago**, not the dates. So a wrong clock on the phone changes nothing there.
- **The id of a task can name its topic**, so never show or log it on the exercise screen.
- **A changed daily goal counts for old days too.** Only the current goal is saved, so a higher one can shorten the streak.
- **The names in `Dispute` are saved in the database.** Do not rename them.
- **The clock is asked every time** (`now()`), because a `Clock` object would keep the old time zone of a traveller.
- **`suspend` without a library.** `core` has no coroutines library. Its tests use the small helper `await` in `Suspending.kt`.
- **Android reads regular expressions more strictly than the computer.** A `}` that is not part of a repetition must be written `\}`. The tests run on the JVM, so only the emulator shows such a mistake.
- **Robolectric lists assets differently** from Android, see `AssetModules.findFirst`.
- **The database has version 1 and no migrations.** Until the first release (step 10) the tables may change without one: then uninstall the app from the emulator. After the release every change needs a migration.
- **Several emulators.** `scripts/install.sh` uses only the virtual device `aced` and never a phone.
- **Build and emulator together need much memory.** Gradle runs without a daemon for this reason.

## Where to change what

| Task | Files |
|---|---|
| A new topic, or a changed name or starting value | `bank/<module>/module.json`, and the table in section 9 of the plan |
| A new exam | A new folder in `bank/` with `module.json`. A screen for choosing it is planned for later |
| A new format of tasks | A new class next to `GapFormat`, one entry in `TaskFormat.kt`, `types` in `module.json`, the task guide |
| A new rule for all tasks | `TaskReader.kt`, `TaskFileTest.kt`, the task guide |
| A new kind of theory block | `Theory.kt`, `readBlock` in `TheoryReader.kt`, the theory guide |
| How answers are compared | `Normalise.kt`, `AnswerTest.kt`, section 5.1 of the plan, and the same rules in `tools/compare_answers.py` |
| How words are counted | `Words.kt`, `WordsTest.kt`, section 5.2 of the plan |
| How tasks for a daily session are chosen | `DailySet.kt`, `WeakTopics.kt`, `DailySetTest.kt`, section 7.6 of the plan |
| How a series works | `Series.kt`, `SeriesTest.kt`, section 7.7 of the plan |
| Repetition | `Repetition.kt`, `RepetitionTest.kt`, section 7.4 of the plan |
| Strength or grades | `Strength.kt`, `Grade.kt` and their tests, sections 7.2 and 7.3 of the plan |
| What happens in a practice | `Practice.kt`, `PracticeState.kt`, `PracticeTest.kt` |
| What is shown before the answer | `Question.kt`, `PromptPart.kt`, `question` in each format, `QuestionTest.kt` |
| Numbers on Today or Topics | `Overview.kt`, `DailyCount.kt` and their tests |
| A new setting | A name in `LearningStore.kt`, no new column |
| A new table or column | `Tables.kt` or `DecisionTables.kt`, `Daos.kt` or `DecisionDao.kt`, `AcedDatabase.kt`, commit the new file in `app/schemas` |
| Answers written to the log | `AttemptRow` in `Tables.kt`, `NewAttempt` in `PracticeStore.kt`, `Rows.kt`, section 6 of the plan |
| A new screen | `Screen.kt`, `AcedScreens.kt`, the screen itself, a tab also in `BottomBar.kt` |
| Exercise, result, set result | `ExerciseScreen.kt`, `AnswerResultView.kt`, `SetResult.kt`, `QuestionView.kt` |
| How theory looks | `TheoryScreen.kt`, `TheorySectionView.kt`, `BookText.kt` |
| Text on the screen | `app/src/main/res/values/strings.xml` |
| Colours, fonts, sizes | `AppTheme.kt`, `colors.xml` for the icon and the start, [design.md](design.md) |
| Icon | [logo.svg](logo.svg), then `ic_launcher_foreground.xml` and `ic_launcher_one_color.xml` |
| Versions of libraries | `gradle/libs.versions.toml` |
| Versions of the SDK and tools | `scripts/env.sh`, `scripts/setup.sh`, `app/build.gradle.kts` |

## Tests

| Test | Checks |
|---|---|
| `TaskFileTest`, `TheoryFileTest` | Every rule of the guides, starting from the sample files with one thing broken |
| `BrokenFileTest` | Files that are not JSON, are cut off or have another shape |
| `BankTest`, `ModuleReaderTest` | The real files in `bank/` |
| `RatedAttemptsTest`, `StrengthTest`, `GradeTest`, `RepetitionTest` | The numbers of section 10.1 of the plan, and 1,000 random histories |
| `DailySetTest`, `WeakTopicsTest`, `SeriesTest`, `TaskPoolTest` | Which tasks are chosen, with many fixed seeds, and what happens with too few tasks |
| `DailyCountTest`, `StreakTest`, `OverviewTest` | Solved tasks, the daily goal, the week, the streak, the numbers of Today and Topics |
| `PracticeTest` | A practice with a store that can fail or wait: saved before the result, pressed twice, closed in the middle, time |
| `QuestionTest`, `BookPlaceTest` | What is shown of a task and that it has no hints, the name of a book |
| `LearningStoreTest` | Disputes, hidden tasks, open topics, settings and theory in the real database, with Robolectric |
| `AnswerTest` | Correct and wrong answers, the reason for a wrong one |
| `WordsTest` | Counting of words, the key word |
| `ImporterTest` | The database: no duplicates, attempts stay, a rejected page changes nothing. It runs with Robolectric, without an emulator |
| `PickedFilesTest` | The size limit |

| `NavigatorTest`, `BookTextTest`, `SentenceWithGapTest` | Screens saved as text and Back, highlights, the sentence that a list shows |
| `PracticeViewModelTest` | The typed answer stays when saving fails |

The screens themselves have no automatic test. Check them in the emulator.

# Architecture

For somebody who sees this code for the first time and wants to change something. It says where things are, what must stay true, what is fragile, and which files a change touches.

- What the app will do, and the reasons: [PLAN.md](../PLAN.md)
- How to use the app: [how-to-use.md](how-to-use.md)
- Formats of the files: [task-guide.md](task-guide.md), [theory-guide.md](theory-guide.md)

**Find your task in [Where to change what](#where-to-change-what), then read [What must stay true](#what-must-stay-true) and [Traps](#traps).**

## In short

An offline Android app in Kotlin. It imports files with tasks and theory, checks them, and keeps them in a Room database. It has the screens Today, Topics, Theory, Exercise, Set result, Statistics, Settings and New tasks, and it saves and restores a backup, and it sends reminders (steps 5 to 9 of the plan).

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
| `learning` | Calculates the strength, the grade and the parts of a topic from the log, plans the learning session and chooses the tasks | [TaskPool](../core/src/main/kotlin/app/aced/core/learning/TaskPool.kt), [PartStatus](../core/src/main/kotlin/app/aced/core/learning/PartStatus.kt), [LearningSession](../core/src/main/kotlin/app/aced/core/learning/LearningSession.kt) |
| `backup` | The file with all data: which tables it has, writing, reading and checking it | [BackupTable](../core/src/main/kotlin/app/aced/core/backup/BackupTable.kt), [BackupReader](../core/src/main/kotlin/app/aced/core/backup/BackupReader.kt) |
| `newtasks` | The two prompts for a language model, and reading its replies | [TaskPrompt](../core/src/main/kotlin/app/aced/core/newtasks/TaskPrompt.kt), [TaskReply](../core/src/main/kotlin/app/aced/core/newtasks/TaskReply.kt) |
| `reminders` | The saved reminder times and the next moments for them | [NextReminders](../core/src/main/kotlin/app/aced/core/reminders/NextReminders.kt) |
| `practice` | A running learning session, daily session or series: question, answer, result, next set or step | [Practice](../core/src/main/kotlin/app/aced/core/practice/Practice.kt) |

In `app/src/main/kotlin/app/aced`:

| Package | Job | Start reading at |
|---|---|---|
| (root) | Creates all objects and connects them, by hand | [AppParts](../app/src/main/kotlin/app/aced/AppParts.kt) |
| `data` | Tables, import into the database, everything that the screens read and change, exams from the assets, files of other apps | [LearningStore](../app/src/main/kotlin/app/aced/data/LearningStore.kt), [Importer](../app/src/main/kotlin/app/aced/data/Importer.kt), [Tables](../app/src/main/kotlin/app/aced/data/Tables.kt) |
| `ui` | Compose screens, navigation and the theme | [AcedScreens](../app/src/main/kotlin/app/aced/ui/AcedScreens.kt), [ExerciseScreen](../app/src/main/kotlin/app/aced/ui/ExerciseScreen.kt), [AppTheme](../app/src/main/kotlin/app/aced/ui/AppTheme.kt) |

There is no library for dependency injection. A class gets what it needs in its constructor. New objects are created in `AppParts` and, for screens, in `ui/ViewModels.kt`.

Outside the code: `bank/<module>/module.json` describes an exam, `app/schemas` has the structure of the database, `core/src/test/resources` has the sample files from the guides.

## What a screen uses

A screen talks only to three classes: `AppParts.learning` (a `LearningStore`), `AppParts.newTasks` (a `NewTaskStore`) and a `Practice` from `AppParts.newPractice(request)`. The import has its own `Importer`, and the backup its `BackupStore`. A screen never uses the database or a DAO, and never calculates a strength, a grade or a date itself.

| Screen | Reads | Changes |
|---|---|---|
| Today | `learning.readOverview()`: `answersToday`, `dailyGoal`, `streak`, `solvedThisWeek`, `weakestOpen`, `nextSession` with its `steps` and `part`, `levelTest` with `isOffered`, `answered` and `all` | `newPractice(Learning)` for the main button, `newPractice(LevelTest)` to start the level test or go on, `learning.declineLevelTest()`, `newPractice(Daily(10))`, `Daily(30)`, `Daily(10, isEndless = true)` for "No limit", `OneTopic(topicId)` for a series |
| Topics | `learning.readOverview().groups`: `group` with its name, `topics` in the order of the path, `tests` with the `latest` and `best` result, `fadingTopics`. A topic has `grade`, `isFading`, `isNew`, `isFinished`, `tests`, `unseen`, `needsNewTasks`, `isOpen`, `learnedParts` | `learning.setTopicOpen(topicId, isOpen)`, `newPractice(Test(kind, id))` for the test of a topic or a group |
| Parts of a topic | The `parts` of the topic in `readOverview().topics`: a `PartStatus` with `part` (title, `minutes`), `readPercent`, `result`, `isLearned`, `isFading`, `isNew`, `tasks`, `unseen`. `learning.readPool().tasksOf(part)` for the formats of each part | `newPractice(OneTopic(topicId, type, parts = ids))` for one or more parts. `learning.markOpened(topicId)` on opening takes the mark "New" of the topic away. `setTheoryDone` for the checkbox "Completed", `newPractice(Test(TOPIC, topicId))` |
| Theory | `learning.readPool().tasks` for the formats that the topic has, so that a series without tasks cannot be started. `learning.readTheory(topicId)`: `sections`, or `places` in the books if there are no sections. `parts`, where `part.findSections(sections)` gives the sections of one part. `learning.module.findPlace(section.source)` gives the book and the unit, `section.page` the page | `newPractice(OneTopic(topicId, type))`. `type` is null for "Any" or one of `learning.module.types`. `learning.markOpened(topicId, partIds)` for the shown parts. `learning.saveReading(topicId, part.id, percent)`: a smaller percentage than the saved one changes nothing |
| Exercise, Set result | `practice.state`, `learning.readExplainedTypes()` | the functions of `Practice`, see below. `learning.saveExplainedType(type)` |
| Statistics | `learning.readStatistics()`: the streaks, the different tasks solved, `calendar` for 20 weeks, `topics` with strength now and 30 days ago, `formats` with first attempts | Nothing |
| Settings | `learning.readDailyGoal()`, `readOpenDisputes()`, `readHiddenTasks()` | `setDailyGoal(goal)`, `acceptDispute(attemptId)`, `rejectDispute(attemptId)`, `showTask(taskId)`. `restartLevelTest()`, then `newPractice(LevelTest)` |
| Settings, reminders | `reminders.read()`, `notification.isAllowed()` | `reminders.save(settings)` |
| Backup | `backups.check`, `countAnswers` | `save`, `restore` |
| New tasks | `newTasks.chooseTopics()`, `prepare(topicIds, types, count)`, `writePrompt(order)`, `readReply(reply, order)`, `writeCheckPrompt(tasks)`, `readCheck(reply, tasks)` | `newTasks.add(tasks)` |

**Read again.** `LearningStore` does not watch the database. A screen reads again every time it is shown, also after the app comes back from the background, because a new day may have started, and after every own change.

**A grade** is a `TopicGrade`: `Graded` with letter and percent, `Fading`, or `NotEnoughAnswers` with `answers` and `needed` for "31 of 50 answers". The `result` of a part has the same type. `isFading` can also be true without a grade. `solvedThisWeek` has the days from Monday to today, so days that have not come are missing in the list.

### A running practice

After every call the screen shows `practice.state`:

| State | The screen shows | What it may call |
|---|---|---|
| `Starting` | Nothing yet | `startSet()` |
| `NoTasks` | A text: no open topic, or no tasks | `startSet()` to look again |
| `Reading` | Only in a learning session: the theory of `part` | `startSet()` if `nextStep` is not null, otherwise the session ends here. Save the reading with `learning.saveReading` |
| `Asking` | `question`, `progress` | `answer(text)` |
| `Answered` | `result`, `progress` | `next()`. `dispute()` if `result.canDispute`. `hideTask()` if not `result.isHidden` |
| `SetDone` | `correct` of `all`, `mistakes` with everything that the answer screen shows. If `offersTheory`, the theory page before the next set. In a learning session also `step`, which is done, and `nextStep`. After a test `test` with `grade`, `isPassed` and `sections`, after the level test `levelTest` | `startSet()` if `hasNextSet`. `dispute(attemptId)` for a mistake with `canDispute` |

- **A practice belongs in a view model**, so that it survives a rotation. Start every call in `viewModelScope`, on the main thread, and copy `practice.state` into a `MutableStateFlow` after it.
- **A call throws if the database fails**, and the state stays the same. Catch it as `ImportViewModel` does, show a message, and let the user press again. Keep the typed text until the state is `Answered`.
- **Time:** call `onShow()` when the app becomes visible and `onHide()` when it does not. Without `onShow()` every answer has 0 seconds.
- **`Question` is everything that may be shown before the answer.** Do not add a topic, a rule or an id to it, and do not show the topic of a series on this screen.
- **Parts of a prompt:** `Words` is normal text, `Gap` the highlighted place, `OtherGap(2)` is shown as `(2) ____`, `Mistake` are the marked words to replace. If `question.text` is not null, the gap is in the text, and `prompt` is a short hint.
- **A disputed answer** leaves the score, so `all` gets smaller and can be 0, but it stays in `mistakes` with `isDisputed`. After `dispute(attemptId)` read the whole state again: a series can be complete now, and `hasNextSet` and `offersTheory` can change.
- **A learning session** is one practice. The user can stop after any step by closing it, and there is no other way to skip one.
- **After the answer** `result.correctAnswers.first()` belongs in the gap. "Open in the theory page" goes to the topic `result.topic`, to the section whose `source` is equal to `result.source`. If there is none, open the page from the start.
- **Reason of a wrong answer:** `result.wrongReason`. `NO_MATCH` in a `choice` or `gap` needs no text.

### Inside `ui`

- **Navigation** has no library. [Navigator](../app/src/main/kotlin/app/aced/ui/Navigator.kt) keeps the open screens as a list of [Screen](../app/src/main/kotlin/app/aced/ui/Screen.kt). `MainActivity` saves them as text, so they survive the end of the process. A new screen needs a line in `Screen.toText`, in `readScreen` and in `AcedScreens`.
- **Reading screens** use `readWhenShown` in [Reading](../app/src/main/kotlin/app/aced/ui/Reading.kt) and have no view model. They draw their list only when the data is there, otherwise the saved scroll position is lost.
- **Errors.** [runSafely](../app/src/main/kotlin/app/aced/RunSafely.kt) says if an action has worked, and writes only the name of the error to the log. Where the user sees a reason, for example after an import, the view model catches the error itself.
- **View models** exist only where work must go on or be kept while the screen is created again: the import, the backup, the running practice and New tasks.
- **A file of another app** (Share, Open with) is read from the intent in [SharedFile](../app/src/main/kotlin/app/aced/SharedFile.kt) and goes to the same `ImportViewModel` as a chosen file.
- **Text of books and tasks** is drawn by `PiecesText` in [BookText](../app/src/main/kotlin/app/aced/ui/BookText.kt): highlights, and no line break inside them.
- **Theory** is drawn by [TheoryPage](../app/src/main/kotlin/app/aced/ui/TheoryPage.kt), for the theory screen and for the reading step of a session. The percentages are calculated in `ReadingProgress.kt`, a section counts by the length of its text. The line shows the present place, also after a jump, and goes down when the user goes back. The place of a part is saved only after scrolling: after a jump (opening at a source or where the user stopped, a link to a section) nothing is saved until the list moves again. Only parts that were on the screen since the last jump are updated. The saves run one after another, because the last one stays.
- **The explanation of a format** ([TaskGuide](../app/src/main/kotlin/app/aced/ui/TaskGuide.kt)) stands in the place of the task, before the first task of a format and after "?". `PracticeViewModel.cover()` stops the time of the task meanwhile, and the typed answer stays in `draft`.
- **Missing theory or tasks.** While nothing at all is loaded, Today and Topics show one message with a button for the file picker (`MissingContent`). After that the marks "needs theory" and "needs tasks" say what a topic lacks (`MissingMarks`).
- **The exercise screen** scrolls the gap into the height that is left above the buttons, also above the keyboard.

## Main flows

**Import.**

1. `SettingsScreen` opens the system file picker, or another app sends a file. `ImportViewModel` gets it, and `ImportScreen` shows the result.
2. `PickedFiles` reads it, up to 20 MB.
3. `ContentReader` checks the outer object and sees by its fields if it has tasks (`exercises`), theory (`theory`) or both. If a file has both and one side is wrong as a whole, for example not a list, this side is one `Rejected` and the other one is used.
4. `readTasks` or `readTheory` reads every item on its own (`readEach`). A bad one becomes `Rejected` with its id and the reason, the others go on. For a task, `TaskReader` checks the common fields, then its `TaskFormat` checks the rest.
5. `Importer` saves everything in one transaction and counts new and updated tasks.

**Retired tasks.** A file can have a list `retired` with ids. `RetiredTasks` saves them, `LearningStore.readPool` gives them to `TaskPool`, and it leaves out these tasks, but not the attempts at them. So they count for the topic and the statistics. A part leaves them out, because it has the attempts at the tasks that it has now. A task that comes with a later file is not retired any more. `writeContent` writes the list too, so a copy and a shared file keep it.

**Previous versions.** `ImportViewModel` gives `PreviousVersions.keep` to `Importer`, which calls it when the file is good and nothing is saved yet. If the copy fails, nothing is imported. The copies are files of `writeContent` in the folder `versions`, not in a backup. `bringBack` is a normal import of such a file. The tasks of `bank/` are imported without a copy.

**Sharing.** `ShareButton` in Settings asks `ContentSharing` for a file. It reads all tasks and theory of the exam, and `writeContent` in `:core` writes what `ContentReader` reads. Two texts with one id get different ids. The file is in the cache folder `shared`, and `FileProvider` gives it only to the app that the user chooses.

If the whole file is unusable, `ContentReader` throws `BadContentException` and nothing is saved. `FileTooBigException` comes from `PickedFiles`.

**New tasks from a language model.** The app has no internet, so the user carries the texts between the app and a chat.

1. `chooseTopics` gives the topics for "Auto". `prepare` puts the theory of the chosen topics into a `TaskOrder` and names the topics without theory. If none has theory, there is no order and no prompt.
2. `writePrompt` writes prompt 1. The rules and the example of every format come from `TaskFormat.guide`.
3. `readReply` finds the JSON with `findJson`, refuses a reply that has theory too, gives every task a new id and lets `ContentReader` check it. A task also needs a topic, format and source of the order. Every good one is a `PastedTask` with a number, and `isRepeated` if its sentence exists.
4. `writeCheckPrompt` writes prompt 2 with numbers and without answers. `readCheck` gives a `TaskCheck` for every task. `isMarked` means a different answer, a doubt or no answer.
5. `add` saves the tasks that the user left. It looks for repeated sentences again.

The phone may close the app while the user is in the chat. So [NewTasksViewModel](../app/src/main/kotlin/app/aced/ui/NewTasksViewModel.kt) keeps the choice, the order of the copied prompt, the pasted replies (at most 100,000 characters each) and the switches in the saved state, see `NewTasksSaved`. After a restart it reads the replies again. The same reply gives the same numbers, but new ids. The clipboard is read only after a tap, by `ClipboardText`.

**Backup.** The file is a JSON list. The first object is the header: version, time and the number of rows of every table. Then every row of the database is one object, in the order of `BACKUP_TABLES`.

1. `BackupStore.save` writes everything in one transaction, row by row, and then reads the file again. If it cannot be restored, it is not called saved and is deleted.
2. `check` reads the whole file and changes nothing. `BackupCheck` looks at the types, the ranges, repeated keys, the numbers of rows, and rows that point to nothing. `RowRules` makes sure that the app can show every task and theory page.
3. After the user agreed, `restore` deletes and fills all tables in one transaction, and checks the file again while it reads. Any mistake throws and takes everything back. `BackupScreen` cannot be left during this time.
4. A backup of an older version has only the tables and columns of that time, see `tablesOf(version)`. What is missing stays empty: a page is one part, nothing is read, no topic is finished and there is no test. Version 3 has the same tables as version 2, but an attempt can have the mode `level_test`.
5. The saved `bank_version` belongs to the data. So after a restore `BankLoader` compares the files of the app again, and an old backup gets the tasks of the updated app.

**Tasks of the app.** `BankLoader` imports the task files of `bank/`. `LearningStore.readPool` calls it first, so no screen can be too early. It saves a hash of the files as `bank_version` and imports again only if the hash is different. An update does not remove tasks that are no longer in the files.

**Exams.** Gradle puts the folder `bank/` into the assets of the app. `AssetModules` looks for `<module>/module.json` with the name that stands in the imported file, and `readModule` reads it. So no exam or topic is named in the code. In tests of `core`, `bankModules` reads the same files from the disk.

**Checking an answer.** `findFormat(task.type)` gives the format. `isCorrect` compares the answer with `correctAnswers`: `choice` exactly, `gap` and `kwt` after `normalise`. For a wrong answer `explainWrong` gives a `WrongReason`. `Practice` does this.

**An answer.** `Practice.answer` compares the answer and gives a `NewAttempt` to its `PracticeStore`. Only when the store returns the id, there is an `AnswerResult`. `LearningStore` is the store in the app, `FakeStore` in the tests. A second call while the first one works does nothing.

**A dispute.** On the answer screen `Practice.dispute()` saves it, in the result of a set `Practice.dispute(attemptId)`. An undecided answer is left out like a hidden task: it is no mistake that a series repeats, it does not stop a series from being complete, and it is not a rated answer for the next part. In the result of a set the end of the set is calculated again, so both ways lead to the same state.

**An accepted dispute.** The log and the task stay as they are. `judgeAttempts` counts the attempt as correct, and `LearningStore.readTasks` adds the answer to the task with `withUserAnswers`. So a new import cannot remove it. Older attempts with the same answer that were not disputed stay wrong.

**Open topics.** At the first start `topic_switches` is empty, and `LearningStore` writes a row for every topic, open or closed by `open_at_start`. After that only the user changes them, and a learning session that comes to a closed topic opens it. A topic that comes with an update has no row, so it is closed.

**Strength and grade.** `judgeAttempts` leaves out hidden tasks and applies the disputes. `readTopicHistories` takes the whole log and finds the rated attempts of every topic. `strength` and `gradeTopic` calculate from this history. The same functions work for a part: `PartIndex` finds the part of a task by topic and source, and the history of a part has all attempts at the tasks that it has now. Attempts must be in the order of the log. `readRepetition` goes through the same log and gives the due dates and the tasks for today.

**Choosing tasks.** `TaskPool` has the tasks of one exam that may be shown and the judged log. Make a new one after every set, because it does not change.

- `chooseDailySet` gives the tasks of a daily session: repetitions, new ones from the last group, and the others from parts drawn by `chooseWeak`. "No limit" is only one set of 10 after another.
- `planSession` gives the steps of a learning session and draws nothing, so Today shows the same part that the session will have. `chooseStepTasks` draws the tasks when a step begins. The rules for the part are in `CurrentPart.kt`.
- `Series` is one series 10/10 of a topic or some of its parts. `chooseSet` gives the next tasks. `afterSet` gives the series with its mistakes and failed sets, or marks it as complete.
- `countSolved` counts one day from the judged log, without hidden tasks. `countAnswers` and `countStreak` take the whole log, because the daily goal counts all answers. `readOverview` puts everything for Today and Topics together.
- `readStatistics` does the same for Statistics, with these functions. The strength of 30 days ago is calculated from the attempts until that day, with the disputes and hidden tasks of today.

**A learning session.** `Practice` gets its sets from a `PracticeSets`: `DailySets`, `SeriesSets` or `SessionSets`. `SessionSets` plans the steps once at the start, opens the topic if it was closed, and goes from step to step with `startSet()`. After the last answer of a test it saves the test. The step itself is not saved: if the app is closed, the next session makes a new plan from the log and the saved reading.

Nothing saves a `Series`: the log does not know where a set begins. If the app is closed, the answers stay and the series starts again.

**The path.** `findPath` gives the topics in the order of `module.json`. Topics that the user knew in the level test come last. `findCurrentTopic` takes the first one that has tasks and is not finished.

**The level test.** `LevelTestSets` chooses the tasks once and saves their ids. Its attempts have the mode `level_test`, so the results are read from the log, and a break changes nothing. Such an attempt does not start a part, and a mistake is not repeated before its part is started, see `isStarted` and `findAllowed`.

**Tests of topics and groups.** `chooseTest` spreads the tasks over the parts or topics. After the last answer a `SavedTest` keeps the ids of the attempts, and `readTestResult` calculates the result every time, so a dispute changes it. `isFinished` says if a topic is done: a passed test, two planned tests, or a mixed set from before 0.3.0. A test started by hand is not planned.

**The mark "New".** `NewContent` compares every import with everything that was ever in the app. The overview hides the mark also when the part was read or practised.

**Number of tasks.** `AppParts.taskCount` is a Flow, so Settings changes by itself after an import.

**Reminders.** `app/reminders`: `Reminders` plans one inexact alarm per time (`setAndAllowWhileIdle`, no exact alarm permission). An alarm reaches `ReminderReceiver`, which shows a notification only if the goal of today is not met, and plans again. It also plans after a restart, an update and a new time or time zone. `MainActivity.onStop` and a restore plan again too, so no other change has to call it.

## Data

| Table | One row is |
|---|---|
| `tasks` | A task. The key is its id |
| `theory` | The theory page of one topic. The key is module and topic |
| `attempts` | One answer of the user |
| `disputes` | "My answer is also correct" for one attempt: `OPEN`, `ACCEPTED` or `REJECTED` |
| `hidden_tasks` | "This exercise is broken" for one task. Undo deletes the row |
| `topic_switches` | A topic that is open or closed |
| `daily_goals` | A daily goal and the first day on which it counts. Before the first row the goal is 10 |
| `settings` | A name and a value. `bank_version`, `reminders`, `explained_types`, and for each exam `theory_done`, `level_test`, `tests`, `new_content`, `known_content` and `retired_tasks`, with a colon and the module after the name. Parts are saved as lines: topic, space, first source |
| `reading` | The last place in the text of a part, in percent. It can go down. The key is module, topic and the first source of the part |
| `mixed_sets` | A topic that was finished before version 0.3.0. New versions only read it |

- `details` in `tasks` is JSON with the fields that only this format has, for example `accepted`. Read it with `JsonFields`. A new format needs no new column.
- `sections` in `theory` is JSON as in the theory guide. `readSections` turns it into `TheorySection` objects. The import uses the same function as the check.
- `parts` in `theory` is JSON as in the theory guide, or null. `readTopicParts` turns it into `TopicPart` objects. A page without it is one part, and so is a topic without theory.
- A task that belongs to a longer text has its own copy of this text. So another file with the same `context_id` cannot break it.
- `bank_id`, `made_by` and `checked_by` are required in a file, but the app does not keep them.

## What must stay true

1. **Attempts are a log.** `AttemptDao` can only add and read. Only a restore replaces the whole log, after the user agreed. Do not add an update or a delete. Everything else about learning must be possible to calculate from this table.
2. **An import never touches attempts.** Tasks are saved with `@Upsert`. `attempts` has no foreign key to `tasks`, so no change of a task can delete history.
3. **An import is one transaction.** If the app is closed in the middle, nothing is saved.
4. **A bad item never stops the good ones, and it always has a reason.** Only a mistake in the outer object stops the whole file.
5. **A theory page is saved as a whole or not at all.** A rejected page does not replace the old one.
6. **No topic id, exam or number of words in the code.** They come from `module.json`. Only tests name them.
7. **`core` has no Android.** The clock, the stopwatch and the random generator are passed in from outside. `AppParts` gives the real ones.
8. **No `INTERNET` permission.** `scripts/check.sh` reads the permissions of the finished release app, because a library can add one.
9. **No text from books in this repository.** `BankTest` rejects a task with `"origin": "book"` and any theory in `bank/`. It cannot recognise copied text, so read what you add.
10. **The app ID is `app.aced`** and never changes. Android would see a different app, without the history.
11. **A backup has everything.** `BackupTablesTest` compares it with the database. Data outside of the database would be forgotten, so keep all data in it.
12. **A file that the app saved can always be restored, also by a newer app.** Do not make `RowRules` stricter, and keep reading old versions.
13. **An older database is never deleted.** Every change of a table needs a step in `Migrations.kt` and a test with a filled old database, see `MigrationTest`.
14. **The attempt is saved before the result exists.** `Practice` has no way to show a result without the id of the attempt.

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
- **Old daily goals are needed.** `DailyGoals` gives the goal of any day, and the streak uses it. Never replace the old rows by the current goal.
- **An id from a language model is never used.** It could be the id of a task that exists, and an import would replace that task. `TaskDao.add` also fails if an id exists.
- **Prompts have text of books.** They go only to the clipboard, never into a log or an error message.
- **A pasted task keeps its number** when others are removed, otherwise the check would be compared with a wrong task.
- **A backup is read as a stream.** Never put the whole file or all its rows into memory: it can have 13 MB and more. The JSON library replaces broken letters silently, so `readBackup` checks the text first.
- **A new column needs a new `BACKUP_VERSION`** and `since` in `BackupTable.kt`. It must be optional, because old files do not have it. `backup-version-1.json` is a real file of the first version, so never write it again with a newer app. An older app refuses a newer file only by this number, so the start of the header must stay as it is.
- **An attempt needs its task in a backup.** If tasks can be deleted one day, this check must go first, or the user could not restore.
- **The names in `Dispute` are saved in the database.** Do not rename them.
- **The clock is asked every time** (`now()`), because a `Clock` object would keep the old time zone of a traveller.
- **`suspend` without a library.** `core` has no coroutines library. Its tests use the small helper `await` in `Suspending.kt`.
- **Android reads regular expressions more strictly than the computer.** A `}` that is not part of a repetition must be written `\}`. The tests run on the JVM, so only the emulator shows such a mistake.
- **Robolectric lists assets differently** from Android, see `AssetModules.findFirst`.
- **Planning again drops a late alarm.** The next moment is always after now, so a reminder that Android has delayed is gone if the app is closed in between. The user has just used the app then.
- **A force stop removes all alarms** until the app is opened and left again.
- **An attempt names its topic, but not its part.** A part is found through the source of the task. So if a task gets another source, its old answers go with it, and the answers of a deleted task belong to no part.
- **The id of a part is unique only inside its topic.** Two topics can use the same place of a book, so always use topic and part together (`PartKey`).
- **A page without `parts` may repeat a source.** Files and backups from before the parts do it. Only a page with parts must have every source once.
- **A task can belong to no part**, if its topic has several parts and none has its source. It is still used in daily sessions, in tests and in a series of the whole topic.
- **A topic without tasks is never the current one**, because its test could never be done.
- **Parts are read from a cache.** To read the text of all pages takes longer than everything else in the overview. `PartsCache` compares the rows, so an import or a restore needs no call.
- **SQLite on old phones has no `ON CONFLICT DO UPDATE`.** `minSdk` 26 needs two queries, as in `ProgressDao.saveReading`.
- **Several emulators.** `scripts/install.sh` uses only the virtual device `aced` and never a phone.
- **Build and emulator together need much memory.** Gradle runs without a daemon for this reason.

## Where to change what

| Task | Files |
|---|---|
| A new topic, or a changed name or starting value | `bank/<module>/module.json`, and the table in section 9 of the plan |
| A new exam | A new folder in `bank/` with `module.json`. A screen for choosing it is planned for later |
| A new format of tasks: logic | A new class next to `GapFormat`, one entry in `TaskFormat.kt`, its `guide` for the prompts, `types` in `module.json`, the task guide. If the present kinds of `Question` do not fit, a new one there |
| A new format of tasks: screens | One entry in `TaskType.kt` with the name and the explanation from `TaskGuideText.kt`. `TaskTypeTest` fails if it is missing. A new kind of `Question` also needs its title and its field in `ExerciseScreen.kt`. One task has one answer as text: a text with many questions is many tasks with the same `context` |
| A new rule for all tasks | `TaskReader.kt`, `TaskFileTest.kt`, the task guide |
| A new kind of theory block | `Theory.kt`, `readBlock` in `TheoryReader.kt`, the theory guide |
| How answers are compared | `Normalise.kt`, `AnswerTest.kt`, section 5.1 of the plan, and the same rules in `tools/compare_answers.py` |
| How words are counted | `Words.kt`, `WordsTest.kt`, section 5.2 of the plan |
| How tasks for a daily session are chosen | `DailySet.kt`, `AllowedTasks.kt`, `WeakParts.kt`, `DailySetTest.kt`, section 7.6 of the plan |
| How a topic is divided into parts | `PartsReader.kt`, `TopicPart.kt` with the minutes, `TopicPartsTest.kt`, the theory guide |
| When a part is started or learned, and its tasks | `PartStatus.kt`, `PartIndex.kt`, `PartStatusTest.kt`, section 7.8 of the plan |
| Which part or topic comes next | `Path.kt`, `CurrentPart.kt`, `FinishedTopics.kt`, `LearningSessionTest.kt`, sections 7.9 and 7.10 of the plan |
| The level test | `LevelTest.kt`, `LevelTestTasks.kt`, `LevelTestSets.kt`, `LevelTestTest.kt`, `LevelTestPracticeTest.kt` |
| Tests of topics and groups | `SavedTest.kt`, `TestTasks.kt`, `TestResult.kt`, `TestSets.kt`, `TestsTest.kt`, section 7.11 of the plan |
| Tasks that a file takes out | `RetiredTasks.kt`, `TaskPool.kt`, `ContentReader.kt`, `ContentWriter.kt`, `read_retired` in `tools/join_files.py`, section 4.3 of the plan |
| The mark "New" | `NewContent.kt`, `TopicsAndParts.kt`, `NewContentTest.kt` |
| The steps of a learning session and their tasks | `LearningSession.kt`, `SessionTasks.kt`, `SessionSets.kt`, `LearningSessionTest.kt`, `SessionPracticeTest.kt` |
| How a series works | `Series.kt`, `SeriesTest.kt`, section 7.7 of the plan |
| Repetition | `Repetition.kt`, `RepetitionTest.kt`, section 7.4 of the plan. In a session `SessionRepetition.kt`, `FadingRepetitionTest.kt` |
| Strength or grades | `Strength.kt`, `Grade.kt` and their tests, sections 7.2 and 7.3 of the plan |
| What happens in a practice | `Practice.kt`, `PracticeState.kt`, `DailySets.kt`, `SeriesSets.kt`, `SessionSets.kt`, `PracticeTest.kt` |
| What is shown before the answer | `Question.kt`, `PromptPart.kt`, `question` in each format, `QuestionTest.kt` |
| Numbers on Today or Topics | `Overview.kt`, `DailyCount.kt` and their tests |
| Numbers on Statistics | `Statistics.kt`, `StatisticsTest.kt`, section 8.1 of the plan |
| How Statistics looks | `StatisticsScreen.kt`, `ActivityCalendar.kt`, `DayDetails.kt`, `ChangeViews.kt` |
| The prompts for a language model | `TaskPrompt.kt`, `CheckingPrompt.kt`, `guide` in each format, the prompts in the task guide |
| What is accepted from a language model | `TaskReply.kt`, `CheckingReply.kt`, `FindJson.kt` and their tests |
| Tasks that are part of the app | A file next to `module.json`, see the task guide |
| A new setting | A name for `saveSetting` in `DecisionDao.kt`, no new column |
| A new table or column | `Tables.kt`, `DecisionTables.kt` or `ProgressTables.kt` and its DAO, `AcedDatabase.kt`, `Migrations.kt`, `MigrationTest.kt`, commit the new file in `app/schemas`, and the next line |
| What a backup has | `BackupTable.kt`, `BACKUP_VERSION` in `BackupHeader.kt`, `RowRules.kt`, reading of the older version, their tests |
| Reminders | `app/reminders`, `core/reminders`, `ReminderStore.kt`, `RemindersSection.kt` |
| The file for another Aced | `ContentWriter.kt`, `ContentSharing.kt`, `ShareButton.kt` and their tests |
| Copies before an import | `PreviousVersions.kt`, `VersionsScreen.kt`, `PreviousVersionsTest.kt` |
| Saving and restoring on the screen | `BackupScreen.kt`, `BackupViewModel.kt`, `SettingsScreen.kt` |
| Answers written to the log | `AttemptRow` in `Tables.kt`, `NewAttempt` in `PracticeStore.kt`, `Rows.kt`, section 6 of the plan |
| A new screen | `Screen.kt`, `AcedScreens.kt`, the screen itself, a tab also in `BottomBar.kt` |
| The screen New tasks | `NewTasksScreen.kt`, `NewTasksChoice.kt`, `PastedTaskCard.kt`, `NoticeText.kt`, `NewTasksViewModel.kt` |
| Exercise, result, set result | `ExerciseScreen.kt`, `AnswerResultView.kt`, `SetResult.kt`, `TestSummary.kt`, `MistakeCard.kt`, `AnswerFacts.kt`, `QuestionView.kt` |
| The explanation of a format | `TaskGuideText.kt`, `TaskGuide.kt`, `TaskType.kt`, the texts `guide_*` |
| The learning session on the screen | `SessionCard.kt` on Today, `SessionReading.kt`, `SetResult.kt` |
| Level test, test results, "New" and "Completed" on the screen | `LevelTestCard.kt`, `TestViews.kt`, `TestSummary.kt`, `CompletedCheckbox.kt` |
| The coloured marks: a grade, "fading", "New", "needs tasks" | `Marks.kt`, the colours are in `AppTheme.kt` |
| How dates are written | `Dates.kt`, the short dates of tests are in `TestViews.kt` |
| The list of the parts of a topic | `PartsScreen.kt`, `PartRow.kt`, `MissingMarks.kt`, `SeriesChoice.kt` |
| How theory looks | `TheoryScreen.kt`, `TheoryPage.kt`, `TheorySectionView.kt`, `BookText.kt` |
| How much is counted as read | `ReadingProgress.kt` and its test, `TheoryPage.kt` |
| Text on the screen | `app/src/main/res/values/strings.xml` |
| Colours, fonts, sizes | `AppTheme.kt`, `colors.xml` for the icon and the start, [design.md](design.md) |
| Icon | [logo.svg](logo.svg), then `ic_launcher_foreground.xml` and `ic_launcher_one_color.xml` |
| Versions of libraries | `gradle/libs.versions.toml` |
| Versions of the SDK and tools | `scripts/env.sh`, `scripts/setup.sh`, `app/build.gradle.kts` |

## Tests

| Test | Checks |
|---|---|
| `TaskFileTest`, `TheoryFileTest` | Every rule of the guides, starting from the sample files with one thing broken |
| `TopicPartsTest`, `PartStatusTest` | The list of parts in a page and every mistake in it, and when a part is started or learned |
| `JoinedFileTest` | One file with tasks and theory, also with one broken side or a list of retired tasks |
| `BrokenFileTest` | Files that are not JSON, are cut off or have another shape |
| `BankTest`, `ModuleReaderTest` | The real files in `bank/` |
| `RatedAttemptsTest`, `StrengthTest`, `GradeTest`, `RepetitionTest` | The numbers of section 10.1 of the plan, and 1,000 random histories |
| `DailySetTest`, `WeakPartsTest`, `SeriesTest`, `TaskPoolTest`, `LearningSessionTest` | Which tasks are chosen, with many fixed seeds, and what happens with too few tasks |
| `StatisticsTest`, `BigStatisticsTest`, `BigStatisticsStoreTest` | The numbers of Statistics from a history counted by hand, and the time with 50,000 answers |
| `DailyCountTest`, `StreakTest`, `OverviewTest` | Solved tasks, the daily goal, the week, the streak, the numbers of Today and Topics |
| `NextRemindersTest`, `ReminderSettingsTest` | The next reminder times, also at midnight and in summer time, and a broken saved value |
| `SessionPracticeTest` | A whole learning session, step by step, also with a failing store and disputes |
| `LevelTestTest`, `LevelTestPracticeTest`, `TestsTest`, `FadingRepetitionTest` | The path and the level test, tests with grades, the places of fading parts in a repetition |
| `NewContentTest`, `TopicsAndPartsTest` | The mark "New" after imports |
| `MigrationTest` | A filled database of version 1 opens with every row, and the new things can be saved |
| `BigOverviewStoreTest` | One file with 4,000 tasks and all topics, 5,000 answers: the time of the import and the overview |
| `PracticeTest` | A practice with a store that can fail or wait: saved before the result, pressed twice, closed in the middle, time |
| `AutoTopicsTest`, `TaskPromptTest` | Which topics "Auto" takes, what stands in the prompt, and that its example can be imported |
| `TaskReplyTest`, `CheckingTest` | Replies with text around them, broken, cut off, with known ids or sentences, and what marks a task |
| `QuestionTest`, `BookPlaceTest` | What is shown of a task and that it has no hints, the name of a book |
| `LearningStoreTest` | Disputes, hidden tasks, open topics, settings and theory in the real database, with Robolectric |
| `AnswerTest` | Correct and wrong answers, the reason for a wrong one |
| `WordsTest` | Counting of words, the key word |
| `ImporterTest` | The database: no duplicates, attempts stay, a rejected page changes nothing. It runs with Robolectric, without an emulator |
| `NewTaskStoreTest`, `BankLoaderTest` | New tasks in the real database, and the tasks of the app at the first start and after an update |
| `PickedFilesTest` | The size limit |
| `BackupFileTest` | Every value comes back, and every kind of bad file is refused with a reason |
| `BackupTablesTest` | Fails if a table or column of the database is not in the backup |
| `BackupStoreTest` | Restore in the real database: the same strength, grades, dates and streak, a bad file or a closed app changes nothing |
| `BigBackupTest`, `BigBackupStoreTest` | 3,000 tasks and 50,000 answers: memory, size and time |

| `NavigatorTest`, `BookTextTest`, `SentenceWithGapTest` | Screens saved as text and Back, highlights, the sentence that a list shows |
| `BackupViewModelTest` | Nothing is replaced before the user agrees, messages for bad files |
| `PracticeViewModelTest` | The typed answer stays when saving fails |
| `NewTasksViewModelTest` | A pasted reply, marked and repeated tasks, the state after a restart |

The screens themselves have no automatic test. Check them in the emulator.

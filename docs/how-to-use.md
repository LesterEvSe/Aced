# How to use Aced

Aced helps you prepare for an English exam: you read a rule, practise it, and see how well you know it. It works without internet, and all your data stays on your phone.

## Start

1. Install the app. It has no theory and no tasks yet: **Today** and **Topics** say so.
2. Press **Import a file** and choose your file, see [Load files](#load-files).
3. Press **Go to Today** and start.

## Load files

Aced reads theory and tasks from JSON files. One file can have only tasks, only theory, or both.

1. Copy the files to your phone, for example into the folder **Download**.
2. In Aced open **Settings**, press **Import a file** and choose a file.
3. Read the result: new tasks, updated tasks, theory pages, **Tasks taken out** if the file has a list of tasks that should not come any more, and **Not imported** if something was wrong.
4. If you have more files, do the same with the next one. You choose one file at a time.

You can also press **Share** or **Open with** in a file manager and choose Aced.

**Good to know**

- The order of the files does not matter. The app looks at the content of a file, not at its name.
- You can load a file again at any time. A task with the same `id` is updated, a theory page replaces the old page of its topic, and your answers stay.
- If some tasks have a mistake, the good ones are still loaded, and the app names every bad one with the reason.
- A backup is not such a file. Use **Restore backup** for it.
- A reply of a language model does not need a file. Use **Paste reply**, see [Make new tasks](#make-new-tasks).

| The app says | What to do |
|---|---|
| The file is not valid JSON | A comma, a quotation mark or a bracket is missing, or the file was not copied completely. Copy it again, or check it in an editor |
| "schema" is not 1 | The file is not made for Aced, or `"schema": 1` is missing |
| The file has neither tasks nor theory | It needs the list `exercises`, the list `theory`, or both |
| The reply has both tasks and theory | A model may only make tasks. Ask it to send the tasks without theory |
| The exam is unknown | `module` must be `b2-first` |
| The file is not UTF-8 text | Save it again with the encoding UTF-8 |
| The file is too big | The limit is 20 MB. Make smaller files |
| The topic "…" is unknown | The topic is new, so update the app first. In your own file, check the name |

**Your own files.** The formats, with examples that you can copy, are in the [task guide](task-guide.md) and the [theory guide](theory-guide.md). Two small files that work are in [core/src/test/resources](../core/src/test/resources).

### When two files have the same things

Nothing is loaded twice. The file that you load **last** wins:

| In both files | What happens |
|---|---|
| A task with the same `id` | It is replaced by the new one and counted under **Updated tasks**, also if nothing in it changed. Your answers to it stay |
| Theory of the same topic | The whole page is replaced, the two pages are not mixed. If the new page is shorter, the rest of the old one is gone |
| The same sentence with another `id` | Both tasks stay, because the app compares only the `id` |
| Everything that is only in the app | It stays. An import never deletes a task, a topic or an answer |
| A task that the new file takes out | You do not get it any more. Your answers to it still count for the topic. It is back when a later file has it again |

**If the new file made something worse:** open **Settings**, **Previous versions**, and press **Bring back**. Before every import the app saves a copy of all tasks and theory by itself, and it keeps the last three. Replaced tasks and pages return, tasks that came later stay, and your answers do not change.

## Share tasks and theory

**Settings**, **Share tasks and theory** makes one file from everything in the app and opens the share menu of your phone, for example for Telegram. The other person opens the file with Aced or uses **Import a file**.

The file also has the tasks that you made with a language model. It does not have your answers, statistics and settings. For those use a [backup](#backup).

Text of books is protected by copyright. Share a file with such text only between your own devices.

## The level test

At the start **Today** offers the **level test**: two tasks of every topic, so that you do not have to learn what you know already. It shows no theory. Press **Start**, stop whenever you want, and later press **Continue**. With **Not now** the offer goes away. **Settings**, **Level test** starts it again at any time.

A topic with both answers correct moves to the end of your path. It is not removed, because two correct answers can be luck.

## Your path

**Start** teaches the topics in one order, from basic to hard: nobody meets the future perfect before the present simple. **Topics** shows the same order, in groups such as **Future** or **Passive**. You can still practise any topic or part by hand.

## Every day

Open **Today** and press **Start** on **Learning session**. You learn one small part of a topic, not the whole topic. The app decides everything, and it takes about 15 minutes:

1. **Read**: the theory of one part, about 5 minutes. A session always starts with it, so you never have to find out what to learn next.
2. **Practise**: 10 tasks. From the second part on, 3 of them are from earlier parts, so you have to choose between the rules.
3. **Repeat**: up to 5 tasks from what you learned before. The first time there is nothing to repeat.

**You know the theory already?** Tick **Completed** on the card or at the end of the theory. From then on **Start** gives you the tasks at once. The list of parts of a topic has the same checkbox for each part and for the whole topic. A part with a result of 90% or more is learned: its theory does not come again, only some tasks to repeat. Untick it at any time. It does not change your results.

With 70% or more correct in your last answers for this part (at least 7 answers), the next session brings the next part. With fewer you get the same part again with new tasks.

After the last part of a topic you get its [topic test](#tests), and then the next topic starts. You can stop after any step, every answer counts.

For days when you only want tasks, there are **10 tasks**, **30 tasks** and **No limit**. In these sets:

- about 20% are mistakes that it is time to repeat
- about 20% are new tasks from your newest topics
- the rest is from your open topics, and weak ones come more often

**Today** shows which topics these sets use. To change them, press **Choose topics** and use the switches: for example, leave on only the two topics that you want to train. A learning session opens the next topic by itself.

The **streak** counts the days in a row on which you met your goal of answers. It is 10 at the start, and you can change it in **Settings**. Wrong answers count for the goal too, so a hard day does not break it.

## Parts of a topic

A topic is divided into parts that you can learn in one sitting.

1. Open **Topics** and tap the topic. For each part you see the minutes to read, where you stopped reading, your result and the number of tasks.
2. **Read** opens the theory of the part: the exact text of the book, and below it **In simple words**. **Read the whole topic** shows all parts. The line at the top shows where you are now: 0% at the top, 100% at the end, and less again when you go back. The page opens where you stopped.
3. Choose a format, then press **Practise** on a part, or press **Start a series** for the whole topic. To practise several parts together, press **Choose** on each of them.

A part is **learned** when 90% of your last 20 answers in it are correct. A part with fewer tasks needs fewer answers.

A topic or a part that came with a new file has the mark **New** until you open it.

A series is complete when all answers of a set are correct. Otherwise the next set brings your mistakes again, together with other tasks. After three sets in a row with mistakes the app offers you the theory.

**needs theory** and **needs tasks** next to a topic say what your files do not have yet, or that it has fewer than 10 new tasks.

## Tests

| Test | Tasks | When |
|---|---|---|
| Topic test | Up to 20, from all parts of the topic | **Start** gives it after the last part. By hand: in the list of parts |
| Block test | Up to 30, from all topics of a group | **Start** gives it after the last topic of the group. By hand: in **Topics** |

A test ends with a grade and shows the correct answers of each part or topic. **Topics** and the list of parts show your results with their dates. A test that you leave before the end has no result, but its answers count.

- A topic test is passed with 90%. Then the topic is finished.
- If you do not pass the test that **Start** gave you, you get the weak parts once more and then a second test. After it the topic is finished in any case.
- A block test holds nothing up.
- **fading** next to a result means that you have had no correct answer in the topic for more than two weeks. Take the test again.

## The tasks

| Format | What you do |
|---|---|
| Choice | Choose one of the answers |
| Gaps | Write the missing words, or correct the marked ones |
| Key word | Finish the second sentence so that it means the same. Use the key word, do not change it, and write 2 to 5 words |

Before the first task of a format the app explains how it works, with an example. The **?** above a task shows this again.

- Capital letters, extra spaces and a full stop at the end do not matter. `didn't` and `did not` are the same.
- A spelling mistake makes the answer wrong, as in the exam.

At the end of a set every mistake shows all accepted answers, the rule, a link to the theory and **My answer is also correct**.

**If the app is wrong:**

- **My answer is also correct**: the answer does not count until you decide in **Settings**, under **Disputed answers**. If you accept it, the app knows this answer from then on.
- **This task is broken**: you never see the task again. **Settings**, **Hidden tasks** brings it back.

## Your mistakes come back

A task with a wrong answer comes back the next day. If you solve it then, it comes back after 3, 7 and 14 more days. After that it is finished. A new mistake puts it back to the start.

## Grades

A topic gets a grade after 50 answers. Until then you see, for example, "31 of 50 answers".

<img src="grades.png" width="600" alt="The grades with their colours. A+ from 96%, A from 90%, B from 82%, C from 74%, D from 64%, E from 60%, FX from 35%, F below 35%">

The column **Last 50** is the grade of a topic. A test has the same letters, counted only from its own answers.

- The grade looks at your last 50 answers, so it can go up and down.
- Only the first answer to a task counts, or an answer after a break of at least 14 days. So you cannot get an A by remembering the answers.
- **fading** means that you have had no correct answer in this topic for more than two weeks. One correct answer brings the grade back.

**Statistics** shows your last 20 weeks, how your topics changed in 30 days, and how many tasks you solve at the first try.

## Make new tasks

When a topic has few new tasks, you can make more with a language model, for example Gemini or Claude. Aced has no internet, so you carry the text yourself.

1. In **Topics** press **Make new tasks**, then **Copy prompt**.
2. Paste it into a chat with the model and copy the whole reply.
3. Go back to Aced and press **Paste reply**. The app checks the tasks and shows them with their answers.
4. Better: press **Copy checking prompt**, paste it into a chat with *another* model, copy its reply and press **Paste check**. Tasks with a different answer are marked and switched off.
5. Press **Add**.

The prompt contains the theory of the chosen topics, so the company behind the chat gets this text. If it comes from a book, send it only if you may.

## Reminders

Switch them on in **Settings**. There are up to three a day, and they come only if you have not met your goal yet. They can be late, sometimes by up to an hour.

If no reminder comes, press **Battery settings of Aced** and remove the restrictions. On Xiaomi and POCO phones you may also have to allow **Autostart** for Aced in the settings of the phone.

## Backup

**Settings**, **Save backup** puts everything into one file: your answers, settings, tasks and theory. Save one from time to time, and always before you uninstall the app or change your phone. Uninstalling deletes all data.

**Restore backup** replaces everything in the app with the file. Do not share the file if it has text from a book.

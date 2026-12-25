# How to use Aced

Aced helps you prepare for an English exam: you read a rule, practise it, and see how well you know it. It works without internet, and all your data stays on your phone.

## Start

1. Load your files, see [Load files](#load-files).
2. Open **Topics**. The switch next to a topic means "use it in daily sessions". At the start only *Verb + -ing / to* and *Preposition + -ing* are on. A new topic that comes with an update is off until you switch it on.
3. Open **Today** and start.

## What Aced trains

Aced is for one paper of the exam: **Reading and Use of English**.

| Part of English | In Aced |
|---|---|
| Grammar | 21 topics of B2. More basic topics come next |
| Vocabulary | Word formation, phrasal verbs, collocations, prepositions, words in contrast |
| Texts | Short texts with gaps. Long texts with questions are planned |
| Writing, listening, speaking | Not in Aced. Practise them in another way |

The goal is a confident C1:

1. Learn the B2 topics until they have the grade A.
2. Practise whole parts of the exam with long texts. *Planned*
3. Go on with the topics of C1. *Planned*
4. Solve complete C1 papers that you have never seen. *Planned*

Read real English next to the app, for example an article every day. No app can replace that.

## Load files

Aced reads theory and tasks from JSON files. One file can have only tasks, only theory, or both.

1. Copy the files to your phone, for example into the folder **Download**.
2. In Aced open **Settings**, press **Import a file** and choose a file.
3. Read the result: new tasks, updated tasks, theory pages, and **Not imported** if something was wrong.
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

## Every day

1. Open **Today** and press **Start 10 tasks**. **30 tasks** and **No limit** are there for days with more time.
2. Answer, press **Check**, read the rule, press **Next**.
3. Continue until you reach your daily goal. It is 10 answers at the start, and you can change it in **Settings**.

In a daily session the app chooses the tasks:

- about 20% are mistakes that it is time to repeat
- about 20% are new tasks from your newest topics
- the rest is from your open topics, and weak ones come more often

The **streak** counts the days in a row on which you met your goal. Wrong answers count for the goal too, so a hard day does not break it.

## Learn one topic

1. Open **Topics** and tap the topic. You see the exact text of the book, and below it a short explanation, **In simple words**.
2. At the end of the page choose a format and press **Start a series**.
3. A series is complete when all 10 answers of a set are correct. Otherwise the next set brings your mistakes again, together with other tasks.

After three sets in a row with mistakes the app offers you the theory.

## The tasks

| Format | What you do |
|---|---|
| Choice | Choose one of the answers |
| Gaps | Write the missing words, or correct the marked ones |
| Key word | Finish the second sentence so that it means the same. Use the key word, do not change it, and write 2 to 5 words |

- Capital letters, extra spaces and a full stop at the end do not matter. `didn't` and `did not` are the same.
- A spelling mistake makes the answer wrong, as in the exam.

**If the app is wrong:**

- **My answer is also correct**: the answer does not count until you decide in **Settings**, under **Disputed answers**. If you accept it, the app knows this answer from then on.
- **This task is broken**: you never see the task again. **Settings**, **Hidden tasks** brings it back.

## Your mistakes come back

A task with a wrong answer comes back the next day. If you solve it then, it comes back after 3, 7 and 14 more days. After that it is finished. A new mistake puts it back to the start.

## Grades

A topic gets a grade after 50 answers. Until then you see, for example, "31 of 50 answers".

| Grade | Correct |
|---|---|
| A+ | 96% or more |
| A | 90% |
| B | 82% |
| C | 74% |
| D | 64% |
| E | 60% |
| FX | 35% |
| F | less |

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

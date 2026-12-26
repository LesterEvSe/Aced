# Design

![Today, Topics, theory, a task after a wrong answer, and Statistics](screens.png)

The app is used every day, often for a long time. So it is dark and calm: few bright areas, and warm, slightly cream text instead of white. The background is a very dark green and not black, because light text on black can seem to glow, and cards on black are hard to see. The main colour is the green water of a lagoon, kept deep. Bright green appears only in small places, where it carries information.

## Files

| File | Contains |
|---|---|
| `docs/design/*.html` | The screens with exact sizes and working buttons. Open them in a browser, start with `Main.html` |
| `docs/design/preview.js` | Makes these pages work in a browser. It is not part of the app |
| `docs/logo.svg`, `docs/logo-name.svg` | The phone icon and the whole name |
| `docs/screens.png` | The screens of the app, with invented data |
| `docs/grades.png` | All grades with their colours, for the guide |
| `content/design/Theory.html` | The full theory page. It uses sentences from the books, so it is in the private repository |

`Exercise.html?preset=regret to tell` shows the exercise after a wrong answer. All numbers in the screens are sample data. The Settings screen is not drawn: it uses the same cards and rows.

If the app and these files differ, the app is right. Update this document when a colour or a rule changes.

## Decided after the pictures

The pages show an earlier state. These points of [PLAN.md](../PLAN.md) are newer:

- **Theory page:** the text of the book stands first, word for word, on the normal background, with the book, unit and page above it. Below it "In simple words" is a card in the Surface colour, with the Ukrainian note inside it. `docs/design/` and the picture have only our own words, so they are a model for the look and not for the content.
- **Statistics:** the calendar and the numbers count solved tasks, not all answers. A topic can also go down: then the lost part of its bar uses the Attention colour.
- **Topics:** the mark "fading" uses the Attention colour, like "needs tasks", and stands in the place of the grade.
- **New tasks** is a new screen without a picture. It has a switch between "Auto" and "My choice", chips for topics and formats like the ones on the theory page, and the buttons "Copy prompt" and "Paste reply".
- Texts in the app say "tasks" and "theory".
- **Today:** above the learning session a card offers the level test. Its button is outlined, so the session keeps the only main button. With very large text the days of the week have two letters, "Mo".
- **Topics:** the heading is the name of the exam. Below it the groups have their names, in the order of the path, each with its last block test and the link "Block test" on the same line.
- **Parts of a topic:** two groups with headings, "Whole topic" and "Parts". The format chips stand with the parts.
- **Checkbox "Completed":** it marks theory as completed, on Today, at the end of the theory and in the list of parts. It is the only checkbox. Parts are chosen for practice with the chip "Choose".
- **Mark "New":** Strong text on Main.
- **Result of a test:** the grade as a mark (a topic test also says "Passed" or "Not passed", a block test does not), one sentence about what comes next, then one row for each part or topic. A row with mistakes has an Attention mark that says how many.
- **Theory header:** no list of main patterns, because theory files have none. The links to the sections are one line that scrolls, because a page can have more than 20.
- **Theory blocks:** a list of words is one text with commas. A table of three or more columns is one small block for each row, with the first cell as its title.
- **Exercise:** the answer field and the button stand at the bottom, above the keyboard. The label "Your answer" is inside the field.
- **Long text:** only the text scrolls. The hint and the options stay above the button, and the current gap has a box like a highlighted form. After the answer the verdict comes before the text. Lists show only the sentence with the gap.

## Logo

<img src="logo-name.svg" width="285" alt="The word Aced, the crossbar of the A is a tick">

The crossbar of the A is a tick: the top grade and a correct answer. [logo.svg](logo.svg) is the phone icon with the letters "Ac", [logo-name.svg](logo-name.svg) is the whole name.

- "Ac" is in the green of grade A, `#7FD48A`. The first two letters are the Ukrainian word «ас». The tick and "ed" are Strong text, the background is Lagoon.
- The right leg of the A is cut where the tick passes, so the logo also works in one colour, for the themed icons of Android 13.
- The icon is 108 by 108 units, of which the file shows the middle 72. The letters are inside the circle of 66 units in the middle, which no phone cuts off.
- The letters are drawn lines, not a font.

## Rules

- There is only a dark theme.
- The interface and the grammar text are in English. Ukrainian is used only where a difference is easy to miss, for example *stop doing* and *stop to do*.
- English sentences use the serif font, everything else uses the sans-serif font. This way an example is never mixed up with an explanation.
- The grammar form that matters is highlighted in every example, always in the same colour.
- Colour is never the only sign: "Wrong", "Correct" and "needs tasks" are also written as words, and a grade is a letter with its percentage, `A 92`.
- Before the answer, the exercise screen does not show the name of the topic, because it is a hint.
- Text has a contrast of at least 4.5 to its background. Everything that can be pressed is at least 44 dp high, except the days in the calendar, which also have arrow buttons.

## Colours

| Name | Value | Used for |
|---|---|---|
| Ground | `#0A1411` | Background of every screen |
| Bar | `#0E1B17` | Bottom bar |
| Surface | `#13231E` | Cards, quiet buttons, word lists, the text field |
| Line | `#213B33` | Thin lines between rows, borders, small buttons on a card |
| Lagoon | `#0A3F34` | Header of Today and of a grammar page |
| Main | `#0C5E4C` | The main button of a screen |
| Accent | `#4DB592` | Links, the active tab, text on quiet buttons, progress |
| Bright | `#62C09B` | Filled goal cells, key forms on a Lagoon header |
| Text | `#D3D6C8` | Normal text |
| Strong text | `#E8E9DC` | Text on Lagoon and Main |
| Quiet text | `#97A698` | Notes and labels |
| Quiet text on Lagoon | `#A6C2AF` | Date, "of 10", names of the patterns |
| Key form | `#CDE8CB` on `#114C3C` | The highlighted grammar form in an example |
| Ukrainian note | `#8FBD9C` | Explanations in Ukrainian |
| Wrong | `#E39A8E` on `#33191A` | Wrong answer, typical mistake |
| Correct | `#B4C96F` on `#262E14` | Correct answer. Yellow-green, so it differs from the main colour |
| Attention | `#D6BC84` on `#322A16` | "needs tasks", "fading" |

### Grades

From green to red, but quiet enough for a dark screen. The letter and the percentage are always written, so the colour is never the only sign.

| Grade | Text | Background | |
|---|---|---|---|
| A+ | `#0A1411` | `#7FD48A` | The only solid mark, because it is the goal |
| A | `#7FD48A` | `#14361F` | The green of the logo |
| B | `#B9CF74` | `#29321A` | Yellow-green |
| C | `#DCC872` | `#343017` | Yellow |
| D | `#E0AE70` | `#382913` | Orange |
| E | `#E09A78` | `#392116` | Orange-red |
| FX | `#E39A8E` | `#33191A` | Red, the same as Wrong |
| F | `#F2BDB4` | `#5C2529` | Light red on a stronger red |

The green `#7FD48A` is used only for the logo and the grades A+ and A.

### Calendar and small parts

The calendar has five levels by solved tasks per day:

| Solved | 0 | 1–9 | 10–29 | 30–59 | 60 or more |
|---|---|---|---|---|---|
| Colour | `#1A2C26` | `#114C3C` | `#18785D` | `#22A880` | `#3DF2B0` |

It is one green that gets brighter and stronger, never paler, so the best days stand out.

Outlines of quiet buttons use `#196655`, empty goal cells on Lagoon `#2C7564`, days that have not come yet `#2A4A41`, lines on Lagoon `#155346`. The introduction of a grammar page uses `#CFDCCB`.

A switch that is on uses `#1F8E6E`, a switch that is off uses `#2F4A42`.

## Type

Both fonts have Cyrillic letters and the SIL Open Font License. The app works without internet, so the font files are part of it.

| Font | Used for | Sizes |
|---|---|---|
| Onest | Interface and explanations | Screen title 26, grammar page title 32, section 21, card title 17–18, text 16 (17 on a grammar page), notes 14–15, labels 12–13 |
| Literata | English sentences and word lists | Exercise 20, example 18, word list 16, table 15 |

The number of answers today is the largest thing in the app: 76.

## Sizes

- Screen margin 20, space between sections 24–28 (36 on a grammar page), space inside a card 16.
- The fonts are Onest and Literata from github.com/google/fonts, upright styles only, with their licences in `app/src/main/assets/licenses`.
- Main button 56 high, other buttons 44–48, corners 12. Cards have corners of 14.
- Highlight: corners 3, and it never breaks across two lines.

## Screens

1. **Today.** Answers out of the daily goal, the streak, buttons for a session, the weakest open topic, the answers of this week.
2. **Topics.** A card for topics that need new tasks, then all topics by group with their grade, or with the number of answers until there are 50. A tap opens the grammar page, the switch adds the topic to daily sessions.
3. **Grammar page.** The main patterns, links to the sections, then for each section: the rule, the words, examples, a typical mistake. At the end the sources and a button for a series.
4. **Exercise.** The task, the answer field, then the result with the reason, all accepted answers, the rule and a link to the grammar page.
5. **Statistics.** The streak, the calendar for 20 weeks, details of the chosen day, the change of each topic in 30 days.

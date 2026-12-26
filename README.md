<div align="center">

<img src="docs/logo-name.svg" width="285" alt="Aced: the crossbar of the A is a tick">

# Aced

An offline Android app for people who prepare for English exams.<br>
First you read the rule, then you practise it until you get an A.

</div>

The name means "got a top mark", and *ace* is also the Ukrainian word «ас», an expert.

## What it does

- **Theory and tasks for 33 topics of B2 First**, without internet. All data stays on the phone.
- **Daily sessions:** the app repeats your mistakes and chooses the topics that you know worst.
- **Series 10/10:** one topic, until all ten answers of a set are correct.
- **Honest grades** from F to A+, a calendar and reminders.
- **New tasks** with any language model: copy a prompt, paste the reply, and the app checks it.

The goal is the paper *Reading and Use of English* up to a confident C1. Now Aced has the topics of B2. Long texts and C1 are the next steps in the [plan](PLAN.md).

**[How to use Aced](docs/how-to-use.md)** explains every screen. **[What changed](CHANGELOG.md)** lists the news of every version.

Download the app from [Releases](https://github.com/LesterEvSe/Aced/releases). It needs Android 8 or newer. The state of the work is in [PLAN.md](PLAN.md).

The theory and most tasks come from books, so they are not in this repository. With only the public files you have the app and a few sample tasks. You can add your own files in the [task format](docs/task-guide.md) and the [theory format](docs/theory-guide.md).

## Prepare a computer

You need Linux (x86_64), about 12 GB of free disk space and internet.

```sh
scripts/setup.sh
```

It puts JDK 21 in `~/.jdks` and the Android SDK in `~/Android/Sdk`, and creates the virtual device `aced`. `sudo` is not used. It asks you to accept the Android SDK licences. You can run it again at any time.

## Run

```sh
scripts/install.sh
```

It builds the app, starts the emulator if needed, installs the app and opens it. The emulator needs about 4 GB of free memory.

To try the import, copy the sample files to the emulator. Then press **Import a file** in **Settings**.

```sh
~/Android/Sdk/platform-tools/adb -s emulator-5554 push core/src/test/resources/. /sdcard/Download
```

## Test

```sh
scripts/check.sh
```

It runs the unit tests and Android lint, checks the files in `bank/`, and makes sure that the app has no internet permission. It does not need the emulator.

## Release

Set `versionName` and a bigger `versionCode` in `app/build.gradle.kts`, write what changed for the users in `CHANGELOG.md`, commit, and run:

```sh
scripts/release.sh 0.1.0
```

It makes a signed tag and pushes it after a question. GitHub runs all tests and tries the finished app on Android 16, 15 and 14. Then the script signs this file on your computer and makes a draft release. Read the draft and press **Publish** on GitHub.

The first run creates the signing key in `~/.config/aced`. **Back up this folder.** Without the key the app cannot be updated. It never goes to GitHub.

To try a finished app in the emulator without a release, use `scripts/try-app.sh APP.apk`. It removes an older Aced from the emulator.

## Folders

| Folder | Contains |
|---|---|
| `app` | The Android app |
| `core` | The logic in plain Kotlin, without Android |
| `bank` | Exams with their topics, and our own tasks |
| `scripts` | The scripts above |
| `tools` | Python scripts for books and checks. They run on the computer, not in the app |
| `docs` | [How to use the app](docs/how-to-use.md), [architecture](docs/architecture.md), [design](docs/design.md), guides for [tasks](docs/task-guide.md) and [theory](docs/theory-guide.md), [your own file from books](docs/book-file.md) |

`content/` is not here. It has text from books, which is copyrighted, so it is a private repository.

## Help

See [CONTRIBUTING.md](CONTRIBUTING.md).

## Licence

MIT, see [LICENSE](LICENSE). It covers the code and our own tasks, not the books.

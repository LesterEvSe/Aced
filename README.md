<div align="center">

<img src="docs/logo-name.svg" width="285" alt="Aced: the crossbar of the A is a tick">

# Aced

An offline Android app for people who prepare for English exams.<br>
First you read the rule, then you practise it until you get an A.

</div>

The name means "got a top mark", and *ace* is also the Ukrainian word «ас», an expert.

The app is not ready yet: it can import tasks and theory, but not practise them. [PLAN.md](PLAN.md) says what it will do and what is done.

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

To try the import, copy the sample files to the emulator. Then press **Import a file** in the app.

```sh
~/Android/Sdk/platform-tools/adb -s emulator-5554 push core/src/test/resources/. /sdcard/Download
```

## Test

```sh
scripts/check.sh
```

It runs the unit tests and Android lint, checks the files in `bank/`, and makes sure that the app has no internet permission. It does not need the emulator.

## Folders

| Folder | Contains |
|---|---|
| `app` | The Android app |
| `core` | The logic in plain Kotlin, without Android |
| `bank` | Exams with their topics, and our own tasks |
| `scripts` | The scripts above |
| `tools` | Python scripts for books and checks. They run on the computer, not in the app |
| `docs` | [Architecture](docs/architecture.md), [design](docs/design.md), guides for [tasks](docs/task-guide.md) and [theory](docs/theory-guide.md) |

`content/` is not here. It has text from books, which is copyrighted, so it is a private repository.

## Help

See [CONTRIBUTING.md](CONTRIBUTING.md).

## Licence

MIT, see [LICENSE](LICENSE). It covers the code and our own tasks, not the books.

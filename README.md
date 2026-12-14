# Hisaab

A personal Android expense tracker. It reads HDFC Bank SMS, turns each one into a transaction, asks "What was this for?" in a notification you can reply to, and warns at 80% and 100% of daily, weekly and monthly limits.

It works fully offline. The app has no `INTERNET` permission, and the build fails if a library adds it.

## Build and install

You need Android Studio. Open this folder, connect a phone with USB debugging on, and press **Run**. From a terminal:

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew installDebug   # build and install on the connected phone
./gradlew check          # formatting, static analysis, lint and tests
```

Run `ln -s ../../scripts/pre-commit .git/hooks/pre-commit` once to check formatting before every commit.

Always install builds made on the same computer. They share a signing key, so updates keep your data. A build from another computer has a different key, and Android makes you uninstall first, which deletes the data.

## Documentation

| File | What it covers |
|---|---|
| [docs/SPEC.md](docs/SPEC.md) | What the app does |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | How it's built and why |
| [docs/CODING-STANDARDS.md](docs/CODING-STANDARDS.md) | Folder layout, naming, tests |
| [docs/OPEN-QUESTIONS.md](docs/OPEN-QUESTIONS.md) | Decisions made and still open |
| [diagrams/](diagrams/README.md) | Diagrams |

The font is [Inter](https://rsms.me/inter/), under the licence in [licenses/](licenses/).

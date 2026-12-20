# Hisaab

A personal Android expense tracker for one user (Girish, also the only developer). It reads HDFC Bank SMS (GPay UPI, debit card, credit card), turns each one into a transaction, asks "What was this for?" in a notification with an inline reply, and warns at 80% and 100% of daily, weekly and monthly limits. Fully offline, sideloaded, Android 8.0+ (minSdk 26), any phone brand. Package `com.girish.hisaab`.

**Current state:** Phase 1 is built, plus categories and the Insights tab (version 0.2.0, schema 2; SPEC §4.11–4.12) in `:domain`, `:data` and `:app`, with shared Gradle setup in `build-logic/`. Still open: checking the parser against real HDFC SMS, and the 7-day trial on a real phone (SPEC §10). Update this line as that changes.

## Docs: read the relevant one before changing anything

| File | Use it for |
|---|---|
| `docs/SPEC.md` | What to build: requirement IDs (`FR-*`, `NFR-*`), SMS types M1–M13, money rules (§6), edge cases (§7), UI (§8) |
| `docs/ARCHITECTURE.md` | How: ADRs, tech stack (§3), data model (§9), algorithms (§10), extension points (§12) |
| `docs/CODING-STANDARDS.md` | Folder tree (§2), where shared code goes (§4), naming (§5), tests (§10), git (§14), done checklist (§15) |
| `docs/OPEN-QUESTIONS.md` | Part 1: decisions already made. Part 2: still open, each with a default |
| `docs/ASSUMPTIONS.md` | What is assumed, and what is still unverified |
| `diagrams/*.mmd` | Mermaid diagrams of the above; index in `diagrams/README.md` |

- If behaviour changes, update SPEC / ARCHITECTURE (and any affected diagram) in the same commit.
- **P1 is still open:** the parser was written without real HDFC SMS samples, and the sender ID is unconfirmed. Fix wording from real, anonymised samples, adding each one to `domain/src/test/resources/sms/hdfc/`. Don't guess.

## Module rules

`app → data → domain`, and `app → domain`. Never the other way.

- **`domain`**: pure Kotlin, no `android.*` or `androidx.*`. Models, use cases, policies, parsing, repository *interfaces*.
- **`data`**: Room, DataStore, repository implementations, and all entity ⇄ domain mappers (`data/mapper/` only).
- **`app`**: Compose UI, receivers, notifications, workers, DI.
- Call chain: Screen → ViewModel → UseCase → Repository. Screens are stateless. ViewModels never touch a DAO, `Context` or `NotificationManager`. Receivers only forward to a use case.
- `feature/a` never imports `feature/b`.
- Policies only decide and do no I/O. A `handler/` class does the reading, writing and posting around them (ARCHITECTURE §10.5).
- Single owners: `WorkScheduler` enqueues work, `NotificationFactory` builds notifications, `OemBackgroundSettings` names phone brands, `PeriodUtils` knows week and month boundaries.
- Search `util/`, `constants/` and `ui/components/` before adding a helper. Used twice → move it to the shared folder, don't copy.

## Build and test

Gradle needs a full JDK 25; use Android Studio's:

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew check                      # lint + unit tests; must pass before every commit
./gradlew assembleDebug              # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest --tests "com.girish.hisaab.notify.PaymentFlowTest"   # one test class
./gradlew connectedDebugAndroidTest  # needs a phone or emulator
```

If it fails with `jlink executable … does not exist`, Gradle is reusing a daemon running on VS Code's Java. Add `--no-daemon`.

`check` also runs ktlint, detekt, `ArchitectureTest` (the module rules above, as a test), Kover coverage for `domain`, and `verifyNoInternet`. `./gradlew ktlintFormat` fixes formatting. New SMS wording needs only a `.txt` and an `.expected.json` sample: `SmsSampleTest` picks them up.

## Never

- Add the `INTERNET` permission, or any network, analytics, ads or crash-reporting library.
- Store non-HDFC SMS, OTPs or promotions, or log SMS text, notes, amounts, UPI IDs, RRNs or account digits (not even in debug).
- Commit real SMS or personal data (anonymise samples), keystores, `keystore.properties` or `local.properties`.
- Use `Double`/`Float` for money: use `Money` (paise as `Long`).
- Read the clock directly (`System.currentTimeMillis()`, `Instant.now()`, `LocalDate.now()`): use `AppClock`, or pass `now` in.
- Parse an SMS before its raw text is saved (only the in-memory noise filter runs first), or make an SMS-driven write that isn't safe to run twice.
- Store countable spend: always calculate it with the query.
- Use `fallbackToDestructiveMigration`, or change the schema without a migration and a test.
- Hard-code user-visible text, colours, sizes or magic numbers. No `!!`, `GlobalScope`, or files named `Utils.kt` / `Helpers.kt`.
- Use a foreground service or polling, or override Do Not Disturb.
- Build things SPEC §1.2 leaves out (automatic grouping, learning, cloud AI, other banks, widgets). The fixed category list is in scope (FR-K1); change it only with the SPEC.

# CODING-STANDARDS.md

The rules every file in this codebase follows. Most are **checked automatically** (§9), so consistency doesn't depend on remembering them.
Related: [ARCHITECTURE.md](ARCHITECTURE.md) · [SPEC.md](SPEC.md)

---

## 1. Golden rules

1. **One home for everything.** Any piece of logic, constant, string, colour or composable exists in **exactly one** place. Before writing a helper, search `util/`, `constants/` and `ui/components/` first.
2. **Rule of two:** when code is needed in a **second** place, move it to the right shared folder (§4) *in the same change*. Never copy and paste.
3. **`domain` is pure Kotlin.** No `android.*` or `androidx.*` imports, ever.
4. **Money is `Money`, time comes from `AppClock`.** Never `Double` for money. Never `System.currentTimeMillis()` or `LocalDate.now()` directly.
5. **No hard-coded user-visible text, colours or sizes.** Strings go in `strings.xml`; colours, type and spacing come from `ui/theme/`.
6. **Composables are stateless; ViewModels own state; use cases own rules.**
7. **Every public domain function has a test.** Every shared util has **100%** line coverage.
8. **`./gradlew check` passes before every commit.** A git pre-commit hook runs the fast part (ktlint + detekt).

---

## 2. Project structure

Package root: `com.girish.hisaab` (app name **Hisaab**, decided in OPEN-QUESTIONS P9). Every package below sits under it, e.g. `com.girish.hisaab.domain.util`.
★ = **shared folders**: code used in more than one place goes here and nowhere else.

```
Hisaab/
├── build-logic/convention/     # Gradle convention plugins: hisaab.android.application, .android.library, .android.compose, .jvm.library, .hilt, .quality
├── config/detekt/detekt.yml    # static-analysis rules (§9)
├── gradle/libs.versions.toml   # ALL dependency versions; never a version string in a build file
├── docs/                       # SPEC, ARCHITECTURE, CODING-STANDARDS, ASSUMPTIONS, OPEN-QUESTIONS, adr/
├── scripts/pre-commit          # runs ktlintCheck + detekt
│
├── domain/src/main/kotlin/com/girish/hisaab/domain/
│   ├── model/          # Txn, RawSms, Money, LimitSetting, Period, enums (Direction, Channel, DebitType, CreditType…)
│   ├── usecase/        # IngestSmsUseCase, SaveDetailsUseCase, LinkOffsetUseCase, SaveLimitsUseCase, AddManualTxnUseCase, ReprocessSmsUseCase
│   ├── policy/         # pure rules: LimitDeriver, LimitEvaluator, PaceForecaster, PacePolicy, ReminderPolicy, OffsetMatcher, BankSimDetector
│   ├── sms/            # BankSmsParser interface, NoiseFilter, ParserRegistry, ParseResult, TxnFactory
│   │   └── hdfc/       # HdfcSmsParser + templates grouped by kind (DebitTemplates.kt, CreditTemplates.kt, StatusTemplates.kt …)
│   ├── repository/     # INTERFACES only (implemented in :data; SmsInbox in :app)
│   ├── handler/        # TxnChangedHandler, ChangeReason, LimitAlertHandler, PaceAlertHandler, ReminderHandler, OffsetLinker (I/O around the pure policies), Ports.kt (interfaces app implements)
│   ├── time/           # AppClock interface
│   ├── constants/      # ★ LimitConstants, PaceConstants, ReminderConstants, SmsConstants, OffsetConstants
│   └── util/           # ★ shared PURE helpers (see §4.2)
│
├── data/src/main/kotlin/com/girish/hisaab/data/
│   ├── db/
│   │   ├── AppDatabase.kt
│   │   ├── entity/     # *Entity classes
│   │   ├── dao/        # *Dao interfaces
│   │   └── migration/  # Migration1To2.kt, …
│   ├── export/         # TxnExporter (CSV, JSON)
│   ├── datastore/      # SettingsKeys (★ the only place DataStore keys are defined)
│   ├── mapper/         # ★ ALL entity ⇄ domain mappers, one file per model (TxnMapper.kt …)
│   ├── repository/     # Room*/DataStore* implementations of domain interfaces
│   └── di/             # DataModule
│
└── app/src/main/kotlin/com/girish/hisaab/
    ├── HisaabApp.kt                # @HiltAndroidApp; Timber planted in debug only
    ├── MainActivity.kt
    ├── di/                         # AppModule.kt: clock, dispatchers, ports, HandlerModule (@IntoSet)
    ├── core/
    │   ├── constants/              # ★ NotificationIds, NotificationChannels, WorkNames, IntentKeys
    │   ├── health/                 # HealthChecker: everything that could block capture
    │   ├── lock/                   # AppLock
    │   ├── oem/                    # ★ OemBackgroundSettings: the ONLY file that mentions phone brands
    │   ├── permission/             # AppPermissions
    │   └── util/                   # ★ shared ANDROID helpers (see §4.3)
    ├── ingest/                     # SmsReceiver, BootReceiver, AndroidSmsInbox, SimInfoReader
    ├── notify/                     # NotificationFactory (★ builds every notification), NotificationText, NotificationPoster, PromptNotifier, AndroidAlertNotifier, NoteReplyReceiver
    ├── work/                       # Workers.kt, WorkScheduler (★ only place that enqueues work)
    ├── ui/
    │   ├── theme/                  # ★ Color.kt, HisaabType.kt, Dimens.kt (spacing, shapes, motion), Theme.kt
    │   ├── components/             # ★ shared composables (see §4.4)
    │   ├── navigation/             # HisaabNavHost, Destinations, SheetStack + SheetHost (bottom sheets), LaunchTarget (notification taps)
    │   └── util/                   # ★ UI-only helpers: UiText, Labels, DateText, Effects, PreviewData
    └── feature/
        ├── home/  needsnote/  note/  debits/  credits/  txndetail/  linkoffset/  manualentry/  limits/  settings/  phonesetup/  onboarding/
        │   # every feature folder has the same 5 files (§6.1)
```

Tests copy the main package structure: `domain/src/test/kotlin/...`, `data/src/test/...`, `app/src/test/...` and `app/src/androidTest/...`.
**Shared test helpers** (fakes, builders, sample loader) go in `domain/src/testFixtures/` and are reused by every module.

---

## 3. Layers and dependency rules

```
feature/*Screen  →  *ViewModel  →  *UseCase  →  Repository (domain interface)  →  *Dao / DataStore (data)
                                    ↘ policy/* (pure functions, no I/O)
```

A policy only decides. Anything that also reads the database or posts a notification is a `handler/` class that calls the policy (ARCHITECTURE §10.5).

| Rule | Enforced by |
|---|---|
| `domain` imports no `android.*` / `androidx.*` | Konsist test (and it's a plain JVM module) |
| `feature/a` never imports `feature/b`; shared pieces move to `ui/components` or `domain` | Konsist test |
| Composables never call repositories or use cases; only their ViewModel | Konsist test |
| ViewModels never touch `Dao`, `Context` or `NotificationManager` | Konsist test |
| Only `work/WorkScheduler` calls `WorkManager.enqueue*` | Konsist test |
| Only `notify/NotificationFactory` calls `NotificationCompat.Builder` | Konsist test |
| Only `data/mapper/` converts `*Entity` ⇄ domain models | Konsist test |
| Receivers do no logic: they forward to a use case and finish | Code review |

---

## 4. Shared code: where it lives

### 4.1 Which shared folder?

| The code… | Goes in |
|---|---|
| is pure Kotlin and about money, dates, text or hashing | `domain/util/` |
| is a business rule (limits, pace, reminders, offsets) | `domain/policy/` |
| is a fixed number or string used by rules | `domain/constants/` |
| needs `Context`, `Intent`, `ContentResolver`, SIM or system services | `app/core/util/` |
| is an ID, channel, work name or intent key | `app/core/constants/` |
| is a composable used on more than one screen | `app/ui/components/` |
| is a colour, font size, spacing, shape or animation duration | `app/ui/theme/` |
| converts a database entity to a domain model | `data/mapper/` |

### 4.2 `domain/util/` (pure, stateless, 100% tested)

| File | Contents |
|---|---|
| `AmountUtils.kt` | `parseAmount("Rs.1,234.50") → Money`, `containsAmount(text)`, amount regex |
| `MoneyFormat.kt` | `Money.format()` → `₹1,23,456` / `₹250.50` (Indian grouping; no `.00`), `Money.formatSigned()` → `+₹500` |
| `PeriodUtils.kt` | `periodOf(instant, PeriodType, zone)`, `current(...)`, Monday-start weeks, month bounds, `daysLeftInMonth` |
| `SenderIdUtils.kt` | `core("JD-HDFCBK-S") → "HDFCBK"`, `isAllowlisted(...)` |
| `TextUtils.kt` | `normalisePayee(name)`, `normaliseVpa(vpa)`, whitespace and case cleanup |
| `HashUtils.kt` | `sha256(...)`, `smsIdentityHash(senderCore, body, smscAt)` |

### 4.3 `app/core/util/` (Android helpers)

| File | Contents |
|---|---|
| `ContextExt.kt` | `Context.isIgnoringBatteryOptimizations()`, `Context.hasPermission(...)` |
| `IntentUtils.kt` | `appDetailsIntent()`, `batteryExemptionIntent()`, `notificationSettingsIntent()`, `startFirstAvailable(intents)` |
| `SmsProviderUtils.kt` | Read the inbox by date range, handle the brand-specific SIM column name |
| `SubscriptionUtils.kt` | Read the subscription ID from the SMS intent |
| `SystemClock.kt` | The real `AppClock`: the only code that reads the phone's clock |
| `DocumentWriter.kt` | Writes an export to a file picked in Android's file picker |

### 4.4 `app/ui/components/` (shared composables)

`AmountText` (tabular, signed, coloured by type) · `LimitProgressBar` (colour from % thresholds) · `TxnRow` · `TxnDayList` · `DayHeader` · `AppSheetScaffold` · `ScreenScaffold` · `AppCard` · `SettingRow` · `PaceLine` · `ModeBadge` (Manual/Auto/Off/Open) · `TypeChip` · `NeedsNoteBanner` · `HealthBanner` · `EmptyState` · `SectionHeader` · `PrimaryButton`.
A new screen **builds from these first**. If a screen needs a variant, add a parameter to the component instead of copying it.

### 4.5 Util rules
- **Name files by subject** (`PeriodUtils.kt`, `MoneyFormat.kt`). **Banned file names:** `Utils.kt`, `Helpers.kt`, `Common.kt`, `Misc.kt`.
- Top-level functions or extension functions. No classes holding state. No injected dependencies (pass everything in as parameters, including time).
- Every util function has KDoc with an example: `/** "JD-HDFCBK-S" → "HDFCBK" */`.
- A util nobody uses any more is deleted. detekt reports unused private members; review catches unused public ones.

---

## 5. Naming conventions

| Thing | Convention | Example |
|---|---|---|
| Packages | lowercase, no underscores | `feature.needsnote` |
| Classes, objects, interfaces | PascalCase, nouns | `LimitEvaluator`, `TxnRepository` |
| Interface implementations | Technology prefix | `RoomTxnRepository`, `DataStoreSettingsRepository` (never `TxnRepositoryImpl`) |
| Use cases | Verb + noun + `UseCase`; one `operator fun invoke` | `SaveDetailsUseCase` |
| Pure policies | `object` + noun | `object PaceForecaster` |
| Functions | camelCase verbs | `countableSpend()`, `derive()` |
| Booleans | `is`/`has`/`should`/`can` | `isPast`, `shouldNotify` |
| Constants | `UPPER_SNAKE_CASE` in a `*Constants` object | `LimitConstants.WEEK_FROM_DAY_MULTIPLIER = 7` |
| Flows | noun, no suffix; private mutable has `_` | `uiState`, `_uiState` |
| Composables | PascalCase nouns; screens end in `Screen`/`Route` | `LimitProgressBar`, `HomeScreen` |
| UI state / actions | `<Feature>UiState`, `<Feature>Action` | `HomeUiState`, `HomeAction.OpenNeedsNote` |
| Room | Entities `*Entity`, DAOs `*Dao`; tables and columns `snake_case` | `TxnEntity` → table `txn` |
| Resources | `<type>_<feature>_<what>` | `string_home_needs_note`, `ic_channel_upi` |
| Tests | `methodName_condition_expectedResult` (works on every API level) | `derive_weeklyManual2000_monthlyAuto8000` |
| Sample SMS files | `<type>/<short_case>.txt` + `.expected.json` | `m1_upi_debit/with_vpa.txt` |
| Branches | `feat/…`, `fix/…`, `chore/…`, `docs/…`, `test/…` | `feat/limit-autofill` |

Abbreviations: `Txn`, `Vpa`, `Rrn`, `Sms` are written as words (`TxnRow`, not `TXNRow`). Write everything else out in full.

---

## 6. UI conventions (Jetpack Compose)

### 6.1 Every feature folder has the same 5 files
```
feature/limits/
├── LimitsRoute.kt       # stateful: gets the ViewModel, collects state, passes it down
├── LimitsScreen.kt      # stateless: (state, onAction) → UI, with @Previews
├── LimitsViewModel.kt   # exposes StateFlow<LimitsUiState>, fun onAction(LimitsAction)
├── LimitsUiState.kt     # immutable data class / sealed interface
└── LimitsAction.kt      # sealed interface of user intents
```

### 6.2 Rules
- **State down, actions up.** Screens take `state` and `onAction` only. No ViewModel parameters in reusable composables.
- ViewModel: `val uiState: StateFlow<XUiState>`, built with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`. One-off effects (navigate, toast) go through a `Channel<XEffect>` turned into a Flow.
- **Theme only:** `HisaabTheme.colors.accent`, `HisaabTheme.spacing.md`, `HisaabTheme.type.hero`. No `Color(0xFF…)`, `12.dp` or `16.sp` in feature code (`ArchitectureTest`).
- **Strings:** `stringResource(R.string.…)`. Domain errors and messages reach the UI as `UiText` (`ui/util/UiText.kt`), which is turned into text in the composable.
- **Amounts:** always `AmountText(money, …)`, which uses `MoneyFormat` and tabular figures. Never format money in a screen.
- Every screen has a **light and a dark `@Preview`** using `PreviewData` builders.
- Every icon-only button has a `contentDescription`.
- Modifiers: the first optional parameter is `modifier: Modifier = Modifier`, applied to the outermost element.

---

## 7. Kotlin conventions

- Official Kotlin style (ktlint). Max line length 120.
- **Immutability:** `val` by default; `data class` models; `List`, never `MutableList`, in public APIs.
- **Null safety:** no `!!` (detekt). Use `?:` with an explicit fallback or error.
- **Visibility:** `internal` by default inside a module; `public` only for what other modules use.
- **State and results:** `sealed interface` (not `sealed class`, not enums with data).
- **Coroutines:** no `GlobalScope`, no `runBlocking` outside tests. Repositories switch to `Dispatchers.IO` using an injected `DispatcherProvider`. Domain code never names a dispatcher.
- **Scope functions:** `let` for null-checks and `apply` for builders. Don't nest scope functions.
- **Size limits:** functions ≤ 40 lines · files ≤ 300 lines · ≤ 6 parameters · complexity ≤ 10 (detekt).
- **Comments** explain *why*, not *what*. Every public domain API has KDoc, which names the spec ID it implements: `@see SPEC FR-L3`.

---

## 8. Domain conventions

| Concept | Rule |
|---|---|
| Money | `@JvmInline value class Money(val paise: Long)` with `plus`, `minus`, `times`, `percentOf`. **Never `Double`/`Float`** (`ArchitectureTest` checks `domain`). |
| Time | Inject `AppClock` (`now(): Instant`, `zone(): ZoneId`). Pure policies take `now` as a **parameter**. Store `Instant` (UTC); compute periods in the zone with `PeriodUtils` only. |
| Periods | Only `PeriodUtils` knows that weeks start Monday and months follow the calendar. |
| Errors | Use cases return `Outcome<T>` (`Ok` / `Err(DomainError)`). Parsers return `ParseResult` (`Parsed` / `Noise` / `Unreadable`). **No exceptions cross a layer**; repositories catch database exceptions and turn them into `Err`. |
| Idempotency | Every write that comes from an SMS uses a unique key (`identity_hash`, `rrn`, `alert_log` key) with `INSERT … ON CONFLICT IGNORE`, and checks whether a row was inserted. |
| Magic numbers | Only in `*Constants` objects: `REMINDER_NIGHT_START = LocalTime.of(22, 0)`, `PACE_MIN_DAY_OF_MONTH = 7`, `OFFSET_LOOKBACK_DAYS = 60`, `MONTH_FROM_WEEK_MULTIPLIER = 4`. |

---

## 9. Tools that enforce these rules

| Tool | What it checks | Runs |
|---|---|---|
| **ktlint** | Formatting, import order | pre-commit, CI |
| **detekt** (`config/detekt/detekt.yml`) | Complexity and size limits, `!!`, magic numbers, forbidden imports (`android.util.Log`, `java.net`) | pre-commit, CI |
| **Konsist** (architecture tests, run as unit tests) | `ArchitectureTest`: §3 layering rules, the 5-file feature layout, clock calls outside `SystemClock`, `Double`/`Float` in `domain`, `Log`/`println`, colours and sizes outside the theme, banned file names, every `domain/util/` file has a matching test file | `./gradlew test`, CI |
| **Android Lint** | Hard-coded strings, missing translations, accessibility, API-level problems (warnings treated as errors for these) | CI |
| **verifyNoInternet** (custom Gradle task) | The merged manifest has no `INTERNET` permission | CI |
| **Kover** | Coverage: `domain/util` = 100%, `domain` overall ≥ 85% | CI |

`./gradlew check` runs all of them. CI (GitHub Actions) runs `check` on every push. Merging (or pushing to `main`) with a failing check isn't allowed.

---

## 10. Testing conventions

- **Structure:** a `// given`, `// when`, `// then` comment block in each test. One behaviour per test.
- **Fakes over mocks:** `FakeTxnRepository`, `FakeClock`, `FakeSettings` live in `domain/src/testFixtures`. MockK only for Android classes that can't be faked.
- **Table-driven tests** for policies: a list of cases (`input → expected`) run in one loop, mirroring the tables in the SPEC (e.g. the auto-fill table, SPEC §4.8).
- **SMS samples:** `domain/src/test/resources/sms/hdfc/<message_type>/<case>.txt` + `<case>.expected.json`. A single `SmsSampleTest` loads all of them automatically, so adding a sample needs no new code.
- **Never commit real data.** Samples are anonymised: names → `TEST USER`, VPAs → `test@okhdfc`, last-4 → `0000`, RRN → `000000000001`.
- **Test data builders:** `aTxn(amount = 250.rupees, direction = DEBIT)` in `testFixtures/builders/`, so tests only list the fields they care about.

---

## 11. Errors, logging and privacy

- Log only through `Timber`, and Timber is installed in **debug builds only**.
- **Never log** SMS text, notes, amounts, UPI IDs, RRNs or account digits, not even in debug. Log IDs and states: `Timber.d("txn %d → NOTED", id)`.
- User-visible errors are `UiText` from string resources, never `exception.message`.
- A crash in a receiver must never lose an SMS: the raw SMS is saved before any parsing (ARCHITECTURE §10.2).

---

## 12. Database conventions

- Every schema change: bump `version`, add `migration/MigrationNToM.kt`, commit the exported schema JSON, and add a `MigrationTestHelper` test. **`fallbackToDestructiveMigration` is never used.**
- Enum columns are stored as **strings** (names), never ordinals.
- Time columns: `*_at` = UTC epoch millis (`Long`). Money columns: `*_paise` (`Long`).
- DAO methods are named after what they return: `observeNeedsNote(): Flow<List<TxnEntity>>`, `countableSpend(start, end): Long`.
- Queries that compute money live in the DAO (§10.3 of ARCHITECTURE), each one with a test.

---

## 13. Notifications, workers and intents

- Channel IDs, notification IDs and group keys are in `core/constants/NotificationChannels` and `NotificationIds`. A txn's notification ID comes from `NotificationIds.forTxn(txnId)`, nowhere else.
- Every notification is built by `NotificationFactory`, so they all look the same and are all redacted on the lock screen.
- Work names (`WorkNames.REMINDER`, `WorkNames.DAILY`) and all scheduling go through `WorkScheduler`.
- Intent actions and extras are in `IntentKeys`. PendingIntents always use `FLAG_IMMUTABLE`, except reply intents, which need `FLAG_MUTABLE` for `RemoteInput`.

---

## 14. Git workflow

- **Repo:** private GitHub repo `Hisaab`. These docs live in `docs/`; the root `README.md` links to them.
- **Branches** from `main`: `feat/limit-autofill`. Keep them short-lived (≤ 2 days of work).
- **Commits:** [Conventional Commits](https://www.conventionalcommits.org) + the spec ID:
  `feat(limits): auto-fill monthly as 4× weekly (FR-L3)` · `fix(sms): parse HDFC card spend with merchant suffix (M5)` · `test(pace): drop biggest day (FR-F2)`
- One logical change per commit. Formatting-only changes go in their own commit.
- **Versioning:** `versionName` = semver (`0.1.0` = first usable Phase 1), `versionCode` +1 for every installed build. Tag releases `v0.1.0`.
- `.gitignore` covers: `local.properties`, `*.jks`/`*.keystore`, `keystore.properties`, `/build`, `.idea/` (except shared code style), `*.apk`.

---

## 15. Done checklist for every change

- [ ] Searched `util/`, `constants/`, `ui/components/` before adding a helper. Anything used twice has moved to a shared folder.
- [ ] No hard-coded strings, colours, sizes or magic numbers.
- [ ] Tests added or updated. New SMS shapes have a sample file.
- [ ] `./gradlew check` passes.
- [ ] If behaviour changed: SPEC / ARCHITECTURE updated in the **same** commit, using the requirement ID.
- [ ] Commit message follows §14.

# ARCHITECTURE.md: Hisaab (Phase 1)

| | |
|---|---|
| **Status** | v0.3: matches the Phase 1 code |
| **Implements** | [SPEC.md](SPEC.md) |
| **Package** | `com.girish.hisaab` |
| **Code rules** | [CODING-STANDARDS.md](CODING-STANDARDS.md) |
| **Design style** | Local-first, event-driven, no backend, no internet |

---

## 1. Architecture principles

1. **Everything stays on the phone.** No server, no account, and **no `INTERNET` permission**. A build check fails if any library adds it (§13).
2. **Event-driven, never polling.** The OS wakes the app (SMS arrives, I reply to a notification, a scheduled job runs). The app works for about 100 ms and goes back to sleep.
3. **Keep the raw SMS, build everything else from it.** Raw SMS are stored unchanged. Transactions and totals are built from them, so an improved parser can re-process old SMS without losing notes or links.
4. **Pure-Kotlin core.** Parsing, limit auto-fill, limit checks, pace forecast, reminder timing and refund matching have **no Android dependencies**. That's where the bugs would be, so it's all unit-tested.
5. **Running a step twice is always safe.** Unique keys in the database make duplicate transactions or repeat alerts impossible, not just unlikely.
6. **Extend through interfaces, not rewrites.** Release 2 (grouping, learning) plugs into fixed extension points (§12).
7. **One place for each thing.** Shared code lives in `util/` and `ui/components/`, constants in one object per topic. See [CODING-STANDARDS.md](CODING-STANDARDS.md).

---

## 2. Decisions (ADRs)

### ADR-001: Capture: HDFC SMS only (+ reconciliation + manual entry)

| Option | Verdict | Why |
|---|---|---|
| **HDFC bank SMS** | ✅ **The only automatic source** | Every GPay UPI payment, debit card and credit card txn gets an HDFC SMS `[A1]`. Real-time, free, works offline. No UPI Lite `[A2]` and no other apps `[A6]`, so nothing is missed. |
| Notification Listener (GPay or bank-app notifications) | ⏸ Postponed | Adds nothing now. Needs an extra special permission, which can be blocked on sideloaded apps (*Restricted settings*). It stays possible as a future `TransactionSource`. |
| Account Aggregator (Setu/Finvu) | ❌ | Only for regulated businesses; not real-time. |
| Accessibility reader for GPay notes | ❌ Dropped | You no longer type notes in GPay `[B1]`. |
| Gmail alerts | ❌ | Needs internet + OAuth. |

**Making sure nothing is missed:** the `SmsReceiver` is declared in the manifest, plus a **Reconciler** that re-reads the SMS inbox (daily, whenever the app opens, and on every reminder) to recover anything the phone's battery manager blocked. Manual entry covers cash.

### ADR-002: Adding notes: notification reply first, app second

- **Main:** a heads-up notification with an **inline reply box** (`RemoteInput`). Up to 3 **quick-note chips I define myself** (`RemoteInput.setChoices`), which isn't learning `[C3]`.
- **Credits** get a third button, **↩ Money back**, which opens the app's link sheet (it needs a list to choose from, which a notification can't show).
- **Catch-all:** *Needs note* screen + **reminders** on the interval I choose `[B3]` (ADR-005b).
- Rejected: a floating overlay (intrusive, extra permission, restricted by phone brands), full-screen intent (restricted on Android 14+), bubbles (designed for chat).
- Android allows **at most 3 buttons** per notification. That's why Debit = 2 (Add note, Later) and Credit = 3 (Add note, Money back, Later).
- **Since 0.2.0 (ADR-003b):** an **expense** prompt's first button is **Add details**, which opens the note sheet, because a notification can't show a text box and a category picker together. A reply box only gives free text, and `setChoices` shows about 3–5 chips, so it can't make a category required. Credits and non-expense debits keep the reply box. A reply from an older notification's reply box on an expense still works: the note is saved and the prompt comes back asking for the category (`SaveDetailsUseCase(allowPartial = true)`).

### ADR-003: Grouping and learning postponed `[C1]–[C5]`

Phase 1 (0.1.0) stored **notes only**. Release 2 adds *automatic* grouping as:
- new tables (`txn_group`, `group_rule`) through a normal Room migration;
- a `TxnChangedHandler` (§12) that groups after a note is saved;
- the rule **"the note always wins"** `[C2]`: a group chosen from my note can never be overwritten by an automatic rule.

### ADR-003b: A fixed category I pick myself, in 0.2.0 `[C6]`

- **What:** a nullable `txn.category` column holding a `Category` enum name (Food · Drinks · Travel · Groceries · Shopping · Rent · Entertainment · Others). Schema 1 → 2 by `Migrations.MIGRATION_1_2` (`ALTER TABLE txn ADD COLUMN category TEXT`), tested by `MigrationTest`.
- **Why a column and not ADR-003's tables:** I pick the category myself, so it's a fact about the payment, like the note. Release 2's automatic groups and rules can still be added as their own tables; when they come, "the note (and the category I picked) always wins".
- **Why an enum and not a table:** the list is fixed and small. Making it editable later means one more migration that copies the names into a `category` table.
- **Done rule:** `Txn.detailsStatus`: an expense is `NOTED` only with both a note and a category; credits and other debit types need a note. `NoteStatus` keeps its names, so reminders, badges and *Needs details* work unchanged.
- **Old rows** keep `NOTED` with a null category (*Uncategorised*), so nothing reminds me about them (SPEC FR-K4).
- **Insights** splits the rows behind countable spend (§10.3) by category in `CategoryBreakdown` (pure), so its total always equals Home's. Nothing new is stored.

### ADR-004: Limits: four modes, filled in upward only `[D1]`

- Each limit (`DAY`, `WEEK`, `MONTH`) has a mode: `MANUAL | AUTO | OFF | OPEN`.
- A **pure function** `LimitDeriver.derive(settings)` works out `AUTO` values: `WEEK = 7 × DAY`, `MONTH = 4 × WEEK`, and never downward. It runs every time any limit is saved, and the results are saved together in one transaction.
- The multipliers live in `LimitConstants` (one place), so changing 4× to 4.33× later is a one-line change.

```mermaid
stateDiagram-v2
    [*] --> Open
    Open --> Auto: shorter limit gets a value
    Auto --> Open: shorter limit cleared or turned off
    Open --> Manual: I enter an amount
    Auto --> Manual: I override the auto value
    Manual --> Auto: I clear it and a source exists
    Manual --> Open: I clear it and there is no source
    Open --> Off: I turn it off
    Auto --> Off: I turn it off
    Manual --> Off: I turn it off
    Off --> Open: I turn it on again
```

*(When a limit is turned back on, it becomes `AUTO` straight away if the shorter limit has a value.)*

### ADR-005: Alerts, pace and reminders as pure policies

- **5a. Limit alerts:** a level fires when *the period total ≥ threshold* **and** there's no `alert_log` row yet for `(kind, period, period_start, threshold)`. One rule covers new txns, edits, refunds, late SMS and changed limits (§10.5). History import writes **silent** rows so old crossings never alert.
- **5b. Reminders:** `ReminderPolicy.nextFireAt(now, oldestUnansweredAt, lastReminderAt, interval, nightPause)` is a pure function. `ReminderWorker` uses **one unique WorkManager job** that reschedules itself (`REPLACE`), so there is never more than one reminder chain.
- **5c. Pace:** `PaceForecaster.forecast(dailyTotals, monthToDate, limit, today)` is pure. The rule against sending too many lives in `PacePolicy.shouldNotify(...)`, using `alert_log` rows of kind `PACE`.
- **5d. Policies decide, handlers act:** `LimitEvaluator`, `PaceForecaster` and `PacePolicy` never touch the database, the clock or notifications. `LimitAlertHandler` and `PaceAlertHandler` (in `domain/handler/`) read the totals, call the policy, write `alert_log` and post through the `AlertNotifier` interface, which `app` implements as `AndroidAlertNotifier`. Both can be tested with fakes, without Android.

### ADR-006: Works on every phone brand `[A4]`

Background capture can only be broken by a brand's battery manager. Five layers of defence:

1. **Manifest-declared `SmsReceiver`.** `SMS_RECEIVED` is one of the broadcasts Android still delivers to closed apps.
2. **Battery-restriction exemption** asked for during setup (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`; fine for a sideloaded app). It costs no battery by itself, because the app does no work while idle.
3. **Brand-specific auto-start screens**, all kept in **one table** (`OemBackgroundSettings`). Each brand lists the screens to try in order. If a screen doesn't exist on that OS version, the app falls back to *App info*.

   | Brand (OS) | Extra step the user takes | Screen opened (tried in order → fallback *App info*) |
   |---|---|---|
   | Pixel, Motorola, Nothing, Android One | None | — |
   | Samsung (One UI) | Battery → *Unrestricted*; not in *Sleeping apps* | App battery settings |
   | Xiaomi / Redmi / POCO (MIUI / HyperOS) | *Autostart* on; Battery saver → *No restrictions* | Security app → Autostart |
   | Oppo / Realme / OnePlus (ColorOS / OxygenOS) | *Allow auto-launch* + *Allow background activity* | Phone Manager → Startup apps |
   | Vivo / iQOO (Funtouch / OriginOS) | *Allow background activity* / high background power use | iManager → Background apps |
   | Honor / Huawei | App launch → *Manage manually* (all toggles on) | Phone Manager → App launch |
   | Asus | *Auto-start manager* on | Mobile Manager |

   The screen names change between OS versions, so every attempt is wrapped and falls back. The table is the **only** place brand names appear in the code.
4. **Reconciler:** recovers missed SMS from the inbox (FR-C8).
5. **Phone setup health check (FR-U8)**, including "**last HDFC SMS in inbox = last one processed?**". If not, it turns red and reconciles immediately.

### ADR-007: Bank SIM detection `[A4]`

- **Each SMS:** the `SMS_RECEIVED` intent says which SIM it arrived on (the subscription ID). It's stored in `raw_sms.sub_id`.
- **Setup:** count HDFC SMS per SIM in the imported 3 months (the inbox stores the SIM per message on almost all phones, though the column name varies by brand). The SIM with the most is the **bank SIM**, saved in DataStore.
- **SIM name and health:** with the *optional* `READ_PHONE_STATE` permission, `SubscriptionManager` gives the SIM name ("SIM 1 · Jio") and tells the health check if that SIM is missing. Without it: "SIM 1", and no missing-SIM check.
- SMS from **any** SIM are accepted. The SIM is recorded for information, never used to reject an SMS. If the phone doesn't report the SIM: "Couldn't detect · watching all SIMs".

### ADR-008: Refunds and money back as links between transactions `[E1][E2]`

- A credit has an optional `offsets_txn_id` pointing to the debit it gives money back for. **Many credits → one debit.**
- Countable spend is **calculated with a query** (§10.3) and never stored, so linking, unlinking or re-typing can't leave a stale total behind.
- The offset reduces **the debit's** period `[E1]`, because the query groups by the debit's timestamp.

---

## 3. Tech stack

| Concern | Choice | Notes |
|---|---|---|
| Language | **Kotlin 2.x** (K2 compiler), Java 11 bytecode | Gradle itself runs on JDK 25, the one bundled with Android Studio |
| UI | **Jetpack Compose + Material 3** | Custom theme (SPEC §8.2); dynamic colour off |
| Font | **Inter** (bundled in `res/font`) | Tabular figures for amounts |
| Navigation | Navigation Compose (type-safe routes) | |
| Dependency injection | **Hilt** (+ `hilt-work`) | `@IntoSet` for handlers (§12) |
| Async | **Coroutines + Flow** | `goAsync()` in receivers |
| Database | **Room** (KSP) | Schema exported to `data/schemas/` and committed; search uses `LIKE`, which is instant at < 300 txns a month |
| Settings | **DataStore** (Preferences) | Reminder interval, night pause, quick notes, bank SIM, allowlist |
| Background work | **WorkManager** | Reminder, daily, retention, re-process |
| Notifications | NotificationCompat + **RemoteInput** | 5 channels (SPEC §8.5) |
| App lock | androidx.biometric | |
| Serialisation | kotlinx.serialization | CSV/JSON export, test samples |
| Logging | Timber (debug only) | Release builds: no logs at all |
| Code checks | **ktlint** (formatting) + **detekt** (static analysis) + **Konsist** (architecture tests) + **Kover** (coverage) + Android Lint | Rules in CODING-STANDARDS §9 |
| Testing | JUnit 4 + **Truth** + **Turbine** + Robolectric + Room in-memory DB + Compose UI test | Hand-written fakes; MockK only as a last resort |
| Build | Gradle Kotlin DSL + **version catalog** + a convention plugin in `build-logic/` | All modules share one setup |
| CI | GitHub Actions: `./gradlew check` on every push | |
| Charts | **Compose `Canvas`**, drawn by hand (`ui/components/Charts.kt`) | A donut and bars are ~150 lines. No dependency, the theme applies, and `verifyNoInternet` and R8 need no changes |
| **Not used** | Firebase, analytics, crash reporting, ads, Vico or any chart library, Glance widget, any network library | None is needed |

**SDK levels:** `minSdk 26` (Android 8.0) · `targetSdk` = latest stable · `compileSdk` = latest stable, including its minor version (Compose needs it).

### Permissions

| Permission | Why | When asked |
|---|---|---|
| `RECEIVE_SMS`, `READ_SMS` | Capture, history import, reconciliation | Setup, step 2 |
| `POST_NOTIFICATIONS` (Android 13+) | Prompts, alerts, reminders | Setup, step 3 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Reliable background capture on every brand | Setup, step 4 |
| `READ_PHONE_STATE` (optional) | SIM names + missing-SIM check | Setup, step 6 (can skip) |
| `USE_BIOMETRIC` | App lock | When turned on |
| `RECEIVE_BOOT_COMPLETED` | `BootReceiver`: recover SMS that arrived before the phone was first unlocked | Granted at install |
| ~~`INTERNET`~~ | **Never.** Blocked by a build check | — |

---

## 4. Modules and layers

```
Hisaab/
├── build-logic/   # Gradle convention plugins: same Kotlin, lint and test setup everywhere
├── domain/        # PURE KOTLIN (JVM library). No Android imports. Business rules + shared pure utils
├── data/          # Android library. Room, DataStore, repository implementations, mappers
└── app/           # Android app. UI, receivers, notifications, workers, DI wiring
```

**Dependencies only point one way:** `app → data → domain`, and `app → domain`. `domain` depends on nothing (only the Kotlin standard library and coroutines).

**Layers inside each feature** (CODING-STANDARDS §3):

```
Composable screen  →  ViewModel  →  UseCase (domain)  →  Repository (interface in domain, impl in data)  →  DAO / DataStore
      ↑ UiState (StateFlow)                ↑ pure policies: LimitDeriver, LimitEvaluator, PaceForecaster, ReminderPolicy, OffsetMatcher
```

The full folder tree, including where shared `util/` code goes, is in [CODING-STANDARDS.md §2](CODING-STANDARDS.md).

---

## 5. High-level system architecture

```mermaid
flowchart TB
    subgraph EXT["Outside the phone"]
        HDFC["HDFC Bank SMS gateway"]
    end

    subgraph OS["Android OS"]
        SMSB["SMS_RECEIVED broadcast"]
        INBOX[("SMS inbox<br/>content provider")]
        SUBS["SubscriptionManager<br/>SIM info"]
        WM["WorkManager"]
        NM["NotificationManager"]
    end

    subgraph APP["Hisaab app"]
        direction TB
        subgraph ING["app / ingest"]
            SR["SmsReceiver"]
            HI["ImportHistory<br/>first run, 3 months"]
            REC["ReconcileInbox"]
            MAN["Manual entry"]
            SIM["BankSimDetector"]
        end

        subgraph DOM["domain: pure Kotlin"]
            UC["IngestSms use case"]
            PARSE["HDFC parser<br/>+ noise filter"]
            OL["OffsetLinker"]
            HND["TxnChangedHandlers<br/>extension point"]
            LE["LimitAlertHandler<br/>uses LimitEvaluator"]
            LD["LimitDeriver"]
            PF["PaceAlertHandler<br/>uses PaceForecaster"]
            RP["ReminderPolicy"]
        end

        subgraph DATA["data"]
            DB[("Room DB<br/>raw_sms, txn,<br/>limit_setting, alert_log")]
            DS[("DataStore<br/>settings")]
        end

        subgraph OUT["app / notify + ui"]
            PN["PromptNotifier"]
            AN["AlertNotifier"]
            RR["NoteReplyReceiver"]
            UI["Compose UI"]
        end

        subgraph WORK["app / work"]
            RW["ReminderWorker"]
            DW["DailyWorker<br/>pace, reconcile, retention"]
        end
    end

    HDFC -- "debit / credit SMS" --> SMSB
    SMSB --> SR
    SR --> UC
    INBOX --> HI
    INBOX --> REC
    INBOX --> SIM
    SUBS --> SIM
    HI --> UC
    REC --> UC
    MAN --> UC
    UC --> PARSE
    UC --> DB
    UC --> OL
    UC --> HND
    OL --> DB
    HND --> LE
    HND --> PF
    HND --> PN
    LE --> AN
    PF --> AN
    LE --> DB
    UI --> LD
    LD --> DB
    PN --> NM
    AN --> NM
    NM -- "note reply" --> RR
    NM -- "Money back tap" --> UI
    RR --> DB
    RR --> HND
    WM --> RW
    WM --> DW
    RW --> RP
    RW --> REC
    RW --> PN
    DW --> PF
    DW --> REC
    SIM --> DS
    DS --> RP
    DB --> UI
```

---

## 6. Sequence: debit SMS → note prompt, limit alerts and pace

```mermaid
sequenceDiagram
    autonumber
    actor Me
    participant GPay as Google Pay
    participant HDFC as HDFC SMS
    participant OS as Android OS
    participant SR as SmsReceiver
    participant UC as IngestSms
    participant P as HdfcParser
    participant DB as Room DB
    participant LE as LimitAlertHandler
    participant PF as PaceAlertHandler
    participant N as Notifiers
    participant RR as NoteReplyReceiver

    Me->>GPay: Pay 250 rupees to Swiggy, no note in GPay
    GPay-->>HDFC: UPI debit succeeds
    HDFC-->>OS: SMS from JD-HDFCBK-S
    OS->>SR: SMS_RECEIVED with subscription id
    SR->>SR: join parts, sender core allowlisted?
    SR->>UC: RawSms via goAsync
    UC->>P: noise filter (in memory)
    alt OTP, promo, collect request
        UC-->>SR: drop, nothing stored
    else possibly a transaction
        UC->>DB: insert raw_sms (unique identity hash)
        UC->>P: parse
        alt unreadable
            UC->>DB: raw_sms UNREADABLE
            UC->>N: Couldn't read item
        else parsed debit
            UC->>DB: insert txn EXPENSE NEEDS_NOTE, or merge by RRN
            UC->>LE: onTxnChanged
            LE->>DB: countable spend for its day, week, month
            loop each limit, levels 80 and 100
                alt reached and alert_log insert succeeded
                    LE->>N: limit alert, labelled past if the period has ended
                end
            end
            UC->>PF: onTxnChanged
            PF->>N: pace alert if PacePolicy allows
            UC->>N: debit prompt with over-limit line
            N-->>Me: 250 paid to SWIGGY. What was this for?
        end
    end
    SR->>OS: pendingResult.finish()

    Me->>N: inline reply "biryani"
    N->>RR: RemoteInput result
    RR->>DB: note saved, NOTED
    RR->>N: Saved ✓, then cancel
    RR->>RR: nothing left to note? cancel reminder job
```

**Time budget inside the ~10 s `goAsync()` window:** noise filter < 1 ms, raw insert ~5 ms, parse ~2 ms, txn insert ~5 ms, 3 limit sums ~5 ms (indexed), pace ~2 ms, notifications ~20 ms. **Total ≪ 1 s.**

---

## 7. Sequence: credit SMS → refund auto-link or money back

```mermaid
sequenceDiagram
    autonumber
    actor Me
    participant OS as Android OS
    participant UC as IngestSms
    participant OL as OffsetLinker
    participant DB as Room DB
    participant LE as LimitAlertHandler
    participant N as Notifiers
    participant LS as Link sheet UI

    OS->>UC: HDFC credit SMS, 500 from rahul@okhdfc
    UC->>DB: insert raw_sms and txn CREDIT INCOME NEEDS_NOTE
    UC->>OL: tryAutoLink(credit)
    alt refund or reversal with exactly one matching debit
        OL->>DB: type REFUND, offsets_txn_id = debit
        OL->>LE: re-check the debit's day, week, month
        LE-->>LE: total went down, notify nothing
        UC->>N: refund prompt with Add note, Change link
    else ordinary credit
        UC->>N: credit prompt with Add note, Money back
    end
    N-->>Me: 500 received from RAHUL S
    Me->>N: tap Money back
    N->>LS: open link sheet for this credit
    LS->>DB: debits in last 60 days, ranked by OffsetMatcher
    Me->>LS: pick 2,000 Barbeque Nation, Sat
    LS->>OL: link(credit, debit)
    OL->>DB: type MONEY_BACK, offsets_txn_id = debit
    OL->>LE: re-check Saturday's day, week, month
    LE-->>LS: new totals, no notification
    LS-->>Me: Dinner now counts as 1,500. Add a note?
```

---

## 8. Sequence: reminders for unanswered transactions

```mermaid
sequenceDiagram
    autonumber
    participant DB as Room DB
    participant WS as WorkScheduler
    participant RP as ReminderPolicy
    participant WM as WorkManager
    participant RW as ReminderWorker
    participant REC as ReconcileInbox
    participant N as PromptNotifier
    actor Me

    DB-->>WS: a txn becomes NEEDS_NOTE
    WS->>RP: nextFireAt(now, oldest unanswered, interval, night pause)
    RP-->>WS: 15:20
    WS->>WM: enqueue unique "reminder" at 15:20, REPLACE
    WM->>RW: run, about 15:20
    RW->>REC: reconcile last 24 h of the SMS inbox
    RW->>DB: count NEEDS_NOTE
    alt none left
        RW-->>WM: finish, nothing rescheduled
    else some left
        RW->>N: re-post group "3 transactions need a note"
        N-->>Me: one sound, each child has a reply box
        RW->>RP: nextFireAt(...)
        RW->>WM: enqueue the next run
    end
```

---

## 9. Data model

```mermaid
erDiagram
    RAW_SMS }o--o| TXN : "parsed into"
    TXN |o--o{ TXN : "credit offsets debit"
    LIMIT_SETTING ||--o{ ALERT_LOG : "fires"

    RAW_SMS {
        long id PK
        string identity_hash UK "sender core + body + smsc time"
        string sender_raw "e.g. JD-HDFCBK-S"
        string sender_core "e.g. HDFCBK"
        string body "null after 180 days"
        long smsc_at
        long received_at
        int sub_id "SIM, nullable"
        string parse_status "PARSED, UNREADABLE, IGNORED"
        string message_type "M1 to M13"
        int parser_version
        string origin "LIVE, HISTORY, RECONCILE"
        long txn_id FK
    }
    TXN {
        long id PK
        string direction "DEBIT or CREDIT"
        string status "PENDING, SUCCESS, FAILED, REVERSED"
        string channel "UPI, DEBIT_CARD, CREDIT_CARD, ATM, NETBANKING, AUTOPAY, OTHER"
        string debit_type "EXPENSE, SELF_TRANSFER, INVESTMENT, CARD_BILL"
        string credit_type "INCOME, REFUND, MONEY_BACK, REVERSAL, SELF_TRANSFER"
        long amount_paise
        long occurred_at "UTC epoch millis"
        string payee_name
        string payee_vpa
        string instrument_last4
        string rrn UK "nullable, unique per direction"
        string note
        string category "debits only, nullable: FOOD, DRINKS, TRAVEL, GROCERIES, SHOPPING, RENT, ENTERTAINMENT, OTHERS (schema 2)"
        string note_status "NEEDS_NOTE, NOTED, NOT_REQUIRED"
        long offsets_txn_id FK "credits only"
        string source "SMS, HISTORY, RECONCILE, MANUAL"
        boolean edited
        long created_at
        long updated_at
    }
    LIMIT_SETTING {
        string period PK "DAY, WEEK, MONTH"
        string scope PK "ALL in Phase 1"
        string mode "MANUAL, AUTO, OFF, OPEN"
        long amount_paise "null when OFF or OPEN"
        long updated_at
    }
    ALERT_LOG {
        long id PK
        string kind "LIMIT_WARN, LIMIT_BREACH, PACE"
        string period "DAY, WEEK, MONTH"
        long period_start
        long threshold_paise
        long forecast_day "epoch day for PACE, 0 for limits"
        boolean silent "true for history-import baseline"
        long fired_at
    }
```

**Indexes and constraints:**
- `raw_sms(identity_hash) UNIQUE`: prevents duplicate SMS (FR-D1).
- `txn(direction, rrn) UNIQUE` (nullable): merges by RRN (FR-D2). The direction is part of the key because a refund or reversal can carry the RRN of the debit it gives back.
- `txn(direction, occurred_at)`, `txn(note_status)`, `txn(offsets_txn_id)`.
- `alert_log(kind, period, period_start, threshold_paise, forecast_day) UNIQUE`; `forecast_day` is 0 for LIMIT kinds: the "at most once" guarantee (FR-L8).
- Triggers (`TxnRulesCallback`; Room can't declare `CHECK` constraints): `amount_paise > 0`; `debit_type` set only when `direction = DEBIT`; `credit_type` set only when `direction = CREDIT`; `offsets_txn_id` set only for credits.

**DataStore keys** (one `SettingsKeys` object): `reminder_interval`, `reminder_daily_time`, `night_pause_enabled`, `night_pause_start`, `night_pause_end`, `quick_notes` (≤ 3), `lockscreen_details`, `sender_allowlist`, `bank_sim_sub_id`, `raw_retention_days`, `app_lock_enabled`, `hide_in_recents`, `history_imported_at`, `last_reconciled_at`, `last_reminder_at`, `onboarding_done`.

### Transaction lifecycle

```mermaid
stateDiagram-v2
    [*] --> Pending: SMS says pending
    [*] --> Success: SMS says debited or credited
    [*] --> Failed: SMS says failed
    Pending --> Success: confirmation SMS
    Pending --> Failed: failure SMS
    Success --> Reversed: reversal credit linked
    Pending --> Reversed: reversal credit linked
    Failed --> [*]
    Reversed --> [*]
    Success --> [*]
```

**Note state:** `NEEDS_NOTE → NOTED` when I save a note, and for an expense also its category (ADR-003b). Imported, failed and info txns start as `NOT_REQUIRED`. I can still add a note to those.

**Schema versions:** 1 = 0.1.0. 2 = 0.2.0, adds `txn.category` (`Migrations.MIGRATION_1_2`). Each migration has a test in `data/.../db/MigrationTest`.

---

## 10. Key algorithms

### 10.1 Sender check and parser choice
1. Normalise the sender: drop the operator prefix and category suffix, so `JD-HDFCBK-S` → `HDFCBK` (`senderCore()`). Some phones store it without dashes (`JDHDFCBKS`), which gives the same result.
2. Not in the allowlist → drop (in memory).
3. **Noise filter** (OTP, promo, balance, mandate registration, collect request) → drop, nothing stored.
4. `HdfcSmsParser` tries an **ordered list of templates**, one per message type M1–M12. Each template is a regex + a mapping function. The first match wins.
5. No match, but `AmountUtils.containsAmount(body)` and a word like debited, credited, spent, paid or sent → `UNREADABLE` (FR-P4).

### 10.2 Ingest pipeline (safe to run twice)
```
ingest(raw):
  if noise(raw)                    → return Dropped
  if !rawRepo.insertIfAbsent(raw)  → return Duplicate              # UNIQUE identity_hash
  parsed = parser.parse(raw) ?: return markUnreadable(raw)
  txn = txnRepo.findByRrn(parsed.rrn)?.mergeWith(parsed) ?: txnRepo.insert(parsed.toTxn())
  if txn.isCredit: offsetLinker.tryAutoLink(txn)
  if raw.origin != HISTORY: handlers.forEach { it.onTxnChanged(txn, ChangeReason.NEW) }
```

**More duplicate protection.** The inbox and the live broadcast can report slightly different times for one SMS, so the same text from the same sender within 10 minutes is the same SMS. Reconciliation also skips SMS younger than 10 seconds, which are still on their way through `SmsReceiver`.

**`ReconcileInboxUseCase`** looks back 24 hours, or to its last run if that was longer ago, but never past the end of setup, so old SMS can't turn into notifications.

### 10.3 Countable spend (single indexed query)
```sql
SELECT COALESCE(SUM(MAX(0, d.amount_paise - COALESCE(o.back, 0))), 0)
FROM txn d
LEFT JOIN (
    SELECT offsets_txn_id, SUM(amount_paise) AS back
    FROM txn
    WHERE direction = 'CREDIT' AND status = 'SUCCESS' AND offsets_txn_id IS NOT NULL
    GROUP BY offsets_txn_id
) o ON o.offsets_txn_id = d.id
WHERE d.direction = 'DEBIT'
  AND d.debit_type = 'EXPENSE'
  AND d.status IN ('SUCCESS', 'PENDING')
  AND d.occurred_at >= :periodStart AND d.occurred_at < :periodEnd;
```

### 10.3b Spend by category (`CategoryBreakdown`, pure)
`TxnDao.observeExpenses(start, end)` returns the same rows as §10.3 (with their links). `CategoryBreakdown.of` groups them by `category` (null = Uncategorised), adds what each still counts for (`TxnWithLinks.countable`), and sorts biggest first, ties in category order. Percentages are whole numbers from `Money.asPercentOf`. The range comes from `spanOf(InsightsRange)` in `PeriodUtils`; the comparison range is `range.shift(-1)`, the same length just before.

### 10.4 Limit auto-fill (`LimitDeriver`, pure)
```
derive(settings):
  day   = settings.day                                   # never auto-filled
  week  = if week.mode in {MANUAL, OFF} → week
          else if day.effective != null → AUTO(7 × day.effective)
          else → OPEN
  month = if month.mode in {MANUAL, OFF} → month
          else if week.effective != null → AUTO(4 × week.effective)
          else → OPEN
```
`effective` = the amount if `MANUAL` or `AUTO`, otherwise null.

### 10.5 Limit check (`LimitEvaluator`, pure + `LimitAlertHandler`)
```
LimitEvaluator.evaluate(limit, total):   # pure: no database, clock or notifications
  return [WARN(80), BREACH(100)]
    .map    { level → Reached(level, threshold = limit.amount × level.pct / 100) }
    .filter { total >= it.threshold }

LimitAlertHandler:                       # does the reading, writing and posting

onTxnChanged(txn):                       # also when an offset is linked or unlinked → use the debit
  for limit in effectiveLimits():
    period = PeriodUtils.periodOf(txn.occurredAt, limit.period)   # Mon–Sun weeks, calendar months
    total  = spendRepo.countableSpend(period)
    for r in LimitEvaluator.evaluate(limit, total):
      if alertLog.insertIfAbsent(r.level, period, r.threshold):
        remember it
    post only the highest new level, isPast = period.end <= now
      # a finished period alerts for a late SMS (NEW, MERGED), not when I edit or link something

onLimitChanged():                        # current periods only; never alert about past ones
  same loop with period = PeriodUtils.current(limit.period)

afterHistoryImport():                    # silent baseline: record levels already reached
  same loop, insert with silent = true, never notify
```

### 10.6 Pace forecast (`PaceForecaster`, pure)
`PaceAlertHandler` runs this after each new debit and from `DailyWorker`, then posts if `PacePolicy` allows it.
```
forecast(dailyTotalsLast14, monthToDate, limit, today):
  days  = dailyTotalsLast14.sortedDescending().drop(1)        # the 14 finished days before today, without the biggest
  pace  = days.average()                                       # paise per day
  if monthToDate >= limit → AlreadyCrossed
  if pace <= 0 → OnTrack(projected = monthToDate)
  daysToCross = ceil((limit − monthToDate) / pace)
  crossDate   = today + daysToCross
  return if crossDate <= endOfMonth(today) → WillCross(crossDate, pace)
         else OnTrack(projected = monthToDate + pace × daysLeftInMonth)

PacePolicy.shouldNotify(f, today, lastPaceAlert):
  f is WillCross && today.dayOfMonth >= 7
  && (lastPaceAlert == null || lastPaceAlert.month != today.month
      || f.crossDate <= lastPaceAlert.forecastDate − 3 days)
  && (lastPaceAlert == null || today − lastPaceAlert.firedAt >= 7 days)
```

### 10.7 Reminder timing (`ReminderPolicy`, pure)
```
nextFireAt(now, oldestUnansweredAt, lastReminderAt, interval, nightPause):
  if interval == OFF || oldestUnansweredAt == null → null
  candidate = if interval == DAILY_AT(t) → next occurrence of t after now
              else max(oldestUnansweredAt, lastReminderAt) + interval   # new txns don't push it back
  return nightPause.pushOutOf(max(candidate, now))                      # 23:10 → 08:00
```

### 10.8 Refund matching and ranking (`OffsetMatcher`, pure)
- **Auto-link** (refund or reversal only): candidates = debits in the last 60 days with the same RRN, **or** (the same payee VPA or normalised name **and** amount ≥ the credit). Link only if there's **exactly one**.
- **Ranking for Money back** (shown in the sheet): sort by ① same payee VPA/name ② smallest |debit − credit × k| for k ∈ {1, 2, 3, 4} (catches "split 4 ways") ③ most recent.

### 10.9 Bank SIM detection
`BankSimDetector.detect(history)` = the most common `sub_id` among HDFC SMS. Ties or no data → `Unknown`, so all SIMs are watched.

---

## 11. Background work and battery

| Component | Triggered by | Frequency | Cost |
|---|---|---|---|
| `SmsReceiver` (manifest) | System `SMS_RECEIVED` | Per SMS | ~50 ms CPU |
| `NoteReplyReceiver` | My notification reply | Per reply | ~10 ms |
| `ReminderWorker` | Unique one-time job, reschedules itself | Every 30 min – daily, only while something needs a note | ~50 ms + reconcile |
| `DailyWorker` | Periodic, ~20:00 | Daily | Pace check + reconcile 24 h + retention clean-up, ~150 ms |
| `CatchUpWorker` | `BootReceiver`: phone restarted or app updated | Rare | ~150 ms |
| `ReprocessWorker` | Settings → Re-process | On demand | Seconds, one-off |

No foreground service, no wake locks of its own, no network, no location. **Expected < 1% battery per day.** WorkManager may run jobs a few minutes late while the phone is idle (Doze); the spec accepts this (FR-R6).

---

## 12. Extension points (Release 2 without a rewrite)

| Extension point | Interface | Phase 1 implementations | Release 2+ |
|---|---|---|---|
| Input sources | `IngestSmsUseCase` (SMS), `AddManualTxnUseCase` (by hand) | `SmsReceiver`, `ImportHistoryUseCase`, `ReconcileInboxUseCase` (both read through `SmsInbox`), manual entry | Notification Listener, statement PDF import |
| Bank parsers | `BankSmsParser` (+ templates) | `HdfcSmsParser` | Other banks: one new class + test samples |
| Reactions to txn changes | `TxnChangedHandler` (Hilt `@IntoSet`, ordered by `priority`) | `LimitAlertHandler` (10), `PaceAlertHandler` (20), `PromptNotifier` (30), `ReminderHandler` (40) | `GroupingHandler` (grouping from notes, note always wins), `RecurringDetector`, `AnomalyDetector` |
| Limit scope | `LimitSetting.scope` | `ALL` | `GROUP(id)` for per-group limits |
| Forecasts | `Forecaster` | Monthly pace | Weekly pace, end-of-month projection chart |

**Handler rules:** each handler must finish in < 100 ms, must be safe to run twice, and must not depend on another handler's side effects (except the documented order: limits before prompt, so the prompt can show the over-limit line).

---

## 13. Security and privacy

- **No INTERNET:** the merged manifest is checked in CI (`./gradlew :app:verifyNoInternet`). The build fails if any library adds the permission (removed with `tools:node="remove"`, and the check confirms it's gone).
- Non-HDFC SMS and OTPs are never written to disk. Raw HDFC SMS text is deleted after 180 days.
- Lock screen: `VISIBILITY_PRIVATE` + a redacted `publicVersion` on every channel `[B4]`.
- Optional app lock (BiometricPrompt) and `FLAG_SECURE` (hide in recent apps) `[G3]`.
- Release builds: R8 minification on, Timber tree not installed, no SMS text, note or amount in any log.
- Database encryption: **undecided** `[G2]` (OPEN-QUESTIONS P2). The trade-off: SQLCipher with a Keystore key protects data on a rooted or stolen phone, but **Auto Backup can't restore it** on a new phone. Current default: no encryption, and rely on Android's full-device encryption.
- Repo: meant to be **private**. SMS test samples anonymised (fake names, UPI IDs, last-4 digits, RRNs). The keystore is **never** in the repo.

---

## 14. Testing strategy

| Layer | What | How |
|---|---|---|
| HDFC parser | M1–M13 × ≥ 3 samples each + noise set | Sample files: `domain/src/test/resources/sms/hdfc/<type>/<case>.txt` + `.expected.json`. **Every UNREADABLE SMS becomes a new sample.** |
| Utils | `AmountUtils`, `PeriodUtils`, `SenderIdUtils`, `MoneyFormat`, `HashUtils` | 100% line coverage (they're shared, so a bug spreads) |
| Limits | Auto-fill table (SPEC §4.8), 80/100, at most once, past label, silent baseline, limit change, offsets lowering totals | Table-driven tests + fake clock |
| Pace | Biggest day left out, already crossed, on track, policy throttling | Table-driven |
| Reminders | Intervals, daily time, night pause crossing midnight | Table-driven |
| Offsets | Auto-link exactly-one rule, ranking, cap at the debit, many-to-one | Unit tests |
| Database | Migrations, unique constraints, the countable-spend query | Room in-memory + `MigrationTestHelper` |
| Receivers and notifications | SMS → txn → notification; reply → note saved | Robolectric |
| Emulator matrix | API 26, 30, 34, latest: setup flow, permissions, notifications | Compose UI tests; SMS sent with `adb emu sms send` |
| Real phone | 7-day soak: zero misses compared with the HDFC statement | Manual checklist (SPEC §10) |

---

## 15. Risks

| Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|
| HDFC changes its SMS wording | Medium | Missed txns | UNREADABLE items, raw storage + re-process, samples |
| A brand's battery manager blocks the receiver | Medium (Xiaomi/Oppo/Vivo) | Late or missed capture | ADR-006: exemption, brand table, reconciler, health check |
| Too many reminders → I turn them off | Medium | Notes stop | Interval setting, night pause, grouped reminders, quick-note chips |
| Writing a note for **every** txn feels like a chore | **High** | Main purpose fails | Reply without opening the app, quick notes, Release 2 grouping/learning to reduce typing |
| Pace forecast is noisy early in the month | Medium | Distrust | Starts on day 7, leaves out the biggest day, at most once a week |
| Sideload "Restricted settings" blocks SMS permission (newer Android) | Medium | Setup blocked | Install from Android Studio/adb, or *Allow restricted settings* (shown in setup) |
| Lost phone or reinstall | Low | High | Auto Backup + manual export; keystore backed up outside the repo |

# SPEC.md: Hisaab, a personal expense tracker, controller and analyzer (Phase 1)

| | |
|---|---|
| **Status** | Draft v0.3: categories (§4.11) and Insights (§4.12) added in app version 0.2.0. A few items are still open ([OPEN-QUESTIONS.md](OPEN-QUESTIONS.md) Part 2) |
| **Owner** | Girish (sole user, sole developer) |
| **App** | **Hisaab** (हिसाब, "keeping account"). Launcher label `Hisaab`, package `com.girish.hisaab` `[P9]` |
| **Platform** | Android 8.0+ (any brand), sideloaded, never published to the Play Store |
| **Bank** | HDFC Bank: UPI via Google Pay, HDFC debit card, HDFC credit card |
| **Related** | [ARCHITECTURE.md](ARCHITECTURE.md) · [CODING-STANDARDS.md](CODING-STANDARDS.md) · [ASSUMPTIONS.md](ASSUMPTIONS.md) · [OPEN-QUESTIONS.md](OPEN-QUESTIONS.md) |

Requirement IDs (`FR-*`, `NFR-*`) are stable. Refer to them in commits, tests and later docs. A tag like `[B3]` points to your answer in the decision log ([OPEN-QUESTIONS.md](OPEN-QUESTIONS.md) Part 1).

---

## 1. Problem and goal

I pay almost everything with Google Pay (UPI) and my HDFC debit and credit cards. I can't see where my money goes, and nothing stops me before I overspend. I'll **stop typing notes in GPay** `[B1]`. Instead, this app captures every transaction from HDFC's SMS and asks me *why* the moment it happens.

**Phase 1 goal:** every debit and credit is captured within seconds, every one gets **a note from me** `[B5]` (and every expense a **category**, FR-K), and I'm warned **at 80% and 100%** of my daily, weekly and monthly limits `[D4]`. I'm also warned early when my monthly pace will break the limit `[D9]`.

### 1.1 Phase 1 success criteria (measured after 30 days of real use)

| # | Criterion | Target |
|---|---|---|
| S1 | HDFC debits and credits captured automatically (checked against the HDFC statement) | 100% of UPI and card txns |
| S2 | Time from bank SMS arriving to notification appearing | ≤ 3 s (p95) |
| S3 | Debits and credits with a note within 24 h | ≥ 90% |
| S4 | Limit crossings (80% or 100%) that produced an alert | 100% |
| S5 | Battery used by the app (Android battery stats) | < 1% per day |
| S6 | Duplicate transactions in the ledger | 0 |
| S7 | Works the same on any phone brand (my phone + the emulator test set in ARCHITECTURE §14) | Pass |

### 1.2 Not in Phase 1

| Item | Why it's out | Planned for |
|---|---|---|
| Automatic grouping, categories I define myself, per-category limits | `[C1][C5]`. A fixed list of categories I pick myself moved into 0.2.0 (§4.11, `[C6]`) | Release 2 |
| Learning from my past notes | `[C3]` | Release 2 |
| Cloud AI (Claude API) for anything | `[C4]` | Later |
| Banks other than HDFC, payment apps other than GPay, UPI Lite | `[A2][A6]` | Only if needed |
| Notification Listener (reading GPay or bank-app notifications) | Not needed: HDFC SMS covers every payment I make `[A1][A6]` | Extension point exists |
| Splitting a payment across people | Covered by *Money back* (FR-O4) instead | — |
| Home-screen widget, sync, iOS, server | Not needed for a personal app | — |

---

## 2. Glossary

| Term | Meaning |
|---|---|
| **Raw SMS** | One HDFC SMS exactly as it arrived. Stored without changes for a limited time (FR-C9). |
| **Transaction (txn)** | One real money movement. Either a **debit** (money out) or a **credit** (money in). |
| **Channel** | How the money moved: `UPI`, `DEBIT_CARD`, `CREDIT_CARD`, `ATM`, `NETBANKING`, `AUTOPAY`, `OTHER`. |
| **Debit type** | What a debit means for my limits: `EXPENSE` (default, counts), `SELF_TRANSFER`, `INVESTMENT`, `CARD_BILL` (these 3 don't count). See FR-T. |
| **Credit type** | What a credit is: `INCOME` (default), `REFUND` (from a merchant), `MONEY_BACK` (a person paying me back), `REVERSAL` (bank returning a failed debit), `SELF_TRANSFER`. |
| **Offset** | A `REFUND`, `MONEY_BACK` or `REVERSAL` credit **linked** to the debit it gives money back for. Offsets reduce what counts toward limits `[E2]`. |
| **Note** | My free-text answer to "What was this for?". **Every** debit and credit needs one `[B5][B6]`. |
| **Category** | What an expense was spent on, from a fixed list I pick from: Food · Drinks · Travel · Groceries · Shopping · Rent · Entertainment · Others (FR-K1). |
| **Needs note** | A debit or credit still missing a detail: its note, or for an expense its category. Shown as *Needs details*. |
| **Countable spend** | The total that limits compare against: `EXPENSE` debits with status `SUCCESS` or `PENDING`, minus their linked offsets (§6). |
| **Limit** | A spend ceiling for a **day**, a **week** (Monday–Sunday `[D3]`) or a **calendar month**. |
| **Limit mode** | `MANUAL` (I typed it), `AUTO` (worked out from the next-shorter limit, FR-L3), `OFF` (I turned it off), `OPEN` (not set, nothing to work it out from). |
| **Pace forecast** | A projection of when month-to-date spend will cross the monthly limit (FR-F). |
| **Bank SIM** | The SIM slot that receives HDFC SMS. Detected automatically (FR-C7). |

---

## 3. Which SMS the app handles

**Sender:** HDFC Bank. Indian SMS sender IDs look like `XX-HDFCBK-S`: the operator/region prefix changes, the middle part is the bank, and the suffix is the message category. The app matches **only the middle part** (e.g. `HDFCBK`), so `JD-HDFCBK-S`, `AD-HDFCBK` and `VM-HDFCBK-T` all work. The allowlist can be edited in Settings. ⚠ You wrote `JD-HDFCK-S`. Confirm the exact text from a real SMS (OPEN-QUESTIONS P1).

| # | HDFC message type | Becomes | Notification `[D8]` | Counts toward limits |
|---|---|---|---|---|
| M1 | UPI payment sent (GPay) | Debit · `UPI` · `EXPENSE` | Note prompt | ✅ |
| M2 | UPI money received | Credit · `UPI` · `INCOME` (or `MONEY_BACK` if I mark it) | Note prompt + **Money back** button | Only if linked as an offset |
| M3 | Debit card spend (shop or online) | Debit · `DEBIT_CARD` · `EXPENSE` | Note prompt | ✅ |
| M4 | ATM cash withdrawal | Debit · `ATM` · `EXPENSE` | Note prompt | ✅ `[E5]` |
| M5 | Credit card spend | Debit · `CREDIT_CARD` · `EXPENSE` | Note prompt | ✅ |
| M6 | Credit card refund or merchant reversal credited to the card | Credit · `CREDIT_CARD` · `REFUND` | Note prompt (auto-linked when possible) | Offsets the original |
| M7 | Credit card **bill** paid from my bank account | Debit · `NETBANKING`/`UPI` · `CARD_BILL` | Note prompt | ❌ (the card spends were already counted) |
| M8 | "Payment received" on the credit card | Information only, linked to M7 | Info notification | ❌ |
| M9 | Failed UPI or card transaction | Txn with status `FAILED` | Info notification | ❌ |
| M10 | Reversal of a debit that failed | Credit · `REVERSAL`, original becomes `REVERSED` | Info notification | Original stops counting |
| M11 | UPI AutoPay / e-mandate **executed** | Debit · `AUTOPAY` · `EXPENSE` | Note prompt, **every time** `[B2]` | ✅ |
| M12 | NEFT / IMPS / salary credit | Credit · `INCOME` | Note prompt | ❌ |
| M13 | OTP, promotion, balance message, mandate *registration*, "X requested money" | Ignored, **never stored** | none | — |

---

## 4. Functional requirements

### 4.1 Capture

| ID | Requirement |
|---|---|
| FR-C1 | Listen for incoming SMS. Handle **only** messages whose sender's middle part is in the allowlist (default `HDFCBK`). Every other SMS is dropped in memory and never stored. |
| FR-C2 | Join **multi-part SMS** (long messages split into parts) into one message before handling. |
| FR-C3 | Save the raw SMS **before parsing**, so nothing is lost if the parser fails. |
| FR-C4 | **Manual entry** of a debit or a credit (amount, date and time, payee, note, type) for cash or anything that was missed. |
| FR-C5 | **History import on first run: the last 3 months** `[A7]` from the SMS inbox. Imported txns: no notifications, no alerts, and they **don't need a note** (I can add one). They **do** count in current-period totals, so limits are correct from the first day. |
| FR-C6 | Capture works with the app closed, after a reboot, with no internet, and on **every phone brand** `[A4]` (see NFR-11 and ARCHITECTURE ADR-006). |
| FR-C7 | **Bank SIM detection** `[A4]`: during setup, find which SIM slot received most HDFC SMS in the imported history and show it ("HDFC SMS arrive on SIM 1 · Jio"). Store the SIM for every SMS. SMS from either SIM are accepted (so swapping slots doesn't break capture). If the bank SIM is missing, Phone setup turns red. If the phone doesn't say which SIM an SMS came from, show "Couldn't detect · watching all SIMs". |
| FR-C8 | **Reconciliation:** scan the SMS inbox for HDFC SMS that never reached the receiver (for example blocked by the phone's battery manager). It runs once a day, every time the app opens, and on every reminder. A **recovered** SMS is treated as new: notification and alerts as usual. |
| FR-C9 | Keep raw SMS text for **180 days**, then delete it `[G1]`. Parsed transactions are kept forever. |

### 4.2 Parsing

| ID | Requirement |
|---|---|
| FR-P1 | Extract: amount (in paise), direction, status, channel, account or card last 4, payee name and/or UPI ID (VPA), UPI reference (RRN) when present, and timestamp. |
| FR-P2 | Recognise message types M1–M13 (§3). |
| FR-P3 | Ignore M13 (OTP, promotions, …) without storing the text. |
| FR-P4 | A HDFC SMS that **looks** financial (has an amount and a word like debited, credited, spent, paid or sent) but doesn't parse becomes a **"Couldn't read"** item in *Needs note*, showing the SMS text so I can enter the txn by hand. |
| FR-P5 | Parsers are versioned. **Settings → Re-process SMS** re-runs the current parsers on stored raw SMS **without losing notes, types or links**. |
| FR-P6 | Timestamp: the date and time in the SMS body if present, then the SMS centre timestamp, then the time the phone received it. |

### 4.3 No duplicates

| ID | Requirement |
|---|---|
| FR-D1 | Every SMS has an identity hash (sender middle part + text + SMS-centre timestamp). An SMS whose hash already exists is ignored. This covers re-delivered SMS, history import and reconciliation. |
| FR-D2 | Two SMS with the same **RRN** belong to one txn. The second adds missing details and never creates a new txn. |
| FR-D3 | The same txn never shows two notifications. An existing one is updated in place. |

### 4.4 Notifications and notes (every transaction)

| ID | Requirement |
|---|---|
| FR-N1 | **Every transaction SMS gives a notification** `[D8]`, within ≤ 3 s. |
| FR-N2 | **Debit prompt** (M1, M3, M4, M5, M7, M11): "**₹250 paid to SWIGGY** · What was this for?" Buttons: **✏️ Add details** · **Later** `[B2][C6]`. *Add details* (and tapping the notification) opens the note sheet straight away, because an expense needs a category too (FR-K3). A debit that isn't an expense keeps **✏️ Add note** with the reply box (FR-N5). |
| FR-N3 | **Credit prompt** (M2, M6, M12) `[B6]`: "**₹500 received from RAHUL S** · What was this for?" Buttons: **✏️ Add note** · **↩ Money back** · **Later**. If a refund was auto-linked (FR-O3), the second button is **Change link** and the text says "Refund · linked to ₹480 on 3 Dec". |
| FR-N4 | **Info notification** (M8, M9, M10) needs no note: "Payment of ₹300 to X **failed** · not counted", or "₹300 **returned** · failed payment to X on 3 Dec reversed". Their note is filled in automatically. |
| FR-N5 | **✏️ Add note** (credits, and debits that aren't expenses) opens a reply box inside the notification (no app opening). Up to **3 quick-note chips** I set up myself in Settings (for example "Chai", "Lunch", "Petrol") appear above the keyboard. They're my own shortcuts, not learned `[C3]`. |
| FR-N6 | Sending a note saves it, changes the notification to "Saved ✓" for 2 s, then removes it. An empty reply is ignored. |
| FR-N7 | **Over-limit line** `[D5]`: while any limit is at or past 100% in the current period, every debit prompt shows "⚠ ₹350 over weekly limit". If several limits are exceeded, show the biggest overshoot. |
| FR-N8 | **Lock screen:** redacted `[B4]`: "New payment · unlock to add a note". Full text only after unlocking. |
| FR-N9 | **Bursts:** if more than 3 notifications would appear within 60 s (phone was off, SMS arrive together), show **one** group: "5 new transactions · add notes". Each child notification can still be replied to. |
| FR-N10 | A debit or credit stays in **Needs details** until it has a note, and an expense until it also has a category (FR-K2). "Later" only removes the notification for now. |

### 4.5 Reminders for unanswered transactions `[B3]`

| ID | Requirement |
|---|---|
| FR-R1 | Setting **"Unanswered payment reminder"**: `Off` · `Every 30 min` · `Every 60 min` · `Every 120 min` · `Every 4 hours` · `Once a day at <time>`. Default: **Every 60 min**. |
| FR-R2 | The timer starts when the oldest txn without a note is that old. Example: 60 min → the first reminder comes 60 min after the oldest unanswered prompt. |
| FR-R3 | A reminder **re-shows the unanswered prompts** (each with its reply box) under one summary: "3 transactions need a note". It makes sound once per reminder, not once per txn. More than 5 unanswered → only the summary, which opens *Needs note*. |
| FR-R4 | Reminders stop as soon as nothing needs a note, and start again with the next unanswered txn. |
| FR-R5 | **Night pause** (setting, default **on**, 22:00–08:00): no reminders at night. The next reminder comes at the end of the pause. *New-transaction prompts and limit alerts are never paused.* |
| FR-R6 | Timing is **approximate**: Android may delay it by a few minutes when the phone is idle. Every reminder also runs reconciliation (FR-C8). |

### 4.6 Refunds and money back (offsets) `[E1][E2]`

| ID | Requirement |
|---|---|
| FR-O1 | Only **linked** credits (`REFUND`, `MONEY_BACK`, `REVERSAL`) reduce spend. Unlinked credits (salary, gifts) never do. |
| FR-O2 | An offset reduces **the original debit's period** `[E1]`. A refund received this week for a payment made last week lowers last week's total. |
| FR-O3 | **Auto-link refunds:** a credit marked refund or reversal links automatically when exactly **one** debit matches: same RRN, or the same payee (name or VPA) with amount ≥ the credit within the last 60 days. If several match, nothing is auto-linked and the credit prompt asks me. |
| FR-O4 | **Money back:** tapping **↩ Money back** (or "Link to a payment" in the credit's detail screen) opens a list of my debits from the last 60 days, the most likely first (same person, then closest amount, then most recent). Choosing one sets the credit's type to `MONEY_BACK` and links it. |
| FR-O5 | **Several credits can link to one debit.** I pay ₹2,000 for dinner and 3 friends each send ₹500: countable spend = 2,000 − 1,500 = **₹500** `[E2]`. |
| FR-O6 | A debit's countable amount never goes below 0. Money returned beyond the debit amount is ignored for limits (and shown as "₹100 extra" in the detail screen). |
| FR-O7 | Linking or unlinking re-checks the limits for the original debit's period. **Going back under a limit sends no notification**, but Home updates. |

### 4.7 Debit types (what counts)

| ID | Requirement |
|---|---|
| FR-T1 | Every debit is `EXPENSE` unless changed. **Every expense counts**, including rent, EMI and so on `[D2]`. |
| FR-T2 | In a debit's detail screen I can change its type to `SELF_TRANSFER` (money to my own account `[E3]`) or `INVESTMENT` (SIP, FD, stocks `[E7]`). These **don't count**, because the money is still mine. |
| FR-T3 | A credit card **bill payment** (M7) is set to `CARD_BILL` automatically and doesn't count, because the card spends (M5) were already counted (OPEN-QUESTIONS P3). |
| FR-T4 | Changing a type re-checks limits for that period (FR-L7). |

### 4.8 Limits `[D1]–[D8]`

| ID | Requirement |
|---|---|
| FR-L1 | Three limits on total countable spend: **Daily**, **Weekly (Monday 00:00 – Sunday 23:59)** `[D3]`, **Monthly (calendar month)**. Each one is `MANUAL`, `AUTO`, `OFF` or `OPEN`. |
| FR-L2 | Limits are **independent**: a `MANUAL` value is never changed by another limit. |
| FR-L3 | **Auto-fill only upward** `[D1]`: a limit with no value of its own gets `AUTO` = multiplier × the effective value of the **next-shorter** limit: **Weekly = 7 × Daily**, **Monthly = 4 × Weekly**. A limit is **never** filled in from a *longer* one. |
| FR-L4 | Auto values follow their source: changing Daily updates an `AUTO` Weekly, which in turn updates an `AUTO` Monthly. Clearing the source makes the auto limit `OPEN` again. |
| FR-L5 | I can **override** an `AUTO` limit (it becomes `MANUAL`), **clear** a `MANUAL` one (it goes back to `AUTO` if there's a source, otherwise `OPEN`), or turn any limit **Off** (it's never auto-filled until I turn it back on). |
| FR-L6 | **Two alert levels: 80% (warning) and 100% (breach)** `[D4]`. There is no way to make a limit "soft" or skip it `[D6]`. |
| FR-L7 | Limits are re-checked **immediately** whenever a txn is saved, edited, re-typed, linked or unlinked, and whenever a limit changes. An alert fires when the period total moves **from below a level to at or above it**. |
| FR-L8 | Each (limit period, level, threshold amount) fires **at most once**. If I change the limit amount, the new amount can fire again. |
| FR-L9 | **Late SMS also alert** `[D8]`: if a late or recovered txn pushes a period that has **already ended** over a level, alert with a "past" label: "Late payment pushed **last week** over its limit: ₹2,150 / ₹2,000." |
| FR-L10 | Alert text: "**Weekly limit crossed** · ₹2,150 of ₹2,000 (+₹150)", or "**80% of monthly limit** · ₹6,400 of ₹8,000 · ₹1,600 left". Tapping it opens Home. |
| FR-L11 | **Sound and vibration follow the phone's current mode** `[D7]`: ring, vibrate, silent or Do Not Disturb. The app never overrides Do Not Disturb. |
| FR-L12 | Imported history (FR-C5) never fires alerts. |
| FR-L13 | Limits are stored with a **scope** (always `ALL` in Phase 1), so per-group limits in Release 2 need no data migration. |

**Auto-fill examples (FR-L3–L5):**

| What I set | Daily | Weekly | Monthly |
|---|---|---|---|
| Weekly ₹2,000 | Open | **₹2,000** manual | ₹8,000 *auto* |
| Monthly ₹6,000 | Open | Open | **₹6,000** manual |
| Daily ₹300 | **₹300** manual | ₹2,100 *auto* | ₹8,400 *auto* |
| Daily ₹300 + Weekly ₹1,500 | **₹300** | **₹1,500** | ₹6,000 *auto* |
| Daily ₹300 + Monthly ₹10,000 | **₹300** | ₹2,100 *auto* | **₹10,000** manual |
| Daily ₹300, Weekly turned **Off** | **₹300** | Off | Open (no source) |

### 4.9 Pace forecast `[D9]`

| ID | Requirement |
|---|---|
| FR-F1 | Only when a Monthly limit exists (manual or auto). |
| FR-F2 | **Daily pace** = average countable spend per day over the **last 14 days**, **leaving out the single biggest day** (so one rent day or trip doesn't distort it). |
| FR-F3 | **Forecast:** crossing date = today + ⌈(limit − month-to-date spend) ÷ pace⌉ days. If that date falls within this month, the forecast is "**you'll cross on 22 Dec**". Otherwise it's "**on track** · about ₹6,900 by month end". |
| FR-F4 | Home always shows the current forecast under the monthly bar. |
| FR-F5 | **Pace notification:** "At your current pace (~₹420/day), you'll exceed the monthly limit around **22 Dec**." It is sent when (a) it's day 7 of the month or later, (b) the monthly limit hasn't been crossed yet, and (c) either no pace notification was sent this month, **or** the forecast date moved **3 or more days earlier** than the last one sent. At most **one per 7 days**. |
| FR-F6 | Checked after every new debit and once a day at 20:00. |

### 4.10 Screens (see §8 for the design)

| ID | Screen | Requirement |
|---|---|---|
| FR-U1 | **Home** | The hero shows the monthly limit (or the longest limit that's set): spend, limit, %, progress bar, pace line. Then two small cards (Today, This week), a **Needs note** banner (only when > 0), and the 5 most recent txns. |
| FR-U2 | **Needs details** | All debits and credits missing a note or (for expenses) a category, plus "Couldn't read" items, oldest first. Tap to write a note in a bottom sheet. Swipe through them one by one. |
| FR-U3 | **Debits** | List grouped by day (each day shows its total). Filters: All · Needs note · UPI · Debit card · Credit card · ATM. Search by note or payee. **+** for manual entry. |
| FR-U4 | **Credits** `[B6]` | A separate list in the same layout. Type chip per row: Income · Refund · Money back · Reversal. Linked credits show what they're linked to. |
| FR-U5 | **Transaction detail** | Bottom sheet: amount, payee, time, channel, card or account last 4, RRN, **note (editable)**, **type (editable)**, links (credit → its debit; debit → money back received and the net amount), original SMS (collapsed), delete (manual entries only). |
| FR-U6 | **Limits** | Daily, Weekly and Monthly rows: amount, mode badge (Manual · Auto · Off · Open), this period's progress. Tap to edit, override, clear or turn off. Shows the auto-fill rule ("Weekly auto = 7 × daily, Monthly auto = 4 × weekly") and the pace card. |
| FR-U7 | **Settings** | Reminders (interval, night pause), quick notes (3), lock-screen details (off), bank sender allowlist, import history, re-process SMS, export **CSV/JSON**, raw-SMS retention, app lock, hide in recents, **Phone setup** (health check), about. |
| FR-U8 | **Phone setup (health check)** | Green or red items: SMS permission, notification permission, battery restriction removed, brand-specific auto-start (where it exists), bank SIM present, last HDFC SMS processed. Each red item has a **Fix** button that opens the right system screen. |
| FR-U9 | **First-run setup** | See flow F1. |
| FR-U10 | **App lock** | Optional fingerprint or device lock when opening the app `[G3]`. Off by default. |
| FR-U11 | **Insights** | Spend by category for a day, week, month or picked dates. See §4.12. |

### 4.11 Categories `[C6]`

| ID | Requirement |
|---|---|
| FR-K1 | A fixed list, in this order: **Food · Drinks · Travel · Groceries · Shopping · Rent · Entertainment · Others**. Each has its own colour, used in every chart and list. Stored by name. |
| FR-K2 | An **expense** (debit of type `EXPENSE`) is only done when it has **both a note and a category**. Credits and other debit types need a note only, and never keep a category. Save stays disabled until everything needed is filled in, and the use case refuses a missing category (`MISSING_CATEGORY`). |
| FR-K3 | The category picker sits **directly below the note** in the note sheet and in manual entry: all categories as chips, visible without scrolling, one tap to pick. A notification can't show a picker, so expense prompts open the note sheet (FR-N2). |
| FR-K4 | **Payments from before 0.2.0** keep their note and stay done, with no category. They show as **Uncategorised** in Insights and ask for a category only when I edit them, or change their type back to expense. Nothing reminds me about them. |
| FR-K5 | Lists show "Food · biryani". A row still missing something shows *Add details*, *Add note* or *Add category*. The detail sheet shows the category next to the note; tapping it opens the note sheet. CSV/JSON export has a `category` column. |
| FR-K6 | Changing an expense to self-transfer, investment or card bill no longer needs a category. Changing a debit to expense without a category puts it back in *Needs details*. A reply from an older notification's reply box on an expense saves the note and keeps asking for the category. |

### 4.12 Insights `[C6]`

| ID | Requirement |
|---|---|
| FR-I1 | A 5th tab, **Insights**, between Credits and Limits. It opens on the current month. |
| FR-I2 | Range filter: **Daily · Weekly · Monthly · Custom** (a date-range picker, up to today). ‹ › step to the period before or after; › is off when the range includes today. A custom range steps by its own length. |
| FR-I3 | A **donut** (each category's share, biggest first from the top, with the total in the middle) and **bars** for every category (amount, number of payments, percentage). Tapping a slice or a row picks that category: the others fade, the middle shows its amount and share, and the payment list below shows only its payments. Tapping again shows everything. |
| FR-I4 | Totals use the same countable spend as Home and Limits (§6): expenses that went through, minus money that came back. So the categories always add up to the Home total for the same period. Nothing is stored; it's calculated each time. |
| FR-I6 | **Month list:** on Monthly, the month name is a dropdown ("December 2026 ▾") listing **this month and the 5 before it**, newest first, with the one on show highlighted. Picking one shows that month; the app always opens on the current month. ‹ › still step one month at a time, including further back. A month from before the first-run import (90 days, FR-C5) only has what was entered by hand, so it can be empty. |
| FR-I5 | The total card compares with the same length of time just before: "↑ ₹1,200 more than the month before". Tapping a payment opens its detail sheet, where I can set a missing category. |

---

## 5. User flows

### F1. First-run setup (about 3 minutes, once)
1. **Welcome:** "Your data never leaves this phone."
2. **SMS permission.** If Android shows *Restricted setting* (possible when the APK was installed from a file manager), the screen explains *App info → ⋮ → Allow restricted settings*.
3. **Notification permission** (Android 13+).
4. **Battery:** "Let the app run in the background": the system dialog to remove battery restrictions. Then **one brand-specific step** if the phone needs it (Xiaomi auto-start, Samsung "Never sleeping apps", etc.), with a Fix button.
5. **History import:** reads the last 3 months, shows "182 transactions imported · 4 couldn't be read".
6. **Bank SIM:** "HDFC SMS arrive on **SIM 1 · Jio**. ✓" (Optional *Phone* permission to show SIM names and watch for the SIM being removed.)
7. **Limits:** enter any of Daily, Weekly or Monthly. Auto-filled values appear as you type. You can skip this.
8. **Quick notes:** optionally add up to 3 (e.g. Chai · Lunch · Petrol).
9. Home.

### F2. Pay with GPay and add a note and category from the notification (the main flow)
1. I pay ₹250 to Swiggy in GPay, **without typing a note in GPay**.
2. HDFC's SMS arrives. Within seconds: **"₹250 paid to SWIGGY · What was this for?"**
3. I tap **✏️ Add details**. The note sheet opens over whatever I was doing, with the keyboard up.
4. I type "biryani" (or tap a quick-note chip), tap **Food**, and tap **Save**. Save stays off until both are there.
5. A haptic tick, the sheet closes, and the notification disappears.

A credit still works without opening the app: **✏️ Add note** replies from the notification, as before.

### F3. I ignore the prompt and get reminded
1. I tap *Later*, or ignore the notification.
2. 60 min later (my setting), **"2 transactions need a note"** appears, with both prompts underneath, each with a reply box.
3. I reply to one. 60 min later the reminder shows only the remaining one. When none are left, reminders stop.
4. At 23:00 nothing happens (night pause). The next reminder comes at 08:00.

### F4. Friend pays me back (money back)
1. I paid ₹2,000 for dinner on Saturday. Weekly spend is ₹2,400 against ₹2,000, so the limit has already been crossed.
2. Rahul sends ₹500: **"₹500 received from RAHUL S · What was this for?"** · *Add note · ↩ Money back · Later*.
3. I tap **↩ Money back**. The app opens a short list with **"₹2,000 · Barbeque Nation · Sat"** at the top, and I pick it.
4. The dinner now counts as ₹1,500. Weekly spend shows ₹1,900. There's no notification for going back under, but Home updates. The credit still needs a note, so the reply box stays.

### F5. Merchant refund (automatic)
1. A ₹480 Swiggy order is cancelled. HDFC sends a refund SMS.
2. Exactly one matching debit exists, so it's linked automatically. Notification: **"₹480 refund from SWIGGY · linked to your payment on 3 Dec"** · *Add note · Change link · Later*.

### F6. Limit warning and breach
1. Weekly limit ₹2,000; spend this week ₹1,500. I pay ₹150 → total ₹1,650 → **"80% of weekly limit · ₹1,650 of ₹2,000 · ₹350 left"**.
2. Then I pay ₹400 → ₹2,050 → **"Weekly limit crossed · ₹2,050 of ₹2,000 (+₹50)"**. The note prompt for that payment shows "⚠ ₹50 over weekly limit".
3. Every later debit prompt this week shows the over-limit line, with **no new limit alert**.

### F7. Pace warning
1. 12 Dec, monthly limit ₹8,000, month-to-date ₹4,800, pace ≈ ₹320/day → crossing on 22 Dec.
2. Notification: **"At your current pace (~₹320/day), you'll exceed your monthly limit around 22 Dec."** Home shows the same line under the monthly bar.

### F8. Mark a debit as a self-transfer or investment
1. I move ₹10,000 to my other account. The prompt arrives, and I add the note "to savings".
2. In Debits → that txn → Type → **Self transfer**. It stops counting and limits are re-checked.

### F9. SMS the app can't read
1. HDFC changes its SMS wording. A **"Couldn't read"** item appears in *Needs note* with the SMS text.
2. I enter the amount, direction and payee by hand. Later the parser is fixed, and **Re-process SMS** rebuilds the txn and keeps my note.

### F10. Late SMS (phone was off over the weekend)
1. Monday morning, 4 SMS from Saturday arrive together. One grouped notification: "4 new transactions · add notes".
2. They push **last week** over its limit → **"Late payments pushed last week over its limit: ₹2,300 / ₹2,000."**

### F11. Manual entry (cash)
1. Debits → **+** → amount, payee (optional), **note (required)**, **category (required for a debit)**. The date defaults to now.
2. Saved. Limits are checked exactly as for SMS txns.

### F12. See where my money went (Insights)
1. I open **Insights**. It shows this month: "Spent ₹18,010 · ↑ ₹1,510 more than the month before", a donut, and a bar per category.
2. I tap **Food** (on the donut or its bar). The other categories fade; the middle shows "Food ₹2,400 · 13%"; the list below shows only Food payments.
3. I tap **December 2026 ▾** and pick **October 2026** to see that month. Or I switch to **Weekly** and tap ‹ to see last week, or **Custom** to pick 1–15 Dec.
4. An old payment shows as **Uncategorised**. I tap it in the list and give it a category from its detail sheet.

---

## 6. Money rules

1. **Countable spend for a period** = sum over debits in that period with `type = EXPENSE` and `status ∈ {SUCCESS, PENDING}` of `max(0, amount − linked offsets)`.
2. A debit belongs to the period of **its own** timestamp. Offsets reduce that debit, whenever they arrive `[E1]`.
3. `PENDING` counts until a failure or reversal arrives `[E4]`.
4. Unlinked credits never change spend.
5. `SELF_TRANSFER`, `INVESTMENT` and `CARD_BILL` debits never count. Everything else does, including rent and EMIs `[D2]`.
6. ATM withdrawals count when the cash is withdrawn. Cash isn't tracked after that `[E5]`.
7. All amounts are whole numbers in **paise**. Formatting uses Indian digit grouping (₹1,23,456.50).
8. Periods use the phone's time zone (IST). Week = **Monday–Sunday** `[D3]`. Month = calendar month.

---

## 7. Edge cases

| # | Case | Behaviour |
|---|---|---|
| E1 | Failed payment (M9) | `FAILED`, info notification, never counts. |
| E2 | Debited, then reversed days later (M10) | Counts until the reversal arrives `[E4]`, then the original becomes `REVERSED`. Info notification. Alerts already sent stay sent. |
| E3 | Pending / under process | Counts (rule 6.3). Note prompt shown. |
| E4 | Merchant refund (M6, or a UPI credit from a merchant) | Auto-linked if exactly one match (FR-O3), otherwise the prompt asks. |
| E5 | Friend repays part of a bill | Money back link (FR-O4). Several friends → several links (FR-O5). |
| E6 | Friend pays back more than the debit | Capped at the debit amount (FR-O6). |
| E7 | Salary, or a gift received | `INCOME`. Note prompt. Never counts. |
| E8 | Credit card spend + credit card bill payment | Spends count. The bill payment is `CARD_BILL` and doesn't count. "Payment received" on the card is info only (M7/M8). |
| E9 | Self-transfer or investment | Counts until I change its type (FR-T2). |
| E10 | AutoPay (Netflix, SIP) | Prompts **every time** `[B2]` (this overrides the earlier "first time only" default `[E6]`). |
| E11 | Mandate registration (no money moved) | Ignored (M13). |
| E12 | "X requested ₹Y" (collect request) | Ignored (M13). |
| E13 | OTP from HDFC | Dropped in memory, never stored. |
| E14 | Same SMS delivered twice / seen again by import or reconciliation | Identity hash (FR-D1). |
| E15 | Two real payments, same amount and payee, minutes apart | Two txns (different SMS text, time and RRN). |
| E16 | Phone off; SMS arrive late in a burst | Grouped notification (FR-N9). Past-period alerts (FR-L9). |
| E17 | The phone's battery manager blocked the receiver | Reconciliation recovers the SMS (FR-C8) and treats it as new. Phone setup turns red if it keeps happening. |
| E18 | Bank SIM removed or moved to the other slot | SMS from either slot are still accepted. Phone setup shows the change. |
| E19 | HDFC changes its SMS wording | "Couldn't read" item (FR-P4), then fix the parser and **Re-process SMS** (FR-P5). |
| E20 | I edit an amount, change a type, delete a manual txn, or unlink | Totals recalculated (FR-L7). No "un-alert". Going back under the limit is silent. |
| E21 | I change a limit in the middle of a period | Re-checked at once. The new amount can alert (FR-L8). |
| E22 | Auto limit's source changes | Auto value updates, re-checked at once. |
| E23 | Card payment abroad (foreign currency) | Use the INR amount if the SMS gives it, otherwise "Couldn't read". |
| E24 | Note with emoji / Hinglish / Devanagari | Stored as typed (UTF-8). |
| E25 | Phone time zone changes while travelling | Stored in UTC; periods in the current zone. Small inaccuracy at day boundaries is accepted. |
| E26 | Reminder due during the night pause | Moved to the end of the pause (FR-R5). |
| E27 | A history txn (imported) gets refunded after install | The refund links normally. The imported debit's period total drops quietly. |

---

## 8. UI and visual design `[H2]`

### 8.1 Design principles: "calm, classy, one thing at a time"
1. **One hero number per screen.** The most important figure is big; everything else is quiet.
2. **Colour means something.** The UI is monochrome; colour only appears for state: **amber = 80%**, **red = over limit**, **green = money in**, **accent = the one action to take**. Debits are *not* red; red is reserved for "over limit", so it keeps its impact.
3. **Lots of white space, no clutter.** Flat surfaces with hairline borders instead of shadows. No charts in Phase 1, only progress bars.
4. **Thumb-first.** Main actions sit in the bottom half. Bottom sheets instead of new pages. Touch targets are at least 48 dp.
5. **Notifications are the main interface.** The app is where you check and fix things; most notes are written from the notification.

### 8.2 Design tokens (in the theme, never hard-coded; see CODING-STANDARDS §6)

| Token | Light | Dark | Used for |
|---|---|---|---|
| `background` | `#FAFAF7` (paper) | `#0E0E10` | Screen |
| `surface` | `#FFFFFF` | `#17171A` | Cards, sheets |
| `outline` | `#E7E6E1` | `#2A2A2E` | Hairline borders, dividers |
| `textPrimary` | `#111111` | `#F2F2F2` | Amounts, titles |
| `textSecondary` | `#6B6B6B` | `#9A9AA0` | Notes, timestamps |
| `accent` | `#4F46E5` (indigo) | `#8B8CF8` | Primary buttons, "Add note", selected tab |
| `credit` | `#15803D` | `#4ADE80` | "+₹500", credit chips |
| `warning` | `#B45309` | `#FBBF24` | 80–99% bars, pace warning |
| `danger` | `#B91C1C` | `#F87171` | ≥ 100% bars, over-limit line |

- **Type:** one family, **Inter** (bundled, OFL licence). **Numbers always use tabular figures** so amounts line up in lists. Scale: Hero 44sp SemiBold · Title 20sp Medium · Body 16sp · Label 13sp Medium · Caption 12sp.
- **Spacing:** 4-pt grid (4, 8, 12, 16, 24, 32, 48). Screen padding 20 dp.
- **Shape:** cards 16 dp, chips 12 dp, bottom sheets 28 dp top corners. Progress bars 8 dp tall, fully rounded.
- **Icons:** Material Symbols Rounded, outlined, 24 dp.
- **Motion:** 200 ms standard easing. Progress bars animate when the value changes. The Home hero counts up when it changes. A small haptic tick on "Saved ✓".
- **Theme:** follows the system's light/dark mode. Dynamic (wallpaper) colour is **off**, so the look stays the same on every brand.

### 8.3 Navigation
Bottom bar with 5 tabs: **Home · Debits · Credits · Insights · Limits**. Debits and Credits show a small badge with the number needing details. **Settings** is the gear at the top right of Home. *Needs note* opens from the Home banner or the badge.

### 8.4 Wireframes

**Home**
```
┌────────────────────────────────────┐
│ December                        ⚙  │
│                                    │
│ ₹6,420                             │  ← hero, 44sp, tabular
│ of ₹8,000 this month · 80%         │
│ ████████████████████░░░░░  (amber) │
│ ⚠ At this pace you'll cross ~22 Dec │
│                                    │
│ ┌─ Today ────────┐ ┌─ This week ──┐│
│ │ ₹340  of ₹500  │ │ ₹1,870/2,000 ││
│ │ ██████░░░░     │ │ █████████░   ││
│ └────────────────┘ └──────────────┘│
│                                    │
│ ┌──────────────────────────────── ┐│
│ │ ● 3 transactions need details → ││  ← accent tint, only if > 0
│ └──────────────────────────────── ┘│
│                                    │
│ Recent                             │
│ SWIGGY       Food · biryani  ₹300  │
│ RAHUL S           dinner   +₹500   │  ← green
│ HDFC CC · AMAZON Add details › ₹1,299│ ← accent pill
│                                    │
│ Home Debits•2 Credits Insights Limits│
└────────────────────────────────────┘
```

**Debits** (Credits has the same layout, with green amounts and type chips)
```
┌────────────────────────────────────┐
│ Debits                        🔍   │
│ [All] [Needs note 2] [UPI] [Card]… │
│                                    │
│ Today                      ₹640    │
│ ◎ SWIGGY        biryani     ₹300   │  ◎ UPI  ▭ card  ⊟ ATM
│ ▭ HDFC CC·AMAZON Add note ›  ₹340   │
│                                    │
│ Mon, 8 Dec                 ₹1,230  │
│ ◎ RAHUL S       dinner     ₹2,000  │
│   ↩ ₹1,500 back · counts ₹500      │  ← offsets shown inline
│                                 (+)│  ← manual entry
└────────────────────────────────────┘
```

**Note sheet** (from Needs note or a row)
```
┌────────────────────────────────────┐
│              ───                   │
│ ₹340 · HDFC CC · AMAZON            │
│ Today 14:22                        │
│                                    │
│ What was this for?                 │
│ ┌────────────────────────────────┐ │
│ │ phone case_                    │ │
│ └────────────────────────────────┘ │
│ [Chai] [Lunch] [Petrol]            │
│ Spent on                           │  ← expenses only (FR-K3)
│ [●Food] [●Drinks] [●Travel]        │
│ [●Groceries] [●Shopping] [●Rent]   │
│ [●Entertainment] [●Others]         │
│                                    │
│ [          Save           ] (accent)│  ← off until note + category
│ Skip to next ›                     │
└────────────────────────────────────┘
```

**Insights**
```
┌────────────────────────────────────┐
│ Insights                           │
│ [Daily] [Weekly] [Monthly] [Custom]│
│ ‹        December 2026 ▾         › │  ← tap: this month + 5 before
│ ┌────────────────────────────────┐ │
│ │ Spent                          │ │
│ │ ₹18,010                        │ │
│ │ ↑ ₹1,510 more than the month…  │ │
│ └────────────────────────────────┘ │
│            ╭──────╮                │
│          ╭─╯ Spent ╰─╮             │  ← donut, biggest slice first,
│          │  ₹18,010  │             │    tap a slice to pick it
│          ╰─╮       ╭─╯             │
│            ╰──────╯                │
│ By category                        │
│ ● Rent           1 payment ₹12,000 │
│ ██████████████████████████   66%   │
│ ● Food          2 payments ₹2,400  │
│ █████                        13%   │
│ ● Uncategorised  1 payment   ₹700  │
│ Payments                           │
│ LANDLORD   Rent · December rent …  │
└────────────────────────────────────┘
```

**Limits**
```
┌────────────────────────────────────┐
│ Limits                             │
│                                    │
│ Daily        Open             ›    │
│ Weekly       ₹2,000  Manual   ›    │
│              ███████████░ ₹1,870   │
│ Monthly      ₹8,000  Auto     ›    │
│              ████████████░ ₹6,420  │
│ ⚠ Pace ~₹320/day · cross ~22 Dec   │
│                                    │
│ Auto limits: Weekly = 7 × Daily,   │
│ Monthly = 4 × Weekly. Alerts at    │
│ 80% and 100%.                      │
└────────────────────────────────────┘
```

### 8.5 Notifications

| Kind | Channel | Title | Text | Buttons |
|---|---|---|---|---|
| Debit prompt (expense) | Payments (high) | ₹250 paid to SWIGGY | What was this for? · ⚠ ₹50 over weekly limit | ✏️ Add details (opens the note sheet) · Later |
| Debit prompt (not an expense) | Payments (high) | ₹10,000 paid to SELF | What was this for? | ✏️ Add note · Later |
| Credit prompt | Payments (high) | ₹500 received from RAHUL S | What was this for? | ✏️ Add note · ↩ Money back · Later |
| Refund (auto-linked) | Payments (high) | ₹480 refund from SWIGGY | Linked to your payment on 3 Dec | ✏️ Add note · Change link · Later |
| Info | Transaction info (default) | Payment failed · ₹300 to X | Not counted | — |
| Limit warning | Limit alerts (high) | 80% of weekly limit | ₹1,650 of ₹2,000 · ₹350 left | Open |
| Limit breach | Limit alerts (high) | Weekly limit crossed | ₹2,050 of ₹2,000 (+₹50) | Open |
| Pace | Spending pace (default) | Monthly limit at risk | At ~₹320/day you'll cross ₹8,000 around 22 Dec | Open |
| Reminder | Reminders (default) | 3 transactions need details | (expandable list) | each child: as its prompt |
| Lock screen | — | New transaction | Unlock to add a note | — |

Every channel uses the phone's own sound and vibration settings `[D7]`. I can change each channel separately in Android settings.

### 8.6 Empty and error states
- No transactions yet: a short line ("Your HDFC transactions will appear here") and nothing else.
- Phone setup has a problem: a thin **red bar** at the top of Home, "Capture may be blocked · Fix", which opens Phone setup.
- Parser couldn't read an SMS: shown as an item in *Needs note*, never as a pop-up.

### 8.7 Accessibility
Content descriptions on every icon. Text sizes scale with the system font setting (layout tested at 130%). Contrast ≥ 4.5:1 for text. Progress is never shown by colour alone (the % is always written too).

---

## 9. Non-functional requirements

| ID | Area | Requirement |
|---|---|---|
| NFR-1 | Speed | SMS → notification ≤ 3 s p95. SMS → limit alert ≤ 3 s p95. App cold start to Home ≤ 1 s. |
| NFR-2 | Battery | No foreground service, no polling, no location, no network. < 1% per day. |
| NFR-3 | Privacy | **No `INTERNET` permission** in Phase 1. Non-HDFC SMS and OTPs are never stored. |
| NFR-4 | Reliability | Raw SMS saved before parsing. Every step can run twice safely. Reconciliation (FR-C8). |
| NFR-5 | Offline | 100% of features work offline. |
| NFR-6 | Storage | < 20 MB after 3 years. Raw SMS text deleted after 180 days. |
| NFR-7 | Security | Database in app-private storage. Optional app lock and hide-in-recents. Database encryption still to be decided `[G2]` (OPEN-QUESTIONS P2). |
| NFR-8 | Backup | Android Auto Backup to my Google account + manual CSV/JSON export `[F3]`. |
| NFR-9 | Testability | Parsing, limits, auto-fill, pace and reminder timing are pure Kotlin with unit tests. HDFC SMS test set: ≥ 3 anonymised samples for each of M1–M13. |
| NFR-10 | Code quality | Follows [CODING-STANDARDS.md](CODING-STANDARDS.md). `./gradlew check` (lint + static analysis + tests) must pass before every commit. |
| NFR-11 | Device coverage | **minSdk 26 (Android 8.0)**, targetSdk = latest stable. Works on Pixel, Samsung, Xiaomi/Redmi/POCO, OnePlus, Oppo, Realme, Vivo/iQOO, Motorola, Nothing, Honor. Brand-specific background-running steps in one table (ARCHITECTURE ADR-006). |
| NFR-12 | UI | Portrait. Light and dark mode. Follows §8. |

---

## 10. Phase 1 definition of done

- [ ] Flows F1–F12 work end-to-end on my own phone.
- [ ] After installing 0.2.0 over 0.1.0, every earlier transaction and note is still there (migration 1 → 2).
- [ ] The HDFC parser handles M1–M13 with ≥ 3 real (anonymised) samples each.
- [ ] 7 days of real use: **zero** missed HDFC txns compared with the HDFC statement; zero duplicates.
- [ ] Battery stats show < 1% per day over those 7 days.
- [ ] Phone setup is all green on my phone.
- [ ] The app works on emulators running API 26, 30, 34 and the latest version (ARCHITECTURE §14).
- [ ] Signed release APK installed; keystore backed up outside the repo.

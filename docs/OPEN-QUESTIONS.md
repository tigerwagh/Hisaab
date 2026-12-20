# OPEN-QUESTIONS.md

**Part 1** is the decision log: your answers and where each one landed in the docs. Tags like `[B3]` in SPEC and ARCHITECTURE point here.
**Part 2** lists what's still open. Write `A:` under each one; a blank answer means the default is used.

---

## Part 1: Decision log (v0.2, answered 11 Dec 2026)

| ID | Your answer | What it changed | Where |
|---|---|---|---|
| A1 | Track **GPay UPI, debit card and credit card** txns | HDFC message types M1–M13 | SPEC §3 |
| A2 | No UPI Lite | No gap in SMS coverage | ARCH ADR-001 |
| A3 | SMS come from `JD-HDFCK-S` (HDFC) | Allowlist matches the middle part of the sender. **Exact text still to confirm (P1)** | SPEC §3, FR-C1 |
| A4 | Any phone brand; detect the SIM bank SMS arrive on | minSdk 26, brand table, health check, bank SIM detection | ADR-006, ADR-007, FR-C7, NFR-11 |
| A5 | No RuPay credit card on UPI | — | — |
| A6 | No other payment apps | Notification Listener postponed | ADR-001 |
| A7 | Keep **3 months** of history | First-run import = 90 days | FR-C5 |
| B1 | Won't type notes in GPay; only in the app | Accessibility reader dropped | ADR-001 |
| B2 | **Every** payment prompts | No auto-skip; AutoPay prompts every time too | FR-N2, E10 |
| B3 | Unanswered-payment **reminder timer** setting | Off / 30 / 60 / 120 min / 4 h / daily | FR-R1–R6, ADR-005b |
| B4 | Lock screen **redacted** | `publicVersion` on every channel | FR-N8 |
| B5 | A **note on every txn**; no classification | Categories removed from Phase 1 | FR-N10, ADR-003 |
| B6 | **Prompt for credits** too, in a separate **Credits** section | Credit prompt + Credits tab | FR-N3, FR-U4 |
| C1–C5 | No categories, no learning, no cloud AI for now; **the note always wins** later | Automatic grouping and learning postponed to Release 2; extension point documented | §1.2, ADR-003 |
| C6 | (Dec 2026) A **required category** on every expense, from a fixed list: Food, Drinks, Travel, Groceries, Shopping, Rent, Entertainment, Others. An **Insights** tab with a donut, bars and Day/Week/Month/Custom filters, and a list to pick any of the last 6 months. Expense notifications open the app; old payments aren't reopened | `txn.category` column (schema 2); *Add details* button; credits keep the reply box | FR-K1–K6, FR-I1–I6, ADR-003b |
| D1 | Independent limits; only the **longer** period auto-fills (weekly 2,000 → monthly 8,000) | Modes MANUAL/AUTO/OFF/OPEN; Weekly = 7× Daily, Monthly = 4× Weekly | FR-L1–L5, ADR-004 |
| D2 | Don't exclude rent etc. | Every EXPENSE counts | FR-T1 |
| D3 | Week = **Monday–Sunday** | `PeriodUtils` | §6 |
| D4 | Alerts at **80% and 100%** | Two levels | FR-L6 |
| D5 | **Over-limit line** in each prompt | — | FR-N7 |
| D6 | **No soft limits** | No exceptions or "skip" | FR-L6 |
| D7 | Alerts **follow the phone's mode** | Never override Do Not Disturb; system sound and vibration | FR-L11 |
| D8 | **An alert for every txn SMS** | Every txn SMS notifies; late SMS can alert for past periods | FR-N1, FR-L9 (confirm reading, P7) |
| D9 | **Keep the pace forecast** | PaceForecaster + PacePolicy | FR-F1–F6, ADR-005c |
| E1 | Default: refunds reduce the **original** payment's period | Query groups by the debit's date | FR-O2, ADR-008 |
| E2 | **Refunds and money back reduce spend** (₹2,000 dinner − ₹1,500 back = ₹500) | Offsets link credits → debits, many-to-one | FR-O1–O7 |
| E3 | Default: mark self-transfers by hand | Debit type `SELF_TRANSFER` | FR-T2 |
| E4 | Default: pending counts until reversed | — | §6 rule 3 |
| E5 | Default: ATM counts when withdrawn | — | §6 rule 6 |
| E6 | Default (prompt AutoPay once) | **Overridden by B2**: prompts every time | E10 |
| E7 | Default: investments don't count | Debit type `INVESTMENT`, set by hand | FR-T2 |
| F1–F3 | Defaults: grouping bursts, daily reconcile + monthly statement check, Auto Backup + export | — | FR-N9, FR-C8, NFR-8 |
| G1 | Default: raw SMS kept 180 days | — | FR-C9 |
| G2 | Default (no DB encryption), **re-thinking** | Still open (P2) | ARCH §13 |
| G3 | Default: app lock off, optional | — | FR-U10 |
| G4 | New repo after the docs are final | — | — |
| H2 | **Classy, minimal UI**; main features stand out; simple and effective | Full design section: principles, tokens, wireframes | SPEC §8 |
| — | **Coding standards** + shared `utils` folders | New document | [CODING-STANDARDS.md](CODING-STANDARDS.md) |
| P9 | App name **Hisaab** (12 Dec 2026) | Launcher label `Hisaab`; package `com.girish.hisaab` (permanent once installed); repo `Hisaab` | SPEC header, ARCH header, CODING-STANDARDS §2, §14 |

---

## Part 2: Still open

**⭐ P1. Real HDFC SMS samples + the exact sender text.** *(The parser is written from HDFC's publicly known wording and is **unverified** until it has read real SMS. Anything it can't read goes to "Couldn't read", and Settings → Re-process SMS repairs it after a parser update.)*
Copy 2–3 real SMS for each of the following, with names, UPI IDs, card/account digits and reference numbers replaced by `X`: UPI sent · UPI received · debit card spend · ATM withdrawal · credit card spend · credit card refund · credit card bill payment (from the account) · credit card "payment received" · a failed payment · a reversal · an AutoPay debit · salary/NEFT credit.
Also: is the sender exactly `JD-HDFCBK-S` (HDFC's usual ID), or really `JD-HDFCK-S`? Do card SMS come from the same sender?
A:

**P2. Database encryption `[G2]`.**
(a) No encryption: Auto Backup restores everything on a new phone. (b) SQLCipher: safer if the phone is rooted or stolen, but **Auto Backup can't restore it**, so you'd rely on manual exports.
Default: (a).
A:

**P3. Money that's still yours: not counted. OK?**
Your D2 says count everything (rent, EMI). I made three exceptions, because counting them would count the same money twice or count money you still have:
- **Credit card bill payment**: set automatically; the card spends were already counted.
- **Self transfer** and **Investment**: only when *you* change the type on a txn.
Default: yes, these 3 don't count.
A:

**P4. AutoPay (Netflix, SIP): note prompt every time?**
Your B2 ("every payment") overrides the earlier "first time only" default.
Default: every time.
A:

**P5. Auto-fill multipliers.**
Monthly = **4 ×** Weekly (from your example; a real month is ~4.33 weeks). Weekly = **7 ×** Daily. If Daily is set and Weekly is **Off**, Monthly stays open (not 28–31 × Daily).
Default: as written.
A:

**P6. Reminder defaults.**
Interval **every 60 min**, plus a **night pause 22:00–08:00** I added so reminders don't wake you (new-transaction prompts and limit alerts are never paused). Quick-note chips start **empty**; you add your own.
Default: as written.
A:

**P7. Did I read D8 correctly?**
I took "for every transaction SMS I want an alert" to mean: every txn SMS gives a notification (failed and reversed ones too, as info), **and** a late SMS that pushes an already-finished day or week over its limit still gives a "past period" alert.
Default: as written.
A:

**P8. Imported 3 months: notes needed?**
Default: no. They count toward totals but don't go into *Needs note* (that would be ~150+ items). You can still add notes.
A:

**P10. Pace notification rules.**
From day 7 of the month, at most once a week, sent again only if the crossing date moves ≥ 3 days earlier. Weekly pace isn't in Phase 1.
Default: as written.
A:

**H1. Read SPEC.md and mark anything that's wrong.** *(Your "need to read the spec".)*
A:

**H3. Rank the Release 2 features:** (a) grouping from notes (b) learning from past notes (c) per-group limits (d) monthly trends and charts (e) recurring-payment and subscription detection (f) unusual-spend alerts (g) home-screen widget.
Default: a, b, c, d.
A:

**H4. Target date for Phase 1 on your phone?**
Default: about 4 weeks part-time after the repo is created.
A:

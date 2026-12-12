# ASSUMPTIONS.md

Every assumption behind [SPEC.md](SPEC.md) and [ARCHITECTURE.md](ARCHITECTURE.md), updated with your answers (v0.2).
Status: ✅ confirmed by you or by Android documentation · ⬜ still to verify · 🔁 changed by your answers

## T: Technical

| ID | Assumption | If wrong | Status |
|---|---|---|---|
| T1 | The app must run on **any brand**, Android **8.0+** (minSdk 26) `[A4]`. | — | ✅ decided |
| T2 | It's **only ever sideloaded** (Android Studio/adb or a signed APK), so the Play Store's SMS-permission policy doesn't apply. | If ever published: SMS reading must go. | ✅ |
| T3 | **HDFC sends an SMS for every** UPI debit and credit, debit card txn and credit card txn `[A1]`, usually within seconds. | Capture misses txns; the Notification Listener would come back as a source. | ⬜ verify with samples (P1) |
| T4 | All HDFC SMS (account, debit card, credit card) come from senders whose middle part is **`HDFCBK`**. You wrote `JD-HDFCK-S`. | Add the real middle part(s) to the allowlist. | ⬜ (P1) |
| T5 | HDFC UPI SMS include the **payee name or VPA** and usually the **UPI reference (RRN)**. Card SMS include the **merchant name** and card last-4. | Refund auto-linking and Money-back ranking get weaker. | ⬜ (P1) |
| T6 | Bank SMS **never** contain the GPay note. You'll stop typing notes in GPay `[B1]`. | — | ✅ |
| T7 | **HDFC only**, no UPI Lite, no other payment apps `[A2][A5][A6]`. | Add another parser / the Notification Listener. | ✅ |
| T8 | The `SMS_RECEIVED` intent carries the **SIM (subscription) ID** on Android 8+, and the SMS inbox stores the SIM per message on almost all brands (column name varies). | SIM detection shows "Couldn't detect · watching all SIMs". Capture is unaffected. | ⬜ check on your phone |
| T9 | A manifest-declared receiver gets `SMS_RECEIVED` while the app is closed, with ~10 s of `goAsync()` time. | Would need a foreground service, which costs battery. | ✅ Android documentation |
| T10 | Some brands (Xiaomi, Oppo, Realme, Vivo, Honor) **may** block receivers unless auto-start or battery settings are changed. The brand table + reconciler handle this. | — | ✅ known behaviour |
| T11 | WorkManager reminders can run a **few minutes late** when the phone is idle (Doze). | Would need exact alarms (an extra permission, more battery). | ✅ accepted in FR-R6 |
| T12 | Inline reply (`RemoteInput`) works in every brand's notification shade on Android 8+. | Reply opens the note sheet instead (fallback built in). | ⬜ check on your phone |
| T13 | Volume < 300 txns/month; the DB stays < 20 MB, inside Android Auto Backup's 25 MB limit. | Use an export file for backup. | ✅ estimate |
| T14 | Phone time zone **IST**, currency **INR only**. | Store a currency per txn. | ✅ |
| T15 | On newer Android versions, an APK installed from a **file manager or browser** may hit *Restricted settings* for SMS permission. Installing from Android Studio/adb avoids it. | Setup instructions change. | ⬜ |

## U: UX and product

| ID | Assumption | If wrong | Status |
|---|---|---|---|
| U1 | A notification with an inline reply is easy enough to note **every** debit and credit `[B2][B5][B6]`. | Release 2 learning/grouping to reduce typing. | ⬜ test in the 7-day soak |
| U2 | You'll type 2–5 words, or tap one of your 3 quick notes. | — | ⬜ |
| U3 | Notes are English or Hinglish. They're stored as typed and never interpreted in Phase 1. | — | ✅ (no classification `[C5]`) |
| U4 | Limit **auto-fill uses 4× weekly for monthly** (your 2,000 → 8,000 example), **not** 4.33×. | Change one constant. | 🔁 from `[D1]`, confirm in P5 |
| U5 | Daily → Weekly auto-fill uses **7×**. | Change one constant. | ⬜ (P5) |
| U6 | Week = **Monday–Sunday** `[D3]`; month = calendar month. | — | ✅ |
| U7 | Alerts at **80% and 100%** `[D4]`, once per level per period; an over-limit line in every prompt after that `[D5]`. | — | ✅ |
| U8 | **Everything counts** toward limits (rent, EMI, …) `[D2]`. **Except** money that's still yours: self-transfer, investment, credit card bill (card spends are counted already). | Count those too, which double-counts card spends. | 🔁 confirm in P3 |
| U9 | Money back from friends and merchant refunds **reduce** spend `[E2]`, in the **original payment's** period `[E1]`. | Count it in the period it arrives. | ✅ |
| U10 | AutoPay prompts **every time** (your B2 overrides the earlier E6 default). | Prompt once only. | 🔁 confirm in P4 |
| U11 | Reminders default to **every 60 min** with a **night pause 22:00–08:00** (my addition, so you aren't woken at night). | Change the defaults. | ⬜ (P6) |
| U12 | "For every transaction SMS I want an alert" `[D8]` = **every txn SMS gives a notification, late ones included**, and late SMS can raise **past-period** limit alerts. | Different reading → adjust FR-N1 / FR-L9. | 🔁 confirm in P7 |
| U13 | Imported history (3 months) **doesn't need notes**. | Imported txns go into Needs note (≈ 150+ items). | ⬜ (P8) |
| U14 | Classy minimal UI = monochrome + one indigo accent + Inter, with colour only for state `[H2]`. | Change the tokens in SPEC §8.2. | ⬜ (look at it once built) |

## D: Data and privacy

| ID | Assumption | If wrong | Status |
|---|---|---|---|
| D1 | **All data stays on the phone**; no INTERNET permission in Phase 1. | — | ✅ `[C4]` |
| D2 | Raw HDFC SMS text kept **180 days** `[G1]`. | Shorter retention. | ✅ |
| D3 | Only allowlisted HDFC senders are read; OTPs and personal SMS are never stored. | — | ✅ hard requirement |
| D4 | Android Auto Backup to your Google account + manual export `[F3]`. | Export only. | ✅ |
| D5 | Database **not encrypted** for now. | SQLCipher, and backup becomes harder. | ⬜ you're re-thinking this (P2) |
| D6 | A **new private GitHub repo**, created after the docs are final `[G4]`. SMS samples anonymised anyway. | — | ✅ |
| D7 | Parsed transactions are kept **forever**. | Add a retention setting. | ⬜ |

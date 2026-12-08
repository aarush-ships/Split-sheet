<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="SplitSheet icon" />

# SplitSheet

**Split shared expenses like a spreadsheet, settle up like a messaging app.**

An offline-first Android app for flatmates, trips and couples. Every expense lives in a clean,
sortable ledger table, and SplitSheet works out exactly who owes whom with the fewest payments.

[![Build APK](https://github.com/aarush-ships/Split-sheet/actions/workflows/build-apk.yml/badge.svg)](https://github.com/aarush-ships/Split-sheet/actions/workflows/build-apk.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)

[**Download the latest APK**](https://github.com/aarush-ships/Split-sheet/releases/latest)

</div>

---

## Screenshots

| Ledger | By person | Settle up |
|:---:|:---:|:---:|
| <img src="docs/screenshots/01-ledger.png" width="260" alt="Ledger table" /> | <img src="docs/screenshots/02-by-person.png" width="260" alt="Balances by person" /> | <img src="docs/screenshots/03-settle-up.png" width="260" alt="Settle up sheet" /> |

| Expense detail | Dark mode |
|:---:|:---:|
| <img src="docs/screenshots/04-expense-detail.png" width="260" alt="Expense detail" /> | <img src="docs/screenshots/05-ledger-dark.png" width="260" alt="Dark mode" /> |

> Screenshots are rendered from the app's real UI on every push to `main` (see [How screenshots are made](#how-screenshots-are-made)).

## Features

**A ledger that reads like a table**
- Sortable, spreadsheet-style rows with semantic pills for status, category and split type
- Smart tabs: All, Unsettled, Recurring, Flagged, By Person and Settlements
- Optional columns for notes, payment method and your personal net impact
- Multi-select with a floating bulk bar to change status or category, with undo

**Fast entry**
- Quick-add bar that understands plain text, e.g. `Dinner 1240 paid by Alex 50/50 #dining`
- Reusable presets for things you log often
- Receipt photos stored locally with each expense

**Flexible splitting**
- Equal, exact amounts, percentages, ratios/shares, or 100% IOU
- Itemised bills, so each person pays for what they actually had
- Partial repayments, recurring expenses (weekly, monthly, yearly) and a full edit history

**Settling up**
- Debt simplification that reduces the group to the minimum number of transfers
- Plain-English balances ("Riya owes you ₹4,200")
- One-tap UPI payment links and scannable UPI QR codes
- Copy a ready-to-send summary for your group chat

**Yours, offline**
- Everything is stored on-device with Room; no account, no server
- Multiple ledgers (apartment, trips, couples) with INR, USD, EUR and GBP
- Export to JSON backup, CSV spreadsheet or Markdown table, and restore from backup
- Light, dark or system theme, plus four member avatar styles

## Getting started

### Install

Grab `SplitSheet-*.apk` from the [latest release](https://github.com/aarush-ships/Split-sheet/releases/latest)
and open it on your phone (Android 8.0 or newer). You may need to allow installs from your browser.

The app opens with a sample "Apartment" ledger so you can explore before adding your own.

### Build from source

Requirements: JDK 17 and the Android SDK (API 36).

```bash
git clone https://github.com/aarush-ships/Split-sheet.git
cd Split-sheet
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Run the unit tests:

```bash
./gradlew testDebugUnitTest
```

### Signed release build

Release signing is optional and driven by environment variables:

```bash
export KEYSTORE_PATH=/path/to/upload-key.jks
export STORE_PASSWORD=...
export KEY_ALIAS=upload
export KEY_PASSWORD=...
./gradlew assembleRelease
```

Without these, `assembleRelease` produces an unsigned APK.

## Tech stack

| Layer | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Storage | Room (SQLite), DataStore Preferences |
| Images | Coil |
| Serialisation | Moshi |
| QR codes | ZXing |
| Tests | JUnit, Robolectric, Compose UI Test |
| CI | GitHub Actions |

## Project structure

```
app/src/main/java/com/splitsheet/app/
├── data/      Room entities, DAO, database, preferences, receipt storage, demo data
├── engine/    Pure Kotlin logic: split maths, debt simplification, quick-add parser, import/export
└── ui/        Compose screens, sheets, ledger table and view model
```

The `engine` package has no Android dependencies, which keeps the money logic easy to unit test
(see `SplitEngineTest`).

## How screenshots are made

`ScreenshotTest` launches the real app under Robolectric with native graphics, waits for the demo
ledger to load and captures each screen to PNG. In CI the images are committed to
`docs/screenshots/` automatically. To render them locally:

```bash
./gradlew :app:testDebugUnitTest --tests "*ScreenshotTest*"
# output: app/build/screenshots/
```

## Continuous integration

Every push to `main` runs the tests, renders screenshots, builds the debug APK and publishes it as
a GitHub Release. Pull requests get the same build with the APK attached as a workflow artifact.

## License

SplitSheet is released under the [MIT License](LICENSE). Copyright (c) 2026 Aarush Gupta.

<!-- more-from-aarush-ships -->

---

<p align="center">
  Built by <a href="https://github.com/aarush-ships"><strong>Aarush Gupta</strong></a> · <a href="https://github.com/aarush-ships?tab=repositories">See all projects</a>
</p>

<p align="center"><sub><strong>Developer tools:</strong> <a href="https://github.com/aarush-ships/mcpfort">MCP Fort</a> · <a href="https://github.com/aarush-ships/branchaudit">BranchAudit</a> · <a href="https://github.com/aarush-ships/jlc-lint">jlc-lint</a><br><strong>Android apps:</strong> <a href="https://github.com/aarush-ships/monoalarm">MonoAlarm</a> · <a href="https://github.com/aarush-ships/monofocus">MonoFocus</a> · <a href="https://github.com/aarush-ships/MonoSpend">MonoSpend</a> · <a href="https://github.com/aarush-ships/shrinkjet">ShrinkJet</a> · <a href="https://github.com/aarush-ships/SplitSheet">SplitSheet Ledger</a><br><strong>Self-hosted:</strong> <a href="https://github.com/aarush-ships/partigo">PartiGo</a></sub></p>

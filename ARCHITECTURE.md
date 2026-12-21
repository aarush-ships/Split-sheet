# Architecture

```
app/src/main/java/com/splitsheet/app/
├── data/      Room entities, DAO, database (schema v2), preferences, receipt storage, demo data
├── engine/    Pure Kotlin: split maths, debt simplification, quick-add parser, search, import/export
└── ui/        Compose screens, sheets, ledger table and LedgerViewModel
```

- **Integer money.** Every amount is a `Long` in minor units (paise or cents). Splits use largest-remainder rounding so the shares always add up to the exact total.
- **One source of truth.** Only expenses, partial payments and settlements are stored. Balances, monthly totals and the settle-up plan are computed from them, so they can't drift out of sync.
- **Engine has no Android dependencies.** That keeps the money logic fast to unit test on the JVM (`SplitEngineTest`, `MinTransfersTest`, `LedgerSearchTest`).
- **Fewest transfers.** `MinTransfers` finds the true minimum number of payments for up to 16 people with a non-zero balance, and falls back to a greedy plan for larger groups.
- **Schema migrations are tested.** Room schemas are exported to `app/schemas/`, and `SplitSheetMigrationTest` checks that v1 data survives the move to v2.

# Design notes

A quiet table that reads like a spreadsheet, not a stack of cards. Tokens live in `app/src/main/java/com/splitsheet/app/ui/theme/`.

| Token | Light | Dark |
| :--- | :--- | :--- |
| Background | `#FFFFFF` | `#000000` |
| Secondary background | `#F2F2F7` | `#1C1C1E` |
| Text | `#000000` | `#FFFFFF` |
| Secondary text | `#3C3C43` at 60% | `#EBEBF5` at 60% |
| Separator | `#C6C6C8` | `#38383A` |
| Accent | `#007AFF` | `#0A84FF` |

- Thin hairline borders, no cards inside cards, no emoji as icons.
- Money and date cells use tabular figures so columns line up.
- Every tap target meets the 48dp minimum.

# Earned Value – HoDoWo

Status on **2026-12-25** (generated 2026-12-25 12:16 UTC).

| KPI | Name | Formula | Sprint 0 | Sprint 1 | Sprint 2 | Sprint 3 (current) | Cumulative | Hours (cumulative) |
|---|---|---|---:|---:|---:|---:|---:|---:|
| **PV** | Planned Value | % planned × BAC | 440 € | 2,874 € | 4,311 € | 2,694 € | 9,879 € | 440.0 h |
| **EV** | Earned Value | % completed × BAC | 440 € | 2,874 € | 4,311 € | 2,694 € | 9,879 € | 440.0 h |
| **AC** | Actual Cost | hours spent × rate + services | 440 € | 3,058 € | 3,930 € | 3,438 € | 10,425 € | 512.2 h |
| **BAC** | Budget at Completion | Sprint 0 estimate (Sprint: its planned share) | 440 € | 2,874 € | 4,311 € | 2,694 € | 9,879 € | 440.0 h |
| **EAC** | Estimate at Completion | BAC / CPI | 440 € | 3,058 € | 3,929 € | 3,438 € | 10,425 € | 512.2 h |
| **ETC** | Estimate to Complete | EAC − AC | 0 € | 0 € | 0 € | 0 € | 0 € | 0.0 h |
| **VAC** | Variance at Completion | BAC − EAC | 0 € | −184 € | 381 € | −744 € | −546 € | −72.2 h |
| **CPI** | Cost Performance Index | EV / AC | 1.00 | 0.94 | 1.10 | 0.78 | 0.95 | – |
| **SPI** | Schedule Performance Index | EV / PV | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | – |
| **SPI (end)** | SPI at the Sprint end | EV closed by the last day / PV | 1.00 | 1.00 | 1.00 | 1.00 | – | – |

Sprint 0 is the planning that produced the BAC: its budget is its estimated hours × 20 €/h and it is not in the cumulative values.

## Reading

- CPI 0.95: over budget (the completed work cost more than planned)
- SPI 1.00: ahead of or on schedule
- VAC −546 €: the project would end over the Sprint 0 budget
- Sprint 0: budget 440 € (its estimated hours, outside the BAC), EAC 440 € with its CPI, so VAC 0 € (saving money).
- Sprint 1: budget 2,874 € (its share of the BAC), EAC 3,058 € with its CPI, so VAC −184 € (over the Sprint budget).
- Sprint 2: budget 4,311 € (its share of the BAC), EAC 3,929 € with its CPI, so VAC 381 € (saving money).
- Sprint 3: budget 2,694 € (its share of the BAC), EAC 3,438 € with its CPI, so VAC −744 € (over the Sprint budget).

## Sprints

| Sprint | Dates | Items | Estimated | Done (estimated) | % completed | % planned | Spent | Done without time spent | Done after the end |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Sprint 0 | 2026-09-23 → 2026-10-05 | 12 | 22.0 h | 22.0 h | 100.0% | 100.0% | 22.0 h | 0 | 0 |
| Sprint 1 | 2026-10-06 → 2026-10-27 | 42 | 138.0 h | 138.0 h | 100.0% | 100.0% | 148.7 h | 0 | 0 |
| Sprint 2 | 2026-10-28 → 2026-11-24 | 39 | 190.0 h | 190.0 h | 100.0% | 100.0% | 195.0 h | 0 | 0 |
| Sprint 3 | 2026-11-25 → 2026-12-22 | 55 | 167.5 h | 167.5 h | 100.0% | 100.0% | 168.5 h | 0 | 0 |

A finished Sprint ends with SPI 1.00 once all its items are Done: "SPI (end)" counts only the items closed by its last day, so it shows if the Sprint finished late.

## Inputs

- BAC: 9,879 € (total cost estimated in Sprint 0), 440 h planned for the whole project; each Sprint's budget is its baseline hours / 440 h × BAC.
- % planned: 440.0 h of the Sprint 0 baseline by 2026-12-25 → 100.0%.
- % completed (per Sprint): estimated hours of the items in Done / estimated hours of all the items of the Sprint. Overall 440.0 h of the baseline earned → 100.0%.
- AC: 512.2 h spent × 20 €/h + 181 € of services.
- Hypothetical costs: the team uses free tiers and pays nothing. Each service counts with the price planned in Sprint 0 from the date it is used.
- Not counted (outside Sprint 1, Sprint 2, Sprint 3): 6 items, 25 h estimated, 7 h spent.
  - #15 Implement guide rating – no Sprint (4 h estimated, 0 h spent)
  - #52 Manual reader UI – no Sprint (3 h estimated, 0 h spent)
  - #57 Guide step image display UI – no Sprint (3 h estimated, 3 h spent)
  - #60 AI Edit Image Step-by-step guide generator – no Sprint (5 h estimated, 4 h spent)
  - #69 Error code extraction from display photos – no Sprint (6 h estimated, 0 h spent)
  - #70 Error resolution card UI – no Sprint (4 h estimated, 0 h spent)

![PV, EV and AC over time](ev.svg)

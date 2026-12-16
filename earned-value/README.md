# Earned Value – HoDoWo

Status on **2026-12-16** (generated 2026-12-16 17:51 UTC).

| KPI | Name | Formula | Sprint 0 | Sprint 1 | Sprint 2 | Sprint 3 (current) | Cumulative | Hours (cumulative) |
|---|---|---|---:|---:|---:|---:|---:|---:|
| **PV** | Planned Value | % planned × BAC | 440 € | 2,874 € | 4,311 € | 1,959 € | 9,144 € | 407.3 h |
| **EV** | Earned Value | % completed × BAC | 440 € | 2,874 € | 4,311 € | 2,287 € | 9,472 € | 421.9 h |
| **AC** | Actual Cost | hours spent × rate + services | 440 € | 2,778 € | 3,930 € | 2,758 € | 9,465 € | 464.2 h |
| **BAC** | Budget at Completion | Sprint 0 estimate (Sprint: its planned share) | 440 € | 2,874 € | 4,311 € | 2,694 € | 9,879 € | 440.0 h |
| **EAC** | Estimate at Completion | BAC / CPI | 440 € | 2,778 € ⚠ | 3,929 € | 3,249 € ⚠ | 9,872 € ⚠ | 484.1 h ⚠ |
| **ETC** | Estimate to Complete | EAC − AC | 0 € | 0 € ⚠ | 0 € | 491 € ⚠ | 407 € ⚠ | 19.9 h ⚠ |
| **VAC** | Variance at Completion | BAC − EAC | 0 € | 96 € ⚠ | 381 € | −554 € ⚠ | 7 € ⚠ | −44.1 h ⚠ |
| **CPI** | Cost Performance Index | EV / AC | 1.00 | 1.03 ⚠ | 1.10 | 0.83 ⚠ | 1.00 ⚠ | – |
| **SPI** | Schedule Performance Index | EV / PV | 1.00 | 1.00 | 1.00 | 1.17 | 1.04 | – |
| **SPI (end)** | SPI at the Sprint end | EV closed by the last day / PV | 1.00 | 1.00 | 1.00 | – | – | – |

Sprint 0 is the planning that produced the BAC: its budget is its estimated hours × 20 €/h and it is not in the cumulative values.

⚠ = calculated with missing "Time spend": see "Missing data".

## Reading

- CPI 1.00 is **not reliable yet**: 6 items in Done (25.5 h estimated) have no "Time spend", so AC is too low and CPI, EAC, ETC and VAC too optimistic. Fill them in (list under "Missing data").
- SPI 1.04: ahead of or on schedule
- Sprint 0: budget 440 € (its estimated hours, outside the BAC), EAC 440 € with its CPI, so VAC 0 € (saving money).
- Sprint 2: budget 4,311 € (its share of the BAC), EAC 3,929 € with its CPI, so VAC 381 € (saving money).

## Sprints

| Sprint | Dates | Items | Estimated | Done (estimated) | % completed | % planned | Spent | Done without time spent | Done after the end |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Sprint 0 | 2026-09-23 → 2026-10-05 | 12 | 22.0 h | 22.0 h | 100.0% | 100.0% | 22.0 h | 0 | 0 |
| Sprint 1 | 2026-10-06 → 2026-10-27 | 42 | 138.0 h | 138.0 h | 100.0% | 100.0% | 134.7 h | 2 | 0 |
| Sprint 2 | 2026-10-28 → 2026-11-24 | 39 | 190.0 h | 190.0 h | 100.0% | 100.0% | 195.0 h | 0 | 0 |
| Sprint 3 | 2026-11-25 → 2026-12-22 | 55 | 165.5 h | 140.5 h | 84.9% | 72.7% | 134.5 h | 4 | – |

A finished Sprint ends with SPI 1.00 once all its items are Done: "SPI (end)" counts only the items closed by its last day, so it shows if the Sprint finished late.

## Inputs

- BAC: 9,879 € (total cost estimated in Sprint 0), 440 h planned for the whole project; each Sprint's budget is its baseline hours / 440 h × BAC.
- % planned: 407.3 h of the Sprint 0 baseline by 2026-12-16 → 92.6%.
- % completed (per Sprint): estimated hours of the items in Done / estimated hours of all the items of the Sprint. Overall 421.9 h of the baseline earned → 95.9%.
- AC: 464.2 h spent × 20 €/h + 181 € of services.
- Hypothetical costs: the team uses free tiers and pays nothing. Each service counts with the price planned in Sprint 0 from the date it is used.
- Not counted (outside Sprint 1, Sprint 2, Sprint 3): 6 items, 25 h estimated, 7 h spent.
  - #15 Implement guide rating – no Sprint (4 h estimated, 0 h spent)
  - #52 Manual reader UI – no Sprint (3 h estimated, 0 h spent)
  - #57 Guide step image display UI – no Sprint (3 h estimated, 3 h spent)
  - #60 AI Edit Image Step-by-step guide generator – no Sprint (5 h estimated, 4 h spent)
  - #69 Error code extraction from display photos – no Sprint (6 h estimated, 0 h spent)
  - #70 Error resolution card UI – no Sprint (4 h estimated, 0 h spent)

## Missing data

- Sprint 1: in Done without "Time spend" (2 items):
  - #51 Auth and profile – 12 h estimated
  - #56 Profile and saved appliances: Firestore schema + UI – 2 h estimated
- Sprint 3: in Done without "Time spend" (4 items):
  - #6 Web CI/CD: Vercel deployment, preview environments and domain – 4 h estimated
  - #95 Audit log for partner and admin actions – 2.5 h estimated
  - #275 Sponsored product impression and click events – 3 h estimated
  - #276 Upgrade Espresso and androidx.test so device tests run on API 35+ – 2 h estimated

## Sprint 3 (2026-11-25 → 2026-12-22): open items

  - #20 Support us / donations – Todo (5 h estimated, 0 h spent)
  - #22 Appliance efficiency and consumption data – Todo (6 h estimated, 0 h spent)
  - #96 Sponsored campaigns API: date ranges, budgets and ranking by active campaigns – Todo (6 h estimated, 0 h spent)
  - #97 Sponsored performance statistics: event ingestion, daily aggregation and partner stats API – Todo (5 h estimated, 0 h spent)
  - #277 OWASP ZAP security scan of the Sprint 3 endpoints – Todo (3 h estimated, 3 h spent)

![PV, EV and AC over time](ev.svg)

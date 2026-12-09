# Earned Value – HoDoWo

Status on **2026-12-09** (generated 2026-12-09 18:59 UTC).

| KPI | Name | Formula | Sprint 1 | Sprint 2 | Sprint 3 (current) | Cumulative | Hours (cumulative) |
|---|---|---|---:|---:|---:|---:|---:|
| **PV** | Planned Value | % planned × BAC | 2,874 € | 4,311 € | 1,102 € | 8,287 € | 369.1 h |
| **EV** | Earned Value | % completed × BAC | 2,874 € | 4,311 € | 1,469 € | 8,654 € | 385.4 h |
| **AC** | Actual Cost | hours spent × rate + services | 2,778 € | 3,930 € | 168 € | 6,875 € | 334.7 h |
| **BAC** | Budget at Completion | Sprint 0 estimate (Sprint: its planned share) | 2,874 € | 4,311 € | 2,694 € | 9,879 € | 440.0 h |
| **EAC** | Estimate at Completion | BAC / CPI | 2,778 € ⚠ | 3,929 € | 308 € ⚠ | 7,848 € ⚠ | 382.1 h ⚠ |
| **ETC** | Estimate to Complete | EAC − AC | 0 € ⚠ | −0 € | 140 € ⚠ | 973 € ⚠ | 47.4 h ⚠ |
| **VAC** | Variance at Completion | BAC − EAC | 96 € ⚠ | 381 € | 2,386 € ⚠ | 2,031 € ⚠ | 57.9 h ⚠ |
| **CPI** | Cost Performance Index | EV / AC | 1.03 ⚠ | 1.10 | 8.74 ⚠ | 1.26 ⚠ | – |
| **SPI** | Schedule Performance Index | EV / PV | 1.00 | 1.00 | 1.33 | 1.04 | – |

⚠ = calculated with missing "Time spend": see "Missing data".

## Reading

- CPI 1.26 is **not reliable yet**: 30 items in Done (109.5 h estimated) have no "Time spend", so AC is too low and CPI, EAC, ETC and VAC too optimistic. Fill them in (list under "Missing data").
- SPI 1.04: ahead of or on schedule
- Sprint 2: budget 4,311 € (its share of the BAC), EAC 3,929 € with its CPI, so VAC 381 € (saving money).

## Sprints

| Sprint | Dates | Items | Estimated | Done (estimated) | % completed | % planned | Spent | Done without time spent |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| Sprint 1 | 2026-10-06 → 2026-10-27 | 42 | 138.0 h | 138.0 h | 100.0% | 100.0% | 134.7 h | 2 |
| Sprint 2 | 2026-10-28 → 2026-11-24 | 39 | 190.0 h | 190.0 h | 100.0% | 100.0% | 195.0 h | 0 |
| Sprint 3 | 2026-11-25 → 2026-12-22 | 55 | 182.5 h | 99.5 h | 54.5% | 40.9% | 5.0 h | 28 |

## Inputs

- BAC: 9,879 € (total cost estimated in Sprint 0), 440 h planned for the whole project; each Sprint's budget is its baseline hours / 440 h × BAC.
- % planned: 369.1 h of the Sprint 0 baseline by 2026-12-09 → 83.9%.
- % completed (per Sprint): estimated hours of the items in Done / estimated hours of all the items of the Sprint. Overall 385.4 h of the baseline earned → 87.6%.
- AC: 334.7 h spent × 20 €/h + 181 € of services.
- Hypothetical costs: the team uses free tiers and pays nothing. Each service counts with the price planned in Sprint 0 from the date it is used.
- Not counted (outside Sprint 1, Sprint 2, Sprint 3): 15 items, 47 h estimated, 29 h spent.
  - #1 Create KanBan Board – Sprint 0 (2 h estimated, 2 h spent)
  - #15 Implement guide rating – no Sprint (4 h estimated, 0 h spent)
  - #25 Implement features and automations to kanban project – Sprint 0 (2 h estimated, 2 h spent)
  - #26 Point 7 of the document – Sprint 0 (3 h estimated, 3 h spent)
  - #27 Point 1 of 7 – Sprint 0 (3 h estimated, 3 h spent)
  - #28 Point 4 and 5 – Sprint 0 (3 h estimated, 3 h spent)
  - #29 Point 2 of 7 – Sprint 0 (3 h estimated, 3 h spent)
  - #30 Point 3 and 6 – Sprint 0 (3 h estimated, 3 h spent)
  - #31 Search technologies to use – Sprint 0 (2 h estimated, 2 h spent)
  - #35 Create base project on Android Studio – Sprint 0 (1 h estimated, 1 h spent)
  - #52 Manual reader UI – no Sprint (3 h estimated, 0 h spent)
  - #57 Guide step image display UI – no Sprint (3 h estimated, 3 h spent)
  - #60 AI Edit Image Step-by-step guide generator – no Sprint (5 h estimated, 4 h spent)
  - #69 Error code extraction from display photos – no Sprint (6 h estimated, 0 h spent)
  - #70 Error resolution card UI – no Sprint (4 h estimated, 0 h spent)

## Missing data

- Sprint 1: in Done without "Time spend" (2 items):
  - #51 Auth and profile – 12 h estimated
  - #56 Profile and saved appliances: Firestore schema + UI – 2 h estimated
- Sprint 1: in Done without "Time estimated", they earn nothing (8 items):
  - #4 Appliance Identification – 0 h spent
  - #5 Manual retrieval – 0 h spent
  - #10 Image Overlay Guide generation – 0 h spent
  - #14 Wire the control panel analyzer into the agent (#67) – 0 h spent
  - #63 Chat and Q&A – 0 h spent
  - #66 Conversational route: history, context, streaming – 0 h spent
  - #93 Interactive control panel overlay (Compose) (#92) – 0 h spent
  - #94 Crop the photo to the detected panel (#59) – 0 h spent
- Sprint 2: in Done without "Time estimated", they earn nothing (7 items):
  - #25 Marketplace: data model and seed data – 0 h spent
  - #26 Marketplace catalogue and search API – 0 h spent
  - #27 Second-hand listings API – 0 h spent
  - #28 Cart, checkout and purchase records – 0 h spent
  - #29 Search ranking: partner sponsorship and personalisation – 0 h spent
  - #108 Parts catalogue and diagnosis link (app) – 0 h spent
  - #111 Marketplace app screens – 0 h spent
- Sprint 3: in Done without "Time spend" (28 items):
  - #4 Partner portal authentication, roles and protected routes – 5 h estimated
  - #6 Web CI/CD: Vercel deployment, preview environments and domain – 4 h estimated
  - #7 Bootstrap Web repository: initial commit, write access and Sprint 3 milestone – 2 h estimated
  - #16 Off-peak electricity tips – 3 h estimated
  - #94 Partner accounts API: profile, approval status and partner roles – 6 h estimated
  - #169 Multi-language support (i18n) – 10 h estimated
  - #210 Settings hub: appearance, accessibility and language in one place – 3 h estimated
  - #211 Persist appearance and accessibility preferences with DataStore – 2 h estimated
  - #212 Apply theme, font scale and colour filter at the app root – 2 h estimated
  - #213 High-contrast appearance option for light and dark themes – 3 h estimated
  - #214 Complete the dark palette and replace hard-coded colours across the app – 3 h estimated
  - #216 Font size control: slider, presets, live preview and reset – 2 h estimated
  - #217 Font scaling audit and fixes: Home, Chat, Camera and Guides – 3 h estimated
  - #219 Colour-vision filter engine applied across the app – 4 h estimated
  - #220 Protanopia (red/green) colour filter – 1.5 h estimated
  - #221 Deuteranopia (green/red) colour filter – 1.5 h estimated
  - #230 Extract strings: Auth, Profile, Settings and onboarding – 3 h estimated
  - #231 Extract strings: Home, Chat, Camera, Manuals and Guides – 4 h estimated
  - #232 Extract strings: Market, Product, Cart, Checkout, Listings, Forum and Messages – 4 h estimated
  - #233 Spanish translation (values-es) – 4 h estimated
  - #234 Catalan translation (values-ca) – 3 h estimated
  - #235 In-app language selector with per-app locale and persistence – 3 h estimated
  - #236 Locale-aware formatting for prices, dates, numbers and plurals – 2 h estimated
  - #237 Propagate the selected language to the AI and backend – 3 h estimated
  - #238 Pseudolocale and RTL validation for text expansion – 2.5 h estimated
  - #239 ARCore SDK, capability check and non-AR fallback – 3 h estimated
  - #240 AR session lifecycle, camera permission and plane anchoring – 4 h estimated
  - #241 AR guide overlay, step navigation and supported-device test matrix – 5 h estimated
- Sprint 3: in Done without "Time estimated", they earn nothing (2 items):
  - #14 Create Project Documentation - Sprint 3 – 0 h spent
  - #18 ARcore implementation – 0 h spent

## Sprint 3 (2026-11-25 → 2026-12-22): open items

  - #1 Landing page: app announcement, feature tour and download CTA – In Progress (5 h estimated, 0 h spent)
  - #2 Landing page design system: responsive, dark mode and WCAG AA – In Progress (5 h estimated, 0 h spent)
  - #3 Landing page i18n (EN/ES/CA), SEO and social previews – In Progress (1 h estimated, 0 h spent)
  - #5 Partner dashboard: company profile, sponsored products and performance – Todo (6 h estimated, 0 h spent)
  - #20 Support us / donations – Todo (5 h estimated, 0 h spent)
  - #22 Appliance efficiency and consumption data – Todo (6 h estimated, 0 h spent)
  - #95 Audit log for partner and admin actions – Todo (2.5 h estimated, 0 h spent)
  - #96 Sponsored campaigns API: date ranges, budgets and ranking by active campaigns – Todo (6 h estimated, 0 h spent)
  - #97 Sponsored performance statistics: event ingestion, daily aggregation and partner stats API – Todo (5 h estimated, 0 h spent)
  - #168 Dark mode (follow system + manual toggle) – Todo (6 h estimated, 0 h spent)
  - #170 User-adjustable font size setting – Todo (4 h estimated, 0 h spent)
  - #215 Dark mode visual QA across every screen, dialog and empty state – Todo (3 h estimated, 0 h spent)
  - #218 Font scaling audit and fixes: Market, Cart, Checkout, Profile, Forum and Messages – Todo (3 h estimated, 0 h spent)
  - #222 Tritanopia (blue/yellow) colour filter – Todo (1.5 h estimated, 0 h spent)
  - #223 Grayscale mode – Todo (1 h estimated, 0 h spent)
  - #224 Colour tint mode with selectable tint and intensity – Todo (2 h estimated, 0 h spent)
  - #225 Colour-vision preview screen and accessibility statement – Todo (1.5 h estimated, 0 h spent)
  - #226 TalkBack audit: meaningful content descriptions and semantics – Todo (4 h estimated, 0 h spent)
  - #227 Touch targets, focus order and keyboard navigation – Todo (2.5 h estimated, 0 h spent)
  - #228 WCAG AA contrast audit across light, dark, high-contrast and colour filters – Todo (3 h estimated, 0 h spent)
  - #229 Never rely on colour alone for status, errors and labels – Todo (2 h estimated, 0 h spent)
  - #275 Sponsored product impression and click events – Todo (3 h estimated, 0 h spent)
  - #276 Upgrade Espresso and androidx.test so device tests run on API 35+ – Todo (2 h estimated, 0 h spent)
  - #277 OWASP ZAP security scan of the Sprint 3 endpoints – Todo (3 h estimated, 0 h spent)

![PV, EV and AC over time](ev.svg)

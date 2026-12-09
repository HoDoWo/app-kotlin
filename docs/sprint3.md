# Sprint 3 · Some extra features (#14)

Sprint 3 ran from 2026-11-24 to 2026-12-22. This page lists what was delivered, how to
configure and demo it, and what is still open. Each area links to its own document with
the details; the backend side is in [HoDoWo/Backend](https://github.com/HoDoWo/Backend)
(README and `docs/`).

## What was delivered

### Augmented reality (ARCore)

| PR | What |
|----|------|
| #249, #250 | ARCore availability check, AR tab with a 2D fallback, AR session with camera permission |
| #251, #252, #259 | Repair guide shown in AR: numbered pins aligned on the appliance front, alignment found automatically from two controls |
| #254–#258, #279 | AR scan: names the device in view and labels its main controls, collapsible panel, tapped control on top |
| #253 | Photos keep their EXIF orientation before upload |
| Backend #84–#88 | `POST /api/guide/locate`, `POST /api/ar/scan`, Gemini for the camera calls, guide steps from the manual |

Test matrix and limitations: [ar-device-testing.md](ar-device-testing.md).

### Voice and AI

| PR | What |
|----|------|
| #265 | Speech-to-text dictation with a hold-to-talk microphone button |
| #268, Backend #89 | Dynamic 10-minute AI quota for chat and AR, shown in the app |
| #282, Backend #100 | The AI answers in the app language (en, it, es, ca) through `Accept-Language` |

### Settings, languages and accessibility

| PR | What |
|----|------|
| #260, #261 | Preferences in DataStore; Settings hub with appearance, accessibility and language |
| #262 | In-app language with per-app locale |
| #263, #270, #274, #281 | All texts extracted and translated: English, Italian, Spanish (#233), Catalan (#234) |
| #283, Backend #102 | Prices, dates and numbers follow the app language (#236) |
| #286 | Pseudolocales and right-to-left check (#238) |
| #264, #287 | Dark palette and high contrast on every colour token and pressed/focus state (#214, #213) |
| #267, #269, #280 | Text size screen with live preview; layouts hold at 200 % (#216, #217, #218) |
| #271, #273, #285 | Colour-vision filter engine, protanopia and deuteranopia filters |

Details: [i18n.md](i18n.md), [i18n-glossary.md](i18n-glossary.md), [high-contrast.md](high-contrast.md),
[colour-vision.md](colour-vision.md).

### Marketplace

| PR | What |
|----|------|
| #284, Backend #103 | Vinted-like shipping in test mode: parcel size in the sell form, carrier or pickup point at checkout, label for the seller, tracking for the buyer, **My sales** and **Payouts** with an IBAN check |
| #266 | Public seller profiles |
| Backend #90–#108 | Public web home and official sellers portal: products, inventory, verification, orders and fulfilment, analytics |

Details: [shipping.md](shipping.md).

### Energy

| PR | What |
|----|------|
| #289, Backend #109 | Off-peak card on Home: price band now, next cheap window, best time for the big appliances (Spain 2.0TD with REE prices, Italy F1/F2/F3) (#16) |

Details: [off-peak.md](off-peak.md).

### Security and look

| PR | What |
|----|------|
| #272, #278 | HTTPS only in release builds, `usesCleartextTraffic=false` (#159) |
| #288 | New app logo and launcher icons |

## New backend endpoints

All need `Authorization: Bearer <token>`. The full list with the request and answer
fields is in the backend README.

| Method | Path | What |
|--------|------|------|
| `POST` | `/api/guide/locate` | Finds the controls of guide steps in a camera frame |
| `POST` | `/api/ar/scan` | Names the device in a frame and its main controls |
| `GET` | `/api/marketplace/shipping/options` | Parcel sizes and test carriers with prices |
| `GET` | `/api/marketplace/shipping/points?carrier=&zip=` | Fictional pickup points near a postcode |
| `GET` | `/api/marketplace/sales[/{id}]` | The seller's paid sales with the shipment |
| `POST` | `/api/marketplace/sales/{id}/ship` | The seller dropped the parcel off; tracking starts |
| `POST` | `/api/marketplace/sales/{id}/handed-over` | Local pickup handed over |
| `GET` | `/api/marketplace/sales/{id}/label.png` / `.pdf` | Shipping label, seller only |
| `GET` / `PUT` / `DELETE` | `/api/payouts`, `/api/payouts/method` | Balance and payout IBAN |
| `POST` | `/api/payouts/withdraw` | Simulated withdrawal of the available balance |
| `GET` | `/api/energy/off-peak?country=ES\|IT` | Off-peak bands, prices and advice |

## Configuration

App: nothing new in `local.properties`. The AR features need a phone with
[Google Play Services for AR](https://developers.google.com/ar/devices); other phones get the 2D guide.

Backend (Vercel environment, never committed):

| Variable | Default | What |
|----------|---------|------|
| `GEMINI_API_KEY` | — | Optional; used only by the AR calls, which fall back to OpenRouter |
| `GEMINI_MODEL` | `gemini-flash-lite-latest` | Gemini model for the AR calls |
| `SHIPPING_TEST_STEP_SECONDS` | `120` | Time between two tracking steps, so a delivery fits a demo |

The REE price API (Spain) needs no key; when it does not answer, the card shows the tariff bands
without prices.

## Demo script

1. **Languages**: Settings › Language › Español. Home, chat and marketplace change at once; ask the
   AI a question and it answers in Spanish; prices show `12,50 €`.
2. **Accessibility**: Settings › Text size to the maximum, then dark mode, then high contrast, then a
   colour filter. Every screen stays readable.
3. **Voice**: hold the microphone in the chat and dictate the question.
4. **AR scan**: open the AR tab and aim at an appliance. The device name and numbered labels on its
   controls appear; tap one to see it in the panel.
5. **AR guide**: ask how to start a programme, open the guide and tap **View in AR**. Aim at the two
   proposed controls and the numbered pins appear on the appliance.
6. **Shipping**: with a second account, sell an item choosing the parcel size. With the first account
   buy it choosing a locker or a pickup point and pay with the Stripe test card `4242 4242 4242 4242`.
   The seller opens **My sales**, downloads the label and taps **I dropped it off**; the buyer follows the
   tracking in **Orders** (one step every 2 minutes). When the parcel is ready to collect, the order shows
   the QR and the collection code; **Simulate the scan at the point (test)** delivers it.
7. **Payouts**: the seller adds a test IBAN (`ES91 2100 0418 4502 0005 1332`) in **Payouts**, with the
   account's own name as holder (another name is refused). When the parcel is collected the amount moves
   from pending to available and can be withdrawn (simulated).
8. **Off-peak**: on Home, under the daily tip, the card shows if electricity is cheap now and when the
   next cheap window starts.

## Quality

- Unit and Compose tests cover the new features (`TranslationsCompleteTest`, `HardcodedStringsTest`,
  `RtlLayoutTest`, `HighContrastTest`, `OffPeakTest`, shipping and payouts view models, among others);
  the backend has pytest suites for shipping, payouts, off-peak and the request language.
- SonarCloud quality gate (≥ 80 % coverage on new code) and Detekt pass on every merged PR.

## Known limitations

- **Shipping and payouts are a test.** The carriers (`hodo_home`, `hodo_point`, `hodo_locker`) and the
  pickup points are fictional, no parcel travels and no money is paid out; the IBAN check only
  validates the format and the check digits.
- **AR** needs an ARCore phone and a plane on the appliance front; glossy, plain fronts take longer, and
  the pins are as good as the AI's pins on the photo ([ar-device-testing.md](ar-device-testing.md)).
- **Off-peak** covers Spain and Italy only; Italian bands have no live prices.
- **Right-to-left** is checked with the `ar-XB` pseudolocale; there is no real RTL translation.

## Still open in Sprint 3

| Issue | Owner | What |
|-------|-------|------|
| #277 | kirklan34 | OWASP ZAP scan of the Sprint 3 endpoints |
| #275, #276, #22, #20 | kirklan34 | Sponsored product events, device tests on API 35+, efficiency data, donations |
| #222–#229 | oRioL-04 | More colour filters, TalkBack, contrast, touch target and focus audits |
| #215, #218 | DavidePignataro | Dark mode and 200 % text QA: screenshots of every screen |

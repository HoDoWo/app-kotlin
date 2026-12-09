# Off-peak electricity (#16)

A card on Home, under the daily tip, tells the user:

- how expensive electricity is **now**: cheap (green), normal (amber) or expensive (red), with
  the tariff band and when it ends;
- the **next 24 hours** as bars: real hourly prices in Spain, otherwise the bands;
- when it becomes **cheap**, or that it is cheap now;
- the **cheapest 3 hours** (with the average €/kWh in Spain);
- when to start the **washing machine, dishwasher, dryer and oven**.

## Country and tariff

`offPeakCountry()`: the phone's region when it is Spain or Italy, otherwise the app language
(Italian → Italy, anything else → Spain).

| Country | Tariff | Bands |
|---|---|---|
| Spain | 2.0TD | valle (cheap), llano (normal), punta (expensive); weekends and national holidays are valle; hourly PVPC prices from Red Eléctrica |
| Italy | ARERA | F3 (cheap), F2 (normal), F1 (expensive); Sundays and holidays are F3 |

The backend works it out: `GET /api/energy/off-peak` (HoDoWo/Backend `docs/off-peak.md`). The card
is asked again every time Home is refreshed. When the backend cannot answer, the card is hidden
(or keeps the last answer).

## Code

- `data/EnergyService.kt`: `RemoteEnergyService`, `OffPeak`, `offPeakCountry`.
- `ui/OffPeakCard.kt`.
- `HomeViewModel.offPeak`.
- Strings: `strings_energy.xml` in English, Italian, Spanish and Catalan.
- Tests: `OffPeakTest`, `HomeOffPeakTest`.

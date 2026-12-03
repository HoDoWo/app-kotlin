# Shipping, sales and payouts (Vinted-like, test mode)

Second-hand items are shipped like on Vinted or Wallapop. Everything is a **test**: the
carriers are fictional HoDoWo services, no parcel travels and no money moves.
The backend side is in HoDoWo/Backend `docs/shipping.md` and `docs/payouts.md`.

## Seller: sell form

When "shipping" is ticked, the seller picks the **parcel size**: Small (2 kg), Medium (5 kg) or
Large (15 kg) (`ParcelSizePicker` in `ui/ShippingUi.kt`). The listing has no shipping price any
more: the buyer chooses and pays the carrier.

## Buyer: cart

Each second-hand seller's group shows local pickup and the three test carriers, priced by the
parcel size:

| Carrier | Service | Needs |
|---|---|---|
| HoDo Home (TEST) | home delivery | name, street, postcode, city |
| HoDo Point (TEST) | pickup point | name + a point (chosen near a postcode) |
| HoDo Locker (TEST) | locker (not for large parcels) | name + a locker |

- "Who receives the parcel" (`ShippingAddressCard`) appears when a carrier is chosen.
- "Place order" stays disabled, with the reason, until the name, the address or the point is there
  (`CartUiState.shippingProblem`).
- The backend checks all of it again.

## After paying

- **Buyer**: the orders (confirmation and history) show the carrier, the tracking number (copy) and
  the timeline `TrackingSection`: label created → handed to the carrier → in transit → out for
  delivery / ready to collect → delivered. Pull to refresh to see it move on.
- **Seller**: Profile → **My sales** (`SalesScreen`):
  - "Shipping label" shows the label; "Share PDF" prints or sends it.
  - "I dropped it off" starts the tracking. In test mode each step takes 2 minutes.
  - For a local pickup, "The buyer collected it".

## Payouts

Profile → **Payouts** (`PayoutsScreen`):

- **Bank account**: holder and IBAN. The IBAN is checked in the app and by the backend: format,
  length per country, mod-97 check digits. Any made-up IBAN with correct check digits works,
  e.g. `ES91 2100 0418 4502 0005 1332`. It is shown masked afterwards.
- **Balance**:
  - *pending*: sales not delivered yet;
  - *available*: delivered, or handed over for a local pickup.
- **Withdraw** sends the available money to the IBAN (simulated).

## Tests

`CartShippingTest`, `ShippingJsonTest`, `SalesViewModelTest`, `PayoutsViewModelTest`, `IbanTest`.

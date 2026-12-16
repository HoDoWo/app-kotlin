# Colour-coded states inventory (#229)

Every place in the app where a colour tells the user something, and the cue that carries
the same meaning without colour: text, an icon, a shape, an outline or a pattern. With a
colour-vision deficiency, or in grayscale (#223), the colour can look the same as its
neighbour; the cue stays.

**How a state was judged.** A state is fine when it has a non-colour cue: text, an icon, a
different shape (filled vs outlined, a tick, a ring), a clear size or weight change, an
underline, a pattern or a position. A **solid fill against an empty background** (a filled
pill next to an outlined one) also counts: the lightness gap survives every filter. A
**pale tint** (a 12 % purple, `PrimaryFixed` on white) does not: it nearly disappears in
grayscale, so it needs one of the cues above.

Status column: **fine** (already had a cue), **#223** (fixed by the grayscale work),
**#229** (fixed now), **out of scope** (with the reason).

Shared helpers added in #229 (`ui/components/StatusCues.kt`, `ui/StatusIcons.kt`):

- `selectedChipIcon(selected)`: a tick in front of a selected `FilterChip`.
- `Modifier.selectedOutline(...)` / `selectionOutlineWidth(selected)`: a 2 dp outline on
  the selected row, card or thumbnail (1 dp or none when not selected).
- `FieldMessage(text, isError)`: the message under a form field, with an error icon in
  front of it when the field is wrong.
- `starIcon(filled)`: a filled star for a counted star, an outlined star for an empty one.
- `OrderStatus.icon()`, `ListingStatus.icon()` and `StatusPill(...)`: an icon per status
  next to its name.
- `pinRingWidth(selected)`, `pinLineWidth(selected)`: the chosen guide pin has a thicker
  white ring and line (it was already bigger).

## Market

| State | Colour | Non-colour cue | Status |
|---|---|---|---|
| Sponsored result (search) | Purple strip, peach text | Star icon + "Sponsored" | fine |
| "Ad" label (market home, featured banner) | Grey pill | Text "Ad" | fine |
| Sponsored partners page label | Purple tint | Text "Sponsored" | fine |
| Kind badge: new / second-hand / refurbished / spare part | Blue, amber, grey | Icon + text per kind | fine |
| Official / verified partner | Purple name | Verified icon (with description); others say "Sold by …" | fine |
| Discount | Amber badge | "-20 %" text; old price struck through | fine |
| Condition filter: new vs second-hand | Purple vs amber | Text; recycling icon on second-hand | fine |
| Filter sheet option selected (market home) | Solid fill vs outlined | Filled vs empty pill | fine |
| Active filter chips under the search | Purple / amber | Text + close icon | fine |
| Filters button with active filters | Purple tint | Count badge | fine |
| Search filter sheet chips (category, brand, condition) | Purple fill | Tick on the selected chip | #229 |
| Parts catalogue filter chips | Tint | Tick on the selected chip | #229 |
| Product photo thumbnail selected | Tint | 2 dp outline | #229 |
| Rating stars (product detail, reviews list) | Amber vs grey, same star | Empty stars outlined | #229 |
| Rating stars in the review editor | Amber vs grey | Filled vs outlined star | fine |
| Rating in result cards | Amber star | Number "4.5 (12)" | fine |
| Part compatibility (fits / does not fit / unknown) | Green, red, grey | Icon per state + text | #223 |
| Verified purchase | Purple icon | Icon with description | fine |
| Forum upvote | Purple | Filled vs outlined thumb, bold count | fine |
| Forum author badge | Tint | Text | fine |

## Cart and checkout

| State | Colour | Non-colour cue | Status |
|---|---|---|---|
| Line no longer available | Red "Not available" | Text + error icon | #229 (icon added; text was there) |
| Why it is unavailable / price changed / offer accepted | Red or grey note | Text; banner above unavailable lines | fine |
| Partner shipment vs community seller | Purple vs grey | Different icon + heading text | fine |
| New / used badge on the line photo | Purple vs grey text | Text | fine |
| Line not selected | Dimmed | Checkbox | fine |
| Quantity stepper at its limit | Faded icon | Disabled control (TalkBack says it) | out of scope: disabled controls (WCAG 1.4.1 does not cover inactive UI) |
| Delivery / payment option chosen | Purple | Radio button | fine |
| Free delivery | Purple | Text "Free" | fine |
| Payment result (paid / failed / processing) | Purple circle vs grey | Icon (check, error, hourglass) + headline | fine |
| Payment progress steps | Purple vs grey | Tick / dot inside, bold current label | fine |
| Payout holder / IBAN error | Red field | Error text + error icon | #229 (icon added) |
| Payout method verified | Purple | Verified icon + "Verified" | fine |

## Sell and listings

| State | Colour | Non-colour cue | Status |
|---|---|---|---|
| Sell form: description too short | Red field and counter; same text as the hint | Error icon in front of the message | #229 |
| Sell form: title, price, photos, handover, parcel size errors | Red | Error text + error icon | #229 (icon added) |
| Sell form: scan / manual mode button | White vs transparent | 2 dp outline on the chosen mode, bold label | #229 |
| Sell form: popular brand suggestion chosen | Pale purple | Tick in front of the brand | #229 |
| Condition card chosen | Purple border | Radio button, 2 dp border | fine |
| Condition badges (factory box, recommended, harvesting) | Blue, purple, amber | Text | fine |
| Pickup / shipping cards | Purple border | Checkbox | fine |
| Step progress bar | Purple segments | "Step 2 of 4 · …" text | fine |
| Published button | Pale blue | Text changes | fine |
| Listing status Active / Sold (My listings, profile) | Purple vs grey | Text + icon per status (tag / tick) | #229 (icon added; text was there) |
| My listings filter chips (all / active / sold) | Tint | Tick on the selected chip | #229 |
| Edit listing: title / description / price invalid | Red field; text stays the hint | Error icon + TalkBack error | #229 |
| Edit listing condition chips | Tint | Tick on the selected chip | #229 |
| Profile listing counts (active highlighted) | Purple tint | Text ("3 active"); the tint is emphasis only | fine |
| Reserved listing | — | The app has no reserved state (`ListingStatus` is ACTIVE / SOLD) | out of scope: needs backend |

## Orders and shipping

| State | Colour | Non-colour cue | Status |
|---|---|---|---|
| Order status pill (paid / processing / failed / cancelled / unknown) | Blue, amber, red, red, grey | Text + icon per status | #229 (icon added; failed and cancelled share the red) |
| Purchase filter chips | Solid fill vs pale | Filled vs empty, shadow, count | fine |
| Tracking timeline step reached / pending | Purple vs grey dot | Filled dot vs empty ring, date on reached steps, TalkBack "Done / Pending" (#226) | #229 |
| Parcel size chosen | Tint | Radio button | fine |
| Parcel size required | Red | Error text + error icon | #229 (icon added) |
| Handover code wrong (sales) | Red field | Error text + error icon | #229 (icon added) |
| Simulated (test) order | Amber | Flask icon + text | fine |

## Chat

| State | Colour | Non-colour cue | Status |
|---|---|---|---|
| Who wrote a message (user / assistant / seller) | Purple vs grey bubble | Side of the screen; TalkBack "You said / HoDoWo said" (#226) | fine |
| Links in a message | Purple | Underline | fine |
| AI feedback Yes / No | Purple vs red | Thumb up / down icon + text | fine |
| AI feedback chosen | Pale tint, coloured border | 2 dp outline on the chosen pill | #229 |
| Analysis status "Error…" | Red | Text | fine |
| Listening (microphone) | Red button | "Listening…" text, button grows | fine |
| Send button unavailable | Faded | Disabled control | out of scope: disabled control |
| Unread conversation | Darker preview | Count badge | fine |
| Open chat in the history | Tint, faint border | 2 dp solid outline | #229 |
| Which item to ask about (new chat) | Tint, border | Radio button | fine |
| Error banners | Error container | Text + close button | fine |

## Guides and AR

| State | Colour | Non-colour cue | Status |
|---|---|---|---|
| Chosen step pin on the guide image | Slightly stronger purple | Bigger pin + thicker white ring (4 dp vs 2 dp) | #229 (ring added; size was there) |
| Line from the chosen pin to its control | Slightly stronger purple | Thicker line | #229 |
| Pin whose control is not on the photo | Lighter purple | No line to a control; sits in the row at the bottom | fine |
| Chosen step in the list (full-screen guide, guide card in chat) | Pale purple row | 2 dp outline | #229 |
| Guide bookmarked | Purple | Filled vs outlined bookmark | fine |
| Panel overlay boxes by control kind | Blue, orange, purple, green, grey | Outline pattern per kind | #223 |
| Panel overlay box selected | Stronger fill | Thicker outline | fine |
| Panel control chosen in the chip row | Tint | Tick on the selected chip | #229 |
| Kind of the chosen control (under the photo) | Kind colour | Text ("Dial") | fine |
| AR label chosen | Same purple | Expands into a pill with the name, taller stem | fine |
| AR list number badge chosen | Solid vs pale | Filled vs pale circle | fine |
| AR control not in view | Grey number | Text "Not in view" | fine |

## Profile and other

| State | Colour | Non-colour cue | Status |
|---|---|---|---|
| Bottom navigation tab | Purple | Indicator pill, bold label | fine |
| Home Recent / Popular switch | Solid fill | Filled vs empty pill | fine |
| Home appliance chip (alternating colours) | Purple / blue | None needed: decorative | fine |
| New notification | Pale purple row, bold title | Outlined "New" label next to the title (also read by TalkBack) | #229 |
| Log in / Register switch | Solid fill | Filled vs empty pill | fine |
| Log in / register field errors | Red field | Error text + error icon | #229 (icon added) |
| Text size option | Tint | Tick on the selected chip | #229 |
| Off-peak energy level | Green, amber, red | Text ("Cheap", "Peak") | fine |
| Off-peak hourly bars | Green, amber, red | Bar height follows the price / band | fine |
| Off-peak tip dot | Green | None needed: decorative bullet before the text | fine |
| Profile appliance card badge | Purple vs blue | Text ("Active session" / "3 manuals") | fine |
| Appliance saved / not saved | — | Text | fine |
| Settings options (theme, colour vision, language) | — | Radio buttons | fine |
| Old filters screen (`ProductSearchAndFiltersScreen`, `MarketplaceScreen`) | Various | — | out of scope: not reachable (`MarketplaceScreen` is never called) |

## Totals

| Status | Count |
|---|---|
| Already fine | 58 |
| Fixed in #223 | 2 |
| Fixed in #229 | 27 |
| Out of scope | 4 |

## Web and generated guide images

**Guide images.** The app does not draw guide images itself. The annotated image of a guide
comes from the backend (`image` in the chat stream, stored as `image_url`), with the step
numbers already drawn in it; the app only overlays its own pins (`StepPinLayout`,
`PinLines` and the pins in `GuideViewer` / `ManualGuideCard`) when the steps have pin
coordinates. Bitmap code in the app (`BitmapPanelCropper`, `ImageCompressor`) only crops
and compresses photos. So in this repository the pins follow #229 (bigger pin, thicker
ring and line on the chosen step; no hue difference needed), and the image generator in
the backend must mirror it:

- Step numbers drawn as a number inside a shape (circle with a white ring), never a
  coloured dot alone.
- When the image marks a "current" or "warning" step, use a thicker ring, a different shape
  (e.g. a triangle for a warning) or a label, not only another colour.
- Arrows / lines may share one colour; they must be told apart by the number at their end.
- If colour keys are used (e.g. red = remove, green = install), write the word next to the
  mark or use an icon.

**Web (HoDoWo/Web).** A separate repository, not reachable from here. It must mirror the
same cues for the same states:

- Selected chips and filters: a tick or a thicker outline, not only a tint.
- Form errors: error text and an error icon, plus `aria-invalid` / `aria-describedby`.
- Status pills (order status, listing Active / Sold): an icon per status next to the text.
- Rating stars: outlined empty stars.
- Sponsored / "Ad": text label, always.
- Compatibility badge: check / cross / question icon per state (#223).
- Tracking steps: filled vs empty markers, dates on reached steps.
- Guide pins: the chosen pin bigger with a thicker ring.
- New notifications: a written "New".

## Checking

`ColourOnlyCuesTest` (JVM) keeps one distinct icon per order and listing status, the
outlined empty star, the tick on selected chips, the error icon, the thicker selection
outline and pin ring, checks that each of these cues is the same in every
`ColourVisionMode`, and records that some of these colour pairs collapse in at least one
mode (so the cues are not removed as unneeded). `ColourOnlyCuesComposeTest` (Robolectric)
checks that the error icon, the chip tick, the "New" label and the status name are on
screen.

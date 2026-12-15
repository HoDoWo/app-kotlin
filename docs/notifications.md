# Notifications

The app has two places for notifications, with the same content from `GET /api/notifications`
(Backend `docs/notifications.md`):

- **The bell** in the app, checked every 15 seconds while the app is open.
- **The phone's notification bar**, checked **every hour** by WorkManager
  (`notifications/PhoneNotificationsWorker.kt`), also when the app is closed, and once at start.

## What arrives

| Kind | Example | Channel |
|---|---|---|
| `tip` | "Washing machine · tip: wash at 30 °C…" — about an appliance registered in the Profile | Tips and energy |
| `energy` | "Wait for the cheap hours: expensive until 14:00. Start the washing machine and dishwasher at 23:00 (0.091 €/kWh)" | Tips and energy |
| `sale`, `money_available`, `parcel_ready` | sold, money available in Payouts, parcel ready at the pickup point | Sales and orders |
| `message`, `offer`… | new messages and offers | Messages and offers |
| `sponsored`, `price_drop`, `price_change` | a sponsored product for your appliance or your last search; cart prices | Sponsored and prices |

- **Targeted**: the backend reads the appliances of the Profile; the tip and the energy advice are
  about them. The sponsored product matches one of them (category and brand, or model), else one of
  the last 5 market searches (kept on the phone, `data/RecentSearches.kt`), else the product of the day.
- **Updated with the hour**: the energy advice keeps the same Android notification all day; every hour
  its text changes without ringing (`setOnlyAlertOnce`, silent). The tip changes once a day.
- **Once only**: the other notifications ring once; the ids already shown are kept on the phone.
- **Texts** in the app language (`Accept-Language`), channel names in en, it, es, ca.
- **Sponsored in the bell**: shown in its own section under the other notifications, after a line and
  the "SPONSORED" label, as a card with a big photo, the partner, the price (and the old price when it
  is discounted) and a "View and buy" button. Tapping the card opens the product page, where it can be
  bought (`ui/NotificationsSheet.kt`).
- **Tapping** a notification opens the app on the bell's list, where each item opens its screen
  (conversation, cart, product, My listings, Orders or Payouts). The tip and the energy advice only
  inform: tapping them in the list does nothing and the list stays open (`AppNotification.opensScreen`).

## Permission and settings

- Android 13+ asks once for the notification permission when the app starts. Without it nothing is
  posted (the bell still works).
- Each channel can be turned off in the system settings (App info › Notifications).
- Signed out, offline or without a backend the worker does nothing; it never signs in anonymously.

## Code

- `data/NotificationsService.kt`: `phoneNotifications(country, searches)`.
- `notifications/PhoneNotificationPlan.kt`: which notices to post, channel and Android id (unit tested).
- `notifications/PhoneNotifier.kt`: channels and posting (Android framework, excluded from coverage).
- `notifications/PhoneNotificationsWorker.kt`: the hourly job and its schedule (excluded from coverage).

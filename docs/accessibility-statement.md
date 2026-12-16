# HoDoWo accessibility statement (#225)

HoDoWo should help everyone repair and look after their appliances, whatever their sight,
hearing, movement or way of reading. This statement covers the HoDoWo Android app.

The same text is in the app, translated into Spanish, Catalan and Italian:
**Settings › Accessibility › Accessibility statement** (`AccessibilityStatementScreen`,
strings in `res/values*/strings_a11y_statement.xml`). Change both together.

## How accessible the app is

We aim to meet the [Web Content Accessibility Guidelines (WCAG) 2.2](https://www.w3.org/TR/WCAG22/)
at level AA, applied to a mobile app. The app **partially meets** them: most screens do, and the
gaps we know about are listed below.

## What you can do

- Make the text in the app smaller or bigger, up to twice the normal size, on top of your phone's
  text size.
- Use a light or dark theme, and High contrast for stronger text and outlines (#213,
  [high-contrast.md](high-contrast.md)).
- Use colour filters for protanopia, deuteranopia and tritanopia, grayscale or a soft colour tint,
  and try each one before applying it (#219–#225, [colour-vision.md](colour-vision.md)).
- Tell states apart without colour: errors, selections and statuses also have text, an icon or a
  shape (#229).
- Use TalkBack: buttons and images have labels, screens have headings, and errors and the AI's
  answers are announced (#226).
- Use a hardware keyboard or Switch Access, with a visible focus indicator. Controls are at least
  48 dp, the Android guideline, so they are easy to hit (#227).
- Ask the AI by voice or by typing.
- Use the app in English, Spanish, Catalan or Italian (#233–#235).

## Known limitations

- Colour filters do not change the AR camera view, which Android draws outside the app. The panel
  and buttons over it are filtered.
- The phone's status and navigation bars are not filtered.
- Photos and descriptions in Market listings are written by sellers and may not describe the item
  fully.
- A full contrast check of every screen with every colour filter is still in progress (#228).

## About colour filters

These filters change how HoDoWo looks, so that colours are easier to tell apart. They do not
diagnose, treat or correct colour blindness, and they only work inside this app. For the whole
phone, use Colour correction in Android's accessibility settings.

## Report a barrier

If something in the app is hard or impossible for you to use, tell us at
**accessibility@hodowo.app**. Say which screen it was and what you were trying to do and, if you
can, your phone model and the accessibility settings you use.

## Review

| Prepared | Last reviewed | Reviewed by |
|---|---|---|
| 16 December 2026 | 16 December 2026 | _pending: name of the team member who reviews the PR_ |

It is reviewed again whenever the app's accessibility features change. When it is, update the
date here and in `a11y_statement_review_body` in the four languages.

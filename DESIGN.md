---
name: "Ostracon Design System"
description: "Calm, tactile editorial design system for a vertical personal notes app with adaptive card rhythm and soft linen surfaces."
sourceProject: "Vertical Dynamic Notes App (projects/11166486325719263315)"
sourceUrl: "https://stitch.google.com/projects/11166486325719263315"
---

## Overview

Ostracon is a calm, tactile personal notebook designed for thinkers and makers who capture everything from fleeting morning thoughts to structured project specs. The visual language pairs warm linen paper surfaces with deep ink cobalt accents and warm ochre highlights, evoking the quiet clarity of an open clothbound notebook.

The style blends **Minimalism** with **Tactile** tonal layering: zero-border cards rest on distinct surface-container tiers, separated by generous breathing room and subtle elevation shifts rather than heavy outlines.

## Colors

The palette is inspired by natural unbleached literary book paper — soft off-white with muted light brown accents in light mode and subtler warm stone-taupe accents on deep charcoal ink in dark mode (no yellow, no brass). **Book Paper Base** (`#F6F4EE` light) and **Dark Ink Base** (`#161514` dark) anchor the canvas, paired with elevated paper cards (`#FAF9F4` light / `#21201E` dark), printer-ink / paper text (`#23201D` light / `#EFECE6` dark), and subtle muted brown/taupe accents (`#A28670` light / `#B5A597` dark) for primary actions, pins, checkboxes, and editorial details.

- **Primary & Secondary:** Muted Light Brown (`#A28670` light) / Subtle Stone-Taupe (`#B5A597` dark) for active toggles, primary `New note` pill, pinned indicators, checkboxes, and gentle highlights.
- **Surfaces:** Soft unbleached paper tonal steps in light mode (`surface-container-lowest` `#FAF9F4` paper cards, `surface` `#F6F4EE` book paper base, `surface-container-low` `#EFECE4`, `surface-container` `#E8E4DB`) and subtle warm charcoal ink steps in dark mode (`surface` `#161514`, `surface-container` `#21201E` dark paper cards, `surface-container-high` `#2A2826` floating docks) with `#EFECE6` storybook paper text.

```yaml
colors:
  accent: "#A28670"
  light:
    primary: "#A28670"
    on-primary: "#FAF9F4"
    primary-container: "#8B715C"
    on-primary-container: "#FAF9F4"
    secondary: "#A28670"
    on-secondary: "#FAF9F4"
    secondary-container: "#E5D7C8"
    on-secondary-container: "#4D3C2E"
    tertiary: "#7D6351"
    on-tertiary: "#FAF9F4"
    tertiary-container: "#9C806B"
    on-tertiary-container: "#FAF9F4"
    error: "#A64B42"
    on-error: "#FAF9F4"
    error-container: "#F2DDD9"
    on-error-container: "#732922"
    background: "#F6F4EE"
    on-background: "#23201D"
    surface: "#F6F4EE"
    surface-dim: "#E1DDD3"
    surface-bright: "#F6F4EE"
    surface-container-lowest: "#FAF9F4"
    surface-container-low: "#EFECE4"
    surface-container: "#E8E4DB"
    surface-container-high: "#DFDAD0"
    surface-container-highest: "#D5CFC4"
    on-surface: "#23201D"
    surface-variant: "#E9E5DC"
    on-surface-variant: "#665E56"
    outline: "#8D847B"
    outline-variant: "#D6D0C6"
    inverse-surface: "#23201D"
    inverse-on-surface: "#F6F4EE"
    inverse-primary: "#CBB4A0"
    shadow: "#000000"
    scrim: "#000000"
  dark:
    primary: "#B5A597"
    on-primary: "#161514"
    primary-container: "#453E38"
    on-primary-container: "#EFECE6"
    secondary: "#B5A597"
    on-secondary: "#161514"
    secondary-container: "#3D3732"
    on-secondary-container: "#EFECE6"
    tertiary: "#BEB0A3"
    on-tertiary: "#231F1C"
    tertiary-container: "#433B35"
    on-tertiary-container: "#EFECE6"
    error: "#D9968E"
    on-error: "#3D1612"
    error-container: "#5E2A24"
    on-error-container: "#F7DDD9"
    background: "#161514"
    on-background: "#EFECE6"
    surface: "#161514"
    surface-dim: "#131211"
    surface-bright: "#3B3935"
    surface-container-lowest: "#11100F"
    surface-container-low: "#1C1B19"
    surface-container: "#21201E"
    surface-container-high: "#2A2826"
    surface-container-highest: "#33312E"
    on-surface: "#EFECE6"
    surface-variant: "#312E2B"
    on-surface-variant: "#ABA69F"
    outline: "#807B75"
    outline-variant: "#3C3936"
    inverse-surface: "#EFECE6"
    inverse-on-surface: "#1C1B19"
    inverse-primary: "#78685B"
    shadow: "#000000"
    scrim: "#000000"
```

## Typography

Ostracon pairs **Newsreader** for editorial display and note titles with **Lato** for clean, legible body copy and UI controls, and **Spline Sans Mono** for timestamps, word counts, and reference metadata.

```yaml
typography:
  display-lg:
    fontFamily: "Newsreader"
    fontSize: 40px
    fontWeight: 600
    lineHeight: 46px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Newsreader"
    fontSize: 30px
    fontWeight: 600
    lineHeight: 36px
    letterSpacing: -0.4px
  headline-lg:
    fontFamily: "Newsreader"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 34px
    letterSpacing: -0.3px
  headline-md:
    fontFamily: "Newsreader"
    fontSize: 22px
    fontWeight: 500
    lineHeight: 28px
    letterSpacing: -0.2px
  title-lg:
    fontFamily: "Newsreader"
    fontSize: 19px
    fontWeight: 600
    lineHeight: 25px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Lato"
    fontSize: 16px
    fontWeight: 700
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Lato"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Lato"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 21px
    letterSpacing: 0.1px
  body-sm:
    fontFamily: "Lato"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 19px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Lato"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0.2px
  label-md:
    fontFamily: "Lato"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 16px
    letterSpacing: 0.3px
  label-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 15px
    letterSpacing: 0.2px
```

> **Note on prototype config:** The Stitch project's `tailwind.config.js` mapped `font-label` to `Lato` even though `Spline Sans Mono` is loaded and specified here for `label-sm`. In this implementation, `Spline Sans Mono` with `tabular-nums` is applied to metadata (`label-sm` timestamps, word counts, note count, and reference link labels), while UI action labels use `Lato`.

## Layout & Spacing

The layout uses a **Fluid Grid** tailored for vertical mobile screens (`390px` base width; `430px` max-width centered app shell on the `Notes` screen) with `16px` outer page margins and `12px` gutters between note cards. In **Adaptive** (`Fit text`) mode, cards flow in a two-column masonry-style vertical rhythm (`column-count: 2; column-gap: 12px`) where each card's height naturally fits the length of its text. In **List** mode, cards stack in a single full-width column (body clamped to 2 lines). In **Grid** mode, cards align in uniform-height 2-column rows (`min-height: 168px`, body clamped to 3 lines, up to 2 checklist items).

A 4px base spacing scale keeps internal card padding (`16px`), chip gaps (`8px`), and floating dock clearances (`112px` bottom padding on the shell) consistent.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 16px
```

### Screen Layout Rules (`Notes`)

- **App shell:** Full viewport height, centered `max-width: 430px` column on `surface`, `padding-bottom: 112px` to clear the floating bottom dock.
- **Sticky header:** `position: sticky; top: 0` with a downward vertical gradient fade from `surface` (`26%` solid, `70%` at `64%`, transparent at `100%`). Left: `Ostracon` display title + live note count. Right: two `40px` circular icon buttons (`surface-container`) for cycling view modes and toggling the bubble menu.
- **Bubble menu:** Anchored top-right under the header (`256px` wide, `16px` radius, `dock-shadow`, hairline `outline-variant/25` border) containing **Sort by** (Date created, Date modified, Name with asc/desc toggles) and **Theme** (Light, Dark) accordions.
- **Feed sections:** `Pinned` section sits above regular notes whenever at least one pinned note matches the current filter, headed by a `14px` Warm Ochre pin icon and `Pinned` label.
- **Floating bottom dock:** `position: fixed; bottom: 20px` above an `80px` upward gradient fade. Contains a flexible `48px` pill search input (`surface-container-lowest`, dark `surface-container-high`) and a `48px` pill `New note` primary button (`primary` / `on-primary`).
- **Contextual selection mode:** Triggered by pressing and holding a note card (`450ms`). Replaces the header with a select-all pill (icon + count) and a `Cancel` pill, highlights selected cards with a `2px` `primary` ring and pop animation, and swaps the bottom dock for a 3-column pill toolbar (`Delete`, `Pin`/`Unpin`, `Save as`).
- **Note editor overlay:** Full-screen slide-up dialog (`max-width: 430px`, `surface-enter` / `surface-exit` transitions). Top bar (`surface-container-low`) holds `Back` and `Pin` circular buttons. Scrollable body (`32px` horizontal padding) contains metadata, `headline-lg` title input, `body-lg` rich-text editor, structured checklist section (active items with drag handle + collapsible checked items), and reference link box. Bottom docked formatting toolbar (`surface-container-low`, `outline-variant/40` top hairline) includes undo/redo, inline checklist, font size picker (`2–24`), ink color cycle, highlight toggle, bold/italic/underline, ordered/bulleted lists, alignment cycle, and indent/outdent.

## Elevation & Depth

Ostracon uses **Tonal layers** with whisper-subtle hairline separation on note cards. Cards sit on `surface-container-lowest` (`#FAF9F4`; dark: `surface-container` `#21201E`) against the `surface` (`#F6F4EE`; dark: `#161514`) canvas, with subtle ambient shadows to give each note a gentle paper-on-paper lift. The floating bottom dock, bubble menu, and toast use a soft diffused shadow to anchor controls above the scrolling feed.

- **Card shadow (light):** `0 2px 10px rgba(35, 32, 29, 0.045)`
- **Card shadow (dark):** `0 2px 12px rgba(0, 0, 0, 0.34)`
- **Dock shadow (light):** `0 8px 24px rgba(35, 32, 29, 0.12)`
- **Dock shadow (dark):** `0 8px 24px rgba(0, 0, 0, 0.52)`

## Shapes

Pill-accented tactile notes: note cards use generous `20px` (`xl`) rounded corners, filter chips, icon buttons, search bar, and dock pills use `9999px` (`full`), the bubble menu uses `16px` (`lg`), and inner elements (like checklist items, toolbar buttons, or link previews inside a card) step down to `12px` (`md`) or `8px` (`DEFAULT`).

```yaml
rounded:
  sm: 6px
  DEFAULT: 8px
  md: 12px
  lg: 16px
  xl: 20px
  full: 9999px
```

## Motion & Micro-interaction

Motion is calm and responsive. View-mode switches and button/menu state changes settle in `150ms` with `ease-out`. The full-screen Note Editor overlay slides up smoothly over `260ms` with an ease-out deceleration curve, and dismisses cleanly in `180ms`. Long-press selection gently compresses a card (`scale(0.965)`) and confirms selection with a subtle pop (`scale(1.015)` → `1`). Nothing loops.

```yaml
motion:
  state-change:
    duration: 150ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 260ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 180ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Quiet, literate, and direct. No productivity-bro hype or exclamation marks.
- **Capitalisation:** Sentence case for headings, buttons, filter chips, and note titles; uppercase is avoided except for tiny mono labels if needed.
- **Terminology:** Use "Ostracon", "Notes", "Pin", "Fit text", "List", "Grid", "New note". Avoid "Docs", "Blocks", or "Boards".
- **Numbers & dates:** Monospace `tabular-nums` for relative timestamps (`14m ago`, `Yesterday`, `Dec 16`) and word counts (`17w` on feed cards, `17 words` inside the editor).

## Components

Design-system tokens and components from Stitch (`button`, `card`, `chip`, `typography`) are implemented as CSS custom properties and semantic classes in [styles.css](./styles.css) with HTML/JS modules in [index.html](./index.html) and `src/`:

- **Button:** Primary pill (`New note`), circular icon buttons (view toggle, menu, back, pin), toolbar icon buttons, and selection bar actions.
- **Card:** Interactive borderless note cards (`card-interactive-2`) adapting across `Fit text`, `List`, and `Grid` layouts, with optional checklist rows, link pills, pinned indicator, and selection ring.
- **Chip:** Rounded reference link chips inside cards (`12px` radius) and pill selection/status indicators (`9999px` radius).
- **Typography:** Display (`Ostracon`), headline (editor title), title (card headings), body (feed excerpts and editor prose), and mono label tokens (`label-sm` metadata).

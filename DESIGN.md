---
name: pronotes-design
description: Use when building or restyling an app in the ProNotes visual style. Provides Natural, Studio Prism Light and Studio Prism Dark palettes, typography, component recipes, motion and acceptance checks for Compose, web and other UI frameworks.
---

# ProNotes design guide

Use this file as the complete visual brief. It works without access to the ProNotes repository. Attach it to a coding assistant or copy it into a new project. For tools that accept Markdown skills, place a copy at `pronotes-design/SKILL.md` in the tool's skills directory.

## Starter prompt

> Build [app] for [audience] using DESIGN.md. The main task is [task]. Start with [screens]. Use Natural by default and include Studio Prism Light and Dark. Implement the actual interactions, responsive layouts and accessible states. Preserve the app's own name, icon, content and workflows. Run the available checks and report what you verified.

## Instructions for the implementing AI

1. Identify the main decision or action on each screen. Put it within reach. Use the target project's existing framework and navigation conventions.
2. Define semantic colors, typography, spacing, shapes and motion in one shared theme. Build reusable controls before styling individual screens. Apply the theme to overlays, tooltips, dialogs and system bars too.
3. Give the home screen one expressive serif heading, a warm focal action and a quiet region for real content. Let secondary colors distinguish groups. Keep detail screens calmer.
4. Carry the visual language into the new domain. A finance app might pair a yellow **Add expense** action with mint income and peach spending summaries. A habit app might use a yellow **Check in** action with sky for morning routines and lilac for evening. Do not import notebook features, pets, quotes or branding unless requested.
5. Implement loading, empty, populated, error, selection, disabled and keyboard-focus states. Verify the result against the checklist at the end.

The palettes, font pairings, edge washes and shape ranges below come from ProNotes. Layout measurements, state recipes and motion timings are portable defaults for new projects. Keep existing user preferences when adapting an app.

## Choose a theme

Natural is the signature sunny daytime treatment. Studio Prism Light and Dark are a coordinated alternative. For system mode, follow the OS light/dark setting with the Prism pair. Keep an explicit Natural selection stable across OS changes. Let people switch modes without losing the current screen, scroll position or draft.

### Core colors

All six-digit values are opaque sRGB. Resolve the role at draw time, including inside menus and custom canvases.

| Role | Natural | Prism Light | Prism Dark |
| --- | --- | --- | --- |
| Screen canvas | #FFF5CC | #F7F6FB | #0B0C14 |
| Card / dialog | #FFFBE9 | #FFFFFF | #141624 |
| Grouped controls | #FFEFB5 | #F0EEF8 | #1C1F32 |
| Elevated container | #E7F2E8 | #FAF9FE | #23273E |
| Main text and icons | #153D34 | #151624 | #F5F5FC |
| Secondary text | #41584E | #5A5E75 | #A7AEC8 |
| Decorative divider | #CADBCD | #DCD8EC | #303654 |
| Primary accent | #11634F | #2B6EF2 | #70A4FF |
| Warm accent | #FFD54C | #D97706 | #FCD34D |
| Sky | #1D5880 | #0284C7 | #56D4F5 |
| Violet | #62448D | #6B5CFF | #A799FF |
| Rose | #944258 | #E11D48 | #FB7185 |
| Green | #09634E | #059669 | #34D399 |

### Natural color placement

Use cream for the largest area. Make sunshine yellow the most noticeable interactive color. Reserve deep green for readable typography, focus and confirmation. A single pink edge wash and occasional blush category are enough. Leave space between intense colors.

| Use | Fill | Foreground |
| --- | --- | --- |
| Main action or floating plus | #FFD54C | #153D34 |
| Selected tab or tool | #FFDF72 | #153D34 |
| Confirm action | #11634F | #FFFFFF |
| Warm filter | #FFE89C | #503500 |
| Rose notice | #FFDAD9 | #622336 |
| Quiet panel | #E3F1E4 | #41584E |
| Snackbar | #153D34 | #FFFBF0 |

Use these category pairs for settings tiles, shortcuts or grouped summaries. Assign a stable category ID so sorting or filtering never changes a category's color. Use dark main text for descriptions and the accent for icons or short headings.

| Category color | Paper | Accent |
| --- | --- | --- |
| Sun | #FFE58B | #09634E |
| Peach | #FFDACA | #983D30 |
| Honey | #FFEEAF | #6A4100 |
| Lilac | #E7DCFF | #62448D |
| Sky | #CEE9FF | #1D5880 |
| Blush | #FFD9EB | #933D62 |
| Mint | #BFF1D9 | #09634E |
| Apricot | #FFD7A0 | #983D30 |
| Lemon | #F6EDAB | #6A4100 |
| Periwinkle | #DBDFFF | #62448D |

For dense lists, mix 8% of the accent into the surface and use a stronger icon. In Prism, use neutral cards and map each category to its corresponding theme accent. Use a label or icon alongside every color-coded status.

### Background and gradients

Paint one static canvas behind the screen. For Natural, draw radial washes in this order. Coordinates are fractions of the viewport, radius is a fraction of the shorter edge. Opacity is the center alpha. At 48% radius use 42% of that alpha, then fade to transparent at the edge.

| Center x, y | Radius | Color | Opacity |
| --- | --- | --- | --- |
| 0, 0 | 58% | #FFCC26 | 56% |
| 1, 0 | 44% | #FF91B2 | 27% |
| 0, 1 | 39% | #9FE1BF | 33% |
| 1, 1 | 36% | #ACABFF | 31% |
| 1, 0.52 | 38% | #75B9FF | 22% |

For a collection screen, replace the final wash with #4597FF at 60% opacity and 66% radius. Keep reading surfaces opaque and clean. Put optional wallpaper behind content and preserve its opacity across tabs. Use solid panels behind text over unpredictable photos. Disable washes and blur when reduced effects is enabled.

The optional Natural heading gradient runs from #12604F through #425187 to #933D54. Apply it to one large heading. A greeting can use yellow and orange on its sun icon or underline. Keep small text solid. Use main ink whenever any gradient stop loses contrast.

## Type

| Role | Natural | Studio Prism |
| --- | --- | --- |
| Display and screen headings | Lora | Fraunces |
| Section titles | Nunito Bold | Lora Bold |
| Interface, body and actions | Nunito | Plus Jakarta Sans |
| Counters, dates and short technical labels | JetBrains Mono | JetBrains Mono |

Use Caveat only for optional handwritten decoration. Bundle licensed font files locally when possible. This guide includes font names only. Fall back to Georgia or a platform serif, system sans and platform monospace. Use a script-compatible family where the chosen face lacks glyphs. Respect system text scaling.

| Role | Natural size / line | Prism size / line | Weight |
| --- | --- | --- | --- |
| Display | 38 / 46 | 37 / 44 | 700–800 |
| Screen title | 33 / 41 | 32 / 39 | 700–800 |
| Heading | 27 / 34 | 26 / 33 | 700 |
| Small heading | 23 / 29 | 22 / 29 | 600–700 |
| Section title | 21.5 / 28 | 20.5 / 27 | 700 |
| Item title | 16.5 / 22 | 16 / 22 | 700 |
| Body | 16 / 24 | 15.5 / 23 | 400 |
| Supporting text | 14 / 20 | 14 / 20 | 400 |
| Button | 13.5 / 18 | 13.5 / 18 | 600–700 |
| Short metadata | 11.5 / 16 | 11.5 / 16 | 600 |

Use sp on Android and scalable rem equivalents on web. Choose the nearest available real font weight. Tighten large headings by about 0.4 sp and use tabular figures for changing numbers. Keep instructions at body size.

## Layout and components

Use dp for Android layout. On web start with equivalent CSS pixels at default zoom. Use a 4-unit grid with 8 between related controls, 12 between tiles, 16 inside cards, 20 at compact screen edges and 24–32 between sections. Align headings, cards and lists on one leading edge.

- **Compact, under 600 dp** — One main column, fixed top navigation and a bottom dock for 3–5 main destinations. Use two tiles only if each can fit at least 152 dp. Collapse to one when labels wrap excessively.
- **Medium, 600–839 dp** — Use 24 dp margins and two or three columns. Move navigation to a rail if it frees useful space.
- **Expanded, 840 dp and up** — Use 32 dp margins. Pair a 300–360 dp list with a flexible detail pane where useful. Limit text to about 70 characters per line. Respect cutouts, keyboard and system bars.
- **Shapes** — Start at 20 dp card radius. Allow 8–32 dp preference values. Derive smaller controls from the same setting, typically 4 dp less in Natural. Clamp rendered card corners to 8–34 dp. Use circles for round icon actions and swatches.
- **Cards** — Use either a soft 3 dp shadow or a subtle border for grouping. Give floating menus stronger separation. Keep ordinary rows flat. Avoid a second panel behind every label.
- **Primary action** — Use a 48–52 dp high rounded button, 20 dp horizontal padding, a short verb and an optional 20 dp icon. For a floating action, use a 56 dp sunshine circle with a 26 dp dark plus. Keep it clear of the dock and last scroll item.
- **Icons** — Use one rounded outline family, ideally Material Symbols Rounded. Use 22–24 dp glyphs and at least 48 dp hit targets. Show selection with a filled glyph or check plus a tinted surface. Give icon-only buttons accessible names.
- **Menus and toolbars** — Use one continuous frosted panel. Begin with white at 94% opacity in light modes or #141624 at 96% in dark. Add a 1 dp edge, 16–20 dp corners, 8 dp padding and 48 dp rows. Use an opaque surface when blur is costly or contrast fails. Never blur the text or icons.
- **Color tools** — Preview the actual selected color. Compare the swatch against both light and dark outlines. Choose the higher-contrast outline and add an outer focus ring against the toolbar. Use a check or changed shape for the active tool.
- **Fields and sliders** — Put a persistent label above the input. Use an outline for focus, helper text for errors and a clear action where useful. Use a 6 dp slider track, a 20 dp thumb and a readable value. Give precision controls increment and decrement actions.
- **Settings** — Use a consistent leading icon, title, optional supporting line and one trailing control. Choose category colors from the stable table. Show switches for immediate changes and chevrons for navigation.
- **Long content** — Keep decorative color outside the reading or editing surface. Highlight only the active text span. Maintain selection and scroll position across theme changes. Support keyboard, touch and stylus where relevant.

## Motion and feedback

| Interaction | Default | Behavior |
| --- | --- | --- |
| Press | 90 ms | Scale to 0.97, restore in 140 ms |
| Open menu | 160 ms | Fade and scale 0.98 to 1 from anchor |
| Close menu | 120 ms | Fade out and return focus |
| Tab change | 180 ms | Crossfade at fixed scale |
| Settings card entry | 220 ms | Fade from 55% and rise 12 dp on first visibility |
| Selection | 150 ms | Move indicator and crossfade label color |

Use ease-out for entrances and ease-in for exits. Follow the pointer directly during drag. Preserve the same hit area while animating. Keep scroll stacking optional and off by default. If enabled, stack only near the lower edge during forward scrolling and release on reverse or at the end. Reduced motion removes translation, scale, stacking and decorative loops.

Use lazy lists with stable keys. Cache gradients and paths by size and theme. Avoid per-row blur, full-screen animation on every scroll frame and main-thread image decoding. Load the first useful content before distant thumbnails. In Compose, use MaterialTheme plus immutable extra tokens, drawWithCache and graphicsLayer. On web, use CSS variables, transform, opacity and prefers-reduced-motion.

## Acceptance checks

- Inspect a compact phone, a landscape tablet and a resizable window. Check all three themes, large text, long translated strings and an open keyboard.
- Measure contrast on the final composited surface. Aim for at least 4.5:1 for standard text and 3:1 for large text, essential graphics and control boundaries. Use a stronger outline than the decorative divider where needed.
- Verify focus order, screen-reader labels, escape or back dismissal and recovery after errors. Confirm a color-blind user can identify active and disabled controls.
- Scroll a long populated screen, open a menu, change theme and return. Check that content stays in place, actions remain reachable and animations do not replay continuously.
- Check the visual hierarchy in grayscale. The main task, selected state and headings should still be obvious. Remove decoration that competes with them.

## Source map for ProNotes maintainers

Under `app/src/main/java/com/pronotes/app/ui/`, consult `NaturalPalette.kt` for Natural colors, `StudioPrism.kt` for paired accents, `Theme.kt` and `RichTypography.kt` for type, `ProSurfaces.kt` for shape rules and `WorkspaceGlow.kt` for backgrounds. Update this guide when those foundations change.

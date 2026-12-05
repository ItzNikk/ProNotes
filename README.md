<div align="center">

# Pro Notes

**A handwriting, PDF annotation, and study workspace for Android tablets and phones.**

[![Website](https://img.shields.io/badge/WEBSITE-Pro%20Notes-4F46E5?style=flat-square&logo=googlechrome&logoColor=white)](https://itznikk.github.io/ProNotes/)
[![Latest release](https://img.shields.io/github/v/release/ItzNikk/ProNotes?label=LATEST%20RELEASE&style=flat-square&color=1A84FF)](https://github.com/ItzNikk/ProNotes/releases/latest)
[![Download APK](https://img.shields.io/badge/DOWNLOAD-APK-111827?style=flat-square&logo=android&logoColor=white)](https://github.com/ItzNikk/ProNotes/releases/latest/download/ProNotes.apk)
[![License](https://img.shields.io/badge/LICENSE-Apache%202.0-64748B?style=flat-square)](LICENSE)
![Android 8.0+](https://img.shields.io/badge/ANDROID-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)

[Official Website](https://itznikk.github.io/ProNotes/) · [Latest release](https://github.com/ItzNikk/ProNotes/releases/latest) · [Release history](https://github.com/ItzNikk/ProNotes/releases) · [Architecture](docs/ARCHITECTURE.md) · [Changelog](CHANGELOG.md)

</div>

---

## Overview

Pro Notes brings low-latency handwriting, audio-synced ink replay, document annotation, and structured study tools together in a native Kotlin and Jetpack Compose workspace designed for styluses and Android tablets.

> **Official Website:** Visit **[itznikk.github.io/ProNotes](https://itznikk.github.io/ProNotes/)** for an interactive studio preview, feature walkthrough, and direct APK downloads (source in [`docs/index.html`](docs/index.html)).

<div align="center">
  <img src="docs/screenshots/IMG_0562.jpeg" alt="Pro Notes document library with notebooks and folders" width="100%" />
  <p><sub><strong>Library.</strong> Organise notebooks, folders, tags, and imported documents in one workspace.</sub></p>
  <img src="docs/screenshots/IMG_0571.jpeg" alt="Pro Notes editor showing a ruled notebook page and docked toolbar" width="100%" />
  <p><sub><strong>Editor.</strong> Write naturally with pen tools, page templates, and a customisable toolbar.</sub></p>
</div>

## Installation

1. Visit the [Official Website](https://itznikk.github.io/ProNotes/) or download the latest APK directly from [Releases](https://github.com/ItzNikk/ProNotes/releases/latest).
2. Install the APK on your Android device (Android 8.0 or newer).
3. Use **Settings → About** for resumable in-app updates signed with the same key.

## Core Features

### Handwriting, Shapes, and Canvas
- **Low-latency ink:** Calibrated pressure- and tilt-aware strokes built on Jetpack Ink and `input-motionprediction` with low-pass EMA smoothing for S Pen, Wacom, and USI 2.0 styluses, plus a compatible Bezier path for Lenovo tablets.
- **Pens, crayon, highlighter & laser dot pointer:** Fountain, ball, brush, dashed pen, and procedural paper-grain **Crayon** presets; round-tip highlighter with adjustable opacity; and a **Laser tool** supporting both **Ink Trail** and **Dot Pointer** modes.
- **Expanded Hold-to-Shape & Heading Cloud Border:** Automatic hold-to-snap shape recognition for lines, arrows, rectangles, ellipses, polygons, **hearts**, **stars**, **clouds**, **speech bubbles**, and a decorative **Heading Cloud Border** frame — alongside 30+ preset shapes with fill and dashed outlines.
- **Stylus support & palm rejection:** Hover-aware palm rejection (large-contact filtering + Android `FLAG_CANCELED`), reliable side-button erase/selection, double-click undo, and the frosted **Quick Actions** radial arc (with 1-tap Auto-Text, Keyboard Mode, and Diagram shortcuts).
- **Gestures & Cross-page Lasso:** Circle-to-select, scribble-to-erase with theme-blended gradient particles (rejects numbers & cursive), **double-tap ink to convert to text**, and two-finger undo / three-finger redo. Freeform and rectangular **Lasso** supports cross-page drag-and-drop, 5-color quick recolor, resize, rotate, flip, layering, copy/paste, and image export.
- **Tables & Diagram Studio:** Insert editable **Tables** (`Blank Grid`, `Weekly Plan`, `Cornell Study`, `Comparison`, `Task Tracker`, `Budget Sheet`) and **Diagrams** (`Bar Chart`, `Line Graph`, `Pie/Donut`, `Flowchart`, `Venn Diagram`, `Timeline`) directly onto any page.

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <img src="docs/screenshots/IMG_0563.jpeg" alt="Stylus hover and button configuration" width="100%" />
        <sub><strong>Stylus setup</strong><br />Detect stylus hover and configure button shortcuts.</sub>
      </td>
      <td align="center" width="50%">
        <img src="docs/screenshots/IMG_0564.jpeg" alt="Circle-to-select loop gesture" width="100%" />
        <sub><strong>Selection (Lasso)</strong><br />Draw a closed loop around content to select it.</sub>
      </td>
    </tr>
    <tr>
      <td align="center" width="50%">
        <img src="docs/screenshots/IMG_0565.jpeg" alt="Scribble-to-erase gesture" width="100%" />
        <sub><strong>Scribble to erase</strong><br />Zig-zag across strokes to remove them.</sub>
      </td>
      <td align="center" width="50%">
        <img src="docs/screenshots/IMG_0566.jpeg" alt="Hold-to-snap shape gesture" width="100%" />
        <sub><strong>Hold to snap</strong><br />Pause at the end of a stroke to snap into clean shapes, hearts, stars, or heading clouds.</sub>
      </td>
    </tr>
  </table>
</div>

### Audio-Synced Ink Replay & Read Aloud
- **Voice-Reactive Recording & Ink Replay:** Record voice notes while writing on the canvas to automatically capture stroke timestamps. The floating recording bar animates organically only when speech is detected and stays still during silence. Save and tap **Replay** to play back audio while written strokes glow on the canvas in sync with your voice and future strokes softly dim.
- **Read Aloud for Handwriting, PDFs & Typed Notes:** On-device handwriting recognition with optional auto-spell cleanup lets Read Aloud speak handwritten ink, PDF pages, typed text, stickies, tables, diagrams, and voice transcripts in natural visual reading order with gliding real-time canvas highlights.

### Keyboard Mode, Sticky Notes, and Stickers
- **Direct-on-Page Keyboard Mode:** Distraction-free inline typing directly on the paper with zero box chrome or placeholders — tap anywhere on the page to place the blinking caret snapped to ruled, Seyès, Cornell, or grid lines, with hardware keyboard ergonomics (`Enter` checklist/list continuation, `Tab`/`Shift+Tab` indent, `Ctrl+B/I/U`, `Ctrl+Z/Y`, `Esc`).
- **Write Box & Auto-Text:** Write with a stylus or finger and convert strokes to editable typed text in place, or double-tap any handwritten line to convert it immediately.
- **Classic Sticky Notes & Presets:** Edit sticky notes directly on the canvas with Plain, Lined, Grid, or Dotted textures and 1-tap saved custom presets.
- **Vector Stickers & Background Erase:** 6 categories of crisp vector stickers (**Study**, **Planner**, **Arrows**, **Badges**, **Icons**, **Minimal**) plus offline CIE-perceptual subject cutout that removes backgrounds and enclosed pockets with edge de-fringing.
- **Granular Eraser Filters:** Target any combination of pen ink, highlighter, shapes, text and Write Boxes, stickies and tape, or images.

### Documents, Reader Mode, and Study Tools
- **Universal Office & Document Import:** Import PDF, PowerPoint (`.pptx`, `.ppt`, `.odp`), Word (`.docx`, `.doc`, `.odt`, `.rtf`), spreadsheets (`.xlsx`, `.xls`, `.ods`, `.csv`, `.tsv`), EPUB books, Markdown, HTML, plain text, and images.
- **Reader Mode & Full Page Mode:** Dedicated page-turn reading space with single-page and two-page tablet spread layouts, opaque live-blur menus, Paper/Sepia/Night themes, page-turn animations, progress scrubber, and edge-to-edge **Full Page Mode** in Notebook Mode.
- **Flashcards & Quiz:** Create cards from page regions, selections, or structured notes; study with 3D perspective flip cards, `Again / Hard / Good / Easy` spaced-repetition rating (with `Space` & `1`–`4` keyboard shortcuts), responsive tablet multiple-choice Quiz mode, hints, starred filters, and CSV export.
- **Concept Maps, Ink Links & Study Timer:** Build node-and-branch diagrams on the page with radial, tree, and org-chart auto-layouts, connect related regions across pages with Ink Links and Link Previews, or track sessions with a stopwatch or Pomodoro countdown.

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <img src="docs/screenshots/IMG_0567.jpeg" alt="Ink links connecting content across pages" width="100%" />
        <sub><strong>Ink links</strong><br />Connect related regions across pages or open external references.</sub>
      </td>
      <td align="center" width="50%">
        <img src="docs/screenshots/IMG_0568.jpeg" alt="Creating flashcards from PDF content" width="100%" />
        <sub><strong>Flashcards</strong><br />Capture sections from notes or PDFs into spaced-repetition cards.</sub>
      </td>
    </tr>
  </table>
</div>

### ProCraft Workbench, Library, and Appearance
- **ProCraft Workbench:** Long-press the Workbench icon to drag, resize (8-point corner/edge handles + width/height/aspect-lock sliders), recolor, rotate, reorder, or hide **individual UI controls** across Editor, Reader, Library, and Settings. Includes built-in & custom presets, **Preview default** (reset without saving), **Inbuilt design** restore, Save/Discard drafts, persistent layouts even when Workbench mode is disabled, and natural spring reactions where surrounding UI elements gently yield when an element is touched, used, dragged, or resized.
- **Animated Interactive Feature Guide:** Minimal dark multi-gradient walkthrough with live interactive demos — shown automatically for beginners and available anytime from Settings or the Library.
- **Library & Appearance:** Colour-coded folders with nested breadcrumbs, custom device storage folder sync, drag-and-drop organisation, tags, favourites, trash, custom notebook covers, clean icon-only bottom dock, eight UI colour schemes, light/dark/system modes, hardware-accelerated **Haze** progressive blur, 25+ downloadable UI languages (with automatic RTL), and dockable toolbars (`Top`, `Bottom`, `Left`, `Right`, or `Floating`).

## Compatibility and Building

- **Runtime:** Android 8.0 (API 26) or newer (target SDK 36).
- **Build toolchain:** JDK 17, Gradle 8.13+, Android SDK API 36.

```bash
git clone https://github.com/ItzNikk/ProNotes.git
cd ProNotes
./gradlew assembleRelease
```

Optional build properties in `gradle.properties` or environment variables:
- `SUPPORT_UPI` / `SUPPORT_UPI_NAME` (`pronotes.upi` / `pronotes.upiName`): enables optional UPI support on the Support screen.

## Project Structure

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the module and package layout.

## Technology Stack

- [Jetpack Compose](https://developer.android.com/compose) (`2025.10.00` BOM) & Material 3
- [Jetpack Ink](https://developer.android.com/develop/ui/compose/touch-input/stylus-input/ink-api) & `androidx.input:input-motionprediction`
- [Haze](https://github.com/chrisbanes/haze) (`RenderEffect` progressive surface blur)
- ML Kit Digital Ink Recognition (58+ offline handwriting languages)
- Jetpack Graphics Shapes
- PdfBox-Android
- Coil 3
- Reorderable
- colorpicker-compose
- kotlinx.serialization & kotlinx.coroutines

## Licence and Attribution

Pro Notes is licensed under the **Apache License 2.0**. See [LICENSE](LICENSE) and [NOTICE](NOTICE) for full terms and third-party attributions.

Derived works must preserve copyright notices and include [NOTICE](NOTICE) with credit:

> Based on Pro Notes by ItzNikk — https://github.com/ItzNikk/ProNotes

# Changelog

All notable changes to Pro Notes are documented here.

## v18.2.0 - 2026-12-01

### Stability & Fixes
- **Startup Crash Fix:** Added `WorkDatabase_Impl` ProGuard keep rules to prevent release-build crashes on launch.
- **Dropdown & Menu Fixes:** Improved dropdown positioning, theming, and Liquid Glass adaptation across the library and editor.

### Interface & Visuals
- **Glasmio Liquid Glass UI:** Added Liquid Glass surface styling with customizable transparency and glow sliders in Settings.
- **iOS-Like Bottom Nav Bar:** Redesigned the document screen bottom navigation bar with a floating, iOS-inspired glass pill layout.

### Performance
- **Library & Scrolling Polish:** Optimized list/grid keys and Liquid Glass surface rendering for smoother scrolling and reduced recomposition overhead.

---

## v18.1.0 - 2026-11-29

### Editor & Stylus
- **Pen Button Lasso Transform:** Hold the stylus side button while a lasso selection is active to freely resize and rotate; release the button to lock in and stop immediately.
- **Dynamic Sticky Note Text Scaling:** Resizing a sticky note now scales its text smoothly in real time, with fixes for tapping Edit, duplicating notes, and keeping pages synced.
- **Underlined Links:** Linked ink, text, and web anchors now display crisp styled underlines with compact end markers instead of cluttered boxes.
- **Smart Lasso Sticker Cutouts:** Saving a lasso selection or PDF region as a sticker automatically detects and separates solid/paper backgrounds with soft anti-aliased edges.
- **Responsive Embedded Web Pages:** Resizing an embedded webpage now dynamically updates the live WebView viewport and layout rather than clipping a fixed view.

### Reading & Audio
- **On-Screen Read Aloud Animation:** Follow along as Read Aloud highlights and animates the active reading line and spoken word directly on notebook pages and in the Book Reader.
- **Voice Recording While Writing & Transcription:** Record synced audio memos while handwriting and transcribe recordings into clean note text on device.

### Interface & Visuals
- **Subtle Multi-Color Ambient Glow:** Deep obsidian backgrounds now carry a refined, multi-color ambient glow evenly across Library, Settings, Editor, and Reader screens.
- **Bottom-Only Stacked Dropdowns:** Every dropdown and create menu now features frosted blur and smooth bottom-only card stacking.
- **Refined Changelog Viewer:** Release notes now render with clean categorized sections, readable spacing, and structured feature cards.

---

## v18.0.0 - 2026-11-27

### Highlights
- **S Pen Pressure & Side-Button Fixes:** Accurate pressure normalization across all pen nibs and reliable hold-to-erase latching on older Samsung tablets.
- **Interactive Tables:** Place customizable tables on notebooks and PDFs with direct cell editing, row/column controls, and handwriting overlay.
- **Live Embedded Web Pages:** Browse, scroll, and navigate websites directly inside note pages.
- **Adaptive 3D Page Curl:** Corner-aware curved paper flip physics with crease shading in Book Reader mode.
- **Cloud Storage Backups:** Full library backup, restore, and synced folder support for Google Drive, OneDrive, and iCloud Drive.

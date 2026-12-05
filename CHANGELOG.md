# Changelog

All notable changes to Pro Notes are documented here.

## v21.4.4 - 2026-12-05

- **Lenovo tablet ink fix (GitHub #8):** Fixed stretched vertical ribbon artifacts on Lenovo Legion Y900 (Dimensity / Mali GPU) and similar Lenovo tablets by routing both live wet strokes and dry strokes through a smooth quadratic-Bezier compatible ink renderer.
- **Older S Pen & stylus button reliability:** Improved Samsung Galaxy Tab S7+ and legacy S Pen compatibility for barrel-button hold (Eraser / Lasso / None), hover clicks and double-clicks, legacy Samsung hover codes (`211–218`), and Bluetooth Air Actions.
- **ProCraft Workbench improvements:** Added Undo history, 4dp snap-to-grid with magnetic alignment guides and live offset readout, per-control opacity slider, quick layout presets (Default, Compact, Large Touch), expanded tint swatches, and position-only reset.
- **Exact Notein-style collapsible comments & sticky notes:** Rebuilt sticky notes/comments to match Notein's workflow — compact colored speech-bubble pins on the page (with active halo and reply count badge), a clean neutral floating comment card with 5-color dot switching, `< / >` previous/next comment navigation arrows, threaded replies (`Reply…`), pin-anchored unfold/collapse animation, and a slide-in right-sidebar Comments panel with color filtering and 1-tap jump-to-comment.
- **Cover-anchored note opening animations:** Opening a notebook or book now springs physically out from the tapped cover card while the Library gently recedes behind it, and navigating back smoothly tucks the note back into its cover.
- **Cleaner handwriting convert animation:** Replaced the heavy sweep/sparkle effect with a simple, snappy fade + gentle pop transition when converting handwriting to text.
- **Removed Math & Split Notes (for now):** Temporarily removed Write-to-Math / Lasso Solve Math and Split Notes to keep the editor lean and focused while stabilizing core features.
- **Stability & performance:** Added automatic library index backup/recovery, hardened vault decryption and stream handling, eliminated unnecessary launcher alias updates on cold start, refactored tactile press animations to a zero-overhead `Modifier.Node`, and migrated remaining screen flow collectors to lifecycle-aware collection.




## v21.4.3 - 2026-12-05

- Route held S Pen erasing ahead of selection transforms, ink links, and circle-to-lasso. Handle button presses during contact.
- Use a compatible pen render path on Lenovo tablets and remove blue guides from write boxes, whiteboard origins, and drop previews.
- Smooth the handwriting-to-text crossfade and recognize handwritten exponents and division more reliably.


## v21.4.2 - 2026-12-03

- Handwriting conversion now fades in fully shaped text as the orange ink sweep completes. Leaving the editor clears the reveal.
- Handwritten math supports quadratic equations, factorials, remainders, scientific notation, common fraction symbols, and additional functions.
- Workbench can reorder and hide Settings categories and Documents tabs, customize Settings sections and Documents controls, and pause editing to browse to another control.


## v21.4.1 - 2026-12-03

- Handwritten math recognizes more operator forms, responds sooner, and recalculates after edits to the original ink. Answers use smaller rounded type, and the lasso math action has a new square-root sparkle icon.
- Handwriting-to-text uses a faster version of the orange ink sweep.
- Enable **Workbench (Experimental)** in Appearance settings to reveal a pickaxe in supported screen top bars. Tap a control in edit mode to resize, tint, hide, or drag it, and restore hidden controls from the editing strip.


## v21.4.0 - 2026-12-03

- Handwritten math briefly lights up orange from left to right, then reveals the orange answer beside the equation. Erasing a source stroke clears its answer. The offline solver accepts square roots and postfix percentages.
- Open ProCraft at the edge of the current screen to drag controls, resize them, change their tint, hide them, or restore their defaults. Each screen saves its own layout.
- New installations now see the animated welcome before the initial setup choices. Removed the remaining handwriting practice guides and toolbar docking indicators.
- Removed Study AI, downloadable language models, cloud sync, cloud provider backups, live study rooms, and room chat.

## v21.3.0 - 2026-12-03

Here's what's new in **ProNotes v21.3.0**:
- **Open-Source On-Device LLMs (Qwen 2.5, SmolLM2, TinyLlama):** Download free GGUF models directly in **Settings -> AI & Smart Tools** and run Study AI completely offline via `llama.cpp` (`Llamatik`).
- **Full-Page AI Glow, Rich Context & Write-to-Math:** Study AI passes full notebook & handwritten ink context, renders the particle shimmer across the full page, and adds **Solve Math** (`MathSolver`).
- **Redesigned Post-Update Welcome:** Full-screen blurred backdrop with large waving Welcome typography and a seamless arrow transition into the app (changelog removed from welcome).
- **Red + Purple Dark Mode & ProCraft UI Builder:** Balanced Crimson Red and Soft Purple accents in Dark Mode, expanded ProCraft UI element toggles, smoother screen transitions, and temporarily removed Split Notes.

## v21.2.0 - 2026-12-03

Here's what's new in **ProNotes v21.2.0** (Phase D + Auto-Straighten Fix):
- **Auto-Straighten Handwriting truly fixed:** Leveling now evaluates the full reading line on the page (including single-stroke rule snapping) instead of only the latest stroke in isolation, so lines actually snap cleanly into alignment.
- **Study AI Assistant (On-Device & Gemini API):** Tap the new AI Sparkle button in the editor top bar to Summarize, Revise Key Topics, Generate Quiz/Flashcards, or Ask Questions — animated with the new Google Photos-style particle shimmer.
- **ProCraft UI Builder (Experimental):** Toggle ProCraft in Settings to customize which editor & workspace elements appear, with instant persistence.
- **Modular PDF Power Pack:** Added native `PdfToolsPack` (Merge & Compress PDFs) toggled via Settings as a modular add-on.

## v21.1.0 - 2026-12-03

Here's what's new in **ProNotes v21.1.0**:
- **Full-screen blurred Welcome screen:** Post-update welcome now blurs the background, animates every letter of the welcome title in a smooth wave, and gives you a crisp arrow button to jump straight into your notes.
- **Google Photos-style particle AI glow:** Added pastel radial mesh + twinkling starlight particles (`AiParticlesOverlay`) for AI & handwriting/math processing.
- **Improved Scroll-Reveal & Shared Card Transitions:** Notebook cards and list rows now animate cleanly on scroll when enabled, and notebook cards physically morph into the editor viewport.
- **Balanced Dark Mode Palette:** Dark Mode now blends dark grey, soft violet-purple, and crisp white with subtle accents instead of relying only on red.
- **Write-to-Math & Video Wallpapers:** Added `MathSolver` offline math expression evaluation and looping muted `.mp4`/`.webm` video backgrounds behind outer screens.

## v21.0.0 - 2026-12-03

Here's what's new in **ProNotes v21** (Phases A & B):
- **Auto-Straighten Handwriting fixed:** Toggling Straighten Handwriting now immediately aligns your existing handwritten lines onto clean horizontal baselines, and continues leveling new lines as you write.
- **No more missing dots:** Removed the triple-tap-to-text gesture that could swallow quick stylus dots (`i`, `.`, `:`).
- **Physical shared-element transitions:** Powered by Compose `SharedTransitionLayout`, the bottom dock and screens physically glide and morph between Documents and Reading Mode, alongside an experimental **Animate elements on scroll** option in Settings.
- **Setup & Post-Update Welcome screens:** First-time users get a quick look & stylus setup sheet, and returning users get a concise "Welcome to v21" summary after updating.
- **External keyboard shortcuts:** Added `Ctrl+Z` / `Ctrl+Y` / `Ctrl+Shift+Z` (Undo/Redo), `Ctrl+A` (Select all), `Delete` (Delete selection), `PageUp` / `PageDown` (Turn pages), `Esc`, and `1–9` quick tool switching.
- **Live Activities, Haptics & Sound polish:** Upgraded the Live Activities notification channel to `IMPORTANCE_DEFAULT` with `canPostPromotedNotifications()` support for Samsung Now Bar, OnePlus Live Alerts, and Android Live Updates, plus crisper writing haptics and audio feedback.

## v20.2.1 - 2026-12-03

- **Fixed Expressive `+` Create menu clipping:** The `+` dropdown menu on the Documents screen now stays a clean rounded rectangle instead of inheriting the circular `+` button shape when Material 3 Expressive is enabled.

## v20.2.0 - 2026-12-03

Here's what's improved in this update:
- **S Pen hold-to-erase before touching the screen:** Fixed the stylus button handoff bug where holding the S Pen barrel button before touching the glass could miss switching to the eraser.
- **Cleaner Extend Page workflow:** Removed the bulky bottom extend panel — just drag any page edge handle and tap the Done tick in the top bar when you're finished.
- **Reader Mode in the bottom navigation bar:** You can now jump straight to Reading Mode right from the draggable bottom pill bar.
- **Long-press tools for default settings:** Long-press any toolbar icon (or tap "Set default" inside a tool's popover) to configure and save its default settings.
- **Tape & Highlighter upgrades:** The Tape tool now starts in Rectangle mode by default, and the Highlighter has a new "Ignore stylus tilt" option so strokes stay consistent regardless of pen angle.
- **Monochrome Circle-to-Lasso & richer Dark Mode:** Circle-to-Lasso contours now use sleek black/charcoal tones instead of blue, Expressive dropdown menus look cleaner, and Dark Mode uses balanced grey, purple, and crisp white accents.

## v20.1.0 - 2026-12-02

Here's what's new in this update:
- **PDFs load reliably again:** Fixed an issue where PDF pages could stay stuck on the loading screen by restoring the proper `ARGB_8888` bitmap format for Android's PDF renderer.
- **Cleaner Minimal Dark & Material 3 look:** The `+` button, search placeholder, empty-state actions, and top bar controls on the Documents screen now adapt properly to Extreme/Minimal Dark mode and respect your Gradient Titles toggle.
- **Quick letter-by-letter Auto-Text:** Handwriting conversion now sweeps cleanly from left to right and reveals your converted text letter by letter without any distracting box around it.
- **Tap the top bar to scroll up:** Just like iOS, tapping the title header in Documents and Settings smoothly scrolls you back to the top.
- **Bottom navigation bar in Reading Mode:** The draggable bottom pill bar (including Search) is now available inside Reading Mode too, with the old "Kindle Mode" label removed.
- **Smoother tool reordering & redesigned tool popovers:** Long-pressing and dragging tools on the floating toolbar feels much smoother, and the tool settings popover has a cleaner, more modern layout.
- **Faster builds & tiny OTA patches:** Added build caching improvements and a lightweight OTA patch channel (`ota-patch.json`) so small tuning fixes can arrive without waiting for a full APK release.

## v20.0.0 - 2026-12-02

- **Fixed hold-to-erase not working on some devices**: Improved stylus/touch hold-to-erase and eraser-on-hold gesture detection so scribble/hold-erase triggers reliably across all Android tablets and OEM touch drivers.
- **Minimal Dark & Extreme Dark Adaptation**: Added true Minimal Dark mode (monochrome black/charcoal with crimson accents, zero rainbow gradients across buttons/titles/toolbars) while keeping note pages and ink untouched.
- **Material 3 Expressive Wavy Sliders & Motion**: Added zig-zag/wavy Material 3 Expressive sliders, tactile press reactions, and synchronized popover open/close animations.
- **Draggable Bottom Nav Pill + Search**: Added iOS 26-style horizontal draggable pill switching (without Liquid Glass) and integrated Search directly into the bottom navigation bar.
- **Circle-to-Lasso & Animated Lasso Borders**: Added hold-anywhere raw loop selection, unified animated gradient borders for both Circle-to-Lasso and the Lasso tool, and removed the guided blue dot.
- **Seamless Extend Page & Auto-Text Glow**: Moved Extend Page into a compact TopBar icon, removed extension seam labels/borders, reworked Auto-Text conversion into a fast left-to-right glow with old ink fade and new text pop-out, and improved undo/redo state integrity.
- **Sticky Notes, Reader Mode & Custom Icons**: Auto-collapse unpinned sticky notes on outside tap, removed Reading Mode page loader & title clutter (leaving only the icon), added custom screen wallpapers, per-tool default settings, drag-to-reorder toolbar editor, switchable launcher icons + dark mode icon, and auto crash diagnostics with 1-tap GitHub Issue creation.

## v21.4.0 - 2026-12-03

- Handwritten math recognizes more operator forms, responds sooner, and recalculates after edits to the original ink. Answers use smaller rounded type, and the lasso math action has a new square-root sparkle icon.
- Handwriting-to-text uses a faster version of the orange ink sweep.
- Enable **Workbench (Experimental)** in Appearance settings to reveal a pickaxe in supported screen top bars. Tap a control in edit mode to resize, tint, hide, or drag it, and restore hidden controls from the editing strip.


## v21.4.0 - 2026-12-03

- **Minimal Dark & Material 3 Expressive Themes**: Added true Minimal Dark mode (obsidian monochrome black/charcoal chrome with crimson accents while leaving note paper/ink untouched) and upgraded Material 3 Expressive typography, dynamic shapes, switches, navigation dock, and tactile touch scaling across the entire UI.
- **Circle-to-Lasso & Hold-Anywhere Shape Selection**: Replaced the old loop target dot with Circle-to-Lasso gradient contours and hold-anywhere perimeter detection to convert closed raw shapes directly into selections.
- **Sticky Notes Auto-Collapse & Persistent Mode**: Tapping outside an unpinned expanded sticky note now auto-collapses it; sticky Pen/Text mode persists without extra prompts and uses automatic optimal font sizing.
- **Top-Bar Extend Page Icon & Reformed Menus**: Moved Extend Page into a compact TopBar icon, cleaned up and enlarged the editor overflow menu, synchronized popover open/close transitions, and anchored dropdowns cleanly to their triggers.
- **Performance, RAM & Reader Mode**: Switched PDF bitmap tiles to `RGB_565` with tighter `LruCache` caps, eliminated infinite Book Reader shimmer/page-loader overlays, and hardened ML Kit Digital Ink handwriting-to-text & math recognition against crashes.
- **Custom Screen Wallpapers, App Icons & Settings Overhaul**: Added custom background wallpaper support for Library/Settings/Reader screens, Dark Mode adaptive + 5 switchable launcher icons, expandable per-tool default settings, vertical drag-to-reorder toolbar customization, official website link (`https://itznikk.github.io/ProNotes/`), and automatic crash diagnostics with 1-tap GitHub Issue creation.
- The library dock now opens Documents, Recent, Favorites and Settings. Documents shows notebooks and folders together. The dock can be enabled independently of Liquid Glass.
- The dock shares one glass surface across its tabs. Scrolling cards and inactive pills do less backdrop rendering.
- Canceled pen and finger gestures now release editor input state. Pages can reuse cached artwork after a selection, and scrolling avoids repeatedly scanning unchanged page items for embedded web content.
- Reader Mode prioritizes visible pages, limits bitmap size for tall PDFs, and serializes rendering and cleanup when closing a book.
- Opening where you left off now keeps the library behind the restored editor or Settings screen, so Back can return to Documents. Toggling glass preserves the current navigation stack.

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

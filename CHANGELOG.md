# Changelog

All notable changes to Pro Notes are documented here.

## v27.2.0 - 2026-12-26

- **Free Cloud Sync & Backup:** Added real two-way incremental cloud sync supporting Google Drive, OneDrive, WebDAV (Nextcloud, ownCloud, Koofr), and Linked Storage Folders with conflict backup copies and encrypted token storage in SecureVault.
- **QR Device Pairing:** Connect another phone or tablet on the same Wi-Fi using a built-in scannable QR code (zero third-party tracking or server required) to sync notebooks directly between devices and manage connected devices in Settings.
- **Optional Account System & Dedicated Settings Section:** Manage optional local sign-in, cloud providers, QR pairing, and privacy directly from **Settings → Account & Sync**.
- **Privacy Notice:** Added a clear, accessible Privacy Notice dialog in Settings covering local-first encryption, optional cloud sync, and zero ads/tracking.
- **Developer Announcements:** Added an optional in-app announcement feed fetched from a static repository JSON file, plus a secret-gated broadcast composer for the developer.
- **Minimal Opening Screen with Real Quotes:** Added a clean, tap-to-skip launch screen featuring the Pro Notes mark and curated/live inspirational quotes.
- **Quick PDF View & Import Prompt:** Tapping any PDF file across Android and opening it with Pro Notes now offers a choice between a zero-import temporary **Quick View** (with Light, Warm, and Dark modes) or importing it into your library.
- **Natural Night Mode & Richer Natural Saturation:** Boosted saturation in Natural Day and added a dedicated **Natural Night (Black)** mode that preserves Natural colors and gradients over a deep black backdrop.
- **Refined Gradient Headings & Screen Motion Blur:** Improved gradient heading contrast across themes, exposed text/title gradient toggles in Settings → Themes & Wallpapers, and added subtle hardware-accelerated transition motion blur on Android 12+.

- Open More → Study tools for handwriting search, the radial menu, stylus button settings and the two-finger undo / three-finger redo switch.
- Focus mode starts or resumes the study timer. Colored bookmark tabs jump directly to marked pages.
- Drag or fold the session scratchpad while reading. Search its text, insert it on the current page or turn term: definition pairs into flashcards. Insert a draft before closing the notebook to keep it.
- Generate flashcards from lassoed text and sticky notes. Selections without new pairs open the single-card editor.

- Narrow fixed toolbars put colors and tool settings on a separate scrolling row. Tap each pen box handle to collapse or restore it, or drag to reposition.
- Natural uses richer orange and green accents. ProCraft can adjust both pen boxes and the options strip, nudge by 1 dp and reset position independently.
- Extend Page responds to slow drags at high zoom and keeps the opposite margin steady at the limit.
- The beginner guide puts instructions before demos, animates swipes and scrolling, and respects reduced motion during navigation.
- The website has a new warm palette, scroll transitions and non-blocking font loading.


- Quick pen boxes now hold ten pen or highlighter shortcuts per side (#18). Scroll the box on smaller screens, tap the selected shortcut to edit its color, type and width, or hold any slot to manage it.
- Your pens can learn several separate hardware keycodes, each with its own action, such as undo, pen/eraser and the color wheel (#20). Existing single/double-click profiles remain supported.
- Recently rendered PDF backgrounds are cached privately and encrypted on disk, with automatic size limits and invalidation when the PDF changes (#19).
- Vertical page scrolling maintains the original page aspect ratio, uses actual page bounds for tracking, and avoids rendering distant selected pages.
- Reader controls keep system navigation visible and stable; the editor respects navigation-bar insets and hides duplicate page indicators while reading.
- Natural mode uses warm orange and pastel green across toolbars, navigation, settings cards and workspace gradients.
- Narrow editor toolbars keep primary tools in view, move secondary tools into the overflow menu and give the fixed toolbar a separate scrollable row for tool options.
- Removed the Library Theme picker from Documents. Shelf appearance remains available in Settings.
- Share just the current page or an entire PDF with your own Gemini or other compatible assistant through Android sharing; accept incoming Android note-creation requests.
- An opt-in Android AppFunctions developer-preview build exposes three limited assistant actions (open Documents, create a notebook, save text as a new note). Public Gemini Connected Apps availability requires Google's approval and Play registration.

- Large PDF imports read page sizes from the page tree, with a native fallback for incompatible files (#19).
- Show or hide quick pen and highlighter boxes from either tool's settings (#18).
- Pen test mode learns a device-specific button key for single and double clicks. Clear it anytime under Your pens (#20).

## v27.0.0 - 2026-12-15

- Notebook covers in Documents now match folder icon height and keep their full tap area.
- Read Aloud can read one page or advance through a notebook or PDF. Orange word highlights follow matching PDF text.
- The workspace around the page has a blue tint. Quick boxes store pens and highlighters.
- Settings cards animate into view. Scrolling back releases the bottom stack.
- Flashcards load with the notebook and saving continues after leaving the editor.
- Reading opens without a zoom transition and displays your workspace image behind the library and reading pages. Large PDFs keep embedded annotations in the source PDF.

- Reading Room now offers an optional Device PDFs list. Browse accessible PDFs after granting file access. Opening a book imports a copy for annotation.
- Pets now have transparent backgrounds and appear beside the library controls, in Reading and during updates.
- Natural mode adds higher-contrast tool icons, menus, sliders and buttons. Lasso handles use a yellow fill and teal outline.
- Split view uses smaller previews. Vertical cards only stack at the bottom when scrolling forward.

- Pick Natural in Appearance for a cream workspace, soft corner colors, yellow actions and Lora headings with Nunito body text.
- Choose a dog, cat or dragon after updating, or turn pets off in Appearance. Tap your pet in the library to see its reaction.
- Pick a toolbar color under Settings → Toolbar. Fixed and floating toolbars adapt icon contrast to the chosen background.
- Updated the launcher icon, folders, create button, reading progress and Natural settings cards.

## v22.0.0 - 2026-12-12

### Tour and menus

- Play the four-part tour during setup or reopen it from Documents or Settings. Pause, replay, jump to a chapter or try the interactive lessons. Reduced motion uses still scenes.
- Shared dropdowns now use tinted icon tiles, larger touch targets, clearer selected rows and a shorter opening motion. Smaller screens get narrower menus.
- First-time setup now takes precedence over update notices.

### Website

- The new light design includes a three-card practice deck with answer reveals and review interval previews.

### Library

- Documents uses a pure white background with subtle, stationary corner gradients in light mode. Dark mode and custom wallpapers remain available.
- Notebook covers have a subtle binding and page counts. The greeting uses a single text layout, and the layout picker now updates when you switch to list view.
- Folders now show layered paper and a curved pocket in your chosen color. The spotlight card has a soft violet contour pattern in light and dark themes.

### Flashcards

- Review due cards first or study a search result. Filter by starred, missed, new, mastered or incomplete cards.
- See the next interval before grading. Quiz rounds show the correct answer and offer a retry for missed cards. Image answers use self-review.
- Capture a question without pasting it into the notebook. Cancelling answer capture restores the draft.
- Review images load off the main thread. Card reveals and progress respect reduced motion, and deletion asks for confirmation.

### PDF editor

- Zoomed pages now share the bitmap cache with neighboring pages to reduce flashing while scrolling. Fine detail still loads separately after a pinch.
- Fixed distorted previews on extended pages, limited memory use for tall scans, and slowed repeated attempts to open unreadable pages.

## v21.6.0 - 2026-12-11

### Studio Prism & Motion
- **Studio Prism UI Enabled by Default:** Pro Notes now launches directly into the signature **Studio Prism** look out of the box—complete with editorial Serif headlines, tabular Mono metadata badges, luminous jewel accents, and subtle prism energy borders.
- **Kinetic Animated Documents Greeting:** The Documents hero greeting now cascades in with a per-character spring wave, animated gradient shimmer, a floating radiant sun/moon halo (tap to replay with a spin-bounce), and rotating studio prompts.
- **Swipe Between Library Sections:** Swipe horizontally anywhere across the Documents screen to glide smoothly between **Documents**, **PDFs**, **Favorites**, and **Trash** with rubber-band drag feedback, an edge section preview pill, and directional transitions—while preserving horizontal bookshelf scrolling and compact sidebar gestures.
- **Faster, Smoother Notebook Opening & Recent Tab Switching:** Upgraded notebook opening from the Documents screen, Continue Writing card, and open/recent note tabs to a single-pass, tap-anchored exponential unfold (`150ms` open, `110ms` recent-tab switch) and eliminated Frame-0 main-thread stalls (unused lookahead passes, double-scaling, synchronous PDF/tape disk checks, Binder IPC, and loading spinner flashes).

### Split Notes & Editor Experience
- **New Split Notes Studio & Visual Thumbnail Picker:** Open any second notebook or PDF side-by-side (or stacked top-to-bottom on phones) from an upgraded visual Studio Prism picker featuring real notebook cover & PDF first-page thumbnails, a 1-tap thumbnail grid / compact list toggle, live filter counts (`All`, `Notebooks`, `PDFs`, `Starred`), active `OPEN` indicators, and 1-tap **New Blank Split Note** creation. Drag the tactile divider handle smoothly (`24%–76%`) with magnetic haptic detents at `33%`, `50%`, and `67%`, double-tap to reset `50/50`, swap panes, flip horizontal/vertical layout, and draw, type, erase, or undo seamlessly in either pane simply by touching or writing in it.
- **Playful Studio Prism Pen & Tool Popovers:** Redesigned pen, highlighter, eraser, shape, and tool settings cards with per-tool jewel headers, glowing aura borders, live ink previews showing solid/dashed/dotted strokes and `pt · %` badges, 1-tap visual **Quick Size Bubbles**, vibrant tactile pen type cards, and a clean collapsible **Fine-Tune Nib & Flow** panel.
- **Revised Lift-and-Scratch Scribble-to-Erase:** Tuned scribble detection and stroke hit-testing so lifting the stylus and immediately scratching back over ink erases reliably on the first pass (including tall letter stems and dots) while staying strictly inactive while continuously writing forward or forming rounded letters (`8`, `B`, `www`).

### Workbench, Haptics & Polish
- **App-Wide Tactile Haptic Engine:** Added a unified, Settings-aware haptic feedback system (`ProHaptics`) with crisp, distinct feedback for tool selection, quantized slider detents, scribble-to-erase confirmation, Split Notes ratio snaps, Library swipes, Settings switches, and PDF page turns.
- **Upgraded ProCraft Workbench Studio:** Refreshed the floating Workbench dock, minimized capsule, and live coordinate badge to match Studio Prism; added **screen-center magnetic alignment guides**, 1-tap **Center H** / **Reset** quick-align actions, rich drag/grid/snap haptics, and fixed stale hit-bounds cleanup when hiding controls.

## v21.5.0 - 2026-12-11

### Fixes & Imports
- **Fixed GitHub Issue #14 (`.flx` / `.flex` / `.flxbackup` Flexcil Imports):** Stopped raw binary archive/PDF streams from being misclassified into garbage text pages (`"Untitled folder"`) by inspecting archive & PDF magic signatures directly on extensionless URIs, extracting `.itemInfo` metadata titles cleanly, and stripping noisy Flexcil backup wrapper folders (`flexcilbackup`, etc.).

### Library, Navigation & Reading Shelves
- **GoodNotes Studio Notebook Covers:** Added 12 new GoodNotes-inspired notebook cover styles (Composition Book, Classic Bound, Botanical Sketch, Modern Arch, Two-Tone Studio, Color Block, Minimal Frame, Celestial, Soft Horizon, Foil Crest, Gingham, and Seigaiha) in 48 tonal variations plus 6 curated pastel matte solid covers across both Notebook Creation and Change Cover dialogs.
- **Expanded Library Sort Options:** Added 11 structured sorting options across **Date & Activity** (Modified Newest/Oldest, Created Newest/Oldest, Recently opened), **Title** (Name A–Z / Z–A with natural number ordering), and **Size & Type** (Most/Fewest pages, PDFs first, Favorites first), applied cleanly to both notebooks and folders.
- **PDFs Navigation Tab:** Replaced **Recents** in the navigation dock and sidebar with a dedicated **PDFs** section showing imported PDF documents directly while preserving compatibility with saved navigation layouts.
- **No Default Progress Stats:** Removed `"Page X of Y"` captions, percentage pills, and progress tracker overlays across Library, Continue Reading, and Reading Room shelves whenever the optional Progress Tracker is turned off.
- **Redesigned Reading Shelves & Category Cubbies:** Added vertical plank joinery, deeper bookcase alcove shading, realistic hardcover volumes with visible rear covers, cream page edges, woven cloth headbands, brass/ivory hinge rules, horizontal PDF titles, and tactile wooden miniature category cubbies.

### Reading Mode, Editor & Settings
- **Immersive Fullscreen PDF Reading Mode & Smoother Flips:** Added true edge-to-edge **Full** page margin default with auto-hiding system bars (swipe edge for transient bars, overlay-safe insets when controls are shown), zero-allocation shared curl frame geometry & bookmark ribbon caching, and velocity-reactive page-turn easing for silky 60/120Hz page flips.
- **Flush Toolbar-to-Page Canvas:** Removed extra outer padding between docked toolbars/header and the top of the notebook canvas so pages sit flush right beneath the toolbar.
- **10-Category Settings Reorganization:** Split **Shelves & Studio** and **Speed & Refresh Rate** out of **Themes & Wallpapers**, merged **Eraser & Gestures** cleanly (removing duplicate *Scribble to erase* rows), updated Search indexing, and added a 1-tap horizontal category bar inside category detail views.
- **Smoother Screen Transitions & Shelf Scrolling:** Removed duplicate full-screen blur layers and per-frame Skia RenderNode blur shader recompiles during One-Flow navigation, deferred route persistence until transitions settle, offloaded startup route repository checks onto background I/O, and eliminated redundant GPU shadow passes and per-item allocations on standing shelf volumes.

## v21.4.9 - 2026-12-10

### Editor & Stylus
- **Samsung Notes Page Size & Long Page Preset:** Upgraded the default notebook canvas to match Samsung Notes proportions (`1440 × 2036` portrait, 210 × 297 mm) and added a **Samsung Long** (`210 × 420 mm`) page preset.
- **Improved Hold-to-Shape:** Faster, steadier shape snapping with natural hand-tremor tolerance while holding, smooth open circular arc fitting, and subtle 45°/90° magnetic angle detents when adjusting a snapped shape.
- **Easier, Handwriting-Safe Scribble-to-Erase:** Made deliberate zig-zag, diagonal cross-out, and circular loop scribbles easier to trigger (even with a short approach stroke or compact word scrub) while strictly preserving active-writing cadence, progression, and speed guards so handwriting never erases accidentally.
- **Floating Quick Calculator in Toolbar:** Added a draggable, collapsible quick calculator right from the editor toolbar with full expression evaluation, memory/clipboard copy, and 1-tap **Insert Result** or **Insert Eq.** directly onto your canvas.
- **Multi-Select Images & Image as Page:** Select multiple photos at once to place in a neat canvas grid, or insert every selected photo as its own full-resolution notebook page with optional aspect-ratio matching.
- **Edit Shapes in Lasso:** Lasso any shape or ink stroke to change shape type, outline thickness, outline color, dashed border, fill color and opacity, or snap to 1:1 proportions.
- **True-Quality Vector PDFs & Flexcil Multi-PDF Folders:** Preserved full native rendering sharpness across the editor, zoomed tiles, Book Reader, and Reader Mode; importing `.flex` / `.flx` Flexcil archives now extracts every PDF inside nested archives, reconstructs full folder hierarchies, and automatically repairs header-offset or restricted PDFs.

### Library & Reading Room
- **Real Oak 3D Bookshelf & Horizontal Back Covers:** Upgraded shelf views with the natural oak wooden bookcase, standing 3D volumes displaying their back cover, cream page block, and horizontal PDF titles, plus 1-tap `+ Import PDF` on empty shelves and multi-select batch PDF shelf imports.
- **Shelf & Category Manager + Reading Room Controls:** Added full **Manage** controls in both Library and Reading Room to create, reorder, rename, recolor, and delete shelves/categories, plus instant quick actions without removing PDF shelf import.
- **Animated Documents Hero & Optional Tracker:** Animated the time-aware Documents greeting header, kept folder icons uniform across Studio Prism and classic themes, removed quick action clutter from the Documents hero, and made the Progress Tracker opt-in (off by default).
- **Hidden Interactive Easter Eggs:** Tucked playful interactive surprises across the Library, Reading Room, Progress Tracker, and Settings.

### Interface & Visual Design
- **Curated Bundled Typography (ProFonts):** Replaced generic system fallback fonts with bundled studio typefaces — **Fraunces**, **Lora**, **Plus Jakarta Sans**, **Nunito**, **JetBrains Mono**, and **Caveat** — across display titles, books, UI chrome, tabular counters, and handwritten accents.
- **Modern Capsule Sliders & iOS Corner Resize Handle:** Redesigned all sliders app-wide into sleek frosted-capsule tracks with a tactile pill thumb, and updated Workbench containers with an iOS-style white curved bottom-right corner resize handle.
- **One-Flow Blurred Screen Transitions:** Screens now flow continuously in a single uninterrupted motion with progressive Gaussian background blur while transitioning between views, plus faster, snappier reading and UI animations.
- **Minimal OLED Update Screen & Animated Welcome:** Redesigned the in-app update dialog with a pure black canvas, crimson typography, and glowing primary CTA, plus an animated color-morphing welcome screen for first-time launch.

## v21.4.8 - 2026-12-06

- **Studio Prism UI (Experimental):** Added an opt-in whole-app visual and layout refresh under **Settings -> Look & feel** (with a live preview card) — featuring a playful multi-color jewel palette (Coral, Tangerine, Berry, Mint, Amber, Sky, and Periwinkle), extra-round plush surfaces, mixed Editorial Serif + Sans + Nothing-style Monospace typography with subtle dot-matrix accents, a **Studio Desk** Library layout (time-aware multi-hue greeting, Continue Writing spotlight card, 4-color Quick Create tiles, unified Folders + Notebooks grid, and vibrant thumb-zone Prism Dock with a gradient `+` button), refreshed rounded duotone UI chrome/navigation icons (preserving classic drawing tool icons), redesigned colorful frosted dropdown menus, a plush floating rounded Editor toolbar with multi-color circular tool halos, a **2-Column Settings Bento Hub**, and neighbor button bounce/wobble cleanly suppressed outside Workbench edit mode.
- **PDF Quick Reading Modes (Light / Warm / Dark):** Added a 1-tap Light, Warm (eye-comfort amber tint), and Dark (low-glare charcoal invert) quick toggle directly in the PDF Editor top bar (tap to cycle, long-press to pick directly), Book Reader top bar, and **Settings -> Pages & Swiping** — applied live across full pages and zoomed detail tiles without affecting PDF exports.
- **>90Hz High Refresh Rate Support (120Hz / 144Hz+):** Replaced the 90Hz-capped mode lookup with `DisplayRefreshController` inspecting `Display.Mode.alternativeRefreshRates` (Android 12+) and sibling refresh modes across Activities, Compose Dialogs, Popups, and `NoteCanvasView` (with Android 15+ touch boost & frame-rate voting), plus a new **Screen refresh rate** selector under **Settings -> Performance**.
- **Renameable Bookmarks:** Added custom bookmark naming across notebooks, PDFs, and Book Reader (`bookmarkTitle`), accessible via long-pressing the bookmark icon, tapping **Edit** in the Bookmarks panel or Reader `Pages & Bookmarks` sheet, and shown inline in the Editor page pill and page thumbnails.
- **Physical Corner Bookmark Ribbon:** Added a miniature crimson swallowtail bookmark ribbon at the top-right corner of bookmarked notebook, PDF, and Book Reader pages (drawn on-canvas/reader only so PDF exports remain untouched).
- **Clean Gliding Word-Pill Read Aloud & Multi-Line Alignment:** Replaced the neon Read Aloud highlight with a clean translucent gliding word-pill spotlight, progressive inner sweep, crisp underline, and subtle left-margin caret, plus fixed multi-line typed `TextItem` and PDF word tracking alignment; compact bottom pill remains swipeable/toggleable via **Settings -> Voice models & read aloud -> Compact Read Aloud control pill**.
- **Smoother Screens & Scrolling:** Removed per-tile `SharedTransition` lookahead overhead in Library, eliminated heavy `AndroidView` entry zoom churn, enabled performance-mode progressive Haze blur on Android 12–14 scroll backdrops, dropped redundant full-grid scale layers, and added fast-path early exits in `ScrollStacking`.

## v21.4.7 - 2026-12-06

- **Letter-by-Letter Read Aloud & Optional Captions:** Replaced chunky whole-word/line highlight boxes across notebooks, PDFs, handwritten lines, sticky notes, and Book Reader with smooth letter-by-letter glyph tinting, underline progression, and a gliding focal dot; bottom Read Aloud captions are now hidden by default with a 1-tap `CC` toggle in the mini player and a setting under **Settings -> Voice models & read aloud**.
- **Crisper Lasso Animation:** Fixed flickering/hidden marching ants, eliminated the 0%-retrace loop wipe and per-frame gradient allocations, stabilized the selection settle, and smoothed Lasso toolbar transitions.

## v21.4.6 - 2026-12-06

- **Sticky Note Back-and-Forth Navigation:** Added direct previous/next navigation across collapsible and expanded sticky notes across pages — works from the sticky note's footer switcher (`#1/3`), boundary `<` / `>` arrows, and the floating pop-up editor header, unfolding target notes and smoothly panning to keep them centered.
- **Refined "Remove Animations":** Keeps scroll-stacking cards active, eliminates note/book opening morph and zoom transitions cleanly, removes wavy sliders, deck auto-cycling, and heavy pulse effects, while preserving subtle page turns (`Crisp Slide` / canvas page settles) and quick, clean fades.
- **Smoother UI & Canvas Scrolling:** Eliminated scroll-frame Compose allocations, eager render-layer wrappers on idle tiles, per-frame bounds/position layout queries, non-PDF bitmap detail churn, and redundant canvas sticky text layout allocations.

## v21.4.5 - 2026-12-06

- **Collapsible Sticky Note Handwriting Fix:** Handwriting and drawings near folded Notein sticky notes no longer disappear — collapsed stickies now hide only items explicitly attached inside them and no longer intercept pen/crayon/highlighter strokes outside the 48×48 pin icon.
- **Full Original Quality for Pictures & Stickers:** Custom imported stickers now copy exact original bytes cleanly into notes (with lossless `ImageDecoder` / `ARGB_8888` EXIF-aware rendering up to `8192px`, cutout limit `4096px`, and zero bitmap-cache downsampling on media pages), while custom tapes render up to `2048px`.
- **Multiple PDF & Folder-of-PDFs Direct Import:** Multi-select PDF import now imports every selected PDF cleanly instead of stopping after the first, and the new **Import folder of PDFs…** option (in Library `+` menu and PDF Station) recursively mirrors folder hierarchies and imports all PDFs directly.
- **Remove Animations Toggle:** Added an app-wide **Remove animations** switch under **Settings -> Look & feel** (plus Settings search) that disables UI springs/transitions, shimmer/loader loops, and canvas page/zoom/overlay animators.

## v21.4.4 - 2026-12-05

- **Interactive Table & Chart Studio (Rewritten):** Tables now evaluate live `=SUM`, `=AVG`, `=COUNT`, `=MIN`, and `=MAX` formulas, support directly tappable `[ ]`/`[x]` checklist cells on the canvas and in Studio, row/column insert/reorder/sort/transpose, direct bottom-right canvas resize handles, and 1-tap conversion from Table data into **Diagram & Chart Studio** (`Bar`, `Line`, `Pie`, `Flowchart`, `Venn`, `Timeline`) with live canvas preview and interactive value editing.
- **Element Lock in Lasso & Pinned Sticky Eraser Immunity:** Lock or unlock any canvas item directly from the Lasso bar to protect it from erasing, moving, resizing, rotating, deleting, or recoloring — with amber lock badges on locked items. Pinned Notein sticky notes are now automatically immune to stroke, pixel, scribble, and clear-page erasers.
- **Separated Eraser Behaviour & Target Settings:** Cleanly split **Eraser behaviour** (mode, size, scribble-to-erase, scribble sensitivity) from **What the eraser erases** (`Ink + HL`, `HL Only`, `Everything` presets + dedicated toggles for Ink, Highlighter, Shapes, Images, Stickies, Text, and Tables & Charts) across the Editor Eraser sheet, toolbar chip, Customize Tools, and Settings.
- **ProCraft Workbench Overhaul, Custom Color Palette & Neighbor Spring Waves:** Added a full-spectrum **Color Palette** picker inside ProCraft Style controls alongside 8-point resize handles, built-in/custom presets, unsaved Preview mode, and smoother organic spring-wave reactions across neighboring UI controls when one element is touched, pressed, dragged, or resized.
- **Original Quality Preservation Across Imports & Rendering:** Raised image decode budgets up to `4096px` with `ImageDecoder` / EXIF-aware `ARGB_8888` orientation handling across Photos, PDFs (`2400px` PNG lossless page import / `4096px` PDF Station), Stickers (`1600px`), Custom Tapes (`2048px`), Wallpapers (`3840px` `ARGB_8888`), and Office documents, while preserving sharp native media during canvas zoom.
- **Playable 6-Card Interactive Feature Guide:** Replaced passive slides with 6 hands-on playgrounds (`Ink & Snap`, `Lasso & Lock Shield`, `Live Tables & Charts`, `Stickies & Night Reader`, `Smart Eraser Targets`, and `ProCraft Spring & Palette`) complete with live touch interaction and progress tracking.
- **Complete Bottom Geometric Loader Coverage:** Ensured the animated Circle-Triangle-Square (`○ △ □`) bottom loader pill floats cleanly above docked bars across Editor, Library imports/exports/shares/batch moves, and Settings backup/restore flows.
- **Audio-Synced Ink Replay, Handwriting Read Aloud & Hold-to-Shape:** Added voice-reactive recording with synced ink stroke replay, on-device handwriting Read Aloud with real-time line highlight, and Hold-to-Shape support for Heart, Star, Cloud, Speech Bubble, and Heading Cloud Border.
- **Lenovo Tablet Ink Fix (GitHub #8), Classic Notein Stickies & Official Website:** Fixed stretched vertical ribbon artifacts on Lenovo tablets via a compatible quadratic-Bezier ink path, restored Notein classic foldable stickies, updated `/docs/index.html` and `README.md`, and hardened encrypted `.pnbak` vaults.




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

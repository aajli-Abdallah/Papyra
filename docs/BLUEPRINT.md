# Papyra — App Blueprint (v1.3.4)

Author: AAJLI Abdallah · ingenieur.aajli@gmail.com · github.com/aajli-Abdallah · aajli.com
As of 2026-10-17. Diagrams are written in Mermaid (they render on GitHub and in most Markdown viewers).

---

## 1. Vision and concept

Papyra is a free, lightweight Android PDF reader that lets you read in the direction you prefer, mark up pages, and keep every original file untouched.

### Purpose
- Find every PDF on the phone and list it in one place.
- Read comfortably: scroll up-down, left-right or right-left, with zoom.
- Mark up a page, then save the result as a new file.
- Search inside a document and share it in two taps.

### Who it is for
Students and professionals who read many PDFs on a phone, sign or highlight them, and send them on. The right-to-left reading mode also serves Arabic and Hebrew documents.

### Design principles
1. **The original is sacred.** No feature ever writes into the file you opened. Drawings exist only until saved as a copy or discarded.
2. **Modular by construction.** Each feature is a block. A block that crashes twice turns itself off and the rest of the app keeps working.
3. **Light.** No backend, no account, no ads, no analytics. Only AndroidX and Compose, plus one text library used only by search.
4. **Private.** The app never requests internet access. Nothing leaves the phone unless you share a file.
5. **Thumb-first.** Primary controls sit at the bottom of the screen; headers show status and quick actions.
6. **Calm but creative.** Deep indigo and amber, soft curves and leaf-shaped cards, never cluttered.

### Hard constraints
- Free plan: no paid services, no server, no paid SDKs.
- Each release is small: one or two features, added as new blocks.
- Progress is kept: every version builds on the previous one and ships with a changelog.

### Identity

| Item | Value |
| --- | --- |
| Name | Papyra (papyrus + page) |
| Tagline | Read every page, your way. |
| Logo | An open copyright ring around the letter A (the author's initial), white on indigo, amber crossbar and spark. See `docs/logo-preview.png` |
| Author | AAJLI Abdallah, ingenieur.aajli@gmail.com |
| Links | github.com/aajli-Abdallah, aajli.com |
| Package | com.aajli.pdfreader |
| Platform | Android 8.0 and up (API 26), target API 34 |
| Stack | Kotlin, Jetpack Compose, Material 3 |
| Current version | 1.3.4 (version code 7) |
| Copyright line | (c) 2026 AAJLI Abdallah. All rights reserved. Shown in the About tab and as a footer in the library. |

---

## 2. Feature map by version

| Version | What it added | Block(s) |
| --- | --- | --- |
| 1.3.4 | New logo built from the copyright mark (launcher icon, themed icon, splash, About). This blueprint now ships inside the project. Version 1.3.3 was skipped on purpose. | resources, docs |
| 1.3.2 | One button cycles the reading direction. The two freed slots became Go to page (type a number, or jump to the first or last page) and Night mode (soft dark pages that pause while drawing). | reader, gotopage, night |
| 1.3.1 | Search inside the PDF with page highlights, next and previous result, counter. Safer saving: the original is never altered, drawings are no longer shown on it, an unsaved-drawing prompt appears on exit, the copy is verified after saving, and you can open or share it. | search, annotate, reader |
| 1.3.0 | Drawing: pen, highlighter, eraser, 5 colors, 3 sizes, undo. Save a flattened copy, whole document or annotated pages only. | annotate |
| 1.2.0 | Pinch and double-tap zoom up to 4x, share through the Android share sheet, resume at the last page read. | reader, core |
| 1.0.0 | Scan the phone for PDFs and list them with thumbnails, three reading directions, About tab with copyright, splash screen, adaptive icon, indigo and amber design with a floating navigation bar. | library, reader, about |

---

## 3. Architecture

Papyra is a thin shell around independent blocks: any block can fail or be removed without taking the rest of the app down.

```mermaid
flowchart TB
  Shell["Shell: MainActivity, Root, PdfReaderApp"]
  subgraph Tabs["Tabs, built by FeatureRegistry"]
    Library["Library (tab)"]
    About["About (tab, never disabled)"]
  end
  subgraph Reader["Reader (host)"]
    Annotate["Annotate: pen, marker, eraser, save copy"]
    Search["Search: PdfBox-Android"]
    GoTo["Go to page"]
    Night["Night mode"]
  end
  Core["core: AppState, PdfDoc, PdfSharer, ReadingProgress, Jump, FeatureGuard, AppInfo"]
  UI["ui: theme, PapyraButton, ActionTile, headers"]
  Shell --> Library
  Shell --> About
  Shell -->|opened over the tabs| Reader
  Library --> Core
  Reader --> Core
  Reader --> UI
  About --> UI
```

### The blocks

| Block | Id | Where it appears | Auto-disabled after crashes | Depends on |
| --- | --- | --- | --- | --- |
| Library | library | Bottom tab | Yes | core |
| Reader | reader | Full screen over the tabs | Yes | core, ui |
| Annotate (drawing, save copy) | annotate | Pencil button, toolbar, drawing layer on pages | Yes | core, ui |
| Search | search | Magnifier button, search bar, highlights on pages | Yes | core, PdfBox-Android |
| Go to page | gotopage | Tile in the reader's bottom bar | Yes | ui |
| Night mode | night | Tile in the reader's bottom bar | Yes | ui |
| About | about | Bottom tab | Never (it holds the recovery switches) | core |

### Shell and core services
- **Shell:** MainActivity (splash, edge-to-edge, opens PDFs sent by other apps), Root (floating navigation, reader switch), PdfReaderApp (starts the crash guard, removes old drafts).
- **FeatureRegistry:** the only place where tab blocks are added or removed; each block is built inside a safety wrapper so a block that cannot start is skipped.
- **Core services, no screens:** AppState (which PDF is open), PdfDoc (page rendering with a lock and a memory cache), PdfSharer, ReadingProgress, Jump (a scroll request), FeatureGuard, AppInfo (author and copyright text).
- **ui:** the theme, the brand colors, shared components such as PapyraButton, ActionTile and the curved header.

### Dependency rules
1. Blocks never import each other. They share only core and ui.
2. The reader is the one host: it shows the optional blocks (annotate, search, go to page, night mode) and works without any of them.
3. Optional blocks report through small shared types, for example Jump, so search and go to page both scroll the reader without knowing each other.
4. Only the search block uses PdfBox-Android; the rest uses Android's built-in PdfRenderer.

### Crash guard
1. Every screen and overlay announces itself to FeatureGuard while it is on screen.
2. When the app crashes, the most recently announced block gets one crash recorded.
3. At the next launch, a block with 2 recorded crashes is switched off: its tab, button or tile no longer appears.
4. The About tab lists every block with its state and a Re-enable button; a re-enabled block returns after a restart.

Caught errors, such as a protected PDF in search, never count: they show a message instead.

### Page rendering pipeline
1. PdfDoc opens the file read-only and renders one page at a time (a lock keeps it safe).
2. Each page is rendered at screen width, or at 2x width once zoomed in beyond 1.25x, and kept in a cache sized to one eighth of the app's memory.
3. Compose draws the bitmap; layers sit on top in this order: search highlights, then the drawing layer.
4. Night mode inverts the page and both layers together; it pauses while you draw.

---

## 4. Navigation and screen map

Papyra has two tabs and one full-screen reader; everything else is a dialog or a mode inside the reader.

```mermaid
flowchart LR
  Splash["Splash"] --> Library["Library (tab)"]
  Library <--> About["About (tab)"]
  Library --> Reader["Reader"]
  Other["Other app: Open with Papyra"] --> Reader
  Reader --> Share["Share sheet"]
  Reader --> GoTo["Go to page dialog"]
  Reader --> Search["Search mode"]
  Reader --> Drawing["Drawing mode"]
  Drawing --> Save["Save as a new file"]
  Save --> Saved["Copy saved"]
  Saved -->|open the copy| Reader
```

### Screen inventory

| Screen | Reached from | Leads to |
| --- | --- | --- |
| Splash | Tap on the app icon | Library, after about 0.7 seconds |
| Library (tab) | Splash, bottom navigation | Reader, About, system file picker, system settings |
| About (tab) | Bottom navigation | Email app, browser (GitHub, website), module re-enable |
| Reader | Library card, + Open, Open with from another app, Open the copy after saving | Library (back), dialogs, share sheet |
| Search mode | Magnifier button in the reader header | Normal reading (Done or Back) |
| Drawing mode | Pencil button in the reader header | Save flow, normal reading (pencil or Back) |
| Go to page dialog | Go to page tile | Reader, scrolled to the page |
| Save flow dialogs | Save in the drawing toolbar, or Save as a new file in the unsaved dialog | Reader, or the new copy opened in a fresh reader |
| Unsaved drawing dialog | Back or the left arrow while a drawing is on screen | Save flow, Library (discard), Reader (keep editing) |

### Entry points to the reader
1. Tap a card in the library.
2. Tap + Open and choose a PDF in the system picker (works without file access permission).
3. Choose Papyra in Open with from another app, such as a mail or chat attachment.
4. Tap Open the copy after saving an annotated PDF.

### Back button rules
1. In drawing mode, Back stops drawing; the strokes stay on screen.
2. In search mode, Back closes the search and removes the highlights.
3. Otherwise Back leaves the reader. If a drawing is unsaved, a dialog asks first.

Only one of search and drawing can be on at a time: turning one on turns the other off.

---

## 5. Screen-by-screen specification

Every screen shares one look: a curved indigo header at the top, leaf-shaped cards, amber accents, and thumb-reachable controls at the bottom.

### Splash
- Indigo background with the Papyra logo: an open copyright ring around the letter A, with an amber crossbar and spark.
- Shown by the system at launch and held for about 0.7 seconds so the brand is visible.

### Library tab
- **Header:** the name Papyra and a subtitle (the number of PDFs found, or Your PDF library before access is granted). On the right: a round Rescan button (only with access) and an amber + Open button. Under them, a rounded search field with a clear cross (only with access).
- **PDF card:** an amber bookmark edge, a first-page thumbnail (a PDF label until it loads), the file name without the extension (two lines at most), size and date, a Resume chip with the page number when you have read it before, and a round share button on the right.
- **Permission state:** a gradient circle with a folder, the title Let Papyra find your PDFs, a short explanation and an Allow access button.
- **Other states:** a spinner while the first scan runs, a warning illustration with the message if the scan fails, and No PDF found when the search matches nothing.
- **Footer:** the copyright line at the end of the list.

### Floating navigation
- A rounded pill that floats above the content with two items, Library and About.
- The selected item expands into a gradient capsule with its label; the other shows only its icon.
- It disappears while the reader is open.

### About tab
- **Header:** the logo tile (indigo with an amber border), the name, the tagline Read every page, your way, and an amber version chip.
- **Copyright card:** the copyright line and Designed and developed by AAJLI Abdallah.
- **Link rows:** Email, GitHub and Website, each a rounded row with an icon, the address and a chevron.
- **Modules card:** one row per block with a green or red dot and its state, and a Re-enable button on any disabled block.

### Reader
- **Header:** a round Back button, the file name with a second line Page X / N (plus an amber unsaved drawing note when strokes exist), then round buttons for search, drawing and share. The search and drawing buttons turn amber while active and are hidden if their block is disabled.
- **Pages (vertical):** pages stacked with rounded corners, a soft shadow, and a 12 dp gap, on a dark background.
- **Pages (horizontal):** one page per screen, centered, snapping into place; the right-to-left mode reverses the order.
- **Bottom panel:** a rounded sheet with three possible contents: reading controls, the search bar, or the drawing toolbar.
- **Reading controls:** a thin amber progress bar for the position in the document, and three equal tiles: Direction, Go to page, Night mode.

### Reader tiles

| Tile | Shows | Looks different when |
| --- | --- | --- |
| Direction | An arrow and the current direction: Vertical, Left to Right or Right to Left | Never; the label changes on each tap |
| Go to page | A hash sign and the label Go to page | Hidden if the block is disabled |
| Night mode | A moon and Night mode | Filled with the gradient and labelled Night: on when active; hidden if disabled |

### Search bar
- A thin progress line while the document is being read.
- A rounded text field (Search in this PDF) with a clear cross.
- A counter: 3/12, three dots while working, 0 when nothing matches, a plus sign after the number while still searching.
- Previous and next round buttons (dimmed with no results) and a Done button.
- A status line below: No results, a scanned-PDF message, or an unavailable message.

### Drawing toolbar
- **Row 1:** a three-part pill with pen, highlighter and eraser; an undo button (dimmed when there is nothing to undo); an amber Save button.
- **Row 2 (pen or highlighter):** five color dots (black, blue, red, green, yellow, the selected one ringed in amber) and three size dots.
- **Row 2 (eraser):** the hint Touch a stroke to erase it.

### Dialogs

| Dialog | Content | Buttons |
| --- | --- | --- |
| Go to page | Page count and current page, a digits-only field with the range, a red error when out of range | First page, Last page, Cancel, Go |
| Save as a new file | Reassurance that the original stays unchanged, a warning above 60 pages | Whole document with its page count, Annotated pages only with its count, Cancel |
| Saving | Page counter and progress bar | Cancel |
| Copy saved | File name, two verification lines | Open the copy, Share the copy, Done |
| Could not save | The reason, with advice when memory ran out | Close |
| Unsaved drawing | The drawing is not saved and the original is unchanged | Save as a new file, Discard the drawing, Keep editing |

---

## 6. Interaction catalog

Every control in Papyra has one clear result; long-press is deliberately unused for now and is kept free for text selection later.

### Library

| Action | Result |
| --- | --- |
| Tap + Open | The system file picker opens, filtered to PDFs. The chosen file opens in the reader, no permission needed. |
| Tap Allow access | Android 11 and up: the All files access settings page for Papyra. Android 10 and below: the standard permission dialog. |
| Return to the app | The library rescans automatically, so a freshly granted permission or a new file shows up. |
| Tap Rescan | The list is rebuilt from the phone's media index, newest first. |
| Type in the search field | The list filters live by file name, ignoring case. The cross clears it. |
| Tap a card | The reader opens at the last page you read in that file. |
| Tap the share button on a card | The PDF is copied to temporary storage and the Android share sheet opens (WhatsApp, email, Drive and so on). A failure shows a short message. |
| Tap a navigation item | Switches between Library and About. |
| Scroll | Standard list scrolling; the floating navigation stays in place. |

### About

| Action | Result |
| --- | --- |
| Tap Email | The mail app opens a new message to the author. |
| Tap GitHub or Website | The browser opens the page. |
| Tap Re-enable on a block | The crash count is cleared; the block comes back after the next app start. |

### Reader header

| Action | Result |
| --- | --- |
| Tap Back, or press the system Back | Leaves the reader; asks first if a drawing is unsaved. |
| Tap the magnifier | Opens the search bar and turns drawing off. Tapping again closes it and removes the highlights. |
| Tap the pencil | Turns drawing on or off and closes search. |
| Tap the share arrow | Shares the original PDF through the share sheet. |

### Reading gestures

| Gesture | Vertical mode | Horizontal modes |
| --- | --- | --- |
| One-finger drag | Scrolls up or down | Swipes to the neighbor page and snaps; reversed in right-to-left mode |
| Pinch | Zooms from 1x to 4x around your fingers | Same |
| Double tap | Zooms to 2.5x at the tap point; again returns to 1x | Same |
| Drag while zoomed | Up and down scroll, left and right pan | Pans the page in every direction; page swiping waits until zoom is back at 1x |
| Zoom beyond 1.25x | Visible pages are re-rendered sharper | Same |

### Bottom tiles

| Action | Result |
| --- | --- |
| Tap Direction | Cycles Vertical, Left to Right, Right to Left, then Vertical again. Keeps your page, resets zoom, and remembers the choice. |
| Tap Go to page | A dialog opens with the keyboard ready. Type a number and press Go or the keyboard's Go key; the field accepts digits only and shows red outside the range. |
| Tap First page or Last page | Jumps at once to page 1 or the final page. |
| Tap Night mode | Switches the soft dark view on or off and remembers it. It pauses by itself in drawing mode. |

### Search

| Action | Result |
| --- | --- |
| Type | After a 350 ms pause the search starts. Hits are highlighted as pages are read and the first one is selected and shown. |
| Tap the down arrow or the keyboard's search key | Goes to the next result and scrolls to it; wraps from last to first. |
| Tap the up arrow | Goes to the previous result; wraps from first to last. |
| Tap the cross in the field | Clears the text and the results. |
| Tap Done, the magnifier, or Back | Closes the search and removes the highlights. |

### Drawing

| Action | Result |
| --- | --- |
| One-finger drag | Draws with the pen or the highlighter. A single tap leaves a dot. One finger never scrolls while drawing. |
| Put a second finger down | The stroke in progress is dropped and the gesture becomes zoom and scroll. |
| Eraser: touch or drag | Every stroke the finger passes over, within about 22 dp, is removed. |
| Tap Undo | Reverts the last stroke or the last erase gesture, up to 100 steps. |
| Choose a color or size | Applies to the next strokes only; existing strokes keep theirs. |
| Double tap | Does nothing while drawing, so a quick dot never zooms. |
| Tap Save | Shows Draw something first if the page is empty; otherwise starts the save flow. |
| Horizontal modes | Pages cannot be swiped while drawing; tap the pencil to leave drawing mode first. |

### Save flow and leaving

| Action | Result |
| --- | --- |
| Choose Whole document or Annotated pages only | The system Save as screen opens with the name original-annotated.pdf; you pick folder and name. |
| Dismiss the Save as screen | Back to the reader, nothing changed. |
| Cancel while saving | Stops at once and deletes the partly written file. |
| Saving ends | The new file is reopened and checked, and the original's size is compared before and after. |
| Open the copy | The new PDF opens in a fresh reader; the drawing is cleared from the original's view. |
| Share the copy | The share sheet opens with the new file. |
| Done | Closes the dialog and clears the drawing from the original's view. |
| Leave with an unsaved drawing: Save as a new file | Runs the save flow, then leaves the reader. |
| Leave with an unsaved drawing: Discard | Clears the drawing and leaves. |
| Leave with an unsaved drawing: Keep editing | Stays in the reader. |

### From outside the app

| Event | Result |
| --- | --- |
| Open with Papyra from another app | The reader opens that PDF directly. |
| Rotate the phone | The layout adapts without restarting; your page and mode are kept. |
| Phone theme changes | The app follows light or dark mode; the reader stays dark. |

---

## 7. Key user flows

### First launch and finding PDFs
1. The splash appears, then the Library with the Let Papyra find your PDFs illustration.
2. The user taps Allow access. Android 11 and up opens the All files access page; the user switches Papyra on and returns.
3. On return the library scans automatically and lists every PDF, newest first, with thumbnails loading one by one.
4. If the user prefers not to grant access, + Open still opens any single PDF.

### Open and read
1. Tap a card. The reader opens, shows a spinner, then the page where the user stopped last time (page 1 for a new file).
2. Reading position is saved on every page change, per file.
3. The Direction tile changes how pages scroll at any moment; the current page is kept.
4. Back returns to the library; the card now carries a Resume chip.

### Zoom
1. Pinch with two fingers, or double tap on a spot to jump to 2.5x there.
2. Beyond 1.25x the visible pages are redrawn at twice the width so text stays sharp.
3. Drag to look around; in horizontal modes page swiping is paused while zoomed.
4. Double tap again, or pinch back to 1x, to return to normal.

### Share
1. Tap the share arrow in the reader header, or on a library card.
2. Papyra copies the PDF to temporary storage, keeping its name, and exposes it through a private file provider.
3. The Android share sheet opens; the receiving app, such as WhatsApp or email, gets a readable file.
4. The temporary copy is deleted the next time something is shared.

### Draw and save a copy
1. Tap the pencil. The bottom panel becomes the drawing toolbar; pages stop scrolling under one finger.
2. Draw with the pen or highlighter; erase or undo mistakes. The header shows an amber unsaved drawing note.
3. Tap Save, then choose Whole document or Annotated pages only.
4. In the system Save as screen, pick the folder and name (the suggestion is original-annotated.pdf).
5. A progress dialog shows the page being processed; Cancel stops and deletes the partial file.
6. Papyra reopens the new file, checks that it is readable with the right page count, and confirms that the original's size did not change.
7. The user opens the copy, shares it, or taps Done. The drawing disappears from the original's view.

### Search
1. Tap the magnifier and type. The keyboard search key moves to the next result.
2. Pages are read on demand; hits are highlighted and the first is shown at once.
3. The counter, the arrows and the progress line show how far the document has been read.
4. A scanned PDF reports that no text was found; a protected PDF reports that search is unavailable.
5. Done removes the highlights and returns to the reading controls.

### Leave with an unsaved drawing
1. Press Back, or the left arrow, while strokes are on screen.
2. A dialog explains that the drawing is not saved and the original has not changed.
3. Save as a new file runs the save flow and then leaves; Discard clears and leaves; Keep editing stays.

### Crash recovery
1. A block crashes twice (for example the drawing layer). The app restarts normally.
2. On the next launch that block is switched off: its button or tile is gone and the reader still works.
3. In About, the block shows a red dot and Re-enable. After re-enabling and restarting, it returns.

---

## 8. States and edge cases

| Situation | What the user sees | What happens underneath |
| --- | --- | --- |
| No file access granted | Illustration with Allow access; + Open still works | The scan is not attempted |
| Access granted, no PDF on the phone | Subtitle 0 PDF, then No PDF found | An empty result is a normal state |
| First scan running | A spinner under the header | Scan runs off the main thread |
| Scan fails | Warning illustration with the reason | The error is caught; Rescan retries |
| Thumbnail cannot be made | The PDF label stays on the card | At most 2 thumbnails render at once; a failure only skips that card |
| Corrupt PDF | Error message in the page area; Back works | The open attempt is caught |
| Password-protected PDF | Error message when opening; search says it is unavailable | The renderer refuses protected files |
| Scanned PDF (pictures only) | Reads normally; search says No text found | Nothing to extract; text selection and OCR are not part of this version |
| Very large PDF | Pages appear as you scroll; first search shows a progress line | Pages are rendered and read on demand and cached |
| Whole-document save of a large PDF | Warning above 60 pages; a memory message if it fails | Pages are processed one at a time; the partial file is deleted on failure |
| Save cancelled or fails | Dialog says what happened | The half-written file is removed; the original is untouched |
| Original size cannot be compared | Verification line says it could not confirm | Never blocks the save; the original is only read |
| Share fails | A short Cannot share this file message | The temporary copy is discarded |
| Search finds nothing | No results under the field | An empty result is normal |
| Save with an empty page | Draw something first | The save flow does not start |
| Reader block disabled after crashes | Tapping a card shows a message pointing to About | Opening from another app behaves the same |
| Drawing, search, go to page or night block disabled | Its button or tile is missing; everything else works | The reader hides what it cannot host |
| Phone rotated | Layout adapts, page and zoom state kept | The screen handles the change itself, no restart |
| Mixed or rotated page sizes | Each page keeps its own proportions | Pages are laid out from their real aspect ratio |
| Drawing while zoomed | Allowed: one finger draws, two fingers move the view | Strokes are stored relative to the page, so zoom never shifts them |
| Android 10 and below | Standard permission dialog instead of the settings page | Same scan, same list |
| Dark or light phone theme | Tabs follow the theme; the reader is always dark | Night mode is a separate page-level choice |

---

## 9. Data, storage and permissions

### What is stored, and where

| Data | Stored in | Lives until |
| --- | --- | --- |
| Last page read, per PDF | Private app settings (reading progress) | App data is cleared |
| Reading direction | Private app settings (reader) | App data is cleared |
| Night mode on or off | Private app settings (night) | App data is cleared |
| Crash counts per block | Private app settings (feature guard) | Re-enable in About, or app data cleared |
| Page images | Memory cache, one eighth of the app's memory | The app closes |
| Library thumbnails | Memory cache, about 8 MB | The app closes |
| Search text of the open PDF | Memory only | The reader closes |
| Drawings | Memory only | You save a copy, discard them, or leave |
| Temporary share copy | App cache folder, replaced at every share | The next share, or the system cleans the cache |
| Annotated copy you save | The folder you choose in the system Save as screen | You delete it |
| Original PDFs | Where they already were | Never modified by Papyra |

Drafts that version 1.3.0 saved next to the original are deleted at the first launch of later versions.

### Permissions

| Permission | Why | If refused |
| --- | --- | --- |
| Read external storage (Android 12L and below) | List the PDFs on the phone | Use + Open instead |
| All files access (Android 11 and up) | List PDFs from every folder | Use + Open instead |
| Internet | Not requested | Not applicable |
| Camera, microphone, location, contacts | Not requested | Not applicable |

### What leaves the phone
Nothing, unless you share a file or open a link in About. Text search runs entirely on the device through PdfBox-Android.

---

## 10. Design system

### Logo
An open copyright ring (a circle left open on the right, like the C of the copyright sign) around the letter A, the author's initial. White strokes on indigo; the crossbar of the A is amber, and an amber spark sits in the opening of the ring. It is drawn in code (one vector file), so it is tiny and works as the adaptive launcher icon, the themed monochrome icon, the splash icon and the About tab logo.

### Colors

| Role | Value | Used for |
| --- | --- | --- |
| Indigo | #2B2F77 | Brand base, splash, launcher icon background |
| Violet | #5B4FD6 | Gradient end for buttons, selected items, headers |
| Header gradient | #1F2262 to #5B4FD6 | Top header on every screen |
| Amber | #FFB300 | Accent: Open button, progress, crossbar and spark of the logo, ringed selection |
| Light theme | Background #F5F4FF, surface white, text #1B1B33, muted #7C7FA8 | Library and About in light mode |
| Dark theme | Background #0F1020, surface #1A1B30, text #E6E6F5, muted #9396BD | Library and About in dark mode |
| Reader background | #14152B | Always dark, in both themes |
| Ink palette | #111111, #1E5BFF, #E53935, #2E7D32, #FFD600 | Pen and highlighter colors |
| Search highlights | Yellow at 40% for hits, orange at 55% for the current hit | Result marks on pages |

### Shapes
- **Leaf:** corners of 28 dp on two opposite sides and 8 dp on the others, for cards and dialogs.
- **Pill:** fully rounded, for buttons, the search field, the tool switch and the floating navigation.
- **Curved header:** a soft convex bottom edge on the library and About; rounded 28 dp bottom corners in the reader.
- **Bottom sheet:** 28 dp rounded top corners in the reader.
- **Tile:** a small leaf shape with 20 dp and 8 dp corners for the reader's action tiles.

### Components

| Component | Variants and rules |
| --- | --- |
| Button (PapyraButton) | Primary gradient, Accent amber, Ghost outline; regular or compact |
| Round icon button | Translucent on headers; amber when its mode is active |
| Action tile | Glyph above label; filled with the gradient when active |
| Search field | Translucent pill on the header; plain pill in the bottom sheet |
| Floating navigation | Pill with a gradient capsule behind the selected item |
| PDF card | Leaf card with an amber edge, thumbnail, title, details, resume chip, share button |
| Illustration | A gradient circle with an amber ring, a title and a line of text, for empty and error states |
| Segmented tools | A pill holding three options; the selected one is filled |

### Typography and motion
- System font throughout; names are bold, the app title extra bold, labels in the 11 to 13 sp range, body at the standard size.
- Motion is light: the selected navigation item expands smoothly, pages snap into place, the splash holds briefly. No decorative animation.

### Accessibility
- Icon-only buttons carry spoken descriptions, and tappable items declare their role.
- Night mode and the dark reader help in low light.
- Known gap: some round buttons are 36 to 40 dp, below the 48 dp touch target guideline; enlarging them is on the improvement list.

---

## 11. Quality, risks and roadmap

The code was written and packaged without being run on a device in the development environment, so every release needs the test pass below on an emulator or phone before it is trusted.

### Release test pass
1. Library: grant access, rescan, search by name, open with + Open, share from a card.
2. Reader: all three directions, resume at the last page, zoom by pinch and double tap in each direction, rotate the phone.
3. Tiles: Direction cycles correctly, Go to page accepts and rejects numbers, Night mode survives a restart.
4. Search: a word with several hits, a word with an accent, a scanned PDF, a protected PDF.
5. Drawing: each tool, undo, two-finger zoom while drawing, Save as a new file, then confirm the original has no drawing and the same size and date.
6. Edge cases: a PDF of 100 pages or more, a corrupt file, refusing the file access permission.
7. Crash guard: force a block to fail twice and check that its button disappears and returns after Re-enable.
8. Logo: check the launcher icon (round and square masks), the themed icon on Android 13 and up, the splash, and the About header.

Suggested next step for quality: add automated tests for the pure logic first (zoom math, search matching, undo and erase), then a small set of screen tests.

### Known risks and limits

| Risk or limit | Effect | Plan |
| --- | --- | --- |
| All files access is a sensitive permission | Phones warn about it; Google Play reviews it strictly | Replace it with a pick-your-folders step |
| The saved copy is flattened | Copy has no selectable text, is larger, and is rendered at about 130 dpi | Real annotations in a later version |
| Whole-document save of a big PDF | Can run out of memory | Warning above 60 pages; Annotated pages only |
| Search highlight position | Unusual page boxes or rotations may place a highlight slightly off; not yet verified on many files | Test with varied PDFs and adjust |
| Right-to-left and special letter forms in search | Some documents may match differently | Test with Arabic and Hebrew samples |
| No text selection or copy | Text cannot be copied from a page | Planned |
| Small touch targets | Some buttons are below 48 dp | Enlarge in a polish release |
| Crash guard is a heuristic | The block active at the crash is blamed, which may not be the real cause | Keep optional blocks small and separate |
| Search adds a library | App is several MB larger | Accepted for the value of search |

### Roadmap

| Candidate | Difficulty out of 10 | Notes |
| --- | --- | --- |
| Favorites and Recent files | 3 | Saved list on the phone, a new tab or a row on top of the library |
| Keep screen on while reading | 1 | One setting, no new permission |
| Print | 3 | Uses Android's built-in print service |
| Bookmarks | 4 | Extends the resume storage |
| Folder picker instead of All files access | 5 | Removes the scary permission warning |
| Rename or delete a PDF | 5 | Needs careful permission handling on new Android versions |
| Select and copy text | 8 | Reuses the search block's text positions; long-press is already kept free |
| Keep text in the saved copy (real annotations) | 8 | Needs a heavier PDF library |
| OCR for scanned PDFs | 8 | On-device recognition, adds size |

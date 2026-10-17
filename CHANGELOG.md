# Changelog

## 1.3.4  (1.3.3 skipped on purpose)
- New logo built from the copyright mark: an open "(c)" ring around the author's initial A, white on indigo,
  with an amber crossbar and an amber spark in the opening. Used by the launcher icon (adaptive + themed),
  the splash screen and the About tab. Preview: docs/logo-preview.png.
- The full app blueprint (concept, architecture, every screen and interaction, flows, edge cases, roadmap)
  now ships inside the project: docs/BLUEPRINT.md.

## 1.3.2
- Reading direction is now ONE button: tap to cycle vertical -> left to right -> right to left.
  The two other slots of the bottom bar became two new blocks:
  - Go to page: type a page number, or jump to the first / last page.
  - Night mode: soft dark view of the pages (drawings and search highlights included); pauses while drawing.
- Both blocks are independent (`features/gotopage`, `features/nightmode`). If one crashes twice it is disabled and its
  tile disappears; the direction button and the reader keep working. Listed in the About tab.
- `Jump` moved to `core`, so search and go-to-page share the reader's scroll request without depending on each other.

## 1.3.1
- Search in the PDF: 🔍 in the reader. Results are highlighted on the page (current hit in orange), with
  next / previous, a result counter, accent- and case-insensitive matching, and progress on big files.
  Scanned (image-only) and password-protected PDFs get a clear message instead of an error.
- The original PDF is never altered, and drawings no longer appear on it when you reopen it.
  Drawings now exist only until you save a copy or discard them (the v1.3.0 auto-saved drafts are gone).
- Leaving the reader with an unsaved drawing asks: save as a new file / discard / keep editing.
- "Save as a new file": you pick the folder and the name; the copy is re-opened and checked
  (readable, right page count) and the app confirms that the original file is unchanged.
  After saving you can open or share the copy directly.
- Modular: search is `features/search` (uses PdfBox-Android only there); if it crashes twice it is disabled.

## 1.3.0
- Draw on a PDF: pen, highlighter, eraser (touch a stroke to remove it), 5 colors, 3 sizes, undo.
  One finger draws, two fingers zoom/scroll. Works in all 3 reading directions and while zoomed.
- Save a copy: pick where to save (system "save as"), full document or annotated pages only, with progress and cancel.
  The copy is flattened (pages become images + your drawing); the original is never modified.
- Drawings are autosaved as drafts, so leaving the page never loses them.
- Modular: the drawing block is `features/annotate`; if it crashes twice it is disabled and the reader keeps working.

## 1.2.0
- Zoom: pinch (1x-4x), double-tap to zoom in/out, pan while zoomed. Works in all 3 reading directions.
  Pages are re-rendered sharper when zoomed.
- Share: send a PDF through WhatsApp, e-mail, Drive, Bluetooth... (button in the reader and on every library card).
- Resume: Papyra remembers the last page of every PDF, reopens there, and shows "Resume · page N" in the library.

## 1.0.0
- PDF scan + library, 3 scroll directions, About / copyright, splash + icon, redesigned UI.

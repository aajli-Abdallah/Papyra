# Papyra

<p align="center">
  <img src="docs/logo-preview.png" alt="Papyra Logo" width="160" />
</p>

<p align="center">
  <strong>Read every page, your way. Offline-first, privacy-focused Android PDF reader with non-destructive annotations.</strong>
</p>

<p align="center">
  <a href="https://github.com/aajli-Abdallah/Papyra/releases/tag/v1.3.4"><img src="https://img.shields.io/badge/Release-v1.3.4-indigo.svg" alt="Version 1.3.4" /></a>
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9334)-blue.svg" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20Material%203-blueviolet.svg" alt="Jetpack Compose & Material 3" />
  <img src="https://img.shields.io/badge/Internet-0%20Permissions%20(100%25%20Private)-success.svg" alt="No Internet Required" />
  <img src="https://img.shields.io/badge/License-Copyright%20%C2%A9%202026-amber.svg" alt="Copyright AAJLI Abdallah" />
</p>

---

**Papyra** (*papyrus* + *page*) is a free, modern, and lightweight Android PDF reader engineered for comfort, privacy, and control. It lets you read in any orientation (including native right-to-left for Arabic and Hebrew documents), mark up pages freely without ever touching the original file, search text across complex documents, and jump between pages effortlessly.

Built from scratch with **Kotlin**, **Jetpack Compose**, and **Material 3**, Papyra operates on a crash-isolated modular block architecture with zero backend, zero trackers, zero ads, and zero network calls.

---

## 📖 Table of Contents
- [Highlights & Principles](#-highlights--principles)
- [Key Features](#-key-features)
  - [Multi-Directional Reading](#-multi-directional-reading)
  - [Smooth Zoom & Pan](#-smooth-zoom--pan)
  - [Non-Destructive Annotation & Safe Export](#-non-destructive-annotation--safe-export)
  - [In-Document Text Search](#-in-document-text-search)
  - [Night Mode & Navigation Tiles](#-night-mode--navigation-tiles)
- [Design & User Experience](#-design--user-experience)
- [Privacy & Offline First](#-privacy--offline-first)
- [Technical Architecture](#-technical-architecture)
- [Documentation & Blueprint](#-documentation--blueprint)
- [Changelog & Releases](#-changelog--releases)
- [Roadmap](#-roadmap)
- [Author](#-author)

---

## 💡 Highlights & Principles

- **The Original is Sacred:** No feature ever alters or overwrites the original PDF. Annotations exist in memory until you choose to export an annotated copy or discard them.
- **Crash-Isolated Modularity (`FeatureGuard`):** Every major capability is an isolated block. If an optional block encounters an unhandled crash twice, `FeatureGuard` automatically disables it on subsequent launches while the core reader continues running smoothly.
- **100% Offline & Private:** Zero internet permission requested (`INTERNET` is not in the manifest). Text search runs entirely on-device via `PdfBox-Android`; rendering uses Android's native `PdfRenderer`.
- **Thumb-First Ergonomics:** Controls and action tiles sit comfortably within thumb reach along the bottom panel, complemented by soft curved indigo headers and leaf-shaped surfaces.

---

## 🎯 Key Features

### 🔄 Multi-Directional Reading
- **One-Tap Direction Switcher:** Cycle smoothly between **Vertical** scrolling, **Left-to-Right**, and **Right-to-Left** (RTL).
- **First-Class RTL Support:** Native page snapping and ordering for Arabic, Hebrew, and right-to-left documents.
- **Reading Progress Memory:** Automatically saves your exact reading position per file and resumes instantly with a `"Resume · Page N"` badge in the library.

### 🔍 Smooth Zoom & Pan
- **Pinch-to-Zoom:** Fluid zoom scaling from **1.0x to 4.0x**.
- **Double-Tap Quick Zoom:** Instantly jumps to **2.5x** centered at the tap point; a second double-tap returns to `1.0x`.
- **Dynamic Re-rendering:** Pages dynamically re-render at 2x resolution when zoomed beyond `1.25x` for sharp typography.

### ✏️ Non-Destructive Annotation & Safe Export
- **Drawing Suite:** Pen, translucent highlighter, and touch-to-delete eraser with 5 ink colors (Black, Blue, Red, Green, Yellow) and 3 stroke sizes.
- **Smart Undo & Two-Finger Navigation:** Up to 100-step undo stack; draw with one finger while zooming and panning with two fingers.
- **Guaranteed File Integrity:** Export a flattened copy (**Whole Document** or **Annotated Pages Only**). Papyra verifies readability and page counts on the new copy and confirms the original file size remained untouched.

### 🔎 In-Document Text Search
- **On-Device Search:** Powered by `PdfBox-Android` directly on device with case-insensitive and accent-insensitive matching.
- **Live Match Navigation:** Previous/next navigation with match counter (e.g., `3/12`), soft yellow highlights, and vivid orange active hit emphasis.
- **Graceful Detection:** Clear messages for scanned (image-only) and password-protected PDFs.

### 🌙 Night Mode & Navigation Tiles
- **Soft Night Mode:** High-contrast dark rendering layer for night reading that intelligently pauses while drawing.
- **Go To Page:** Direct page input dialog with boundary checking and one-tap **First Page** / **Last Page** shortcuts.
- **Quick Share:** Share original or annotated PDFs via the Android share sheet in two taps.

---

## 🎨 Design & User Experience

- **Color Identity:** Deep indigo (`#2B2F77`), soft violet gradients (`#5B4FD6`), and vibrant amber accents (`#FFB300`) with adaptive light and dark themes.
- **Custom Emblem:** Open copyright ring circling the author's initial **A**, crowned with an amber spark, used across adaptive/themed launcher icons, splash screen, and the About tab.
- **Bottom-Bar Ergonomics:** Leaf-shaped surfaces and bottom-anchored action tiles designed for one-handed use.

---

## 🔒 Privacy & Offline First

Papyra requests **zero internet permissions** (`INTERNET` is absent from `AndroidManifest.xml`). No third-party analytics, crash reporters, ads, or cloud services are used. All PDF rendering, text indexing, and annotation flattening run 100% locally on your device.

---

## 🏗️ Technical Architecture

- **Language:** Kotlin (JVM 17)
- **UI Toolkit:** Jetpack Compose with Material 3
- **Architecture Pattern:** Crash-isolated modular block architecture (`core/`, `features/library`, `features/reader`, `features/annotate`, `features/search`, `features/gotopage`, `features/nightmode`, `features/about`)
- **PDF Engines:** Android native `PdfRenderer` + `PdfBox-Android` (isolated in `features/search`)
- **Fault Tolerance:** `FeatureGuard` automatic crash-loop protection with one-tap recovery in the About tab
- **SDK Target:** Minimum SDK 26 (Android 8.0) &middot; Target SDK 34 (Android 14)

---

## 📚 Documentation & Blueprint

Technical blueprint and visual assets are maintained in [`docs/`](docs/):
- [`docs/BLUEPRINT.md`](docs/BLUEPRINT.md) &ndash; Complete concept, modular architecture, screen flows, edge cases, and roadmap.
- [`docs/logo-preview.png`](docs/logo-preview.png) &ndash; High-resolution preview of the Papyra emblem.

---

## 📦 Changelog & Releases

For detailed change notes across all versions, see [CHANGELOG.md](CHANGELOG.md).

Releases are available under GitHub [Releases](https://github.com/aajli-Abdallah/Papyra/releases):
- [Papyra v1.3.4](https://github.com/aajli-Abdallah/Papyra/releases/tag/v1.3.4) &ndash; Custom copyright-inspired emblem, adaptive/themed icon, and full `docs/BLUEPRINT.md`.
- **v1.3.2:** One-tap direction switcher, Go To Page tile, and Night Mode tile.
- **v1.3.1:** On-device text search (`PdfBox-Android`), verified non-destructive copy export.
- **v1.3.0:** Pen, highlighter, eraser, undo stack, and flattened copy export.

---

## 🗺️ Roadmap

- [x] **v1.0.0 – v1.2.0:** Core library, multi-directional reader (Vertical, LTR, RTL), pinch & double-tap zoom.
- [x] **v1.3.0 – v1.3.2:** Non-destructive annotations, on-device text search, Go To Page, Night Mode, `FeatureGuard` isolation.
- [x] **v1.3.4:** Custom emblem branding, adaptive themed icon, and complete `docs/BLUEPRINT.md`.
- [ ] **Future:** Bookmarks/outline viewer and additional modular reader tools.

---

## 👤 Author

**AAJLI Abdallah**  
- 📧 Email: [ingenieur.aajli@gmail.com](mailto:ingenieur.aajli@gmail.com)  
- 🐙 GitHub: [@aajli-Abdallah](https://github.com/aajli-Abdallah)  
- 🌐 Website: [aajli.com](https://aajli.com)  

© 2026 AAJLI Abdallah. All rights reserved.

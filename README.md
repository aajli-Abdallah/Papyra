# Papyra

<p align="center">
  <img src="docs/logo-preview.png" alt="Papyra Logo" width="160" />
</p>

<p align="center">
  <strong>Read every page, your way.</strong>
</p>

<p align="center">
  <a href="https://github.com/aajli-Abdallah/Papyra/releases/tag/v1.3.4"><img src="https://img.shields.io/badge/Release-v1.3.4-indigo.svg" alt="Version 1.3.4" /></a>
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9334)-blue.svg" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20Material%203-blueviolet.svg" alt="Jetpack Compose & Material 3" />
  <img src="https://img.shields.io/badge/Internet-0%20Permissions%20(100%25%20Private)-success.svg" alt="No Internet Required" />
  <img src="https://img.shields.io/badge/License-Copyright%20%C2%A9%202026-amber.svg" alt="Copyright AAJLI Abdallah" />
</p>

---

## 📖 Overview

**Papyra** (*papyrus* + *page*) is a free, modern, and lightweight Android PDF reader engineered for comfort, privacy, and control. It lets you read in any orientation (including native right-to-left for Arabic and Hebrew documents), mark up pages freely without ever touching the original file, search text across complex documents, and jump between pages effortlessly.

Built from scratch with **Kotlin**, **Jetpack Compose**, and **Material 3**, Papyra operates on a crash-isolated modular block architecture with zero backend, zero trackers, zero ads, and zero network calls.

---

## 🌟 Core Philosophy & Design Principles

1. **The Original is Sacred**: No feature ever alters or overwrites the original PDF. Annotations exist in memory until you choose to export an annotated copy or discard them.
2. **Modular by Construction**: Every major capability is an isolated block. If an optional block encounters an unhandled crash twice, `FeatureGuard` automatically disables it on subsequent launches while the reader and core continue running smoothly.
3. **100% Private & Light**: Zero internet permission requested (`INTERNET` is not in the manifest). No third-party analytical SDKs or paid services. Text search runs entirely on-device via PdfBox-Android; rendering utilizes Android's native hardware-accelerated `PdfRenderer`.
4. **Thumb-First Ergonomics**: Controls and action tiles sit comfortably within thumb reach along the bottom panel, complemented by soft curved indigo headers and leaf-shaped surfaces.
5. **Calm, Distinctive Aesthetics**: Deep indigo (`#2B2F77`), soft violet gradients (`#5B4FD6`), and vibrant amber accents (`#FFB300`) with smooth adaptive light and dark themes.

---

## ✨ Features

### 🔄 Multi-Directional Reading
- **One-Tap Direction Switcher**: Cycle smoothly between **Vertical** scrolling, **Left-to-Right**, and **Right-to-Left** (RTL).
- **First-Class RTL Support**: Native page snapping and ordering for Arabic, Hebrew, and right-to-left documents.
- **Reading Progress Memory**: Automatically saves your exact reading position per file; resumes instantly with a "Resume · Page N" badge in the library.

### 🔍 Smooth Zoom & Pan
- **Pinch-to-Zoom**: Fluid zoom scaling from **1.0x to 4.0x**.
- **Double-Tap Quick Zoom**: Instantly jumps to **2.5x** centered at the tap point; a second double-tap returns to 1.0x.
- **Dynamic Re-rendering**: Pages dynamically re-render at 2x resolution when zoomed beyond 1.25x for sharp, crystal-clear typography.

### ✏️ Non-Destructive Annotation & Safe Export
- **Drawing Suite**: Pen, translucent highlighter, and touch-to-delete eraser.
- **Palette & Sizing**: 5 curated ink colors (Black, Blue, Red, Green, Yellow) and 3 stroke sizes.
- **Smart Undo**: Multi-step undo stack (up to 100 steps) for drawing and erasing actions.
- **Two-Finger Navigation**: Draw with one finger; zoom and pan seamlessly with two fingers without leaving ink.
- **Guaranteed File Integrity**: Export your work as a flattened copy—choose between **Whole Document** or **Annotated Pages Only**. Papyra verifies readability and page counts on the new copy and confirms the original's byte size remained completely untouched.

### 🔎 In-Document Text Search
- **On-Device Search**: Powered by `PdfBox-Android` directly on device.
- **Live Match Navigation**: Case-insensitive and accent-insensitive matching with previous/next navigation and a match counter (e.g., `3/12`).
- **Visual Page Highlights**: Hits are marked on pages in soft yellow (40%), with current active hit emphasized in vivid orange (55%).
- **Graceful Detection**: Clear, friendly messages for scanned (image-only) and password-protected files.

### 🌙 Soft Night Mode & Navigation Tiles
- **Night Mode**: Comfortable high-contrast dark theme for night reading; intelligently pauses while drawing.
- **Go To Page**: Fast dialog with direct page input, boundary checking, and one-tap shortcuts to **First Page** or **Last Page**.
- **Quick Share**: Share original or annotated PDFs via the system share sheet (WhatsApp, Email, Drive, etc.) in two taps.

---

## 🏛️ Modular Architecture

Papyra uses a micro-modular architecture where components function as decoupled blocks connected via a thin application shell and shared contracts:

```mermaid
flowchart TB
  Shell["Application Shell: MainActivity, Root, PdfReaderApp"]
  subgraph Tabs["Tabs (Managed by FeatureRegistry)"]
    Library["Library Tab"]
    About["About Tab (Always Available)"]
  end
  subgraph Reader["Reader Host"]
    Annotate["Annotate Block: Drawing & Export"]
    Search["Search Block: PdfBox-Android"]
    GoTo["Go To Page Tile"]
    Night["Night Mode Tile"]
  end
  Core["Core Services: AppState, PdfDoc, PdfSharer, ReadingProgress, Jump, FeatureGuard"]
  UI["UI System: Theme, PapyraButton, ActionTile, Leaf Shapes"]

  Shell --> Library
  Shell --> About
  Shell -->|opened over tabs| Reader
  Library --> Core
  Reader --> Core
  Reader --> UI
  About --> UI
```

### Module Inventory & Crash Isolation

| Block | Identifier | Host / Placement | Crash Guard Protected | Description |
| :--- | :--- | :--- | :---: | :--- |
| **Library** | `library` | Bottom Tab | Yes | Scans device for PDFs, shows thumbnails, search filter, and resume badges |
| **Reader** | `reader` | Fullscreen Host | Yes | Core viewport supporting 3 directions, zoom engine, and cache |
| **Annotate** | `annotate` | Reader Header & Bar | Yes | In-memory drawing engine, eraser, undo, and verified copy export |
| **Search** | `search` | Reader Header & Bar | Yes | Text search engine, highlight overlay, and hit navigation |
| **Go To Page** | `gotopage` | Reader Bottom Tile | Yes | Direct page navigation dialog |
| **Night Mode** | `night` | Reader Bottom Tile | Yes | Soft dark inverted rendering layer |
| **About** | `about` | Bottom Tab | **Never** | Author attribution, version info, and module re-enable recovery |

> **Crash Guard (`FeatureGuard`)**: When a block encounters 2 unhandled crashes, it is automatically switched off on the next launch so users never experience crash loops. The **About** tab provides one-tap re-enable switches.

---

## 🎨 Visual Identity & Design System

The visual identity is anchored by the custom Papyra emblem—an open copyright ring circling the author's initial **A**, crowned with an amber spark.

| Color Token | Hex Code | Purpose |
| :--- | :--- | :--- |
| **Indigo** | `#2B2F77` | Brand foundation, splash, launcher icon background |
| **Violet** | `#5B4FD6` | Gradient endpoints, selected items, header accents |
| **Amber** | `#FFB300` | Primary action highlights, resume chips, logo spark |
| **Dark Reader BG** | `#14152B` | Dedicated immersive reader canvas (always dark) |
| **Light BG / Surface** | `#F5F4FF` / `#FFFFFF` | Daytime library and settings surface |
| **Dark BG / Surface** | `#0F1020` / `#1A1B30` | Nighttime library and settings surface |

- **Leaf Geometry**: Distinctive asymmetrical rounded cards (`28dp` on two opposite diagonal corners, `8dp` on adjacent corners).
- **Pill Controls**: Smoothly rounded buttons, floating bottom bar, and tool switchers.

---

## 📱 Tech Stack & Specifications

- **Language**: Kotlin 1.9+
- **UI Framework**: Jetpack Compose (BOM `2024.06.00`) with Material 3
- **PDF Engines**:
  - `android.graphics.pdf.PdfRenderer` (Core rendering, hardware-accelerated bitmap caching)
  - `com.tom-roush:pdfbox-android:2.0.27.0` (Text extraction & indexing exclusively for search)
- **Minimum SDK**: Android 8.0 (API level 26)
- **Target SDK**: Android 14 (API level 34)
- **Build System**: Gradle Kotlin DSL (`build.gradle.kts`) with R8 minification and resource shrinking

---

## 🚀 Building & Running

### Prerequisites
- [Android Studio Koala (2024.1.1)+](https://developer.android.com/studio) or newer
- JDK 17 (configured as Gradle JVM)
- Android SDK with Platform 34 and Build Tools installed

### Setup
1. Clone the repository:
   ```bash
   git clone https://github.com/aajli-Abdallah/Papyra.git
   cd Papyra
   ```
2. Open the project folder in Android Studio.
3. Allow Gradle to synchronize dependencies.
4. Select an emulator or physical device running Android 8.0+ and press **Run** (or `Shift + F10`).

### Command Line Build
```bash
# Debug build
./gradlew assembleDebug

# Release build (signed or unsigned)
./gradlew assembleRelease
```

---

## 📚 Project Documentation

- 📐 **[Full Architecture Blueprint (`docs/BLUEPRINT.md`)](docs/BLUEPRINT.md)**: Deep dive into all interaction specifications, state machines, gesture rules, edge case handling, and rendering pipelines.
- 🖼️ **[Brand Logo (`docs/logo-preview.png`)](docs/logo-preview.png)**: Vector branding preview.
- 📝 **[Changelog (`CHANGELOG.md`)](CHANGELOG.md)**: Detailed version history and upgrade notes.

---

## 🗺️ Roadmap Ahead

- [ ] Recent files row and favorites bookmarking
- [ ] Direct text selection and copy from PDF pages
- [ ] System print framework integration
- [ ] Granular folder picker replacing broad storage access
- [ ] On-device OCR for scanned documents

---

## 👤 Author & Copyright

**Designed and developed by AAJLI Abdallah**  
- ✉️ Email: [ingenieur.aajli@gmail.com](mailto:ingenieur.aajli@gmail.com)  
- 🐙 GitHub: [@aajli-Abdallah](https://github.com/aajli-Abdallah)  
- 🌐 Website: [aajli.com](https://aajli.com)  

```
Copyright (c) 2026 AAJLI Abdallah. All rights reserved.
```

<p align="center">
  <img src="app/src/main/ic_launcher-playstore.png" width="120" alt="PDF-616 App Icon" />
</p>

<h1 align="center">PDF-616</h1>

<p align="center">
  A <strong>100% offline</strong>, privacy-first Android PDF scanner, organizer, viewer, and toolkit built with <strong>Jetpack Compose</strong> and <strong>Material 3 Expressive</strong>.
</p>

---

## Features

### Smart PDF Auto-Organization
* **Device Folder Indexing:** Connect folders like *Downloads*, *Documents*, or *WhatsApp Documents* via Android's Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`).
* **Offline Categorization:** Automatically sorts PDFs into **Bills & Receipts**, **Tickets & Travel**, **IDs & Official**, **Study & Notes**, **Work**, and **My Scans** using word-boundary weighted keyword scoring + cached page-1 on-device ML Kit OCR.
* **Flexible Library Layout:** Switch between **Compact List** and **Card Grid** views, **Scrollable Strip** or **Wrapped Tags** categories, instant search, and sorting by **Recent**, **A–Z**, or **Size**.
* **Manual Override:** Move any document to a different category at any time.

### Document Scanner & Image-to-PDF
* **Unified Preview & Enhance Flow:** Both camera scans (via ML Kit Document Scanner) and gallery imports (with automatic edge detection & crop) open in a unified preview screen.
* **Always-Visible Filters:** Live GPU-accelerated previews for **Original**, **Enhance**, **Magic Color**, **B&W**, and **Grayscale**, plus single-tap **Apply to all**, page rotation, and multi-page management.
* **Save as PDF or Image:** Export filtered documents directly as a PDF in your library or as JPEG images to `Pictures/PDF-616`.

### Built-in PDF Viewer
* Smooth vertical scrolling with LRU page caching (`PdfRenderer`).
* **Pinch-to-zoom** (`1x`–`4x`) and **double-tap** zoom (`1x` ↔ `2x`).
* Live page indicator, **Share**, **Rename**, and **Delete**.

### Offline PDF Toolkit
* **Merge PDFs:** Combine multiple PDFs into a single document.
* **Split / Extract Pages:** Extract specific pages or ranges (e.g., `1-3, 5`) into a new PDF.
* **Compress PDF:** Reduce PDF file size for faster sharing.
* **ID Card (2-Sided):** Place front and back photos of an ID card neatly onto a single A4 PDF page.

### Share-Into PDF-616
* Open PDFs directly from other apps (`ACTION_VIEW` / `ACTION_SEND`) or share single/multiple images from Gallery/WhatsApp directly into PDF-616 to convert them into a PDF.

### Material 3 Expressive & Themes
* Built with Material 3 Expressive components (`MaterialExpressiveTheme`, `HorizontalFloatingToolbar`, `SplitButtonLayout`, `LoadingIndicator`).
* **Theme Modes:** System, Light, and Dark.
* **Dynamic Color:** Material You wallpaper color support on Android 12+.
* **Built-in Palettes:** *Emerald Green* (default), *Spider Blue*, *Crimson Gold*, *Cobalt Shield*, *Bat Noir*, and *Noir*.

---

## Tech Stack
* **Language:** Kotlin (`2.2.10`)
* **UI:** Jetpack Compose + Material 3 Expressive (`androidx.compose.material3:1.5.0`)
* **Image Loading:** Coil 3 (`3.3.0`)
* **On-Device ML:** ML Kit Document Scanner (`16.0.0`) & ML Kit Text Recognition (`16.0.1`)
* **PDF Engine:** Android `PdfRenderer` & `PdfDocument`
* **SDK:** `minSdk 24`, `targetSdk 36`, `compileSdk 37`

---

## Building from Source

The project uses Gradle Version Catalogs (`gradle/libs.versions.toml`) and disables non-deterministic APK/AAB dependency metadata for reproducible builds.

```bash
git clone https://github.com/Binondi/PDF-616.git
cd PDF-616
./gradlew assembleDebug
```

Run unit tests:

```bash
./gradlew testDebugUnitTest
```

---

## Developer & Support
* **Developer:** [@Binondi](https://github.com/Binondi)
* **Instagram:** [@_b_borthakur](https://instagram.com/_b_borthakur)
* **Issues & Feature Requests:** [GitHub Issues](https://github.com/Binondi/PDF-616/issues)

---

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for details.


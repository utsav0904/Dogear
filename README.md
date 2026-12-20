# Dogear

A calm, local-first Android bookmarks manager built with **Kotlin, Jetpack Compose, and Material 3**. Share any link straight from Chrome, Google Search, Instagram, or shopping apps to save rich previews, multi-photo collages, tags, notes, reminders, and auto-expiring bookmarks — all stored privately on your device.

> **First Beta Release:** `v1.0.0-beta.1` (`versionCode = 2`)

---

## Screenshots

| Home Feed | Collections | Share Quick Save | Bookmark Detail |
| :---: | :---: | :---: | :---: |
| ![Home](docs/screenshots/home.png) | ![Collections](docs/screenshots/collections.png) | ![Save Sheet](docs/screenshots/save_sheet.png) | ![Bookmark Detail](docs/screenshots/bookmark_detail.png) |

---

## Features

- **Share-Sheet Quick Save (`ACTION_SEND`):**
  - Save links from any app via a translucent overlay that shows `"Loading Bookmark"` and transitions smoothly into a rich **Save Bookmark** bottom sheet.
  - Multi-stage metadata extraction: public **oEmbed** (YouTube, Vimeo, TikTok, Reddit, Spotify, SoundCloud), **OkHttp + Jsoup** (Open Graph, Twitter Cards, JSON-LD, favicons, lazy images), and an offscreen **Android WebView fallback** for JS-rendered pages (`share.google`, `google.com/search?kgmid=...`, hotel/place cards, SPAs).
  - Automatically infers smart category tags (`hotel`, `cafe`, `food`, `scent`, `recipe`, `to-read`, `style`, `video`) and strips bloated trailing hashtag walls from social titles.
- **2-Column Staggered Masonry Feed:**
  - Variable aspect-ratio thumbnails with automatic **2×2 photo collages** (4+ photos), **1+2 split collages** (3 photos), and **50/50 splits** (2 photos).
  - Fast `AsyncImage` pipeline with explicit pixel decode caps, `Precision.INEXACT`, and `64 MB` disk cache for smooth 120Hz scrolling.
  - Live fuzzy search across titles, URLs, domains, notes, collections, and `#tags`.
- **Adaptive Frosted Detail Overlay:**
  - Zooms directly out of the tapped card's position while smoothly blurring the real Home/Collections screen underneath.
  - Supports rubber-band swipe-down-to-dismiss, **Predictive Back** gestures, Palette-extracted accent colors for the floating `Open` button, one-tap **Refresh (`↻`)**, Copy link, Share, Delete, Edit, Notes, Reminders, Auto-Expiration, Tags, and Pin to Top.
- **Nested Collections & Breadcrumbs:**
  - Organize bookmarks into folders and nested sub-folders (`Home › travel › italy`).
  - Switch between **Grid**, **Card**, and **Compact** collection layouts.
- **Liquid-Glass Floating Navigation Bar:**
  - Translucent capsule dock with sliding specular active bubble and small labels.
  - Fully customizable in **Settings → Navigation Bar**: toggle **legacy full-width bar**, toggle **text labels**, adjust **glass blur intensity**, and choose **Compact / Normal / Large** size with a live interactive preview.
- **Personalization & Themes:**
  - Borderless tonal Material 3 dark olive hierarchy by default, with **System / Light / Dark** modes, **Dynamic Color (Material You)**, and 5 color schemes.
  - **7 bundled offline TTF fonts** with live typeface previews: *JetBrains Mono* (default), *Manrope*, *Roboto Mono*, *Fira Sans*, *Ubuntu*, *Noto Serif*, and *System*.
  - **4 selectable adaptive launcher icons** (*Olive Fold*, *Night Sage*, *Warm Amber*, *Slate Mist*) switchable live from Settings.
- **Local-First Persistence, Reminders & Backups:**
  - **100% free — no ads, no accounts, no paywalls, no PRO locks.**
  - Reminders & auto-expirations powered by **WorkManager** local notifications.
  - **Google Drive backup & restore** (via `FileProvider` & Android Storage Access Framework — no OAuth setup required) plus local **JSON backup/restore**.
  - **Browser Import & Export** in standard **Netscape HTML** format (Chrome, Safari, Firefox, Edge).

---

## Tech Stack & Architecture

- **UI:** Jetpack Compose, Material 3, Navigation-free single-Activity root with Predictive Back
- **DI:** Dagger Hilt + `HiltWorkerFactory`
- **Database:** Room (`BookmarkEntity`, `CollectionEntity`, `TagEntity`, and cross-ref tables)
- **Preferences:** Jetpack DataStore
- **Background Jobs:** WorkManager (`BookmarkReminderWorker`, `BookmarkExpirationWorker`)
- **Networking & Parsing:** OkHttp 4, Jsoup, Android WebView fallback, Kotlinx Serialization
- **Images & Color:** Coil 3 (`coil-compose`, `coil-network-okhttp`), AndroidX Palette
- **Browser:** AndroidX Browser (Chrome Custom Tabs) with external browser fallback

```text
app/src/main/java/com/dogear/app/
├── data/
│   ├── local/        # Room database, DAOs, entities, converters, seed data
│   ├── model/        # Immutable UI models, settings enums, backup DTOs
│   ├── preferences/  # DataStore settings repository
│   ├── remote/       # MetadataScraper (OkHttp/Jsoup/oEmbed) & WebViewMetadataExtractor
│   └── repository/   # DogearRepository (CRUD, backup/restore, HTML import/export)
├── di/               # Hilt AppModule
├── ui/
│   ├── collections/  # Collections grid/list, nested breadcrumbs, masonry drill-down
│   ├── components/   # BookmarkCard, 2x2 collages, Liquid Glass nav bar, dialogs
│   ├── detail/       # Adaptive blurred floating detail overlay
│   ├── home/         # Recent Collections carousel & staggered masonry feed
│   ├── navigation/   # DogearApp root, tab back-stack, predictive back, blur layer
│   ├── settings/     # Settings, Nav Bar editor, Manage Tags, Open-source licenses
│   ├── share/        # Loading overlay & Save Bookmark sheet
│   └── theme/        # Color palettes, 7 bundled font families, motion specs
├── util/             # UrlUtils, PaletteUtils, FuzzySearch, HtmlBookmarkCodec, LauncherIconManager
└── worker/           # Reminder & expiration WorkManager jobs and notifications
```

---

## Build Locally

Requirements: **JDK 17**, **Android SDK 36**, **Gradle 8.13** (included via wrapper).

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"

chmod +x ./gradlew ./build.sh
./build.sh
```

Or step-by-step:

```bash
./gradlew clean
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

> Note: `release` builds currently fall back to debug signing so the R8-optimized APK installs directly for beta testing. Configure your own release keystore before Play Store distribution.

---

## Contributing & License

Feedback, bug reports, and pull requests are welcome during the beta cycle. Open an issue with the link or device details if a website fails to scrape cleanly.

All bookmarks stay strictly on your device. Licensed under the [MIT License](LICENSE) (add your chosen license file before public launch).

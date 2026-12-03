# SweetBytes

**SweetBytes** is a local-first Android game discovery storefront built in Kotlin and Jetpack Compose with an American-sweets diner & candy-shop aesthetic. It prioritizes **Bluetooth controller-ready games** and **indie developers**, surfaces **local & offline-playable Android releases** before anything else, and checks every title against your **actual phone hardware specs** before you download.

---

## Core Priorities

1. **Bluetooth Controller & Indie Developers First**
   - Default store ranking surfaces **Full Bluetooth Controller + Indie** titles first, followed by full controller ports, partial pad indie games, and local touch titles.
   - Live HID/Bluetooth controller detection checks whether an external gamepad (Xbox, DualSense, 8BitDo, Switch Pro, etc.) is paired right now.
   - **Sweet Spin** tab gives you a pull-to-refresh random game spinner weighted in favor of smaller indie and creator-published devs.

2. **Offline & Local-First Android Catalog**
   - Every game shown always has an **Android** release—PC-only and iOS-only titles are filtered out.
   - Cloud streaming catalogs (GeForce NOW / Browser Cloud) are excluded by default and can be opted into from Settings/Filters.
   - Dedicated **Offline Only** filter and **My Stash** tracker for local packages and estimated on-disk storage.

3. **Actual Phone Specs & Hardware Readiness**
   - Inspects your real device model, total RAM, free internal storage, Android SDK/API level, CPU ABI, and connected gamepads via Android system APIs (`ActivityManager`, `StatFs`, `InputManager`, `Build`).
   - Every listing displays minimum & recommended RAM, estimated storage (including install overhead), minimum Android version, SoC tier, graphics API, target FPS, tested controllers, and screen orientation.
   - Color-coded **Device Ready / Check / Low Spec** badges compare each game directly against your phone, with sorting by **RAM (Lowest/Highest)**, **Storage (Smallest/Largest)**, and **Best for Your Phone**, plus a **Spec-Intense** filter (`All`, `Only`, `None`).

---

## Multi-Source Real Game Discovery

SweetBytes scans live creator pages and Android storefronts directly—with **no mock games** and **no generated game artwork** (images come strictly from the creators' pages, with a filter for games with or without pictures):

- **Storefronts & Open Hubs:** Google Play, Itch.io, F-Droid, IzzyOnDroid, Game Jolt, Archive.org, GamerPower
- **Code & Creator Platforms:** GitHub, GitLab, Codeberg, Patreon, Ko-fi, Reddit indie creator hubs
- **Optional Cloud Streaming:** GeForce NOW & browser cloud catalogs (disabled by default)

### Creator Support, Reviews & Downloads
- **Creator Payment Transparency:** Clearly displays each developer's chosen payment/support method (Patreon Tier, GitHub Sponsors, Itch.io Direct, Ko-fi / PayPal, Google Play Billing, Stripe Direct, or Free / Open Source).
- **Combined Reviews + Voice Recording:** Aggregates reviews from creator hubs and Google Play, and lets you write text reviews or **record and play back voice reviews** right inside the game detail screen.
- **Custom Download Destination:** Choose any storage folder on your device via Android's Storage Access Framework (`OpenDocumentTree`) to save packages and manifests where you want.
- **Google Play Data & Region Filters:** Optionally include imported Google Play Takeout history/genres for personalized **Sweet Picks**, filter out region-locked releases, and toggle Play Store availability (`All`, `On Play Store`, `Not on Play Store`).

---

## Filters & Themes

- **Gameplay & Technical Filters:** Offline Only, Full BT Pad / Partial Pad / Touch, 2D vs. 3D, Screen Orientation (Landscape / Portrait / Both), Pixelated vs. Non-Pixel, Spec-Intense (`All` / `Only` / `None`), Storage Size (`<150 MB`, `<500 MB`), With/Without Creator Pictures, Content Rating (PG-13 & Everyone), Region-Free Only, plus Gacha, IAP, and Ad-Free toggles.
- **5 American-Sweets-Inspired UI Themes:**
  - **Dark Mode** — *Fudge Brownie & Cherry Soda*
  - **Light Mode** — *Vanilla Cream & Diner Glaze*
  - **Duck Detective** — *Butterscotch & Root Beer Noir*
  - **Pink & Purple Flower** — *Cotton Candy & Berry Taffy*
  - **Rainy Frog** — *Mint Chip & Key Lime Pond*

---

## Tech Stack & Permissions

- **UI & Architecture:** Kotlin, Jetpack Compose, Material 3, MVVM (`StateFlow` + `ViewModel`), adaptive `NavigationBar` / `NavigationRail`, rounded `Fredoka` display typography + `Plus Jakarta Sans` + `JetBrains Mono`.
- **Persistence & Networking:** Room (`VaultDatabase`), DataStore Preferences, OkHttp, Retrofit + Moshi, Jsoup HTML parsing, Coil image loading.
- **Permissions:**
  - `INTERNET` — live discovery across storefronts/creator hubs and package downloads.
  - `RECORD_AUDIO` — optional runtime permission for recording voice reviews.

---

## Building the APK

Build the debug APK using Gradle in the project root:

```bash
gradle :app:assembleDebug
```

Run unit & Robolectric tests:

```bash
gradle :app:testDebugUnitTest
```

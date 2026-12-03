# SweetBytes

**SweetBytes** is a local-first Android game discovery storefront built in Kotlin and Jetpack Compose with an American-sweets diner & candy-shop aesthetic. It prioritizes **Bluetooth controller-ready games** and **indie developers**, surfaces **local & offline-playable Android releases** before anything else, and checks every title against your **actual phone hardware specs** before you download.

---

## Core Priorities

1. **Bluetooth Controller & Indie Developers First**
   - Default store ranking surfaces **Full Bluetooth Controller + Indie** titles first, followed by full controller ports, partial pad indie games, and local touch titles.
   - Live HID/Bluetooth controller detection checks whether an external gamepad (Xbox, DualSense, 8BitDo, Switch Pro, etc.) is paired right now.
   - **Sweet Spin** tab gives you a pull-to-refresh random game spinner weighted in favor of smaller indie and creator-published devs.

2. **Offline & Local-First Android Catalog (with Optional Online Games)**
   - Every game shown always has an **Android** release—PC-only and iOS-only titles are filtered out.
   - Online-required Android games and Cloud streaming catalogs (GeForce NOW / Browser Cloud) are both **off by default** and can be independently opted into from the storefront quick filters, All Filters, or Personalization settings.
   - Dedicated **Offline Only** filter and **My Stash** tracker for local packages and estimated on-disk storage.

3. **Actual Phone Specs & Hardware Readiness**
   - Inspects your real device model, total RAM, free internal storage, Android SDK/API level, CPU ABI, and connected gamepads via Android system APIs (`ActivityManager`, `StatFs`, `InputManager`, `Build`).
   - Every listing displays minimum & recommended RAM, estimated storage (including install overhead), minimum Android version, SoC tier, graphics API, target FPS, tested controllers, and screen orientation.
   - Color-coded **Device Ready / Check / Low Spec** badges compare each game directly against your phone, with sorting by **RAM (Lowest/Highest)**, **Storage (Smallest/Largest)**, and **Best for Your Phone**, plus a **Spec-Intense** filter (`All`, `Only`, `None`).

---

## Multi-Source Real Game Discovery

SweetBytes scans live creator pages and Android storefronts directly—with **no mock games** and **no generated game artwork** (images come strictly from the creators' pages, with a filter for games with or without pictures):

- **Mobile Game & Open Hubs:** Epic Games Store (Android), TapTap, MiniReview, Uptodown, QooApp, APKPure, Google Play, Itch.io, F-Droid, IzzyOnDroid, Game Jolt, Archive.org, GamerPower
- **Code & Creator Platforms:** GitHub, GitLab, Codeberg, Patreon, Ko-fi, Reddit indie creator hubs
- **Optional Online & Cloud Catalogs:** Online-required Android games (Epic Games Mobile / TapTap / MiniReview / QooApp / Play) and GeForce NOW / browser cloud streaming catalogs (both disabled by default)

### Creator Support, Reviews & Downloads
- **Creator Payment Transparency:** Clearly displays each developer's chosen payment/support method (Epic Games Store Android, Patreon Tier, GitHub Sponsors, Itch.io Direct, Ko-fi / PayPal, Google Play Billing, Stripe Direct, or Free / Open Source).
- **Combined Reviews + Voice Recording:** Aggregates reviews from creator hubs and Google Play, and lets you write text reviews or **record and play back voice reviews** right inside the game detail screen.
- **Custom Download Destination:** Choose any storage folder on your device via Android's Storage Access Framework (`OpenDocumentTree`) to save packages and manifests where you want.
- **Direct Google Play Store & Google Pay Link:** Link directly to your Google Play Store app (`Order History`, `Google Pay & Payment Methods`, `Play Library`, and `Google Takeout`) with zero broad permissions, import Google Pay / Play Order History JSON or CSV files for personalized **Sweet Picks**, filter out region-locked releases, and toggle Play Store availability (`All`, `On Play Store`, `Not on Play Store`).

---

## Collapsible Filter Sidebar, Languages & Themes

- **Collapsible Filter Sidebar + Price Range Bar:** Slide-out sidebar on phones (with a subtle left-edge pull handle) and collapsible docked side panel on tablets/wide screens, featuring an interactive **Price Range Bar** (`$0 Free` up to `$30+ Any` with quick price presets), play mode switches, and collapsible technical sections.
- **20-Language Filter:** Filter Android games across 20 major world languages (English, Spanish, Japanese, Korean, Chinese Simplified/Traditional, French, German, Portuguese, Italian, Russian, Arabic, Hindi, Indonesian, Vietnamese, Thai, Turkish, Polish, Dutch, Ukrainian) with search inside the sidebar and language pills on game cards and detail screens.
- **Genre & Style Pills + Multi-Select Filters:** Visible **Genre pills** (Action, Metroidvania, Roguelike, Racing, RPG, Platformer, Puzzle, Strategy, Adventure, Shooter, Simulation, Survival, Fighting, Rhythm, Card & Deck) and **Style pills** (Pixel Art, Retro Arcade, Anime & Cel, Cozy & Chill, Hand-Drawn, Stylized 3D, Realistic, Dark & Horror, Open World, Story-Rich, Co-op / PvP, Minimalist) on every game card, Sweet Spin spinner, and detail page.
- **Gameplay & Technical Filters:** Include Online Games, Include Cloud Games, Offline Only, Full BT Pad / Partial Pad / Touch, 2D vs. 3D, Screen Orientation (Landscape / Portrait / Both), Pixelated vs. Non-Pixel, Spec-Intense (`All` / `Only` / `None`), Storage Size (`<150 MB`, `<500 MB`), With/Without Creator Pictures, Content Rating (PG-13 & Everyone), Region-Free Only, plus Gacha, IAP, and Ad-Free toggles.
- **9 Themes with Optional Non-AI Animated Pixel Edge Sprites & Creator Credits:**
  - Every theme features optional, hand-coded pixel-art critters playing, reading, baking, or having tea time around the screen edges (100% non-AI, free/CC0, toggleable on/off).
  - Visit **My Stash -> Themes & Settings** to browse live animated previews of all 9 themes with each sprite creator credited right beside their theme:
    - **Dark Mode** — *Midnight Cat Nap*
    - **Light Mode** — *Sugar Bunny Hop*
    - **Duck Detective** — *Duck on the Case*
    - **Pink & Purple Flower** — *Blossom Bee Flutter*
    - **Rainy Frog** — *Lily Pad Rain Party*
    - **Cozy Tea Time** — *Bear & Steaming Teapot*
    - **Pixel Bakery** — *Pastry Chef Hamster*
    - **Starlight Campfire** — *Fox Marshmallow Roast*
    - **Sunny Picnic** — *Picnic Blanket Corgi*
___
these downloads come from various places. be diligent.
these downloads come from various places. be diligent.
I AM NOT RESPONSIBLE FOR UR DEVICE! BE DILIGENT


select https://github.com/KursedProjectTerminal/PadVault/blob/4842e209996c89f9234dd8771b3c5111c0632356/sweetbytes.apk if you have an android device to access the app

these downloads come from various places. be diligent. 
---

## Tech Stack & Permissions

- **UI & Architecture:** Kotlin, Jetpack Compose, Material 3, MVVM (`StateFlow` + `ViewModel`), adaptive `NavigationBar` / `NavigationRail`, rounded `Fredoka` display typography + `Plus Jakarta Sans` + `JetBrains Mono`.
- **Persistence & Networking:** Room (`VaultDatabase`), DataStore Preferences, OkHttp, Retrofit + Moshi, Jsoup HTML parsing, Coil image loading.
- **Permissions:**
  - `INTERNET` — live discovery across storefronts/creator hubs and package downloads.
  - `RECORD_AUDIO` — optional runtime permission for recording voice reviews.

---
<img width="233" height="495" alt="GIF_20261203_135721_496" src="https://github.com/user-attachments/assets/babfbbf8-0ed8-4e0e-b66a-de9d22bc949b" />
<img width="233" height="495" alt="InShot_20261203_135948704" src="https://github.com/user-attachments/assets/05997e62-4809-4504-9334-7af466d30812" />
<img width="233" height="495" alt="InShot_20261203_135916170" src="https://github.com/user-attachments/assets/a1b1adb6-27a6-4161-98f2-fe9e1995db94" />
<img width="233" height="495" alt="InShot_20261203_135930124" src="https://github.com/user-attachments/assets/cf5a210d-45fe-4d05-a64a-f123eaafaac0" />

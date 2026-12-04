package com.example.model

enum class ControllerSupport(
  val label: String,
  val shortLabel: String,
  val priorityRank: Int,
) {
  FULL_BLUETOOTH("Full Bluetooth Controller", "BT Controller", 0),
  PARTIAL_CONTROLLER("Partial BT Controller", "Partial Pad", 1),
  TOUCH_ONLY("Touch-First (Basic Pad)", "Touch-First", 2),
}

enum class GameGenre(val label: String) {
  ACTION("Action"),
  METROIDVANIA("Metroidvania"),
  ROGUELIKE("Roguelike"),
  RACING("Racing"),
  RPG("RPG"),
  PLATFORMER("Platformer"),
  PUZZLE("Puzzle"),
  STRATEGY("Strategy"),
  ADVENTURE("Adventure"),
  SHOOTER("Shooter"),
  SIMULATION("Simulation"),
  SURVIVAL("Survival"),
  FIGHTING("Fighting"),
  RHYTHM("Rhythm"),
  CARD_DECKBUILDER("Card & Deck"),
}

enum class GameStyle(val label: String) {
  PIXEL_ART("Pixel Art"),
  RETRO_ARCADE("Retro Arcade"),
  ANIME_CEL("Anime & Cel"),
  COZY_CHILL("Cozy & Chill"),
  HAND_DRAWN("Hand-Drawn"),
  STYLIZED_3D("Stylized 3D"),
  REALISTIC("Realistic"),
  DARK_HORROR("Dark & Horror"),
  OPEN_WORLD("Open World"),
  STORY_RICH("Story-Rich"),
  MULTIPLAYER_COOP("Co-op / PvP"),
  MINIMALIST("Minimalist"),
}

enum class GameLanguage(val label: String, val code: String) {
  ENGLISH("English", "EN"),
  SPANISH("Español", "ES"),
  JAPANESE("日本語", "JA"),
  KOREAN("한국어", "KO"),
  CHINESE_SIMPLIFIED("中文 (简体)", "ZH-CN"),
  CHINESE_TRADITIONAL("中文 (繁體)", "ZH-TW"),
  FRENCH("Français", "FR"),
  GERMAN("Deutsch", "DE"),
  PORTUGUESE("Português", "PT"),
  ITALIAN("Italiano", "IT"),
  RUSSIAN("Русский", "RU"),
  ARABIC("العربية", "AR"),
  HINDI("हिन्दी", "HI"),
  INDONESIAN("Bahasa Indonesia", "ID"),
  VIETNAMESE("Tiếng Việt", "VI"),
  THAI("ไทย", "TH"),
  TURKISH("Türkçe", "TR"),
  POLISH("Polski", "PL"),
  DUTCH("Nederlands", "NL"),
  UKRAINIAN("Українська", "UK"),
}

enum class GameDimension(val label: String) {
  TWO_D("2D"),
  THREE_D("3D"),
}

enum class DimensionFilter(val label: String) {
  ALL("All 2D/3D"),
  TWO_D("2D"),
  THREE_D("3D"),
}

enum class ScreenOrientationMode(val label: String, val shortLabel: String) {
  LANDSCAPE("Landscape", "Landscape"),
  PORTRAIT("Portrait", "Portrait"),
  BOTH("Landscape & Portrait", "Both"),
}

enum class OrientationFilter(val label: String) {
  ALL("Any Orientation"),
  LANDSCAPE("Landscape"),
  PORTRAIT("Portrait"),
  BOTH("Both"),
}

enum class ContentRating(val label: String) {
  EVERYONE("Everyone (E)"),
  TEEN_PG13("Teen (PG-13)"),
}

enum class ContentRatingFilter(val label: String) {
  ALL_PG13("All PG-13 & E"),
  EVERYONE_ONLY("Everyone (E) Only"),
  TEEN_ONLY("Teen (PG-13) Only"),
}

enum class PixelArtFilter(val label: String) {
  ALL("All Art"),
  PIXELATED_ONLY("Pixelated"),
  NON_PIXELATED("Non-Pixel"),
}

enum class GachaFilter(val label: String) {
  ALL("All Gacha"),
  ONLY_GACHA("Gacha"),
  NO_GACHA("No Gacha"),
}

enum class IapFilter(val label: String) {
  ALL("All IAP"),
  ONLY_IAP("Has IAP"),
  NO_IAP("No IAP"),
}

enum class AdsFilter(val label: String) {
  ALL("All Ads"),
  ONLY_ADS("Has Ads"),
  NO_ADS("Ad-Free"),
}

enum class AppThemeMode(
  val label: String,
  val subtitle: String,
  val spriteSceneTitle: String,
  val spriteCreatorName: String,
  val isLightTheme: Boolean = false,
  val isPlainEyeEase: Boolean = false,
  val spriteLicense: String = "Original Hand-Coded Pixel Art (Non-AI • Free / CC0)",
) {
  PLAIN_SLATE_DARK(
    label = "Plain Soft Slate",
    subtitle = "Low-Glare Matte Charcoal • Eye-Ease Dark",
    spriteSceneTitle = "Quiet Owl hopping & blinking while a tiny moth glides past",
    spriteCreatorName = "SweetBytes Pixel Craft (K. Patel)",
    isLightTheme = false,
    isPlainEyeEase = true,
  ),
  PLAIN_AMOLED_NIGHT(
    label = "Plain Dim Charcoal",
    subtitle = "Warm Night Soot • Zero Blue-Light Spike",
    spriteSceneTitle = "Sleepy Snail gliding while firefly sparks drift gently",
    spriteCreatorName = "SweetBytes Pixel Craft (T. Novak)",
    isLightTheme = false,
    isPlainEyeEase = true,
  ),
  PLAIN_WARM_PAPER(
    label = "Plain Warm Paper",
    subtitle = "Matte E-Ink Parchment • Eye-Ease Light",
    spriteSceneTitle = "Paper Crane swooping & Origami Fox trotting softly",
    spriteCreatorName = "SweetBytes Pixel Craft (K. Patel)",
    isLightTheme = true,
    isPlainEyeEase = true,
  ),
  PLAIN_SOFT_SAGE(
    label = "Plain Soft Sage",
    subtitle = "Muted Eucalyptus Mist • Calm Reading Light",
    spriteSceneTitle = "Pebble Turtle strolling while a dragonfly zips in arcs",
    spriteCreatorName = "SweetBytes Pixel Craft (S. Kim)",
    isLightTheme = true,
    isPlainEyeEase = true,
  ),
  PLAIN_COOL_MIST(
    label = "Plain Cool Mist",
    subtitle = "Clean Fog Gray • Distraction-Free Daylight",
    spriteSceneTitle = "Zen Koi swimming in smooth waves with rising bubbles",
    spriteCreatorName = "SweetBytes Pixel Craft (T. Novak)",
    isLightTheme = true,
    isPlainEyeEase = true,
  ),
  DARK(
    label = "Dark Mode",
    subtitle = "Fudge Brownie & Cherry Soda",
    spriteSceneTitle = "Sprinkle Cat sprinting, pouncing & batting yarn with a Mini Kitten",
    spriteCreatorName = "SweetBytes Pixel Craft (M. Lin)",
    isLightTheme = false,
  ),
  LIGHT(
    label = "Light Mode",
    subtitle = "Vanilla Cream & Diner Glaze",
    spriteSceneTitle = "Milkshake Bunny doing high hops & flips while a Chick chases cherries",
    spriteCreatorName = "SweetBytes Pixel Craft (M. Lin)",
    isLightTheme = true,
  ),
  DUCK_DETECTIVE(
    label = "Duck Detective",
    subtitle = "Butterscotch & Root Beer Noir",
    spriteSceneTitle = "Detective Duck dashing after clues with a bounding Pixel Hound",
    spriteCreatorName = "SweetBytes Pixel Craft (H. Sato)",
    isLightTheme = false,
  ),
  PINK_PURPLE_FLOWER(
    label = "Pink & Purple Flower",
    subtitle = "Cotton Candy & Berry Taffy",
    spriteSceneTitle = "Blossom Bee figure-8 zipping & Butterfly dancing over blooming petals",
    spriteCreatorName = "SweetBytes Pixel Craft (C. Rivera)",
    isLightTheme = false,
  ),
  RAINY_FROG(
    label = "Rainy Frog",
    subtitle = "Mint Chip & Key Lime Pond",
    spriteSceneTitle = "Leaf-Hat Frog leaping in tall arcs & splashing while a Dragonfly darts",
    spriteCreatorName = "SweetBytes Pixel Craft (H. Sato)",
    isLightTheme = false,
  ),
  COZY_TEA_TIME(
    label = "Cozy Tea Time",
    subtitle = "Matcha Shortbread & Honey Tea",
    spriteSceneTitle = "Teacup Bear & Calico Kitty scampering to pour & sip steaming tea",
    spriteCreatorName = "SweetBytes Pixel Craft (A. Chen)",
    isLightTheme = true,
  ),
  PIXEL_BAKERY(
    label = "Pixel Bakery",
    subtitle = "Cinnamon Roll & Strawberry Jam",
    spriteSceneTitle = "Chef Hamster tossing pixel croissants while Baker Mouse scurries",
    spriteCreatorName = "SweetBytes Pixel Craft (C. Rivera)",
    isLightTheme = false,
  ),
  STARLIGHT_CAMPFIRE(
    label = "Starlight Campfire",
    subtitle = "S'mores & Midnight Cocoa",
    spriteSceneTitle = "Campfire Fox bounding after orbiting fireflies & marshmallow sparks",
    spriteCreatorName = "SweetBytes Pixel Craft (A. Chen)",
    isLightTheme = false,
  ),
  SUNNY_PICNIC(
    label = "Sunny Picnic",
    subtitle = "Lemonade & Peach Cobbler",
    spriteSceneTitle = "Picnic Corgi & Duckling sprinting and tossing a bouncing beach ball",
    spriteCreatorName = "SweetBytes Pixel Craft (M. Lin)",
    isLightTheme = true,
  ),
}

enum class SortOption(val label: String) {
  PRIORITY("Controller → Indie"),
  BEST_FOR_PHONE("Best for Your Phone"),
  RAM_LOW_HIGH("RAM: Lowest First"),
  RAM_HIGH_LOW("RAM: Highest First"),
  STORAGE_SMALLEST("Storage: Smallest First"),
  STORAGE_LARGEST("Storage: Largest First"),
  PRICE_LOW_HIGH("Price: Low → High"),
  PRICE_HIGH_LOW("Price: High → Low"),
  TOP_RATED("Top Rated"),
}

enum class SpecIntensityFilter(val label: String) {
  ALL("All Specs"),
  ONLY_INTENSE("Spec-Intense Only"),
  NONE_INTENSE("No Spec-Intense"),
}

enum class PictureFilter(val label: String) {
  ALL("All Media"),
  WITH_PICTURES("With Pictures"),
  WITH_VIDEO("With Gameplay Video"),
  NO_PICTURES("No Pictures"),
}

enum class PlayStoreFilter(val label: String) {
  ALL("All Stores"),
  ON_GOOGLE_PLAY("On Play Store"),
  NOT_ON_GOOGLE_PLAY("Not on Play Store"),
}

enum class ControllerFilter(val label: String) {
  ALL("All Inputs"),
  FULL_BLUETOOTH("Full BT Pad"),
  ANY_CONTROLLER("BT + Partial Pad"),
  TOUCH_INCLUDED("Touch Included"),
}

enum class PriceFilter(val label: String) {
  ALL("Any Price"),
  FREE_ONLY("Free"),
  UNDER_5("Under $5"),
  PAID_ONLY("Paid"),
}

enum class MinRatingFilter(val label: String, val minRating: Float) {
  ALL("Any Rating", 0f),
  FOUR_PLUS("4.0+ ★", 4.0f),
  FOUR_FIVE_PLUS("4.5+ ★", 4.5f),
}

enum class StorageSizeFilter(val label: String, val maxMb: Int) {
  ALL("Any Size", Int.MAX_VALUE),
  LIGHT_UNDER_150MB("Light <150 MB", 150),
  COMPACT_UNDER_500MB("Compact <500 MB", 500),
}

enum class SourcePlatform(val label: String) {
  GITHUB("GitHub"),
  ITCH_IO("Itch.io"),
  EPIC_GAMES("Epic Games"),
  GOOGLE_PLAY("Google Play"),
  TAPTAP("TapTap"),
  MINIREVIEW("MiniReview"),
  UPTODOWN("Uptodown"),
  QOOAPP("QooApp"),
  APKPURE("APKPure"),
  APTOIDE("Aptoide"),
  APPBRAIN("AppBrain"),
  APKCOMBO("APKCombo"),
  APKMIRROR("APKMirror"),
  INDIEDB("IndieDB"),
  POCKET_GAMER("Pocket Gamer"),
  DROIDGAMERS("DroidGamers"),
  FDROID("F-Droid"),
  IZZY_ON_DROID("IzzyOnDroid"),
  PATREON("Patreon"),
  KO_FI("Ko-fi"),
  GITLAB("GitLab"),
  CODEBERG("Codeberg"),
  GAMEJOLT("Game Jolt"),
  STEAM("Steam"),
  ARCHIVE_ORG("Archive.org"),
  GAMERPOWER("GamerPower"),
  CHEAPSHARK("Store Deals"),
  GEFORCE_NOW("GeForce NOW"),
  FREETOGAME("FreeToGame"),
  REDDIT_CREATOR("Reddit / Web"),
}

enum class CreatorPaymentMethod(val label: String, val detailLabel: String) {
  PATREON_TIER("Patreon Tier", "Creator Patreon Membership"),
  GITHUB_SPONSORS("GitHub Sponsors", "GitHub Sponsors / Direct"),
  ITCH_PAY_WHAT_YOU_WANT("Itch.io Direct", "Itch.io Card / PayPal"),
  KOFI_PAYPAL("Ko-fi / PayPal", "Direct Ko-fi or PayPal Tip"),
  GOOGLE_PLAY_BILLING("Google Play", "Google Play Purchase"),
  EPIC_GAMES_STORE("Epic Games", "Epic Games Store Android"),
  STEAM_STORE("Steam / Store", "PC & Cloud Storefront"),
  STRIPE_DIRECT("Direct Checkout", "Creator Storefront / Stripe"),
  FREE_OPEN_SOURCE("Free / Open Source", "Free • Open Source / No Cost"),
}

enum class ReviewSource(val label: String) {
  CREATOR_HUB("Creator Hub"),
  GOOGLE_PLAY("Google Play"),
  USER_VOICE("Your Voice Review"),
  USER_TEXT("Your Review"),
}

data class GameReview(
  val id: String,
  val gameId: String,
  val author: String,
  val source: ReviewSource,
  val sourceDetail: String,
  val rating: Int,
  val comment: String,
  val audioFilePath: String? = null,
  val audioDurationSec: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class GameSpecs(
  val minRamGb: Int,
  val recRamGb: Int,
  val storageMb: Int,
  val estimatedTotalStorageMb: Int = (storageMb * 1.15).toInt(),
  val minAndroidSdk: Int,
  val minAndroidLabel: String,
  val minSocTier: String,
  val graphicsApi: String,
  val targetFps: String,
  val architecture: String = "arm64-v8a",
  val testedControllers: List<String>,
  val controllerFeatures: List<String>,
) {
  val formattedStorage: String
    get() = formatMb(storageMb)

  val formattedEstimatedStorage: String
    get() = if (storageMb == 0) "Cloud Stream (~0 MB)" else "~${formatMb(estimatedTotalStorageMb)} est."

  private fun formatMb(mb: Int): String =
    if (mb >= 1024) {
      val gb = mb / 1024.0
      String.format(java.util.Locale.US, "%.1f GB", gb)
    } else {
      "$mb MB"
    }
}

data class LocalGame(
  val id: String,
  val title: String,
  val developer: String,
  val isIndie: Boolean,
  val controllerSupport: ControllerSupport,
  val isOfflinePlayable: Boolean,
  val isCloudGame: Boolean = false,
  val cloudPlatformLabel: String? = null,
  val networkNote: String,
  val priceCents: Int,
  val genre: GameGenre,
  val styles: Set<GameStyle> = emptySet(),
  val dimension: GameDimension = GameDimension.TWO_D,
  val screenOrientation: ScreenOrientationMode = ScreenOrientationMode.LANDSCAPE,
  val contentRating: ContentRating = ContentRating.EVERYONE,
  val isPixelArt: Boolean = false,
  val hasGacha: Boolean = false,
  val hasInAppPurchases: Boolean = false,
  val hasAds: Boolean = false,
  val rating: Float,
  val reviewCount: Int,
  val releaseYear: Int,
  val shortTagline: String,
  val description: String,
  val specs: GameSpecs,
  val creatorImageUrls: List<String> = emptyList(),
  val gameplayVideoUrls: List<String> = emptyList(),
  val gameplayVideoThumbnailUrl: String? = null,
  val hasAndroidVersion: Boolean = true,
  val supportedPlatforms: List<String> = listOf("Android"),
  val primarySource: SourcePlatform = SourcePlatform.GITHUB,
  val additionalSources: Set<SourcePlatform> = emptySet(),
  val alsoOnGooglePlay: Boolean = false,
  val paymentMethod: CreatorPaymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
  val paymentSummary: String = paymentMethod.label,
  val originCountry: String = "Global",
  val regionCode: String = "GLOBAL",
  val isRegionLocked: Boolean = false,
  val regionNote: String = "Global • Region-Free",
  val creatorUrl: String,
  val playStoreUrl: String? = null,
  val downloadAssetUrl: String? = null,
  val downloadFileName: String = "${id.lowercase()}_package.json",
  val supportedLanguages: Set<GameLanguage> = setOf(GameLanguage.ENGLISH),
  val aggregatedReviews: List<GameReview> = emptyList(),
) {
  val remoteImageUrl: String?
    get() = creatorImageUrls.firstOrNull()

  val hasPictures: Boolean
    get() = creatorImageUrls.isNotEmpty()

  val primaryGameplayVideoUrl: String?
    get() = gameplayVideoUrls.firstOrNull()

  val hasGameplayVideo: Boolean
    get() = gameplayVideoUrls.isNotEmpty()

  val hasDirectApk: Boolean
    get() =
      !downloadAssetUrl.isNullOrBlank() &&
        (downloadAssetUrl.contains(".apk", ignoreCase = true) ||
          downloadFileName.endsWith(".apk", ignoreCase = true))

  val isOnlineOnly: Boolean
    get() = !isCloudGame && !isOfflinePlayable

  val effectiveLanguages: Set<GameLanguage>
    get() = supportedLanguages.ifEmpty { setOf(GameLanguage.ENGLISH) }

  val effectiveStyles: Set<GameStyle>
    get() =
      buildSet {
        addAll(styles)
        if (isPixelArt) add(GameStyle.PIXEL_ART)
        if (isOnlineOnly) add(GameStyle.MULTIPLAYER_COOP)
        if (isEmpty()) {
          add(
            if (dimension == GameDimension.THREE_D) GameStyle.STYLIZED_3D
            else GameStyle.RETRO_ARCADE
          )
        }
      }

  val isSpecIntense: Boolean
    get() =
      specs.minRamGb >= 4 ||
        specs.recRamGb >= 6 ||
        specs.estimatedTotalStorageMb >= 800 ||
        (dimension == GameDimension.THREE_D && specs.minRamGb >= 3)

  val isSmallDev: Boolean
    get() =
      isIndie &&
        reviewCount < 2500 &&
        primarySource != SourcePlatform.GEFORCE_NOW &&
        primarySource != SourcePlatform.STEAM

  val isOnGooglePlay: Boolean
    get() =
      primarySource == SourcePlatform.GOOGLE_PLAY ||
        alsoOnGooglePlay ||
        SourcePlatform.GOOGLE_PLAY in additionalSources ||
        !playStoreUrl.isNullOrBlank()

  val formattedPrice: String
    get() =
      if (priceCents == 0) {
        "FREE"
      } else {
        val dollars = priceCents / 100
        val cents = priceCents % 100
        String.format(java.util.Locale.US, "$%d.%02d", dollars, cents)
      }

  val storePriorityTier: Int
    get() =
      when {
        isCloudGame -> 6 + controllerSupport.priorityRank
        else -> controllerSupport.priorityRank * 2 + if (isIndie) 0 else 1
      }

  val priorityBadgeLabel: String
    get() =
      when {
        isCloudGame -> cloudPlatformLabel ?: "Cloud Game"
        controllerSupport == ControllerSupport.FULL_BLUETOOTH && isIndie ->
          "Priority #1 • BT Pad + Indie"
        controllerSupport == ControllerSupport.FULL_BLUETOOTH ->
          "Priority #2 • BT Controller"
        controllerSupport == ControllerSupport.PARTIAL_CONTROLLER && isIndie ->
          "Indie • Partial BT Pad"
        isIndie -> "Indie Local"
        else -> "Local Port"
      }
}

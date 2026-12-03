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
  RPG("Tactics RPG"),
  PLATFORMER("Platformer"),
  PUZZLE("Puzzle"),
  STRATEGY("Strategy"),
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

enum class AppThemeMode(val label: String, val subtitle: String) {
  DARK("Dark Mode", "Midnight Console"),
  LIGHT("Light Mode", "Clean Studio"),
  DUCK_DETECTIVE("Duck Detective", "Noir Trench & Gold"),
  PINK_PURPLE_FLOWER("Pink & Purple Flower", "Sakura Blossom"),
  RAINY_FROG("Rainy Frog", "Mossy Pond & Rain"),
}

enum class SortOption(val label: String) {
  PRIORITY("Controller → Indie"),
  BEST_FOR_PHONE("Best for Your Phone"),
  PRICE_LOW_HIGH("Price: Low → High"),
  PRICE_HIGH_LOW("Price: High → Low"),
  STORAGE_SMALLEST("Est. Size: Smallest"),
  TOP_RATED("Top Rated"),
}

enum class PictureFilter(val label: String) {
  ALL("All Media"),
  WITH_PICTURES("With Pictures"),
  NO_PICTURES("No Pictures"),
}

enum class SourcePlatform(val label: String) {
  GITHUB("GitHub"),
  ITCH_IO("Itch.io"),
  FDROID("F-Droid"),
  GOOGLE_PLAY("Google Play"),
  PATREON("Patreon"),
  KO_FI("Ko-fi"),
  GITLAB("GitLab"),
  CODEBERG("Codeberg"),
  GAMERPOWER("GamerPower"),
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
  val aggregatedReviews: List<GameReview> = emptyList(),
) {
  val remoteImageUrl: String?
    get() = creatorImageUrls.firstOrNull()

  val hasPictures: Boolean
    get() = creatorImageUrls.isNotEmpty()

  val isOnGooglePlay: Boolean
    get() =
      primarySource == SourcePlatform.GOOGLE_PLAY ||
        alsoOnGooglePlay ||
        SourcePlatform.GOOGLE_PLAY in additionalSources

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

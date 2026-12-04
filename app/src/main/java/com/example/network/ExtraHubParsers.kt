package com.example.network

import com.example.model.ControllerSupport
import com.example.model.CreatorPaymentMethod
import com.example.model.GameDimension
import com.example.model.GameSpecs
import com.example.model.LocalGame
import com.example.model.SourcePlatform
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import org.jsoup.Jsoup

/**
 * Parsers for expanded Android game directories and paginated browse pages:
 * Itch.io paginated browse HTML, Aptoide v7 API, AppBrain, APKCombo, APKMirror,
 * IndieDB (Android), Pocket Gamer, and DroidGamers.
 * Strictly enforces Android availability, PG-13 policy compliance, and real creator artwork.
 */
object ExtraHubParsers {

  private val moshi = Moshi.Builder().build()
  private val mapAdapter =
    moshi.adapter<Map<String, Any?>>(
      Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

  @Suppress("UNCHECKED_CAST")
  private fun parseJsonObj(json: String): Map<String, Any?>? =
    runCatching { mapAdapter.fromJson(json) }.getOrNull()

  private fun Map<String, Any?>.str(key: String, default: String = ""): String =
    when (val v = this[key]) {
      null -> default
      is String -> v
      else -> v.toString()
    }

  private fun Map<String, Any?>.numDouble(key: String, default: Double = 0.0): Double =
    when (val v = this[key]) {
      is Number -> v.toDouble()
      is String -> v.toDoubleOrNull() ?: default
      else -> default
    }

  private fun Map<String, Any?>.numInt(key: String, default: Int = 0): Int =
    when (val v = this[key]) {
      is Number -> v.toInt()
      is String -> v.toIntOrNull() ?: default
      else -> default
    }

  private fun Map<String, Any?>.numLong(key: String, default: Long = 0L): Long =
    when (val v = this[key]) {
      is Number -> v.toLong()
      is String -> v.toLongOrNull() ?: default
      else -> default
    }

  @Suppress("UNCHECKED_CAST")
  private fun Map<String, Any?>.obj(key: String): Map<String, Any?>? =
    this[key] as? Map<String, Any?>

  @Suppress("UNCHECKED_CAST")
  private fun Map<String, Any?>.objList(key: String): List<Map<String, Any?>> =
    (this[key] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()

  fun parseItchBrowseHtml(
    html: String,
    limit: Int = 40,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("div.game_cell").forEach { cell ->
      if (out.size >= limit) return@forEach
      val titleAnchor = cell.selectFirst("a.title.game_link, a.game_link, a.thumb_link") ?: return@forEach
      val url = titleAnchor.attr("href").trim()
      if (!url.startsWith("http") || !seen.add(url)) return@forEach

      val title =
        cell.selectFirst("a.title.game_link, div.game_title a")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: titleAnchor.attr("title").trim().ifBlank { titleAnchor.text().trim() }
      if (title.length < 2) return@forEach

      val author = cell.selectFirst("div.game_author a, .game_author")?.text()?.trim().orEmpty().ifBlank { "Itch.io Creator" }
      val summary = cell.selectFirst("div.game_text")?.text()?.trim().orEmpty()
      val genreText = cell.selectFirst("div.game_genre")?.text()?.trim().orEmpty()
      val priceText = cell.selectFirst("div.price_value, span.price_value")?.text()?.trim()
      val fullText = "$title $summary $genreText ${cell.text()}"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, "$summary $genreText")) return@forEach
      if (!DiscoveryInference.isConfirmedAndroidRelease(fullText, explicitAndroidPlatform = true)) return@forEach

      val imgUrls =
        cell.select("img").mapNotNull { img ->
          img.attr("data-lazy_src").ifBlank { img.attr("data-src") }.ifBlank { img.attr("src") }
            .trim()
            .takeIf { it.startsWith("http") }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val priceCents = DiscoveryInference.parsePriceCents(priceText)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 175)
      val styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly)
      val platforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true)
      val (payMethod, paySummary) =
        DiscoveryInference.inferPaymentMethod(
          text = fullText,
          priceCents = priceCents,
          defaultMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.ITCH_PAY_WHAT_YOU_WANT,
        )

      out.add(
        LocalGame(
          id = "itch_${url.hashCode()}",
          title = title.take(72),
          developer = author.take(48),
          isIndie = true,
          controllerSupport = controller,
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = "Itch.io Creator Release • ${platforms.joinToString(" + ")}",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.5f,
          reviewCount = 12,
          releaseYear = 2026,
          shortTagline = summary.take(120).ifBlank { "Indie Android release by $author on Itch.io." },
          description = summary.take(450).ifBlank { "Published directly by $author on Itch.io ($genreText)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 175,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Device",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0",
              targetFps = "60 FPS",
              testedControllers =
                if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth Gamepad", "USB-C Pad")
                else listOf("Touch / Basic Pad"),
              controllerFeatures = listOf("Itch.io Browse Release"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = platforms,
          primarySource = SourcePlatform.ITCH_IO,
          paymentMethod = payMethod,
          paymentSummary = paySummary,
          originCountry = "Global (Indie)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Creator Direct",
          creatorUrl = url,
          supportedLanguages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.ITCH_IO),
        )
      )
    }
    return out
  }

  fun parseAptoideListJson(
    json: String,
    limit: Int = 50,
  ): List<LocalGame> {
    val root = parseJsonObj(json) ?: return emptyList()
    val datalist = root.obj("datalist") ?: root
    val list = datalist.objList("list")
    val out = mutableListOf<LocalGame>()
    val seen = mutableSetOf<String>()

    for (item in list) {
      if (out.size >= limit) break
      val pkg = item.str("package").trim()
      val title = item.str("name").trim()
      if (pkg.isBlank() || title.isBlank() || !pkg.contains('.') || !seen.add(pkg)) continue

      val devName = item.obj("developer")?.str("name")?.ifBlank { null } ?: "Aptoide Android Studio"
      val sizeBytes = item.numLong("size", 0L)
      val sizeMb = if (sizeBytes > 0L) (sizeBytes / (1024L * 1024L)).toInt().coerceIn(12, 8000) else 220
      val stats = item.obj("stats")
      val downloads = stats?.numInt("downloads", 50)?.coerceAtLeast(1) ?: 50
      val rawRating = stats?.obj("rating")?.numDouble("avg", 0.0) ?: 4.3
      val rating = rawRating.toFloat().coerceIn(3.2f, 5.0f)
      val icon = item.str("icon").trim()
      val graphic = item.str("graphic").trim()
      val images = DiscoveryInference.filterCreatorImageUrls(listOf(graphic, icon))
      val fullText = "$title $pkg $devName"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, "$pkg $devName")) continue

      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, sizeMb)
      val styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly)
      val storeName = item.obj("store")?.str("name")?.ifBlank { null } ?: "apps"
      val uname = item.str("uname").ifBlank { pkg.replace('.', '-') }

      out.add(
        LocalGame(
          id = "aptoide_$pkg",
          title = title.take(72),
          developer = devName.take(48),
          isIndie = downloads < 25_000,
          controllerSupport = controller,
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = if (isOnlineOnly) "Aptoide Online Android APK" else "Aptoide Android APK",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = rating,
          reviewCount = downloads,
          releaseYear = 2026,
          shortTagline = "Android release ($pkg) indexed on Aptoide.",
          description = "Android APK package $pkg by $devName (~$sizeMb MB, $downloads downloads).",
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = sizeMb,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 24,
              minAndroidLabel = "Android 7.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("Aptoide APK Store"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.APTOIDE,
          additionalSources = setOf(SourcePlatform.GOOGLE_PLAY),
          alsoOnGooglePlay = true,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • Aptoide APK",
          originCountry = "Global (Aptoide)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Aptoide ($storeName)",
          creatorUrl = "https://en.aptoide.com/app/$uname",
          playStoreUrl = "https://play.google.com/store/apps/details?id=$pkg",
          downloadFileName = "$pkg.apk",
          supportedLanguages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.APTOIDE),
        )
      )
    }
    return out
  }

  fun parseAppBrainHtml(
    html: String,
    categoryHint: String = "",
    limit: Int = 45,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("a[href*='/app/']").forEach { anchor ->
      if (out.size >= limit) return@forEach
      val href = anchor.attr("href").trim()
      val pkg = Regex("""/app/[^/]+/([a-zA-Z0-9_]+\.[a-zA-Z0-9_.]+)""").find(href)?.groupValues?.getOrNull(1)
        ?: Regex("""/([a-zA-Z0-9_]+\.[a-zA-Z0-9_.]+)$""").find(href)?.groupValues?.getOrNull(1)
        ?: return@forEach
      if (!pkg.contains('.') || !seen.add(pkg)) return@forEach

      val container = anchor.closest("tr, div.browse-app, div.bstats-app-text, div.app-item, li, article") ?: anchor.parent() ?: anchor
      val title =
        container.selectFirst(".browse-app-title, .app-title, h3, h4")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: anchor.attr("title").trim().ifBlank { anchor.text().trim() }
      if (title.length < 2) return@forEach

      val extra = container.text().trim()
      val fullText = "$title $categoryHint $extra"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, "$categoryHint $extra")) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          val raw = img.attr("data-src").ifBlank { img.attr("src") }.trim()
          when {
            raw.startsWith("http") -> raw
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("/") -> "https://www.appbrain.com$raw"
            else -> null
          }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val priceCents = DiscoveryInference.parsePriceCents(extra)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 260)
      val fullUrl =
        when {
          href.startsWith("http") -> href
          href.startsWith("/") -> "https://www.appbrain.com$href"
          else -> "https://www.appbrain.com/app/$pkg"
        }

      out.add(
        LocalGame(
          id = "appbrain_$pkg",
          title = title.take(72),
          developer = "Google Play / AppBrain Studio",
          isIndie = fullText.lowercase().contains("indie"),
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = if (isOnlineOnly) "AppBrain • Play Store (Online)" else "AppBrain • Google Play Ranking",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.5f,
          reviewCount = 65,
          releaseYear = 2026,
          shortTagline = "Google Play game ($pkg) tracked on AppBrain.",
          description = extra.take(420).ifBlank { "Google Play Android ranking for $pkg via AppBrain." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 260,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Controller / Touch"),
              controllerFeatures = listOf("AppBrain Play Ranking"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.APPBRAIN,
          additionalSources = setOf(SourcePlatform.GOOGLE_PLAY),
          alsoOnGooglePlay = true,
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.GOOGLE_PLAY_BILLING,
          paymentSummary =
            if (priceCents == 0) "Free • AppBrain / Play"
            else "Play Store (${String.format(java.util.Locale.US, "$%.2f", priceCents / 100.0)})",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • AppBrain + Play",
          creatorUrl = fullUrl,
          playStoreUrl = "https://play.google.com/store/apps/details?id=$pkg",
          supportedLanguages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.APPBRAIN),
        )
      )
    }
    return out
  }

  fun parseApkComboHtml(
    html: String,
    categoryHint: String = "",
    limit: Int = 40,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("a.l_item, a[href*='.']").forEach { anchor ->
      if (out.size >= limit) return@forEach
      val href = anchor.attr("href").trim()
      val pkg = Regex("""/([a-zA-Z0-9_]+\.[a-zA-Z0-9_.]+)/?$""").find(href)?.groupValues?.getOrNull(1)
        ?: return@forEach
      if (
        !pkg.contains('.') ||
        pkg.endsWith(".html") ||
        pkg.endsWith(".php") ||
        pkg.startsWith("com.apkcombo") ||
        pkg in setOf("com.android.vending", "com.android.chrome", "com.apkcombo.installer", "com.google.android.gms") ||
        !seen.add(pkg)
      ) {
        return@forEach
      }

      val container = anchor.closest("div.l_item, li, div.item, article") ?: anchor
      val rawTitle =
        container.selectFirst("span.name, .name, h3, h4")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: anchor.attr("title").trim().ifBlank { anchor.text().trim() }
      val extra = container.text().trim()
      if (
        extra.contains("Tools ·", ignoreCase = true) ||
        extra.contains("Communication ·", ignoreCase = true) ||
        extra.contains("Productivity ·", ignoreCase = true)
      ) {
        return@forEach
      }
      val title = rawTitle.replace(Regex("""\s+(?:Tools|Communication|Productivity|Educational|Action|Arcade|Adventure|Puzzle|Racing|Role Playing|Simulation|Strategy|Sports|Casual|Card|Board)\s*·.*$"""), "").trim()
      if (
        title.length < 2 ||
        title.equals("APKCombo", ignoreCase = true) ||
        title.contains("APKCombo Installer", ignoreCase = true)
      ) {
        return@forEach
      }

      val fullText = "$title $categoryHint $extra"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, "$categoryHint $extra")) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          img.attr("data-src").ifBlank { img.attr("src") }.trim().takeIf { it.startsWith("http") }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 240)
      val fullUrl =
        when {
          href.startsWith("http") -> href
          href.startsWith("/") -> "https://apkcombo.com$href"
          else -> "https://apkcombo.com/$pkg/"
        }

      out.add(
        LocalGame(
          id = "apkcombo_$pkg",
          title = title.take(72),
          developer = "APKCombo Android Publisher",
          isIndie = fullText.lowercase().contains("indie"),
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = if (isOnlineOnly) "APKCombo Online Android APK" else "APKCombo Android APK",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.4f,
          reviewCount = 45,
          releaseYear = 2026,
          shortTagline = "Android package ($pkg) indexed on APKCombo.",
          description = extra.take(400).ifBlank { "Published in APKCombo Android Games ($pkg)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 240,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 24,
              minAndroidLabel = "Android 7.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("APKCombo Package"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.APKCOMBO,
          additionalSources = setOf(SourcePlatform.GOOGLE_PLAY),
          alsoOnGooglePlay = true,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • APKCombo",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • APKCombo + Play",
          creatorUrl = fullUrl,
          playStoreUrl = "https://play.google.com/store/apps/details?id=$pkg",
          downloadFileName = "$pkg.apk",
          supportedLanguages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.APKCOMBO),
        )
      )
    }
    return out
  }

  fun parseApkMirrorHtml(
    html: String,
    limit: Int = 35,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("div.appRow, a.fontBlack[href*='/apk/']").forEach { node ->
      if (out.size >= limit) return@forEach
      val anchor = if (node.tagName() == "a") node else node.selectFirst("a.fontBlack[href*='/apk/'], a[href*='/apk/']") ?: return@forEach
      val href = anchor.attr("href").trim()
      if (!href.contains("/apk/")) return@forEach
      val key = href.trimEnd('/').substringAfterLast('/')
      if (key.length < 2 || !seen.add(key)) return@forEach

      val container = anchor.closest("div.appRow, div.listWidget, li, article") ?: anchor.parent() ?: anchor
      val title = anchor.text().trim().ifBlank { anchor.attr("title").trim() }
      if (title.length < 2) return@forEach
      val dev = container.selectFirst("a.byDeveloper, .byDeveloper")?.text()?.trim().orEmpty().ifBlank { "APKMirror Verified Dev" }
      val extra = container.text().trim()
      val fullText = "$title $dev $extra"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, "$dev $extra")) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          val raw = img.attr("data-src").ifBlank { img.attr("src") }.trim()
          when {
            raw.startsWith("http") -> raw
            raw.startsWith("/") -> "https://www.apkmirror.com$raw"
            else -> null
          }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 220)
      val fullUrl = if (href.startsWith("http")) href else "https://www.apkmirror.com$href"

      out.add(
        LocalGame(
          id = "apkmirror_${key.hashCode()}",
          title = title.take(72),
          developer = dev.take(48),
          isIndie = fullText.lowercase().contains("indie"),
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = if (isOnlineOnly) "APKMirror Online Android Game" else "APKMirror Signed Android Game",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.5f,
          reviewCount = 40,
          releaseYear = 2026,
          shortTagline = "Signed Android game release by $dev on APKMirror.",
          description = extra.take(420).ifBlank { "Verified Android game upload on APKMirror." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 220,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("APKMirror Signed APK"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.APKMIRROR,
          alsoOnGooglePlay = true,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • APKMirror",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • APKMirror",
          creatorUrl = fullUrl,
          supportedLanguages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.APKMIRROR),
        )
      )
    }
    return out
  }

  fun parseIndieDbAndroidHtml(
    html: String,
    limit: Int = 35,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("div.row.rowcontent, div.table div.row, a[href*='/games/']").forEach { node ->
      if (out.size >= limit) return@forEach
      val anchor = if (node.tagName() == "a") node else node.selectFirst("a[href*='/games/']") ?: return@forEach
      val href = anchor.attr("href").trim()
      val slug = Regex("""/games/([a-zA-Z0-9_-]+)""").find(href)?.groupValues?.getOrNull(1) ?: return@forEach
      if (!seen.add(slug)) return@forEach

      val container = anchor.closest("div.row, article, li") ?: anchor.parent() ?: anchor
      val title =
        container.selectFirst("h4 a, h4, h3, .title")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: anchor.attr("title").trim().ifBlank { anchor.text().trim() }
      if (title.length < 2 || title.equals("Games", ignoreCase = true)) return@forEach

      val desc = container.selectFirst("p")?.text()?.trim().orEmpty()
      val fullText = "$title $desc Android indie"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, desc)) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          val raw = img.attr("data-src").ifBlank { img.attr("src") }.trim()
          when {
            raw.startsWith("http") -> raw
            raw.startsWith("/") -> "https://www.indiedb.com$raw"
            else -> null
          }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 200)
      val fullUrl = if (href.startsWith("http")) href else "https://www.indiedb.com$href"

      out.add(
        LocalGame(
          id = "indiedb_$slug",
          title = title.take(72),
          developer = "IndieDB Creator",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = "IndieDB Android Indie Showcase",
          priceCents = DiscoveryInference.parsePriceCents(desc),
          genre = DiscoveryInference.inferGenre(fullText),
          styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.6f,
          reviewCount = 32,
          releaseYear = 2026,
          shortTagline = desc.take(120).ifBlank { "Indie Android release showcased on IndieDB." },
          description = desc.take(450).ifBlank { "Listed in IndieDB Android Games ($slug)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 200,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("IndieDB Android"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true),
          primarySource = SourcePlatform.INDIEDB,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "IndieDB Direct",
          originCountry = "Global (Indie)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • IndieDB",
          creatorUrl = fullUrl,
          supportedLanguages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.INDIEDB),
        )
      )
    }
    return out
  }

  fun parsePocketGamerHtml(
    html: String,
    limit: Int = 35,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("a[href*='/games/']").forEach { anchor ->
      if (out.size >= limit) return@forEach
      val href = anchor.attr("href").trim()
      val slug = Regex("""/games/([a-zA-Z0-9_-]+)/?$""").find(href)?.groupValues?.getOrNull(1)
        ?: Regex("""/games/[a-zA-Z0-9_-]+/([a-zA-Z0-9_-]+)/?$""").find(href)?.groupValues?.getOrNull(1)
        ?: return@forEach
      if (!seen.add(slug)) return@forEach

      val container = anchor.closest("article, div.game, div.card, li") ?: anchor.parent() ?: anchor
      val title =
        container.selectFirst("h2, h3, h4, .title")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: anchor.attr("title").trim().ifBlank { anchor.text().trim() }
      if (title.length < 2) return@forEach

      val extra = container.text().trim()
      val fullText = "$title $extra Android Pocket Gamer"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, extra)) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          val raw = img.attr("data-src").ifBlank { img.attr("src") }.trim()
          when {
            raw.startsWith("http") -> raw
            raw.startsWith("/") -> "https://www.pocketgamer.com$raw"
            else -> null
          }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val priceCents = DiscoveryInference.parsePriceCents(extra)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 280)
      val fullUrl = if (href.startsWith("http")) href else "https://www.pocketgamer.com$href"

      out.add(
        LocalGame(
          id = "pg_$slug",
          title = title.take(72),
          developer = "Pocket Gamer Featured",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = "Pocket Gamer Android Directory",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.6f,
          reviewCount = 42,
          releaseYear = 2026,
          shortTagline = extra.take(120).ifBlank { "Reviewed Android game on Pocket Gamer." },
          description = extra.take(420).ifBlank { "Featured Android title on Pocket Gamer ($slug)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 280,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("Pocket Gamer Reviewed"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.POCKET_GAMER,
          alsoOnGooglePlay = true,
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.GOOGLE_PLAY_BILLING,
          paymentSummary =
            if (priceCents == 0) "Free • Pocket Gamer"
            else "Pocket Gamer (${String.format(java.util.Locale.US, "$%.2f", priceCents / 100.0)})",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Pocket Gamer",
          creatorUrl = fullUrl,
          supportedLanguages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.POCKET_GAMER),
        )
      )
    }
    return out
  }

  fun parsePocketGamerRssXml(
    xml: String,
    limit: Int = 30,
  ): List<LocalGame> {
    if (xml.isBlank()) return emptyList()
    val doc = Jsoup.parse(xml, "", org.jsoup.parser.Parser.xmlParser())
    val out = mutableListOf<LocalGame>()
    val seen = mutableSetOf<String>()
    doc.select("item").forEach { item ->
      if (out.size >= limit) return@forEach
      val rawTitle = item.selectFirst("title")?.text()?.trim().orEmpty()
      val link = item.selectFirst("link")?.text()?.trim().orEmpty()
      if (rawTitle.length < 3 || !link.startsWith("http") || !seen.add(link)) return@forEach
      val rawDesc = item.selectFirst("description")?.text().orEmpty()
      val plainDesc = Jsoup.parseBodyFragment(rawDesc).text().trim()
      val fullText = "$rawTitle $plainDesc"
      val lower = fullText.lowercase()
      val isMobileOrAndroid =
        lower.contains("android") || lower.contains("mobile") || lower.contains("google play") || lower.contains("rpg") || lower.contains("roguelike") || lower.contains("game")
      val isAppleOnly =
        lower.contains("apple arcade exclusive") ||
          lower.contains("ios only") ||
          ((lower.contains("iphone game of the year") || lower.contains("ipad game of the year") || lower.contains("app store award")) && !lower.contains("android") && !lower.contains("google play"))
      if (!isMobileOrAndroid || isAppleOnly) return@forEach
      if (!DiscoveryInference.isPureAndroidGameNotMod(rawTitle, plainDesc, requirePositiveGameSignal = true)) return@forEach

      val mediaThumb =
        item.selectFirst("media|thumbnail, media|content, enclosure")
          ?.let { el -> el.attr("url").ifBlank { el.attr("src") }.trim() }
      val descImg = Jsoup.parseBodyFragment(rawDesc).selectFirst("img")?.attr("src")?.trim()
      val images = DiscoveryInference.filterCreatorImageUrls(listOfNotNull(mediaThumb, descImg))
      val priceCents = DiscoveryInference.parsePriceCents(fullText)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 260)

      out.add(
        LocalGame(
          id = "pg_rss_${link.hashCode()}",
          title = rawTitle.take(72),
          developer = "Pocket Gamer Featured",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = "Pocket Gamer Android RSS",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.5f,
          reviewCount = 36,
          releaseYear = 2026,
          shortTagline = plainDesc.take(120).ifBlank { "Featured mobile game on Pocket Gamer." },
          description = plainDesc.take(420).ifBlank { rawTitle },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 260,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("Pocket Gamer Featured"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true),
          primarySource = SourcePlatform.POCKET_GAMER,
          alsoOnGooglePlay = lower.contains("google play"),
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.GOOGLE_PLAY_BILLING,
          paymentSummary = if (priceCents == 0) "Free • Pocket Gamer" else "Paid • Pocket Gamer",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Pocket Gamer",
          creatorUrl = link,
          supportedLanguages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.POCKET_GAMER),
        )
      )
    }
    return out
  }

  fun parseDroidGamersHtml(
    html: String,
    limit: Int = 30,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("article").forEach { article ->
      if (out.size >= limit) return@forEach
      val anchor = article.selectFirst("h2 a[href], h3 a[href], a.entry-title-link, a[href]") ?: return@forEach
      val href = anchor.attr("href").trim()
      if (!href.startsWith("http") || !seen.add(href)) return@forEach

      val rawTitle = anchor.text().trim()
      if (rawTitle.length < 3) return@forEach
      val playUrl = article.selectFirst("a[href*='play.google.com/store/apps/details']")?.attr("href")?.trim()
      val summary = article.selectFirst("div.entry-summary, div.entry-content p, p")?.text()?.trim().orEmpty()
      val fullText = "$rawTitle $summary Android game"
      if (!DiscoveryInference.isPureAndroidGameNotMod(rawTitle, summary)) return@forEach

      val imgUrls =
        article.select("img").mapNotNull { img ->
          img.attr("data-src").ifBlank { img.attr("src") }.trim().takeIf { it.startsWith("http") }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 250)

      out.add(
        LocalGame(
          id = "dg_${href.hashCode()}",
          title = rawTitle.take(72),
          developer = "DroidGamers Spotlight",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = "DroidGamers Android Feature",
          priceCents = DiscoveryInference.parsePriceCents(fullText),
          genre = DiscoveryInference.inferGenre(fullText),
          styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.5f,
          reviewCount = 28,
          releaseYear = 2026,
          shortTagline = summary.take(120).ifBlank { "Featured Android game on DroidGamers." },
          description = summary.take(420).ifBlank { rawTitle },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 250,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("DroidGamers Spotlight"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.DROIDGAMERS,
          additionalSources = if (playUrl != null) setOf(SourcePlatform.GOOGLE_PLAY) else emptySet(),
          alsoOnGooglePlay = playUrl != null,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "DroidGamers Feature",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • DroidGamers",
          creatorUrl = href,
          playStoreUrl = playUrl,
          supportedLanguages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.DROIDGAMERS),
        )
      )
    }
    return out
  }
}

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
 * Live parsers for TapTap and similar Android mobile game discovery hubs
 * (TapTap, MiniReview, Uptodown, QooApp, and APKPure).
 * Extracts only real creator artwork and strictly enforces Android + PG-13 policy rules.
 */
object MobileHubParsers {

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

  fun parseTapTapApiJson(
    json: String,
    defaultOnline: Boolean = false,
    limit: Int = 30,
  ): List<LocalGame> {
    val root = parseJsonObj(json) ?: return emptyList()
    val data = root.obj("data") ?: root
    val items = data.objList("list").ifEmpty { data.objList("items") }
    val out = mutableListOf<LocalGame>()

    for (entry in items) {
      if (out.size >= limit) break
      val app = entry.obj("app") ?: entry
      val id = app.numLong("id", 0L).takeIf { it > 0L }
        ?: entry.numLong("id", 0L).takeIf { it > 0L }
        ?: continue
      val title = app.str("title").ifBlank { app.str("name") }.trim()
      if (title.isBlank()) continue

      val devList = app.objList("developers")
      val developer =
        devList.firstOrNull()?.str("name")?.ifBlank { null }
          ?: app.str("author").ifBlank { "TapTap Indie Studio" }
      val descObj = app.obj("description")
      val description =
        descObj?.str("text")?.ifBlank { null }
          ?: app.str("description").takeIf { !it.startsWith("{") }?.ifBlank { null }
          ?: app.str("rec_text").ifBlank { "" }
      val tags =
        app.objList("tags").mapNotNull { it.str("value").ifBlank { it.str("name") }.ifBlank { null } }
      val fullText = "$title $description ${tags.joinToString(" ")}"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, fullText)) continue
      if (!DiscoveryInference.isConfirmedAndroidRelease(fullText, explicitAndroidPlatform = true)) continue

      val iconUrl = app.obj("icon")?.str("url").orEmpty().ifBlank { app.str("icon") }
      val bannerUrl = app.obj("banner")?.str("url").orEmpty().ifBlank { app.obj("cover")?.str("url").orEmpty() }
      val screenshots = app.objList("screenshots").mapNotNull { it.str("url").ifBlank { null } }
      val images =
        DiscoveryInference.filterCreatorImageUrls(
          listOf(bannerUrl) + screenshots + listOf(iconUrl)
        )
      val rawVideoCandidates =
        buildList {
          app.obj("video")?.let { v ->
            add(v.str("url"))
            add(v.str("play_url"))
            add(v.str("video_url"))
            add(v.str("mp4_url"))
          }
          app.objList("videos").forEach { v ->
            add(v.str("url"))
            add(v.str("play_url"))
            add(v.str("video_url"))
            add(v.str("mp4_url"))
          }
          addAll(DiscoveryInference.extractGameplayVideoUrls(description))
        }
      val gameplayVideos =
        rawVideoCandidates
          .mapNotNull { DiscoveryInference.normalizeGameplayVideoUrl(it) }
          .distinct()
          .take(4)
      val videoThumb =
        app.obj("video")?.obj("cover")?.str("url")?.takeIf { it.startsWith("http") }
          ?: DiscoveryInference.inferVideoThumbnailUrl(gameplayVideos, images.firstOrNull())

      val stat = app.obj("stat")
      val rawScore = stat?.obj("rating")?.numDouble("score", 0.0) ?: app.numDouble("score", 0.0)
      val rating =
        when {
          rawScore > 5.0 -> (rawScore / 2.0).toFloat().coerceIn(3.0f, 5.0f)
          rawScore > 0.0 -> rawScore.toFloat().coerceIn(3.0f, 5.0f)
          else -> 4.5f
        }
      val reviewCount =
        stat?.numInt("review_count", 0)?.takeIf { it > 0 }
          ?: stat?.numInt("hits_total", 100)?.coerceAtLeast(1)
          ?: 100

      val priceText = app.obj("price")?.str("taptap_current").orEmpty().ifBlank { app.str("price") }
      val priceCents = DiscoveryInference.parsePriceCents(priceText)
      val isOnlineOnly = defaultOnline || DiscoveryInference.inferIsOnlineOnly(fullText)
      val isOffline = !isOnlineOnly
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 320)
      val styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly)
      val lower = fullText.lowercase()
      val isIndie = lower.contains("indie") || reviewCount < 5000 || tags.any { it.equals("Indie", ignoreCase = true) }

      out.add(
        LocalGame(
          id = "taptap_$id",
          title = title.take(75),
          developer = developer.take(50),
          isIndie = isIndie,
          controllerSupport = controller,
          isOfflinePlayable = isOffline,
          isCloudGame = false,
          networkNote =
            if (isOnlineOnly) "TapTap Online Android Release"
            else "TapTap Android Release • Local Install",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          hasGacha = lower.contains("gacha") || lower.contains("summon"),
          hasInAppPurchases = lower.contains("in-app") || lower.contains("iap") || isOnlineOnly,
          hasAds = lower.contains("contains ads"),
          rating = rating,
          reviewCount = reviewCount,
          releaseYear = 2026,
          shortTagline =
            description.take(120).ifBlank {
              if (tags.isNotEmpty()) "TapTap Android • ${tags.take(3).joinToString(" • ")}"
              else "Live Android game discovered on TapTap."
            },
          description =
            description.take(500).ifBlank { "Published by $developer on TapTap (${tags.joinToString(", ")})." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = (estStorage * 0.85).toInt(),
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = if (minRam >= 4) "Snapdragon 865 / Dimensity" else "Snapdragon 680 / ARM64",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers =
                if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth Controller", "USB-C Gamepad")
                else listOf("Touch / Basic Pad"),
              controllerFeatures = listOf("TapTap Android Hub"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true),
          primarySource = SourcePlatform.TAPTAP,
          alsoOnGooglePlay = lower.contains("google play"),
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.STRIPE_DIRECT,
          paymentSummary =
            if (priceCents == 0) "Free on TapTap"
            else "TapTap (${String.format(java.util.Locale.US, "$%.2f", priceCents / 100.0)})",
          originCountry = "Global (TapTap)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • TapTap Android",
          creatorUrl = "https://www.taptap.io/app/$id",
          gameplayVideoUrls = gameplayVideos,
          gameplayVideoThumbnailUrl = videoThumb,
        )
      )
    }
    return out
  }

  fun parseTapTapHtml(
    html: String,
    defaultOnline: Boolean = false,
    limit: Int = 30,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("a[href*='/app/']").forEach { anchor ->
      if (out.size >= limit) return@forEach
      val href = anchor.attr("href")
      val appId = Regex("""/app/(\d+)""").find(href)?.groupValues?.getOrNull(1) ?: return@forEach
      if (!seen.add(appId)) return@forEach

      val container = anchor.closest("div.tap-app-item, div.app-card, li, article") ?: anchor.parent() ?: anchor
      val title =
        anchor.attr("title").trim().takeIf { it.isNotBlank() }
          ?: container.selectFirst("h2, h3, h4, .app-title, .title, span[title]")?.text()?.trim()?.takeIf { it.isNotBlank() }
          ?: anchor.text().trim()
      if (title.length < 2 || title.equals("Download", ignoreCase = true)) return@forEach

      val extraText = container.text().trim()
      val fullText = "$title $extraText"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, extraText)) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          img.attr("data-src").ifBlank { img.attr("src") }.trim().takeIf { it.startsWith("http") }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val isOnlineOnly = defaultOnline || DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 280)
      val styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly)

      out.add(
        LocalGame(
          id = "taptap_$appId",
          title = title.take(72),
          developer = "TapTap Studio",
          isIndie = true,
          controllerSupport = controller,
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = if (isOnlineOnly) "TapTap Online Android Game" else "TapTap Android Game",
          priceCents = DiscoveryInference.parsePriceCents(extraText),
          genre = DiscoveryInference.inferGenre(fullText),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.5f,
          reviewCount = 50,
          releaseYear = 2026,
          shortTagline = extraText.take(120).ifBlank { "Android game on TapTap." },
          description = extraText.take(400).ifBlank { "Listed on TapTap ($appId)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = (estStorage * 0.85).toInt(),
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Controller / Touch"),
              controllerFeatures = listOf("TapTap Hub"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.TAPTAP,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "TapTap Direct",
          originCountry = "Global (TapTap)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • TapTap",
          creatorUrl = "https://www.taptap.io/app/$appId",
        )
      )
    }
    return out
  }

  fun parseMiniReviewHtml(
    html: String,
    defaultOnline: Boolean = false,
    limit: Int = 30,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("a[href*='/']").forEach { anchor ->
      if (out.size >= limit) return@forEach
      val href = anchor.attr("href").trim()
      val match =
        Regex("""^/(action|adventure|arcade|board|card|casual|fighting|idle|music|platformer|puzzle|racing|roguelike|role-playing|rpg|shooter|simulation|sports|strategy|survival|trivia|word)/([a-z0-9-]+)""")
          .find(href.removePrefix("https://minireview.io"))
          ?: return@forEach
      val categorySlug = match.groupValues[1]
      val gameSlug = match.groupValues[2]
      if (!seen.add(gameSlug)) return@forEach

      val container = anchor.closest("article, div.game-card, div.card, li") ?: anchor.parent() ?: anchor
      val title =
        container.selectFirst("h2, h3, h4, .title, .game-title")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: anchor.text().trim().lines().firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
          ?: gameSlug.replace('-', ' ').replaceFirstChar { it.uppercase() }
      if (title.length < 2) return@forEach

      val contextText = "$title $categorySlug ${container.text()}"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, contextText)) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          val raw = img.attr("data-src").ifBlank { img.attr("src") }.trim()
          when {
            raw.startsWith("http") -> raw
            raw.startsWith("/") -> "https://minireview.io$raw"
            else -> null
          }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val lower = contextText.lowercase()
      val isOnlineOnly =
        if (lower.contains("offline")) false
        else defaultOnline || lower.contains("online") || DiscoveryInference.inferIsOnlineOnly(contextText)
      val dim = DiscoveryInference.inferDimension(contextText)
      val isPixel = DiscoveryInference.inferPixelArt(contextText)
      val controller = DiscoveryInference.inferControllerSupport(contextText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(contextText, dim, 220)
      val styles = DiscoveryInference.inferStyles(contextText, dim, isPixel, isOnlineOnly)
      val priceCents = DiscoveryInference.parsePriceCents(contextText)

      out.add(
        LocalGame(
          id = "minireview_$gameSlug",
          title = title.take(72),
          developer = "MiniReview Curated Indie",
          isIndie = true,
          controllerSupport = controller,
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote =
            if (isOnlineOnly) "MiniReview Curated Online Android Game"
            else "MiniReview Curated Offline Android Game",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre("$categorySlug $contextText"),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(contextText),
          contentRating = DiscoveryInference.inferContentRating(contextText),
          isPixelArt = isPixel,
          hasGacha = lower.contains("gacha"),
          hasInAppPurchases = lower.contains("iap") || lower.contains("in-app"),
          hasAds = lower.contains("ads") && !lower.contains("no ads") && !lower.contains("ad-free"),
          rating = 4.6f,
          reviewCount = 40,
          releaseYear = 2026,
          shortTagline = "Curated $categorySlug Android pick on MiniReview.",
          description = container.text().take(420).ifBlank { "Reviewed on MiniReview ($categorySlug)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = (estStorage * 0.85).toInt(),
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers =
                if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth Controller")
                else listOf("Touch / Basic Pad"),
              controllerFeatures = listOf("MiniReview Verified"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.MINIREVIEW,
          alsoOnGooglePlay = true,
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.GOOGLE_PLAY_BILLING,
          paymentSummary =
            if (priceCents == 0) "Free • MiniReview Pick"
            else "Paid (${String.format(java.util.Locale.US, "$%.2f", priceCents / 100.0)})",
          originCountry = "Global (Curated)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • MiniReview",
          creatorUrl = "https://minireview.io/$categorySlug/$gameSlug",
        )
      )
    }
    return out
  }

  fun parseUptodownHtml(
    html: String,
    categoryHint: String = "",
    limit: Int = 30,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("div.item, figure.item, article.item").forEach { item ->
      if (out.size >= limit) return@forEach
      val linkEl = item.selectFirst("a[href*='uptodown.com/android']") ?: item.selectFirst("a[href]") ?: return@forEach
      val url = linkEl.attr("href").trim()
      if (!url.startsWith("http")) return@forEach
      val slug = Regex("""https?://([^./]+)\.en\.uptodown\.com""").find(url)?.groupValues?.getOrNull(1)
        ?: url.hashCode().toString()
      if (!seen.add(slug)) return@forEach

      val title =
        item.selectFirst("div.name a, div.name, h2, h3")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: linkEl.attr("title").trim().ifBlank { linkEl.text().trim() }
      if (title.length < 2) return@forEach

      val desc = item.selectFirst("div.description, p")?.text()?.trim().orEmpty()
      val fullText = "$title $desc $categoryHint"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, "$desc $categoryHint")) return@forEach

      val imgUrls =
        item.select("img").mapNotNull { img ->
          img.attr("data-src").ifBlank { img.attr("src") }.trim().takeIf { it.startsWith("http") }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 240)
      val styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly)

      out.add(
        LocalGame(
          id = "uptodown_$slug",
          title = title.take(72),
          developer = "Uptodown Android Publisher",
          isIndie = fullText.lowercase().contains("indie") || categoryHint.equals("indie", ignoreCase = true),
          controllerSupport = controller,
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = if (isOnlineOnly) "Uptodown Online Android APK" else "Uptodown Local Android APK",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.4f,
          reviewCount = 35,
          releaseYear = 2026,
          shortTagline = desc.take(120).ifBlank { "Direct Android APK listing on Uptodown." },
          description = desc.take(450).ifBlank { "Published in Uptodown Android Games ($slug)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = (estStorage * 0.85).toInt(),
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 24,
              minAndroidLabel = "Android 7.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("Direct APK Hub"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.UPTODOWN,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • Uptodown APK",
          originCountry = "Global (Uptodown)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Region-Free APK",
          creatorUrl = url,
          downloadFileName = "$slug.apk",
        )
      )
    }
    return out
  }

  fun parseQooAppHtml(
    html: String,
    limit: Int = 25,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("a[href*='/en/app/']").forEach { anchor ->
      if (out.size >= limit) return@forEach
      val href = anchor.attr("href").trim()
      val appId = Regex("""/en/app/(\d+)""").find(href)?.groupValues?.getOrNull(1) ?: return@forEach
      if (!seen.add(appId)) return@forEach

      val container = anchor.closest("li, div.game-item, article, div.card") ?: anchor.parent() ?: anchor
      val title =
        container.selectFirst("h3, h4, .name, .title")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: anchor.attr("title").trim().ifBlank { anchor.text().trim() }
      if (title.length < 2) return@forEach

      val extra = container.text().trim()
      val fullText = "$title $extra anime"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, extra)) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          img.attr("data-src").ifBlank { img.attr("src") }.trim().takeIf { it.startsWith("http") }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText) || fullText.lowercase().contains("gacha")
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 450)
      val styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly)

      out.add(
        LocalGame(
          id = "qooapp_$appId",
          title = title.take(72),
          developer = "QooApp Global Studio",
          isIndie = false,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = if (isOnlineOnly) "QooApp Online Android Release" else "QooApp Global Android Release",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          hasGacha = fullText.lowercase().contains("gacha") || fullText.lowercase().contains("rpg"),
          hasInAppPurchases = true,
          rating = 4.5f,
          reviewCount = 80,
          releaseYear = 2026,
          shortTagline = "Global Android release discovered on QooApp.",
          description = extra.take(400).ifBlank { "Global / JP / KR Android game on QooApp ($appId)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = (estStorage * 0.85).toInt(),
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "Snapdragon 730G / Equivalent",
              graphicsApi = "Vulkan / OpenGL ES 3.2",
              targetFps = "60 FPS",
              testedControllers = listOf("Touch / Bluetooth Pad"),
              controllerFeatures = listOf("QooApp Global Hub"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.QOOAPP,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • QooApp Global",
          originCountry = "Global / Asia",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • QooApp",
          creatorUrl = "https://apps.qoo-app.com/en/app/$appId",
        )
      )
    }
    return out
  }

  fun parseApkPureHtml(
    html: String,
    categoryHint: String = "",
    limit: Int = 25,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val out = mutableListOf<LocalGame>()

    doc.select("a.apk-item, li.grid-col a[href], div.category-template-title a[href], a[data-dt-app], a.swiper-item-info-link, div.swiper-item a[href], a[href]").forEach { anchor ->
      if (out.size >= limit) return@forEach
      val href = anchor.attr("href").trim()
      val pathOnly = href.removePrefix("https://apkpure.com").removePrefix("http://apkpure.com").substringBefore('?')
      if (pathOnly.endsWith("/download") || pathOnly.endsWith(".html") || pathOnly.endsWith(".php")) return@forEach
      val pkg =
        anchor.attr("data-dt-app").trim().ifBlank {
          Regex("""^/(?:[^/]+/)?([a-zA-Z0-9_]+\.[a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)/?$""").find(pathOnly)?.groupValues?.getOrNull(1).orEmpty()
        }
      if (
        pkg.isBlank() ||
        !pkg.contains('.') ||
        pkg in setOf("com.apkpure.aegon", "com.android.vending", "com.android.chrome") ||
        !seen.add(pkg)
      ) {
        return@forEach
      }

      val container = anchor.closest("li, div.grid-item, div.apk-grid-item, div.swiper-item, div.apk-card") ?: anchor.parent() ?: anchor
      val rawTitle =
        container.selectFirst(".p1, .title, .apk-title, h3, span.name")?.text()?.trim()?.takeIf { it.isNotBlank() }
          ?: anchor.attr("title").trim().takeIf { it.isNotBlank() }
          ?: anchor.text().trim()
      val title = rawTitle.removeSuffix(" APK").trim()
      if (title.length < 2 || title.equals("Download", ignoreCase = true)) return@forEach

      val extra = "$title $categoryHint ${container.text()}"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, extra)) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          img.attr("data-original").ifBlank { img.attr("data-src") }.ifBlank { img.attr("src") }
            .trim()
            .takeIf { it.startsWith("http") }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(extra)
      val dim = DiscoveryInference.inferDimension(extra)
      val isPixel = DiscoveryInference.inferPixelArt(extra)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(extra, dim, 220)
      val styles = DiscoveryInference.inferStyles(extra, dim, isPixel, isOnlineOnly)
      val fullUrl =
        when {
          href.startsWith("http") -> href
          href.startsWith("/") -> "https://apkpure.com$href"
          else -> "https://apkpure.com/search?q=$pkg"
        }

      out.add(
        LocalGame(
          id = "apkpure_$pkg",
          title = title.take(72),
          developer = "APKPure Android Publisher",
          isIndie = categoryHint.contains("indie", ignoreCase = true) || extra.lowercase().contains("indie"),
          controllerSupport = DiscoveryInference.inferControllerSupport(extra),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = if (isOnlineOnly) "APKPure Online Android APK" else "APKPure Android APK",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(extra),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(extra),
          contentRating = DiscoveryInference.inferContentRating(extra),
          isPixelArt = isPixel,
          rating = 4.4f,
          reviewCount = 30,
          releaseYear = 2026,
          shortTagline = "Android release indexed via APKPure ($pkg).",
          description = "Android package $pkg listed on APKPure ($categoryHint).",
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = (estStorage * 0.85).toInt(),
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 24,
              minAndroidLabel = "Android 7.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("APKPure Listing"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.APKPURE,
          alsoOnGooglePlay = true,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • APKPure",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Region-Free APK",
          creatorUrl = fullUrl,
          downloadFileName = "$pkg.apk",
        )
      )
    }
    return out
  }

  /**
   * Parses Epic Games Store catalog / freeGamesPromotions JSON responses,
   * strictly keeping Android-capable or mobile-tagged releases.
   */
  fun parseEpicGamesAndroidJson(
    json: String,
    requireExplicitAndroid: Boolean = true,
    limit: Int = 25,
  ): List<LocalGame> {
    val root = parseJsonObj(json) ?: return emptyList()
    val data = root.obj("data") ?: root
    val catalog = data.obj("Catalog") ?: data
    val searchStore = catalog.obj("searchStore") ?: catalog
    val elements =
      searchStore.objList("elements")
        .ifEmpty { data.objList("elements") }
        .ifEmpty { data.objList("items") }

    val out = mutableListOf<LocalGame>()
    val seen = mutableSetOf<String>()
    for (el in elements) {
      if (out.size >= limit) break
      val id = el.str("id").ifBlank { el.str("productSlug") }.trim()
      val title = el.str("title").trim()
      if (id.isBlank() || title.isBlank() || !seen.add(id)) continue

      val description = el.str("description").trim()
      val sellerName = el.obj("seller")?.str("name")?.ifBlank { null } ?: "Epic Games Android Partner"
      val categories = el.objList("categories").mapNotNull { it.str("path").ifBlank { null } }
      val tags = el.objList("tags").mapNotNull { it.str("name").ifBlank { null } }
      val platforms =
        (el["platforms"] as? List<*>)?.mapNotNull { it?.toString()?.trim() }.orEmpty() +
          el.objList("customAttributes").mapNotNull { attr ->
            if (attr.str("key").contains("platform", ignoreCase = true)) attr.str("value") else null
          }

      val fullText =
        "$title $description ${categories.joinToString(" ")} ${tags.joinToString(" ")} ${platforms.joinToString(" ")}"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, fullText)) continue

      val isAndroidMarked =
        platforms.any { it.contains("android", ignoreCase = true) } ||
          categories.any { it.contains("mobile", ignoreCase = true) || it.contains("android", ignoreCase = true) } ||
          tags.any { it.contains("android", ignoreCase = true) || it.contains("mobile", ignoreCase = true) } ||
          fullText.contains("android", ignoreCase = true)

      if (requireExplicitAndroid && !isAndroidMarked) continue
      if (!DiscoveryInference.isConfirmedAndroidRelease(fullText, explicitAndroidPlatform = isAndroidMarked)) continue

      val keyImages =
        el.objList("keyImages").mapNotNull { img ->
          img.str("url").trim().takeIf { it.startsWith("http") }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(keyImages)
      val epicVideos =
        (keyImages.mapNotNull { DiscoveryInference.normalizeGameplayVideoUrl(it) } +
          DiscoveryInference.extractGameplayVideoUrls(description))
          .distinct()
          .take(4)
      val epicVideoThumb = DiscoveryInference.inferVideoThumbnailUrl(epicVideos, images.firstOrNull())

      val totalPrice = el.obj("price")?.obj("totalPrice")
      val discountPrice = totalPrice?.numInt("discountPrice", -1) ?: -1
      val originalPrice = totalPrice?.numInt("originalPrice", 0) ?: 0
      val priceCents =
        when {
          discountPrice >= 0 -> discountPrice
          originalPrice > 0 -> originalPrice
          else -> 0
        }

      val productSlug =
        el.str("productSlug")
          .ifBlank { el.str("urlSlug") }
          .ifBlank {
            el.obj("catalogNs")?.objList("mappings")?.firstOrNull()?.str("pageSlug").orEmpty()
          }
          .trim()
      val storeUrl =
        if (productSlug.isNotBlank()) "https://store.epicgames.com/en-US/p/$productSlug"
        else "https://store.epicgames.com/en-US/mobile/android"

      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 520)
      val styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly)
      val languages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.EPIC_GAMES)

      out.add(
        LocalGame(
          id = "epic_android_$id",
          title = title.take(72),
          developer = sellerName,
          isIndie = fullText.lowercase().contains("indie") || sellerName.contains("Indie", ignoreCase = true),
          controllerSupport = controller,
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote =
            if (isOnlineOnly) "Epic Games Store Android (Online)"
            else "Epic Games Store Android (Local Install)",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          hasGacha = fullText.lowercase().contains("gacha"),
          hasInAppPurchases = fullText.lowercase().contains("in-app") || fullText.lowercase().contains("purchases"),
          rating = 4.6f,
          reviewCount = 120,
          releaseYear = 2026,
          shortTagline = description.take(120).ifBlank { "Android release on Epic Games Store Mobile." },
          description = description.take(450).ifBlank { "Published on Epic Games Store for Android." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = (estStorage * 0.85).toInt(),
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 28,
              minAndroidLabel = "Android 9.0+",
              minSocTier = if (dim == GameDimension.THREE_D) "Snapdragon 778G / Equivalent" else "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Controller / Touch"),
              controllerFeatures = listOf("Epic Games Store Android"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true),
          primarySource = SourcePlatform.EPIC_GAMES,
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.EPIC_GAMES_STORE,
          paymentSummary =
            if (priceCents == 0) "Free • Epic Games Android"
            else "Epic Games (${String.format(java.util.Locale.US, "$%.2f", priceCents / 100.0)})",
          originCountry = "Global (Epic Mobile)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Epic Games Store Android",
          creatorUrl = storeUrl,
          gameplayVideoUrls = epicVideos,
          gameplayVideoThumbnailUrl = epicVideoThumb,
          supportedLanguages = languages,
        )
      )
    }
    return out
  }

  /**
   * Parses Epic Games Store Android mobile web listings (`store.epicgames.com/en-US/mobile/android`).
   */
  fun parseEpicGamesAndroidHtml(
    html: String,
    limit: Int = 25,
  ): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val out = mutableListOf<LocalGame>()
    val seen = mutableSetOf<String>()

    doc.select("a[href*='/p/'], a[href*='/mobile/'], article, div[data-testid*='offer'], li[class*='offer']").forEach { node ->
      if (out.size >= limit) return@forEach
      val anchor = if (node.tagName() == "a") node else node.selectFirst("a[href*='/p/'], a[href*='/mobile/']") ?: return@forEach
      val href = anchor.attr("href").trim()
      val slug = Regex("""/p/([a-zA-Z0-9_-]+)""").find(href)?.groupValues?.getOrNull(1)
        ?: Regex("""/mobile/([a-zA-Z0-9_-]+)""").find(href)?.groupValues?.getOrNull(1)
        ?: return@forEach
      if (slug.equals("android", ignoreCase = true) || slug.equals("ios", ignoreCase = true)) return@forEach
      if (!seen.add(slug)) return@forEach

      val container = anchor.closest("article, li, div[data-testid], section") ?: anchor.parent() ?: anchor
      val title =
        container.selectFirst("h2, h3, h4, [data-testid*='title']")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: anchor.attr("aria-label").trim().ifBlank { anchor.text().trim() }
      if (title.length < 2) return@forEach

      val extra = container.text().trim()
      val fullText = "$title $extra Android Epic Games"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, extra)) return@forEach

      val imgUrls =
        container.select("img").mapNotNull { img ->
          img.attr("data-image").ifBlank { img.attr("data-src") }.ifBlank { img.attr("src") }
            .trim()
            .takeIf { it.startsWith("http") }
        }
      val images = DiscoveryInference.filterCreatorImageUrls(imgUrls)
      val priceCents = DiscoveryInference.parsePriceCents(extra)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 480)
      val styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly)
      val languages = DiscoveryInference.inferLanguages(fullText, "Global", SourcePlatform.EPIC_GAMES)
      val fullUrl =
        when {
          href.startsWith("http") -> href
          href.startsWith("/") -> "https://store.epicgames.com$href"
          else -> "https://store.epicgames.com/en-US/p/$slug"
        }

      out.add(
        LocalGame(
          id = "epic_android_html_$slug",
          title = title.take(72),
          developer = "Epic Games Android Partner",
          isIndie = fullText.lowercase().contains("indie"),
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote = if (isOnlineOnly) "Epic Games Android (Online)" else "Epic Games Android",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = styles,
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.6f,
          reviewCount = 95,
          releaseYear = 2026,
          shortTagline = extra.take(120).ifBlank { "Android title on Epic Games Store Mobile." },
          description = extra.take(420).ifBlank { "Discovered on Epic Games Store for Android ($slug)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = (estStorage * 0.85).toInt(),
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 28,
              minAndroidLabel = "Android 9.0+",
              minSocTier = "ARM64 Android",
              graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Controller / Touch"),
              controllerFeatures = listOf("Epic Games Store Android"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          primarySource = SourcePlatform.EPIC_GAMES,
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.EPIC_GAMES_STORE,
          paymentSummary =
            if (priceCents == 0) "Free • Epic Games Android"
            else "Epic Games (${String.format(java.util.Locale.US, "$%.2f", priceCents / 100.0)})",
          originCountry = "Global (Epic Mobile)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Epic Games Store Android",
          creatorUrl = fullUrl,
          supportedLanguages = languages,
        )
      )
    }
    return out
  }
}

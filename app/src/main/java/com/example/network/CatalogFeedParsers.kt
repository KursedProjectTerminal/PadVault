package com.example.network

import com.example.model.ContentRating
import com.example.model.ControllerSupport
import com.example.model.CreatorPaymentMethod
import com.example.model.GameDimension
import com.example.model.GameReview
import com.example.model.GameSpecs
import com.example.model.LocalGame
import com.example.model.ReviewSource
import com.example.model.ScreenOrientationMode
import com.example.model.SourcePlatform
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

data class ItchFeedStub(
  val title: String,
  val link: String,
  val description: String,
  val creatorName: String,
  val rssImageUrl: String?,
  val priceText: String?,
)

data class GeForceNowStub(
  val id: String,
  val title: String,
  val publisher: String,
  val genres: List<String>,
  val store: String,
  val steamUrl: String?,
  val isFullyOptimized: Boolean,
)

data class RedditGameStub(
  val id: String,
  val title: String,
  val author: String,
  val permalink: String,
  val externalUrl: String,
  val selfText: String,
  val score: Int,
  val thumbnailUrl: String?,
)

object CatalogFeedParsers {

  fun parseItchRssXml(xml: String): List<ItchFeedStub> {
    val doc = Jsoup.parse(xml, "", Parser.xmlParser())
    return doc.select("item").mapNotNull { item ->
      val title = item.selectFirst("title")?.text()?.trim().orEmpty()
      val link = item.selectFirst("link")?.text()?.trim().orEmpty()
      if (title.isBlank() || !link.startsWith("http")) return@mapNotNull null

      val rawDesc = item.selectFirst("description")?.text().orEmpty()
      val descDoc = Jsoup.parseBodyFragment(rawDesc)
      val rssImg = descDoc.selectFirst("img")?.attr("src")?.trim()?.takeIf { it.startsWith("http") }
      val plainDesc = descDoc.text().trim()
      val creator =
        item.selectFirst("dc|creator, author")?.text()?.trim()?.ifBlank { null }
          ?: Regex("""https?://([^.]+)\.itch\.io""").find(link)?.groupValues?.getOrNull(1)
          ?: "Itch.io Creator"
      val price = Regex("""\$\d+(?:\.\d{1,2})?""").find(title + " " + plainDesc)?.value

      ItchFeedStub(
        title = title.replace(Regex("""\s*\[\$\d+(?:\.\d{1,2})?]\s*$"""), "").trim(),
        link = link,
        description = plainDesc,
        creatorName = creator,
        rssImageUrl = rssImg,
        priceText = price,
      )
    }
  }

  fun parseItchGamePage(html: String, stub: ItchFeedStub): LocalGame {
    val doc = Jsoup.parse(html)
    val ogImage = doc.selectFirst("meta[property=og:image]")?.attr("content")?.trim()
    val screenshots =
      doc.select("div.screenshot_list a[href], div.screenshot_list img[src], div.game_frame img[src]")
        .mapNotNull { el ->
          el.attr("href").ifBlank { el.attr("src") }.takeIf { it.startsWith("http") }
        }
    val allImages =
      DiscoveryInference.filterCreatorImageUrls(
        screenshots + listOfNotNull(ogImage, stub.rssImageUrl)
      )

    val pageDesc =
      doc.selectFirst("div.formatted_description")?.text()?.trim()
        ?: doc.selectFirst("meta[property=og:description]")?.attr("content")?.trim()
        ?: stub.description
    val creator =
      doc.selectFirst("div.game_info_panel_widget a[href*='itch.io']")?.text()?.trim()
        ?: stub.creatorName
    val buyPriceText =
      doc.selectFirst("span.dollars.buy_btn_value, span.price_value")?.text()?.trim()
        ?: stub.priceText
    val priceCents = DiscoveryInference.parsePriceCents(buyPriceText)
    val infoPanelText = doc.select("div.game_info_panel_widget").text()
    val tagsText = doc.select("a.tag_button, div.game_tags").text()
    val fullText = "${stub.title} $pageDesc $infoPanelText $tagsText ${doc.select("a[href]").eachAttr("href").joinToString(" ")}"

    val playUrl =
      doc.select("a[href*='play.google.com/store/apps/details']")
        .firstOrNull()
        ?.attr("href")
        ?.trim()
    val patreonUrl =
      doc.select("a[href*='patreon.com']").firstOrNull()?.attr("href")?.trim()
    val kofiUrl =
      doc.select("a[href*='ko-fi.com']").firstOrNull()?.attr("href")?.trim()

    val (paymentMethod, paymentSummary) =
      DiscoveryInference.inferPaymentMethod(
        text = fullText,
        priceCents = priceCents,
        defaultMethod =
          if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
          else CreatorPaymentMethod.ITCH_PAY_WHAT_YOU_WANT,
      )

    val comments =
      doc.select("div.community_post").take(4).mapIndexedNotNull { idx, post ->
        val author = post.selectFirst("a.post_author")?.text()?.trim() ?: "Itch.io Player"
        val body = post.selectFirst("div.post_body")?.text()?.trim().orEmpty()
        if (body.isBlank()) null
        else
          GameReview(
            id = "itch_rev_${stub.link.hashCode()}_$idx",
            gameId = "itch_${stub.link.hashCode()}",
            author = author,
            source = ReviewSource.CREATOR_HUB,
            sourceDetail = "Itch.io Creator Page",
            rating = 5,
            comment = body.take(220),
          )
      }

    val primarySource =
      when {
        patreonUrl != null -> SourcePlatform.PATREON
        kofiUrl != null -> SourcePlatform.KO_FI
        else -> SourcePlatform.ITCH_IO
      }

    val additional =
      buildSet {
        add(SourcePlatform.ITCH_IO)
        if (playUrl != null) add(SourcePlatform.GOOGLE_PLAY)
        if (patreonUrl != null) add(SourcePlatform.PATREON)
        if (kofiUrl != null) add(SourcePlatform.KO_FI)
      }

    val controller = DiscoveryInference.inferControllerSupport(fullText)
    return LocalGame(
      id = "itch_${stub.link.hashCode()}",
      title = stub.title,
      developer = creator,
      isIndie = true,
      controllerSupport = controller,
      isOfflinePlayable = !fullText.lowercase().contains("online only"),
      isCloudGame = false,
      networkNote = "Itch.io Creator Release • Local Android Build",
      priceCents = priceCents,
      genre = DiscoveryInference.inferGenre(fullText),
      dimension = DiscoveryInference.inferDimension(fullText),
      screenOrientation = DiscoveryInference.inferOrientation(fullText),
      contentRating = DiscoveryInference.inferContentRating(fullText),
      isPixelArt = DiscoveryInference.inferPixelArt(fullText),
      hasGacha = fullText.lowercase().contains("gacha"),
      hasInAppPurchases = fullText.lowercase().contains("in-app purchase"),
      hasAds = fullText.lowercase().contains("contains ads"),
      rating = 4.6f,
      reviewCount = comments.size.coerceAtLeast(1),
      releaseYear = 2026,
      shortTagline = pageDesc.take(120).ifBlank { "Indie Android release on Itch.io." },
      description = pageDesc.take(500).ifBlank { "Published directly by $creator on Itch.io." },
      specs =
        GameSpecs(
          minRamGb = 2,
          recRamGb = 4,
          storageMb = 180,
          estimatedTotalStorageMb = 220,
          minAndroidSdk = 26,
          minAndroidLabel = "Android 8.0+",
          minSocTier = "ARM64 Android Device",
          graphicsApi = if (fullText.lowercase().contains("3d")) "OpenGL ES 3.2 / Vulkan" else "OpenGL ES 3.0",
          targetFps = "60 FPS",
          testedControllers =
            if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("HID Bluetooth Pad", "USB-C Gamepad")
            else listOf("Touch / Basic Pad"),
          controllerFeatures =
            if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Creator Gamepad Tag", "Local Input")
            else listOf("Touch / D-Pad"),
        ),
      creatorImageUrls = allImages,
      primarySource = primarySource,
      additionalSources = additional,
      alsoOnGooglePlay = playUrl != null,
      paymentMethod = paymentMethod,
      paymentSummary = paymentSummary,
      originCountry = "Global (Indie)",
      regionCode = "GLOBAL",
      isRegionLocked = false,
      regionNote = "Global • Creator Direct",
      creatorUrl = patreonUrl ?: stub.link,
      playStoreUrl = playUrl,
      aggregatedReviews = comments,
    )
  }

  fun parseFDroidSearchPackageIds(html: String): List<String> {
    val doc = Jsoup.parse(html)
    return doc.select("a.package-header[href], a[href*='/packages/']")
      .mapNotNull { el ->
        val href = el.attr("href")
        Regex("""/packages/([a-zA-Z0-9_.]+)/?""").find(href)?.groupValues?.getOrNull(1)
      }
      .distinct()
      .take(10)
  }

  fun parseFDroidPackagePage(pkg: String, html: String): LocalGame? {
    val doc = Jsoup.parse(html)
    val title = doc.selectFirst("h3.package-name")?.text()?.trim().orEmpty()
    if (title.isBlank()) return null

    val summary = doc.selectFirst("div.package-summary")?.text()?.trim().orEmpty()
    val description = doc.selectFirst("div.package-description")?.text()?.trim().orEmpty()
    val author =
      doc.selectFirst("li#author a, a[href^='mailto:']")?.text()?.trim()?.ifBlank { null }
        ?: "F-Droid Contributor"
    val fullText = "$title $summary $description"

    val iconUrl =
      doc.selectFirst("img.package-icon")?.absUrl("src")?.ifBlank {
        val raw = doc.selectFirst("img.package-icon")?.attr("src").orEmpty()
        if (raw.startsWith("/")) "https://f-droid.org$raw" else raw
      }
    val screenshots =
      doc.select("ul.gallery img[src], div.package-screenshots img[src], li.screenshot img[src]")
        .mapNotNull { img ->
          val raw = img.attr("src").trim()
          when {
            raw.startsWith("http") -> raw
            raw.startsWith("/") -> "https://f-droid.org$raw"
            else -> null
          }
        }
    val images = DiscoveryInference.filterCreatorImageUrls(screenshots + listOfNotNull(iconUrl))

    val apkUrl =
      doc.selectFirst("p.package-version-download a[href$='.apk'], a[href*='.apk']")
        ?.attr("href")
        ?.let { href -> if (href.startsWith("/")) "https://f-droid.org$href" else href }
    val versionText = doc.select("p.package-version-requirement, div.package-version").text()
    val sizeMb =
      Regex("""(\d+(?:\.\d+)?)\s*MiB""", RegexOption.IGNORE_CASE)
        .find(versionText)
        ?.groupValues
        ?.getOrNull(1)
        ?.toDoubleOrNull()
        ?.toInt()
        ?.coerceAtLeast(8) ?: 42

    val sourceCodeUrl =
      doc.selectFirst("a:contains(Source Code)")?.attr("href")?.trim()
        ?: "https://f-droid.org/en/packages/$pkg/"
    val donateText = doc.select("ul.package-links a").eachAttr("href").joinToString(" ")
    val (paymentMethod, paymentSummary) =
      DiscoveryInference.inferPaymentMethod(
        text = "$fullText $donateText",
        priceCents = 0,
        defaultMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
      )

    val minSdk =
      Regex("""Android\s+(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
        .find(versionText)
        ?.groupValues
        ?.getOrNull(1)
        ?.substringBefore('.')
        ?.toIntOrNull()
        ?.let { ver ->
          when {
            ver >= 14 -> 34
            ver >= 13 -> 33
            ver >= 12 -> 31
            ver >= 11 -> 30
            ver >= 10 -> 29
            ver >= 9 -> 28
            ver >= 8 -> 26
            else -> 24
          }
        } ?: 24

    val antiFeatures = doc.select("div.package-antifeatures, p.antifeature").text().lowercase()
    val controller = DiscoveryInference.inferControllerSupport(fullText)

    return LocalGame(
      id = "fdroid_$pkg",
      title = title,
      developer = author,
      isIndie = true,
      controllerSupport = controller,
      isOfflinePlayable = !antiFeatures.contains("nonfreenet"),
      isCloudGame = false,
      networkNote = "F-Droid Open Source • Local APK",
      priceCents = 0,
      genre = DiscoveryInference.inferGenre(fullText),
      dimension = DiscoveryInference.inferDimension(fullText),
      screenOrientation = DiscoveryInference.inferOrientation(fullText),
      contentRating = DiscoveryInference.inferContentRating(fullText),
      isPixelArt = DiscoveryInference.inferPixelArt(fullText),
      hasGacha = false,
      hasInAppPurchases = false,
      hasAds = antiFeatures.contains("ads"),
      rating = 4.6f,
      reviewCount = 1,
      releaseYear = 2026,
      shortTagline = summary.ifBlank { "Free & open-source Android game on F-Droid." },
      description = description.take(500).ifBlank { summary },
      specs =
        GameSpecs(
          minRamGb = 2,
          recRamGb = 4,
          storageMb = sizeMb,
          estimatedTotalStorageMb = (sizeMb * 1.15).toInt().coerceAtLeast(sizeMb + 6),
          minAndroidSdk = minSdk,
          minAndroidLabel = "Android API $minSdk+",
          minSocTier = "ARM64 / Multi-ABI",
          graphicsApi = "OpenGL ES 3.0+",
          targetFps = "60 FPS",
          testedControllers =
            if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth HID Pad", "USB-C Controller")
            else listOf("Touch / D-Pad"),
          controllerFeatures = listOf("Open Source Build", "Zero Telemetry"),
        ),
      creatorImageUrls = images,
      primarySource = SourcePlatform.FDROID,
      additionalSources =
        buildSet {
          if (sourceCodeUrl.contains("github.com")) add(SourcePlatform.GITHUB)
          if (sourceCodeUrl.contains("gitlab.com")) add(SourcePlatform.GITLAB)
          if (sourceCodeUrl.contains("codeberg.org")) add(SourcePlatform.CODEBERG)
        },
      alsoOnGooglePlay = false,
      paymentMethod = paymentMethod,
      paymentSummary = paymentSummary,
      originCountry = "Global (FOSS)",
      regionCode = "GLOBAL",
      isRegionLocked = false,
      regionNote = "Global • Libre / Region-Free",
      creatorUrl = sourceCodeUrl,
      downloadAssetUrl = apkUrl,
      downloadFileName = "${pkg}.apk",
    )
  }

  fun parsePlayStoreSearchPackageIds(html: String): List<String> {
    return Regex("""/store/apps/details\?id=([a-zA-Z0-9_.]+)""")
      .findAll(html)
      .map { it.groupValues[1] }
      .filter { pkg -> !pkg.startsWith("com.google.android.gms") && pkg.contains('.') }
      .distinct()
      .take(8)
      .toList()
  }

  fun parsePlayStoreDetailsHtml(pkg: String, html: String): LocalGame? {
    val doc = Jsoup.parse(html)
    val rawTitle =
      doc.selectFirst("h1[itemprop=name], h1")?.text()?.trim()
        ?: doc.selectFirst("meta[property=og:title]")?.attr("content")
          ?.substringBefore(" - Apps on Google Play")
          ?.trim()
        ?: return null
    if (rawTitle.isBlank() || rawTitle.equals("Google Play", ignoreCase = true)) return null

    val developer =
      doc.selectFirst("a[href*='/store/apps/dev'], a[href*='/store/apps/developer']")?.text()?.trim()
        ?: "Google Play Developer"
    val desc =
      doc.selectFirst("meta[name=description]")?.attr("content")?.trim()
        ?: doc.selectFirst("div[data-g-id=description]")?.text()?.trim()
        ?: ""
    val ogImage = doc.selectFirst("meta[property=og:image]")?.attr("content")?.trim()
    val playImages =
      doc.select("img[src*='play-lh.googleusercontent.com']")
        .map { it.attr("src").trim() }
        .filter { !it.contains("=s48") && !it.contains("=w48") }
    val creatorImages =
      DiscoveryInference.filterCreatorImageUrls(playImages + listOfNotNull(ogImage))

    val bodyText = doc.text()
    val lowerBody = bodyText.lowercase()
    val priceText =
      doc.selectFirst("meta[itemprop=price]")?.attr("content")
        ?: Regex("""\$\d+(?:\.\d{1,2})?""").find(doc.select("button").text())?.value
    val priceCents =
      if (priceText == "0") 0 else DiscoveryInference.parsePriceCents(priceText)

    val ratingVal =
      Regex("""(\d\.\d)\s*star""", RegexOption.IGNORE_CASE)
        .find(bodyText)
        ?.groupValues
        ?.getOrNull(1)
        ?.toFloatOrNull()
        ?.coerceIn(1f, 5f) ?: 4.4f

    val hasAds = lowerBody.contains("contains ads")
    val hasIap = lowerBody.contains("in-app purchases") || lowerBody.contains("offers in-app purchases")
    val isTeen = lowerBody.contains("teen") || lowerBody.contains("12+")
    val fullText = "$rawTitle $desc"

    // Extract embedded review snippets if present in SSR HTML
    val reviews =
      doc.select("div.h3YV2d").take(3).mapIndexedNotNull { idx, el ->
        val txt = el.text().trim()
        if (txt.length < 15) null
        else
          GameReview(
            id = "play_rev_${pkg}_$idx",
            gameId = "play_$pkg",
            author = "Google Play User",
            source = ReviewSource.GOOGLE_PLAY,
            sourceDetail = "Google Play Review",
            rating = 4,
            comment = txt.take(240),
          )
      }

    val controller = DiscoveryInference.inferControllerSupport(fullText)
    return LocalGame(
      id = "play_$pkg",
      title = rawTitle,
      developer = developer,
      isIndie = lowerBody.contains("indie") || !hasAds,
      controllerSupport = controller,
      isOfflinePlayable = !lowerBody.contains("requires internet") && !lowerBody.contains("online"),
      isCloudGame = false,
      networkNote = "Google Play Store Release",
      priceCents = priceCents,
      genre = DiscoveryInference.inferGenre(fullText),
      dimension = DiscoveryInference.inferDimension(fullText),
      screenOrientation = DiscoveryInference.inferOrientation(fullText),
      contentRating = if (isTeen) ContentRating.TEEN_PG13 else ContentRating.EVERYONE,
      isPixelArt = DiscoveryInference.inferPixelArt(fullText),
      hasGacha = lowerBody.contains("gacha") || lowerBody.contains("summon"),
      hasInAppPurchases = hasIap,
      hasAds = hasAds,
      rating = ratingVal,
      reviewCount = reviews.size.coerceAtLeast(1),
      releaseYear = 2026,
      shortTagline = desc.take(120).ifBlank { "Live Google Play Android game." },
      description = desc.take(500).ifBlank { "Published by $developer on Google Play." },
      specs =
        GameSpecs(
          minRamGb = 3,
          recRamGb = 4,
          storageMb = 350,
          estimatedTotalStorageMb = 420,
          minAndroidSdk = 26,
          minAndroidLabel = "Android 8.0+",
          minSocTier = "Snapdragon 680 / Equivalent",
          graphicsApi = "OpenGL ES 3.1 / Vulkan",
          targetFps = "60 FPS",
          testedControllers =
            if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth Controller", "Xbox / DualSense")
            else listOf("Touch / Basic Pad"),
          controllerFeatures = listOf("Google Play Listing"),
        ),
      creatorImageUrls = creatorImages,
      primarySource = SourcePlatform.GOOGLE_PLAY,
      alsoOnGooglePlay = true,
      paymentMethod =
        if (priceCents == 0 && !hasIap) CreatorPaymentMethod.FREE_OPEN_SOURCE
        else CreatorPaymentMethod.GOOGLE_PLAY_BILLING,
      paymentSummary =
        when {
          priceCents > 0 && hasIap -> "Google Play ($${priceCents / 100}.${"%02d".format(priceCents % 100)} + IAP)"
          priceCents > 0 -> "Google Play ($${priceCents / 100}.${"%02d".format(priceCents % 100)})"
          hasIap -> "Free • Google Play IAP"
          else -> "Free • Google Play"
        },
      originCountry = "Global",
      regionCode = "GLOBAL",
      isRegionLocked = false,
      regionNote = "Global • Google Play",
      creatorUrl = "https://play.google.com/store/apps/details?id=$pkg",
      playStoreUrl = "https://play.google.com/store/apps/details?id=$pkg",
      aggregatedReviews = reviews,
    )
  }

  private val moshi = Moshi.Builder().build()
  private val listOfMapsType =
    Types.newParameterizedType(List::class.java, Map::class.java)
  private val mapAdapter =
    moshi.adapter<Map<String, Any?>>(
      Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )
  private val listAdapter = moshi.adapter<List<Map<String, Any?>>>(listOfMapsType)

  @Suppress("UNCHECKED_CAST")
  private fun parseJsonObj(json: String): Map<String, Any?>? =
    runCatching { mapAdapter.fromJson(json) }.getOrNull()

  private fun parseJsonList(json: String): List<Map<String, Any?>> =
    runCatching { listAdapter.fromJson(json) }.getOrNull().orEmpty()

  private fun Map<String, Any?>.str(key: String, default: String = ""): String =
    when (val v = this[key]) {
      null -> default
      is String -> v
      else -> v.toString()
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

  private fun Map<String, Any?>.boolVal(key: String, default: Boolean = false): Boolean =
    when (val v = this[key]) {
      is Boolean -> v
      is String -> v.toBooleanStrictOrNull() ?: default
      else -> default
    }

  @Suppress("UNCHECKED_CAST")
  private fun Map<String, Any?>.obj(key: String): Map<String, Any?>? =
    this[key] as? Map<String, Any?>

  @Suppress("UNCHECKED_CAST")
  private fun Map<String, Any?>.strList(key: String): List<String> =
    (this[key] as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()

  @Suppress("UNCHECKED_CAST")
  private fun Map<String, Any?>.objList(key: String): List<Map<String, Any?>> =
    (this[key] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()

  fun parseGeForceNowJson(json: String, limit: Int = 10): List<GeForceNowStub> {
    val array = parseJsonList(json)
    val result = mutableListOf<GeForceNowStub>()
    for (obj in array) {
      if (result.size >= limit) break
      val status = obj.str("status", "AVAILABLE")
      if (!status.equals("AVAILABLE", ignoreCase = true)) continue
      val title = obj.str("title").trim()
      val id = obj.str("id").trim()
      val steamUrl = obj.str("steamUrl").trim().takeIf { it.startsWith("http") }
      if (title.isBlank() || id.isBlank() || steamUrl == null) continue

      val genres = obj.strList("genres")
      result.add(
        GeForceNowStub(
          id = id,
          title = title,
          publisher = obj.str("publisher", "Cloud Publisher").ifBlank { "Cloud Publisher" },
          genres = genres,
          store = obj.str("store", "Steam").ifBlank { "Steam" },
          steamUrl = steamUrl,
          isFullyOptimized = obj.boolVal("isFullyOptimized", true),
        )
      )
    }
    return result
  }

  fun parseSteamAppDetailsForCloudGame(
    appId: String,
    json: String,
    gfnStub: GeForceNowStub,
  ): LocalGame? {
    val root = parseJsonObj(json) ?: return null
    val wrapper = root.obj(appId) ?: return null
    if (!wrapper.boolVal("success", false)) return null
    val data = wrapper.obj("data") ?: return null

    val headerImage = data.str("header_image").trim().takeIf { it.startsWith("http") }
    val screenshots =
      data.objList("screenshots").take(4).mapNotNull { item ->
        item.str("path_full").trim().takeIf { it.startsWith("http") }
      }
    val allImages =
      DiscoveryInference.filterCreatorImageUrls(listOfNotNull(headerImage) + screenshots)

    val priceObj = data.obj("price_overview")
    val isFree = data.boolVal("is_free", false)
    val priceCents = if (isFree) 0 else priceObj?.numInt("final", 0) ?: 0
    val shortDesc = data.str("short_description").trim()
    val controllerStr = data.str("controller_support").lowercase()
    val controller =
      when (controllerStr) {
        "full" -> ControllerSupport.FULL_BLUETOOTH
        "partial" -> ControllerSupport.PARTIAL_CONTROLLER
        else -> DiscoveryInference.inferControllerSupport(shortDesc)
      }

    val devList = data.strList("developers")
    val developer = devList.firstOrNull()?.takeIf { it.isNotBlank() } ?: gfnStub.publisher

    val genreText = "${gfnStub.genres.joinToString(" ")} $shortDesc"
    return LocalGame(
      id = "gfn_${gfnStub.id}",
      title = data.str("name", gfnStub.title),
      developer = developer,
      isIndie = gfnStub.genres.any { it.contains("Indie", ignoreCase = true) },
      controllerSupport = controller,
      isOfflinePlayable = false,
      isCloudGame = true,
      cloudPlatformLabel = "GeForce NOW Cloud",
      networkNote = "Cloud Stream via GeForce NOW (${gfnStub.store})",
      priceCents = priceCents,
      genre = DiscoveryInference.inferGenre(genreText),
      dimension = GameDimension.THREE_D,
      screenOrientation = ScreenOrientationMode.LANDSCAPE,
      contentRating = DiscoveryInference.inferContentRating(shortDesc),
      isPixelArt = DiscoveryInference.inferPixelArt(shortDesc),
      hasGacha = false,
      hasInAppPurchases = false,
      hasAds = false,
      rating = 4.6f,
      reviewCount = data.obj("recommendations")?.numInt("total", 100) ?: 100,
      releaseYear = 2026,
      shortTagline = shortDesc.take(120).ifBlank { "Stream via NVIDIA GeForce NOW." },
      description = shortDesc.take(500).ifBlank { "Available on GeForce NOW cloud streaming via ${gfnStub.store}." },
      specs =
        GameSpecs(
          minRamGb = 2,
          recRamGb = 4,
          storageMb = 0,
          estimatedTotalStorageMb = 0,
          minAndroidSdk = 26,
          minAndroidLabel = "Android 8.0+ (Stream)",
          minSocTier = "15+ Mbps Wi-Fi / 5G",
          graphicsApi = "Cloud Video Decode",
          targetFps = "60–120 FPS Stream",
          testedControllers = listOf("Xbox Wireless", "DualSense", "Backbone / Kishi"),
          controllerFeatures = listOf("Cloud Controller Passthrough"),
        ),
      creatorImageUrls = allImages,
      primarySource = SourcePlatform.GEFORCE_NOW,
      alsoOnGooglePlay = false,
      paymentMethod =
        if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
        else CreatorPaymentMethod.STEAM_STORE,
      paymentSummary =
        if (priceCents == 0) "Free to Play + GFN Stream"
        else "${gfnStub.store} (${String.format(java.util.Locale.US, "$%.2f", priceCents / 100.0)})",
      originCountry = "Global (Cloud)",
      regionCode = "GLOBAL",
      isRegionLocked = false,
      regionNote = "Global • Cloud Streaming",
      creatorUrl = gfnStub.steamUrl ?: "https://www.nvidia.com/en-us/geforce-now/",
    )
  }

  fun parseFreeToGameJson(json: String, isBrowserCloud: Boolean, limit: Int = 8): List<LocalGame> {
    val array = parseJsonList(json)
    val out = mutableListOf<LocalGame>()
    for (obj in array.take(limit)) {
      val id = obj.numInt("id", 0)
      val title = obj.str("title").trim()
      val thumb = obj.str("thumbnail").trim()
      val desc = obj.str("short_description").trim()
      val genreStr = obj.str("genre").trim()
      val platformStr = obj.str("platform").trim()
      val publisher = obj.str("publisher").trim()
      val developer = obj.str("developer").trim().ifBlank { publisher }
      val gameUrl = obj.str("game_url").trim()
      val releaseYear = obj.str("release_date").take(4).toIntOrNull() ?: 2025
      if (title.isBlank() || gameUrl.isBlank()) continue

      val images = DiscoveryInference.filterCreatorImageUrls(listOf(thumb))
      val fullText = "$title $genreStr $desc"
      out.add(
        LocalGame(
          id = "ftg_$id",
          title = title,
          developer = developer,
          isIndie = false,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = false,
          isCloudGame = isBrowserCloud,
          cloudPlatformLabel = if (isBrowserCloud) "Browser Cloud" else null,
          networkNote = if (isBrowserCloud) "Browser / Cloud Play ($platformStr)" else "Online Free-to-Play ($platformStr)",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          dimension = DiscoveryInference.inferDimension(fullText),
          screenOrientation = ScreenOrientationMode.LANDSCAPE,
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = DiscoveryInference.inferPixelArt(fullText),
          hasGacha = fullText.lowercase().contains("gacha") || fullText.lowercase().contains("anime"),
          hasInAppPurchases = true,
          hasAds = false,
          rating = 4.3f,
          reviewCount = 1,
          releaseYear = releaseYear,
          shortTagline = desc.take(120),
          description = "$desc\n\nPublisher: $publisher • Platform: $platformStr",
          specs =
            GameSpecs(
              minRamGb = 2,
              recRamGb = 4,
              storageMb = if (isBrowserCloud) 0 else 650,
              estimatedTotalStorageMb = if (isBrowserCloud) 0 else 750,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = if (isBrowserCloud) "Cloud / WebGPU Browser" else "ARM64 / PC",
              graphicsApi = if (isBrowserCloud) "WebGL / Cloud" else "DirectX / Vulkan",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad", "Touch / Browser"),
              controllerFeatures = listOf("FreeToGame Live Index"),
            ),
          creatorImageUrls = images,
          primarySource = SourcePlatform.FREETOGAME,
          alsoOnGooglePlay = false,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free-to-Play + Optional IAP",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Free-to-Play",
          creatorUrl = gameUrl,
        )
      )
    }
    return out
  }

  fun parseGamerPowerJson(json: String, limit: Int = 8): List<LocalGame> {
    val array = parseJsonList(json)
    val out = mutableListOf<LocalGame>()
    for (obj in array.take(limit)) {
      val id = obj.numInt("id", 0)
      val title = obj.str("title").trim()
      val worth = obj.str("worth", "Free").trim()
      val image = obj.str("image").trim()
      val desc = obj.str("description").trim()
      val platforms = obj.str("platforms").trim()
      val giveawayUrl = obj.str("open_giveaway_url").trim()
      if (title.isBlank() || giveawayUrl.isBlank()) continue

      val images = DiscoveryInference.filterCreatorImageUrls(listOf(image))
      val isCloud = platforms.lowercase().contains("cloud")
      val onPlay = platforms.lowercase().contains("android")
      out.add(
        LocalGame(
          id = "gp_$id",
          title = title,
          developer = "GamerPower Listed Studio",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport("$title $desc"),
          isOfflinePlayable = !platforms.lowercase().contains("online"),
          isCloudGame = isCloud,
          networkNote = "GamerPower Release • Platforms: $platforms",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre("$title $desc"),
          dimension = DiscoveryInference.inferDimension("$title $desc"),
          screenOrientation = DiscoveryInference.inferOrientation(desc),
          contentRating = DiscoveryInference.inferContentRating(desc),
          isPixelArt = DiscoveryInference.inferPixelArt(desc),
          hasGacha = false,
          hasInAppPurchases = desc.lowercase().contains("in-app"),
          hasAds = false,
          rating = 4.4f,
          reviewCount = obj.numInt("users", 1),
          releaseYear = 2026,
          shortTagline = desc.take(120),
          description = "$desc\n\nRetail worth: $worth • Platforms: $platforms",
          specs =
            GameSpecs(
              minRamGb = 2,
              recRamGb = 4,
              storageMb = 250,
              estimatedTotalStorageMb = 300,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Device",
              graphicsApi = "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Pad / Touch"),
              controllerFeatures = listOf("Platform Release"),
            ),
          creatorImageUrls = images,
          primarySource = SourcePlatform.GAMERPOWER,
          alsoOnGooglePlay = onPlay,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = if (worth != "N/A") "Free Giveaway ($worth)" else "Free Release",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • $platforms",
          creatorUrl = giveawayUrl,
        )
      )
    }
    return out
  }

  fun parseGitLabProjectsJson(json: String): List<LocalGame> {
    val array = parseJsonList(json)
    val out = mutableListOf<LocalGame>()
    for (obj in array.take(8)) {
      val id = obj.numLong("id", 0L)
      val name = obj.str("name").trim()
      val desc = obj.str("description").takeIf { it != "null" }.orEmpty().trim()
      val webUrl = obj.str("web_url").trim()
      val avatarUrl = obj.str("avatar_url").takeIf { it != "null" && it.startsWith("http") }
      val namespace = obj.obj("namespace")?.str("name").orEmpty().ifBlank { "GitLab Creator" }
      val stars = obj.numInt("star_count", 0)
      if (name.isBlank() || webUrl.isBlank()) continue

      val fullText = "$name $desc"
      val images = DiscoveryInference.filterCreatorImageUrls(listOfNotNull(avatarUrl))
      out.add(
        LocalGame(
          id = "gl_$id",
          title = name.replace('-', ' ').replace('_', ' '),
          developer = "$namespace (GitLab)",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !fullText.lowercase().contains("server"),
          isCloudGame = false,
          networkNote = "GitLab Open Source Repository",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          dimension = DiscoveryInference.inferDimension(fullText),
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = DiscoveryInference.inferPixelArt(fullText),
          rating = (4.1f + (stars.coerceAtMost(2000) / 2000f) * 0.8f),
          reviewCount = stars.coerceAtLeast(1),
          releaseYear = 2026,
          shortTagline = desc.take(120).ifBlank { "Open-source Android game on GitLab." },
          description = desc.ifBlank { "Hosted publicly on GitLab by $namespace." },
          specs =
            GameSpecs(
              minRamGb = 2,
              recRamGb = 4,
              storageMb = 65,
              estimatedTotalStorageMb = 80,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Device",
              graphicsApi = "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("HID Bluetooth Pad"),
              controllerFeatures = listOf("Open Source Build"),
            ),
          creatorImageUrls = images,
          primarySource = SourcePlatform.GITLAB,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • Open Source",
          originCountry = "Global (FOSS)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Open Source",
          creatorUrl = webUrl,
        )
      )
    }
    return out
  }

  fun parseCodebergSearchJson(json: String): List<LocalGame> {
    val root = parseJsonObj(json) ?: return emptyList()
    val array = root.objList("data")
    val out = mutableListOf<LocalGame>()
    for (obj in array.take(8)) {
      val id = obj.numLong("id", 0L)
      val name = obj.str("name").trim()
      val desc = obj.str("description").trim()
      val htmlUrl = obj.str("html_url").trim()
      val owner = obj.obj("owner")?.str("login").orEmpty().ifBlank { "Codeberg Creator" }
      val stars = obj.numInt("stars_count", 0)
      if (name.isBlank() || htmlUrl.isBlank()) continue

      val fullText = "$name $desc"
      out.add(
        LocalGame(
          id = "cb_$id",
          title = name.replace('-', ' ').replace('_', ' '),
          developer = "$owner (Codeberg)",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = true,
          isCloudGame = false,
          networkNote = "Codeberg Forgejo Open Source",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          dimension = DiscoveryInference.inferDimension(fullText),
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = DiscoveryInference.inferPixelArt(fullText),
          rating = (4.2f + (stars.coerceAtMost(1000) / 1000f) * 0.7f),
          reviewCount = stars.coerceAtLeast(1),
          releaseYear = 2026,
          shortTagline = desc.take(120).ifBlank { "Open-source game hosted on Codeberg." },
          description = desc.ifBlank { "Public game repository by $owner on Codeberg." },
          specs =
            GameSpecs(
              minRamGb = 2,
              recRamGb = 4,
              storageMb = 48,
              estimatedTotalStorageMb = 60,
              minAndroidSdk = 24,
              minAndroidLabel = "Android 7.0+",
              minSocTier = "ARM64 / Multi-ABI",
              graphicsApi = "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("HID Gamepad / Touch"),
              controllerFeatures = listOf("Open Source Build"),
            ),
          creatorImageUrls = emptyList(),
          primarySource = SourcePlatform.CODEBERG,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • Codeberg FOSS",
          originCountry = "Europe / Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Open Source",
          creatorUrl = htmlUrl,
        )
      )
    }
    return out
  }

  fun parseRedditJson(json: String): List<RedditGameStub> {
    val root = parseJsonObj(json) ?: return emptyList()
    val children = root.obj("data")?.objList("children").orEmpty()
    val out = mutableListOf<RedditGameStub>()
    for (child in children) {
      val data = child.obj("data") ?: continue
      val id = data.str("id").trim()
      val title = data.str("title").trim()
      val url = data.str("url").trim()
      val author = data.str("author").trim()
      val selfText = data.str("selftext").trim()
      val permalink = "https://www.reddit.com" + data.str("permalink").trim()
      val score = data.numInt("score", 1)
      val thumb = data.str("thumbnail").takeIf { it.startsWith("http") }
      if (id.isBlank() || title.isBlank()) continue
      out.add(
        RedditGameStub(
          id = id,
          title = title,
          author = author,
          permalink = permalink,
          externalUrl = url,
          selfText = selfText,
          score = score,
          thumbnailUrl = thumb,
        )
      )
    }
    return out
  }
}

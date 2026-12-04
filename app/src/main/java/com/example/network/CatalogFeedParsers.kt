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
        title = title.replace(Regex("""\s*\[\$\d+(?:\.\d{1,2})?\]\s*$"""), "").trim(),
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
    val isPureGame = DiscoveryInference.isPureAndroidGameNotMod(stub.title, "$pageDesc $tagsText")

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
    val dim = DiscoveryInference.inferDimension(fullText)
    val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 180)
    val platforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true)
    val gameplayVideos = DiscoveryInference.extractGameplayVideoUrls(html, stub.link)
    val videoThumb = DiscoveryInference.inferVideoThumbnailUrl(gameplayVideos, allImages.firstOrNull())
    return LocalGame(
      id = "itch_${stub.link.hashCode()}",
      title = stub.title,
      developer = creator,
      isIndie = true,
      controllerSupport = controller,
      isOfflinePlayable = !fullText.lowercase().contains("online only"),
      isCloudGame = false,
      networkNote = "Itch.io Creator Release • ${platforms.joinToString(" + ")}",
      priceCents = priceCents,
      genre = DiscoveryInference.inferGenre(fullText),
      dimension = dim,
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
          minRamGb = minRam,
          recRamGb = recRam,
          storageMb = 180,
          estimatedTotalStorageMb = estStorage,
          minAndroidSdk = 26,
          minAndroidLabel = "Android 8.0+",
          minSocTier = if (minRam >= 4) "Snapdragon 865 / Dimensity" else "ARM64 Android Device",
          graphicsApi = if (dim == GameDimension.THREE_D) "OpenGL ES 3.2 / Vulkan" else "OpenGL ES 3.0",
          targetFps = "60 FPS",
          testedControllers =
            if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("HID Bluetooth Pad", "USB-C Gamepad")
            else listOf("Touch / Basic Pad"),
          controllerFeatures =
            if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Creator Gamepad Tag", "Local Input")
            else listOf("Touch / D-Pad"),
        ),
      creatorImageUrls = allImages,
      hasAndroidVersion = isPureGame && DiscoveryInference.isConfirmedAndroidRelease(fullText, explicitAndroidPlatform = true),
      supportedPlatforms = platforms,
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
      gameplayVideoUrls = gameplayVideos,
      gameplayVideoThumbnailUrl = videoThumb,
      aggregatedReviews = comments,
    )
  }

  fun parseFDroidSearchPackageIds(html: String, limit: Int = 40): List<String> {
    val doc = Jsoup.parse(html)
    return doc.select("a.package-header[href], a[href*='/packages/']")
      .mapNotNull { el ->
        val href = el.attr("href")
        Regex("""/packages/([a-zA-Z0-9_.]+)/?""").find(href)?.groupValues?.getOrNull(1)
      }
      .distinct()
      .take(limit)
  }

  fun parseFDroidCategoryListingHtml(html: String): List<LocalGame> {
    val doc = Jsoup.parse(html)
    return doc.select("a.package-header[href*='/packages/']").mapNotNull { card ->
      val href = card.attr("href")
      val pkg = Regex("""/packages/([a-zA-Z0-9_.]+)/?""").find(href)?.groupValues?.getOrNull(1)
        ?: return@mapNotNull null
      val title = card.selectFirst("h4.package-name, .package-name")?.text()?.trim().orEmpty()
      if (title.isBlank()) return@mapNotNull null
      val summary = card.selectFirst("span.package-summary, .package-summary")?.text()?.trim().orEmpty()
      val iconRaw = card.selectFirst("img.package-icon")?.attr("src")?.trim().orEmpty()
      val iconUrl =
        when {
          iconRaw.startsWith("http") -> iconRaw
          iconRaw.startsWith("/") -> "https://f-droid.org$iconRaw"
          else -> ""
        }
      val images = DiscoveryInference.filterCreatorImageUrls(listOf(iconUrl))
      val fullText = "$title $summary"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, summary)) return@mapNotNull null
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      LocalGame(
        id = "fdroid_$pkg",
        title = title,
        developer = "F-Droid Open Source",
        isIndie = true,
        controllerSupport = controller,
        isOfflinePlayable = true,
        isCloudGame = false,
        networkNote = "F-Droid Open Source • Local APK",
        priceCents = 0,
        genre = DiscoveryInference.inferGenre(fullText),
        dimension = DiscoveryInference.inferDimension(fullText),
        screenOrientation = DiscoveryInference.inferOrientation(fullText),
        contentRating = DiscoveryInference.inferContentRating(fullText),
        isPixelArt = DiscoveryInference.inferPixelArt(fullText),
        rating = 4.5f,
        reviewCount = 1,
        releaseYear = 2026,
        shortTagline = summary.ifBlank { "Open-source Android game on F-Droid." },
        description = summary.ifBlank { "Published in F-Droid Games repository ($pkg)." },
        specs =
          GameSpecs(
            minRamGb = 2,
            recRamGb = 4,
            storageMb = 38,
            estimatedTotalStorageMb = 45,
            minAndroidSdk = 24,
            minAndroidLabel = "Android 7.0+",
            minSocTier = "ARM64 / Multi-ABI",
            graphicsApi = "OpenGL ES 3.0+",
            targetFps = "60 FPS",
            testedControllers =
              if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth HID Pad")
              else listOf("Touch / D-Pad"),
            controllerFeatures = listOf("F-Droid Libre APK"),
          ),
        creatorImageUrls = images,
        primarySource = SourcePlatform.FDROID,
        alsoOnGooglePlay = false,
        paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
        paymentSummary = "Free • Open Source",
        originCountry = "Global (FOSS)",
        regionCode = "GLOBAL",
        isRegionLocked = false,
        regionNote = "Global • Libre / Region-Free",
        creatorUrl = "https://f-droid.org/en/packages/$pkg/",
        downloadFileName = "$pkg.apk",
      )
    }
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
    if (!DiscoveryInference.isPureAndroidGameNotMod(title, "$summary $description")) return null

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

  fun parsePlayStoreSearchPackageIds(html: String, limit: Int = 80): List<String> {
    return Regex("""/store/apps/details\?id=([a-zA-Z0-9_.]+)""")
      .findAll(html)
      .map { it.groupValues[1] }
      .filter { pkg ->
        pkg.contains('.') &&
          !pkg.startsWith("com.google.android.gms") &&
          !pkg.startsWith("com.android.vending")
      }
      .distinct()
      .take(limit)
      .toList()
  }

  fun parsePlayStoreListingStubs(html: String): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val seen = mutableSetOf<String>()
    val results = mutableListOf<LocalGame>()
    doc.select("a[href*='/store/apps/details?id=']").forEach { anchor ->
      val href = anchor.attr("href")
      val pkg = Regex("""id=([a-zA-Z0-9_.]+)""").find(href)?.groupValues?.getOrNull(1)
        ?: return@forEach
      if (!pkg.contains('.') ||
        pkg.startsWith("com.google.android.gms") ||
        pkg.startsWith("com.android.vending") ||
        !seen.add(pkg)
      ) {
        return@forEach
      }
      val container = anchor.closest("div[role=listitem], div.ULeU3b, div.VfPpkd-WsjYwc, li") ?: anchor.parent() ?: anchor
      val imgUrls =
        (anchor.select("img[src*='play-lh.googleusercontent.com'], img[data-src*='play-lh.googleusercontent.com']") +
            container.select("img[src*='play-lh.googleusercontent.com'], img[data-src*='play-lh.googleusercontent.com']"))
          .map { it.attr("data-src").ifBlank { it.attr("src") }.trim() }
          .filter { it.startsWith("http") && !it.contains("=s48") && !it.contains("=w48") }
      val creatorImages = DiscoveryInference.filterCreatorImageUrls(imgUrls)

      val rawText = anchor.text().trim().ifBlank { container.text().trim() }
      val title =
        anchor.selectFirst("span.DdYX5, div.Epkrse, span[title], div[title]")?.text()?.trim()
          ?.ifBlank { anchor.attr("aria-label").trim() }
          ?.ifBlank { anchor.attr("title").trim() }
          ?.ifBlank { null }
          ?: rawText.lines().firstOrNull { it.length in 2..64 }?.trim()
          ?: return@forEach
      if (title.equals("Install", ignoreCase = true) || title.length < 2) return@forEach

      val fullText = "$title $rawText ${container.text()}"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, fullText)) return@forEach
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val isOnlineOnly = DiscoveryInference.inferIsOnlineOnly(fullText)
      val isPixel = DiscoveryInference.inferPixelArt(fullText)
      val priceCents = DiscoveryInference.parsePriceCents(rawText)
      results.add(
        LocalGame(
          id = "play_$pkg",
          title = title.take(68),
          developer = "Google Play Developer",
          isIndie = true,
          controllerSupport = controller,
          isOfflinePlayable = !isOnlineOnly,
          isCloudGame = false,
          networkNote =
            if (isOnlineOnly) "Google Play Store (Online)"
            else "Google Play Store Release",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(fullText),
          styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = isPixel,
          rating = 4.4f,
          reviewCount = 1,
          releaseYear = 2026,
          shortTagline = "Google Play Store Android release ($pkg).",
          description = "Published on Google Play Store ($pkg).",
          specs =
            GameSpecs(
              minRamGb = 2,
              recRamGb = 4,
              storageMb = 300,
              estimatedTotalStorageMb = 360,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "Snapdragon 680 / Equivalent",
              graphicsApi = "OpenGL ES 3.1 / Vulkan",
              targetFps = "60 FPS",
              testedControllers =
                if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth Controller")
                else listOf("Touch / Basic Pad"),
              controllerFeatures = listOf("Google Play Listing"),
            ),
          creatorImageUrls = creatorImages,
          primarySource = SourcePlatform.GOOGLE_PLAY,
          alsoOnGooglePlay = true,
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.GOOGLE_PLAY_BILLING,
          paymentSummary =
            if (priceCents == 0) "Free • Google Play"
            else "Google Play ($${priceCents / 100}.${"%02d".format(priceCents % 100)})",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Google Play",
          creatorUrl = "https://play.google.com/store/apps/details?id=$pkg",
          playStoreUrl = "https://play.google.com/store/apps/details?id=$pkg",
        )
      )
    }
    return results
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
    if (!DiscoveryInference.isPureAndroidGameNotMod(rawTitle, desc)) return null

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
    val dim = DiscoveryInference.inferDimension(fullText)
    val isPixel = DiscoveryInference.inferPixelArt(fullText)
    val isOnlineOnly = lowerBody.contains("requires internet") || DiscoveryInference.inferIsOnlineOnly(fullText)
    val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 320)
    val gameplayVideos = DiscoveryInference.extractGameplayVideoUrls(html, "https://play.google.com")
    val videoThumb = DiscoveryInference.inferVideoThumbnailUrl(gameplayVideos, creatorImages.firstOrNull())
    return LocalGame(
      id = "play_$pkg",
      title = rawTitle,
      developer = developer,
      isIndie = lowerBody.contains("indie") || !hasAds,
      controllerSupport = controller,
      isOfflinePlayable = !isOnlineOnly,
      isCloudGame = false,
      networkNote = if (isOnlineOnly) "Google Play Store (Online)" else "Google Play Store Release",
      priceCents = priceCents,
      genre = DiscoveryInference.inferGenre(fullText),
      styles = DiscoveryInference.inferStyles(fullText, dim, isPixel, isOnlineOnly),
      dimension = dim,
      screenOrientation = DiscoveryInference.inferOrientation(fullText),
      contentRating = if (isTeen) ContentRating.TEEN_PG13 else ContentRating.EVERYONE,
      isPixelArt = isPixel,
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
          minRamGb = minRam,
          recRamGb = recRam,
          storageMb = (estStorage * 0.85).toInt(),
          estimatedTotalStorageMb = estStorage,
          minAndroidSdk = 26,
          minAndroidLabel = "Android 8.0+",
          minSocTier = if (minRam >= 4) "Snapdragon 865 / Equivalent" else "Snapdragon 680 / Equivalent",
          graphicsApi = if (dim == GameDimension.THREE_D) "Vulkan / OpenGL ES 3.2" else "OpenGL ES 3.0+",
          targetFps = "60 FPS",
          testedControllers =
            if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth Controller", "Xbox / DualSense")
            else listOf("Touch / Basic Pad"),
          controllerFeatures = listOf("Google Play Listing"),
        ),
      creatorImageUrls = creatorImages,
      hasAndroidVersion = true,
      supportedPlatforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true),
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
      gameplayVideoUrls = gameplayVideos,
      gameplayVideoThumbnailUrl = videoThumb,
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

    val movieItems = data.objList("movies")
    val steamVideos =
      movieItems.take(4).mapNotNull { movie ->
        val mp4 = movie.obj("mp4")
        val webm = movie.obj("webm")
        val candidate =
          mp4?.str("480")?.takeIf { it.startsWith("http") }
            ?: mp4?.str("max")?.takeIf { it.startsWith("http") }
            ?: webm?.str("480")?.takeIf { it.startsWith("http") }
            ?: webm?.str("max")?.takeIf { it.startsWith("http") }
        candidate?.replace("http://", "https://")
      }.distinct()
    val steamVideoThumb =
      movieItems.firstOrNull()?.str("thumbnail")?.takeIf { it.startsWith("http") }
        ?.replace("http://", "https://")
        ?: allImages.firstOrNull()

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
      hasAndroidVersion = true,
      supportedPlatforms = listOf("Android Cloud (GFN)", "PC"),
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
      gameplayVideoUrls = steamVideos,
      gameplayVideoThumbnailUrl = steamVideoThumb,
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
          hasAndroidVersion = isBrowserCloud,
          supportedPlatforms = if (isBrowserCloud) listOf("Android Browser", "Web") else listOf("PC"),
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
      if (title.isBlank() || giveawayUrl.isBlank() || !platforms.lowercase().contains("android")) continue

      val images = DiscoveryInference.filterCreatorImageUrls(listOf(image))
      val isCloud = platforms.lowercase().contains("cloud")
      val onPlay = platforms.lowercase().contains("android")
      val supported = DiscoveryInference.extractSupportedPlatforms(platforms, includeAndroidDefault = true)
      out.add(
        LocalGame(
          id = "gp_$id",
          title = title,
          developer = "GamerPower Listed Studio",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport("$title $desc"),
          isOfflinePlayable = !platforms.lowercase().contains("online"),
          isCloudGame = isCloud,
          hasAndroidVersion = true,
          supportedPlatforms = supported,
          networkNote = "GamerPower Android Release • ${supported.joinToString(" + ")}",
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

  fun parseGitLabProjectsJson(json: String, limit: Int = 25): List<LocalGame> {
    val array = parseJsonList(json)
    val out = mutableListOf<LocalGame>()
    for (obj in array.take(limit)) {
      val id = obj.numLong("id", 0L)
      val name = obj.str("name").trim()
      val desc = obj.str("description").takeIf { it != "null" }.orEmpty().trim()
      val webUrl = obj.str("web_url").trim()
      val avatarUrl = obj.str("avatar_url").takeIf { it != "null" && it.startsWith("http") }
      val namespace = obj.obj("namespace")?.str("name").orEmpty().ifBlank { "GitLab Creator" }
      val stars = obj.numInt("star_count", 0)
      if (name.isBlank() || webUrl.isBlank()) continue

      val fullText = "$name $desc"
      if (!DiscoveryInference.isConfirmedAndroidRelease(fullText)) continue
      if (!DiscoveryInference.isPureAndroidGameNotMod(name, desc, requirePositiveGameSignal = true)) continue
      val images = DiscoveryInference.filterCreatorImageUrls(listOfNotNull(avatarUrl))
      val dim = DiscoveryInference.inferDimension(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 65)
      val platforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true)
      out.add(
        LocalGame(
          id = "gl_$id",
          title = name.replace('-', ' ').replace('_', ' '),
          developer = "$namespace (GitLab)",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = !fullText.lowercase().contains("server"),
          isCloudGame = false,
          hasAndroidVersion = true,
          supportedPlatforms = platforms,
          networkNote = "GitLab Open Source • ${platforms.joinToString(" + ")}",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          dimension = dim,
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
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 65,
              estimatedTotalStorageMb = estStorage,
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

  fun parseCodebergSearchJson(json: String, limit: Int = 25): List<LocalGame> {
    val root = parseJsonObj(json) ?: return emptyList()
    val array = root.objList("data")
    val out = mutableListOf<LocalGame>()
    for (obj in array.take(limit)) {
      val id = obj.numLong("id", 0L)
      val name = obj.str("name").trim()
      val desc = obj.str("description").trim()
      val htmlUrl = obj.str("html_url").trim()
      val owner = obj.obj("owner")?.str("login").orEmpty().ifBlank { "Codeberg Creator" }
      val stars = obj.numInt("stars_count", 0)
      if (name.isBlank() || htmlUrl.isBlank()) continue

      val fullText = "$name $desc"
      if (!DiscoveryInference.isConfirmedAndroidRelease(fullText)) continue
      if (!DiscoveryInference.isPureAndroidGameNotMod(name, desc, requirePositiveGameSignal = true)) continue
      val dim = DiscoveryInference.inferDimension(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 48)
      val platforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true)
      out.add(
        LocalGame(
          id = "cb_$id",
          title = name.replace('-', ' ').replace('_', ' '),
          developer = "$owner (Codeberg)",
          isIndie = true,
          controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
          isOfflinePlayable = true,
          isCloudGame = false,
          hasAndroidVersion = true,
          supportedPlatforms = platforms,
          networkNote = "Codeberg FOSS • ${platforms.joinToString(" + ")}",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = DiscoveryInference.inferPixelArt(fullText),
          rating = (4.2f + (stars.coerceAtMost(1000) / 1000f) * 0.7f),
          reviewCount = stars.coerceAtLeast(1),
          releaseYear = 2026,
          shortTagline = desc.take(120).ifBlank { "Open-source Android game hosted on Codeberg." },
          description = desc.ifBlank { "Public game repository by $owner on Codeberg." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 48,
              estimatedTotalStorageMb = estStorage,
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

  fun parseIzzyOnDroidHtml(html: String, limit: Int = 45): List<LocalGame> {
    val doc = Jsoup.parse(html)
    val out = mutableListOf<LocalGame>()
    val seen = mutableSetOf<String>()
    val androidPkgRegex = Regex("""^[a-z][a-z0-9_]*(\.[a-z0-9_]+)+$""")
    doc.select("div.app_list_entry, tr.app_row, div.card, li.app-item, a[href*='/apk/']").forEach { el ->
      if (out.size >= limit) return@forEach
      val link =
        if (el.tagName() == "a") el
        else el.selectFirst("a[href*='/apk/'], a[href*='?id=']") ?: return@forEach
      val href = link.attr("href")
      if (href.contains("github.com", ignoreCase = true) || href.endsWith(".java", ignoreCase = true)) {
        return@forEach
      }
      val pkg =
        Regex("""(?:id=|/apk/)([a-zA-Z0-9_.]+)""").find(href)?.groupValues?.getOrNull(1)
          ?: return@forEach
      if (!androidPkgRegex.matches(pkg) || !seen.add(pkg)) return@forEach

      val row = if (el.tagName() == "a") el.parent() ?: el else el
      val title =
        row.selectFirst("h3, h4, .appname, strong, b")?.text()?.trim()
          ?.takeIf { it.isNotBlank() }
          ?: link.text().trim()
      if (title.isBlank()) return@forEach
      val desc = row.selectFirst("p, .summary, .desc")?.text()?.trim().orEmpty()
      val imgRaw = row.selectFirst("img[src]")?.attr("src")?.trim().orEmpty()
      val imgUrl =
        when {
          imgRaw.startsWith("http") -> imgRaw
          imgRaw.startsWith("/") -> "https://apt.izzysoft.de$imgRaw"
          else -> ""
        }
      val images = DiscoveryInference.filterCreatorImageUrls(listOf(imgUrl))
      val fullText = "$title $desc"
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, desc)) return@forEach
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      out.add(
        LocalGame(
          id = "izzy_$pkg",
          title = title,
          developer = "IzzyOnDroid Creator",
          isIndie = true,
          controllerSupport = controller,
          isOfflinePlayable = true,
          isCloudGame = false,
          networkNote = "IzzyOnDroid FOSS Repo • Direct APK",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          dimension = DiscoveryInference.inferDimension(fullText),
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = DiscoveryInference.inferPixelArt(fullText),
          rating = 4.4f,
          reviewCount = 1,
          releaseYear = 2026,
          shortTagline = desc.take(120).ifBlank { "Android game on IzzyOnDroid repository." },
          description = desc.ifBlank { "Distributed as a direct APK on IzzyOnDroid ($pkg)." },
          specs =
            GameSpecs(
              minRamGb = 2,
              recRamGb = 4,
              storageMb = 45,
              estimatedTotalStorageMb = 55,
              minAndroidSdk = 24,
              minAndroidLabel = "Android 7.0+",
              minSocTier = "ARM64 / Multi-ABI",
              graphicsApi = "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth HID / Touch"),
              controllerFeatures = listOf("IzzyOnDroid Direct APK"),
            ),
          creatorImageUrls = images,
          primarySource = SourcePlatform.IZZY_ON_DROID,
          alsoOnGooglePlay = false,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • Open Source",
          originCountry = "Europe / Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • FOSS Repo",
          creatorUrl = "https://apt.izzysoft.de/fdroid/index/apk/$pkg",
          downloadFileName = "$pkg.apk",
        )
      )
    }
    return out
  }

  fun parseArchiveOrgJson(json: String, limit: Int = 40): List<LocalGame> {
    val root = parseJsonObj(json) ?: return emptyList()
    val docs = root.obj("response")?.objList("docs").orEmpty()
    val out = mutableListOf<LocalGame>()
    for (doc in docs.take(limit)) {
      val identifier = doc.str("identifier").trim()
      val title = doc.str("title").trim()
      if (identifier.isBlank() || title.isBlank()) continue
      val creator = doc.str("creator", "Archive Creator").trim().ifBlank { "Archive Creator" }
      val desc = doc.str("description").replace(Regex("<[^>]+>"), " ").trim()
      val downloads = doc.numInt("downloads", 1)
      val fullText = "$title $desc"
      if (!DiscoveryInference.isConfirmedAndroidRelease(fullText)) continue
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, desc, requirePositiveGameSignal = true)) continue
      val thumb = "https://archive.org/services/img/$identifier"
      val images = DiscoveryInference.filterCreatorImageUrls(listOf(thumb))
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 80)
      val platforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true)
      out.add(
        LocalGame(
          id = "arch_$identifier",
          title = title.take(75),
          developer = creator.take(48),
          isIndie = true,
          controllerSupport = controller,
          isOfflinePlayable = true,
          isCloudGame = false,
          hasAndroidVersion = true,
          supportedPlatforms = platforms,
          networkNote = "Archive.org Android Release • ${platforms.joinToString(" + ")}",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = DiscoveryInference.inferPixelArt(fullText),
          rating = 4.3f,
          reviewCount = downloads.coerceAtLeast(1),
          releaseYear = 2025,
          shortTagline = desc.take(120).ifBlank { "Community-archived Android game." },
          description = desc.take(500).ifBlank { "Hosted on Internet Archive ($identifier)." },
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 80,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 24,
              minAndroidLabel = "Android 7.0+",
              minSocTier = "ARM64 / Retro",
              graphicsApi = "OpenGL ES 3.0",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Gamepad / D-Pad"),
              controllerFeatures = listOf("Homebrew / Freeware"),
            ),
          creatorImageUrls = images,
          primarySource = SourcePlatform.ARCHIVE_ORG,
          alsoOnGooglePlay = false,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Free • Archive.org",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Public Archive",
          creatorUrl = "https://archive.org/details/$identifier",
        )
      )
    }
    return out
  }

  fun parseCheapSharkDealsJson(json: String, limit: Int = 35): List<LocalGame> {
    val array = parseJsonList(json)
    val out = mutableListOf<LocalGame>()
    val seen = mutableSetOf<String>()
    for (obj in array) {
      if (out.size >= limit) break
      val title = obj.str("title").trim()
      val dealId = obj.str("dealID").trim()
      val gameId = obj.str("gameID").trim().ifBlank { dealId }
      if (title.isBlank() || gameId.isBlank() || !seen.add(gameId)) continue

      val salePrice = obj.str("salePrice", "0").toDoubleOrNull() ?: 0.0
      val normalPrice = obj.str("normalPrice", "0").toDoubleOrNull() ?: salePrice
      val priceCents = (salePrice * 100).toInt().coerceAtLeast(0)
      val thumb = obj.str("thumb").trim()
      val steamAppId = obj.str("steamAppID").trim()
      val steamImg =
        if (steamAppId.isNotBlank() && steamAppId != "null") {
          "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$steamAppId/header.jpg"
        } else null
      val images = DiscoveryInference.filterCreatorImageUrls(listOfNotNull(steamImg, thumb))
      val metaScore = obj.str("metacriticScore", "0").toIntOrNull() ?: 0
      val rating =
        if (metaScore in 40..100) (3.0f + (metaScore - 40) / 30f).coerceIn(3.5f, 4.9f)
        else 4.3f
      val steamRating = obj.str("steamRatingText").trim()
      val savings = obj.str("savings", "0").toDoubleOrNull()?.toInt() ?: 0

      out.add(
        LocalGame(
          id = "cs_$gameId",
          title = title,
          developer = "Store Release",
          isIndie = true,
          controllerSupport = ControllerSupport.FULL_BLUETOOTH,
          isOfflinePlayable = true,
          isCloudGame = false,
          networkNote =
            if (savings > 0) "Store Deal ($savings% off • was $${String.format(java.util.Locale.US, "%.2f", normalPrice)})"
            else "Cross-Store Release",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(title),
          dimension = GameDimension.THREE_D,
          screenOrientation = ScreenOrientationMode.LANDSCAPE,
          contentRating = ContentRating.TEEN_PG13,
          isPixelArt = DiscoveryInference.inferPixelArt(title),
          rating = rating,
          reviewCount = obj.str("steamRatingCount", "1").toIntOrNull() ?: 1,
          releaseYear = 2026,
          shortTagline =
            if (steamRating.isNotBlank()) "$steamRating • Save $savings% on storefront"
            else "Verified store release ($savings% off)",
          description =
            "Live storefront deal: $title (${if (priceCents == 0) "Free" else "$${String.format(java.util.Locale.US, "%.2f", salePrice)}"} vs normal $${String.format(java.util.Locale.US, "%.2f", normalPrice)}).",
          specs =
            GameSpecs(
              minRamGb = 4,
              recRamGb = 8,
              storageMb = 850,
              estimatedTotalStorageMb = 1020,
              minAndroidSdk = 28,
              minAndroidLabel = "Android 9.0+ / Cloud",
              minSocTier = "Snapdragon 865 / Equivalent",
              graphicsApi = "Vulkan / DirectX",
              targetFps = "60 FPS",
              testedControllers = listOf("Xbox Wireless", "DualSense", "HID Pad"),
              controllerFeatures = listOf("Full Gamepad Support"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = false,
          supportedPlatforms = listOf("PC"),
          primarySource = SourcePlatform.CHEAPSHARK,
          additionalSources =
            if (steamAppId.isNotBlank() && steamAppId != "null") setOf(SourcePlatform.STEAM)
            else emptySet(),
          alsoOnGooglePlay = false,
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.STEAM_STORE,
          paymentSummary =
            if (priceCents == 0) "Free Deal"
            else "Store ($${String.format(java.util.Locale.US, "%.2f", salePrice)})",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Storefront",
          creatorUrl =
            if (steamAppId.isNotBlank() && steamAppId != "null") {
              "https://store.steampowered.com/app/$steamAppId"
            } else {
              "https://www.cheapshark.com/redirect?dealID=$dealId"
            },
        )
      )
    }
    return out
  }

  fun parseSteamSearchResultsJson(json: String, isCloud: Boolean = true, limit: Int = 30): List<LocalGame> {
    val root = parseJsonObj(json) ?: return emptyList()
    val items = root.objList("items")
    val out = mutableListOf<LocalGame>()
    for (item in items.take(limit)) {
      val name = item.str("name").trim()
      val logo = item.str("logo").trim()
      val appId =
        Regex("""/apps/(\d+)/""").find(logo)?.groupValues?.getOrNull(1)
          ?: continue
      if (name.isBlank()) continue
      val headerImg =
        "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/header.jpg"
      val images = DiscoveryInference.filterCreatorImageUrls(listOf(headerImg, logo))
      val priceText = item.str("price")
      val priceCents = DiscoveryInference.parsePriceCents(priceText)

      out.add(
        LocalGame(
          id = "steam_$appId",
          title = name,
          developer = "Steam Creator",
          isIndie = true,
          controllerSupport = ControllerSupport.FULL_BLUETOOTH,
          isOfflinePlayable = !isCloud,
          isCloudGame = isCloud,
          cloudPlatformLabel = if (isCloud) "Steam Cloud / Link" else null,
          networkNote = if (isCloud) "Steam Remote Play & Cloud Ready" else "Steam Controller Title",
          priceCents = priceCents,
          genre = DiscoveryInference.inferGenre(name),
          dimension = DiscoveryInference.inferDimension(name),
          screenOrientation = ScreenOrientationMode.LANDSCAPE,
          contentRating = DiscoveryInference.inferContentRating(name),
          isPixelArt = DiscoveryInference.inferPixelArt(name),
          rating = 4.6f,
          reviewCount = 100,
          releaseYear = 2026,
          shortTagline = "Full-controller Steam release ($appId).",
          description = "Steam catalog game with verified controller support.",
          specs =
            GameSpecs(
              minRamGb = 4,
              recRamGb = 8,
              storageMb = if (isCloud) 0 else 900,
              estimatedTotalStorageMb = if (isCloud) 0 else 1100,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+ (Link/Cloud)",
              minSocTier = "15+ Mbps Wi-Fi / 5G",
              graphicsApi = "Vulkan / Cloud Stream",
              targetFps = "60 FPS",
              testedControllers = listOf("Xbox Wireless", "DualSense", "Bluetooth HID"),
              controllerFeatures = listOf("Full Controller Support"),
            ),
          creatorImageUrls = images,
          hasAndroidVersion = false,
          supportedPlatforms = listOf("PC"),
          primarySource = SourcePlatform.STEAM,
          alsoOnGooglePlay = false,
          paymentMethod =
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.STEAM_STORE,
          paymentSummary =
            if (priceCents == 0) "Free on Steam"
            else "Steam (${String.format(java.util.Locale.US, "$%.2f", priceCents / 100.0)})",
          originCountry = "Global",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Steam",
          creatorUrl = "https://store.steampowered.com/app/$appId",
        )
      )
    }
    return out
  }

  fun parseGameJoltDiscoverJson(
    json: String,
    limit: Int = 25,
    explicitAndroidFeed: Boolean = true,
  ): List<LocalGame> {
    val root = parseJsonObj(json) ?: return emptyList()
    val payload = root.obj("payload") ?: root
    val games = payload.objList("games")
    val out = mutableListOf<LocalGame>()
    for (g in games.take(limit)) {
      val id = g.numLong("id", 0L)
      val title = g.str("title").trim()
      val path = g.str("path").trim()
      val slug = g.str("slug").trim()
      if (id == 0L || title.isBlank()) continue
      val devObj = g.obj("developer")
      val devName = devObj?.str("display_name")?.ifBlank { devObj.str("username") } ?: "Game Jolt Creator"
      val thumb = g.str("img_thumbnail").trim().ifBlank { g.obj("thumbnail_media_item")?.str("img_url").orEmpty() }
      val header = g.obj("header_media_item")?.str("img_url").orEmpty()
      val images = DiscoveryInference.filterCreatorImageUrls(listOf(header, thumb))
      val category = g.str("category")
      val fullText = "$title $category"
      if (!DiscoveryInference.isConfirmedAndroidRelease(fullText, explicitAndroidPlatform = explicitAndroidFeed)) {
        continue
      }
      if (!DiscoveryInference.isPureAndroidGameNotMod(title, category)) continue
      val controller = DiscoveryInference.inferControllerSupport(fullText)
      val dim = DiscoveryInference.inferDimension(fullText)
      val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 140)
      val gameUrl =
        when {
          path.startsWith("http") -> path
          path.startsWith("/") -> "https://gamejolt.com$path"
          slug.isNotBlank() -> "https://gamejolt.com/games/$slug/$id"
          else -> "https://gamejolt.com/games/game/$id"
        }

      out.add(
        LocalGame(
          id = "gj_$id",
          title = title,
          developer = devName,
          isIndie = true,
          controllerSupport = controller,
          isOfflinePlayable = true,
          isCloudGame = false,
          hasAndroidVersion = true,
          supportedPlatforms = listOf("Android"),
          networkNote = "Game Jolt Android Indie Release",
          priceCents = 0,
          genre = DiscoveryInference.inferGenre(fullText),
          dimension = dim,
          screenOrientation = DiscoveryInference.inferOrientation(fullText),
          contentRating = DiscoveryInference.inferContentRating(fullText),
          isPixelArt = DiscoveryInference.inferPixelArt(fullText),
          rating = 4.5f,
          reviewCount = g.numInt("follower_count", 1).coerceAtLeast(1),
          releaseYear = 2026,
          shortTagline = "$category Android indie game by $devName on Game Jolt.".trim(),
          description = "Published by $devName on Game Jolt ($category).",
          specs =
            GameSpecs(
              minRamGb = minRam,
              recRamGb = recRam,
              storageMb = 140,
              estimatedTotalStorageMb = estStorage,
              minAndroidSdk = 26,
              minAndroidLabel = "Android 8.0+",
              minSocTier = "ARM64 Device",
              graphicsApi = "OpenGL ES 3.0+",
              targetFps = "60 FPS",
              testedControllers = listOf("Bluetooth Controller / Touch"),
              controllerFeatures = listOf("Indie Release"),
            ),
          creatorImageUrls = images,
          primarySource = SourcePlatform.GAMEJOLT,
          alsoOnGooglePlay = false,
          paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
          paymentSummary = "Game Jolt Direct",
          originCountry = "Global (Indie)",
          regionCode = "GLOBAL",
          isRegionLocked = false,
          regionNote = "Global • Game Jolt",
          creatorUrl = gameUrl,
        )
      )
    }
    return out
  }
}

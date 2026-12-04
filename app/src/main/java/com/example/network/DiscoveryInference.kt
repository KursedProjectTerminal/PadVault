package com.example.network

import com.example.model.ContentRating
import com.example.model.ControllerSupport
import com.example.model.CreatorPaymentMethod
import com.example.model.GameDimension
import com.example.model.GameGenre
import com.example.model.GameLanguage
import com.example.model.GameStyle
import com.example.model.ScreenOrientationMode
import com.example.model.SourcePlatform
import org.jsoup.Jsoup

data class GitHubApkAsset(
  val name: String,
  val downloadUrl: String,
  val sizeBytes: Long = 0L,
)

object DiscoveryInference {

  private val IGNORED_IMAGE_PATTERNS =
    listOf(
      "shields.io",
      "badge",
      "travis-ci",
      "circleci",
      "codecov",
      "coveralls",
      "github.com/workflows",
      "actions/workflows",
      "buymeacoffee.com/assets",
      "ko-fi.com/img/githubbutton",
      "opengraph.githubassets.com",
      "favicon",
      "pixel.gif",
      "1x1",
      ".svg",
      "avatar",
      "emoji",
      "ic_repo_app_default",
    )

  private val BENIGN_NEGATION_REGEX =
    Regex(
      """\b(?:no|without)\s+mods?\b|\b(?:no|not\s+an?)\s+(?:android|nes|snes|gba|gbc|nds|3ds|psp|ps1|ps2|n64|gamecube|wii|switch|mame|console)\s+emulator\b"""
    )

  private val NON_GAME_OR_MOD_PATTERNS =
    listOf(
      Regex("""\bmod\b"""),
      Regex("""\bmods\b"""),
      Regex("""\bmod[\s_-]*menu\b"""),
      Regex("""\bmod[\s_-]*apk\b"""),
      Regex("""\bapk[\s_-]*mod\b"""),
      Regex("""\bmodded\b"""),
      Regex("""\bmodding\b"""),
      Regex("""\bmod[\s_-]*(?:loader|pack|manager|installer)\b"""),
      Regex("""\bmodpack\b"""),
      Regex("""\b(?:forge|fabric|neoforge|quilt)\s+mod\b"""),
      Regex("""\b(?:mcpe|minecraft|roblox|gta|stardew|terraria|genshin|pubg|free\s*fire|mobile\s*legends)\s+(?:mods?|addons?|scripts?|cheats?|hack)\b"""),
      Regex("""\b(?:mods?|addons?|cheats?|hacks?|patcher|trainer|save[\s_-]*editor|companion|walkthrough|wiki)\s+for\b"""),
      Regex("""\b(?:cheats?|cheat[\s_-]*engine|aimbot|wallhack|esp[\s_-]*hack|hack[\s_-]*client|god[\s_-]*mode|lucky[\s_-]*patcher|gameguardian|loli[\s_-]*patcher)\b"""),
      Regex("""\b(?:unlimited\s+(?:money|coins|gems|gold|diamonds)|unlock\s+all|mega\s+mod|anti[\s_-]*ban)\b"""),
      Regex("""\b(?:texture|resource|shader|skin|data|behavior)[\s_-]*pack\b"""),
      Regex("""\b(?:auto[\s_-]*clicker|gfx[\s_-]*tool|apk[\s_-]*injector|xposed|lsposed|magisk|frida|apktool|smali|decompiler)\b"""),
      Regex("""\b(?:companion\s+app|unofficial\s+companion|strategy\s+guide|game[\s_-]*wiki|deck[\s_-]*tracker)\b"""),
      Regex("""\b(?:rom[\s_-]*hack|romhack)\b"""),
      Regex("""\b(?:android|nes|snes|gba|gbc|nds|3ds|psp|ps1|ps2|n64|gamecube|wii|switch|mame|console)\s+emulator\b"""),
      Regex("""\b(?:boilerplate|starter[\s_-]*template|project[\s_-]*template|sample[\s_-]*project|awesome-[a-z-]+)\b"""),
    )

  private val ENGINE_OR_FRAMEWORK_SELF_REGEX =
    Regex("""\b(?:game[\s_-]*engine|game[\s_-]*framework|2d[\s_-]*engine|3d[\s_-]*engine)\b""")

  private val POSITIVE_GAME_SIGNAL_REGEX =
    Regex(
      """\b(?:android[-_\s]?game|video[-_\s]?game|indie[-_\s]?game|mobile[-_\s]?game|games?|roguelike|roguelite|metroidvania|rpg|jrpg|platformer|puzzle|shooter|shmup|bullet[-_\s]?hell|racing|strategy|arcade|adventure|survival|rhythm|fighting|brawler|card[-_\s]?game|deckbuilder|tower[-_\s]?defense|dungeon[-_\s]?crawler|sandbox|tetris|chess|sudoku|solitaire|minesweeper|snake|2048|mahjong|nonogram|pixel[-_\s]?art|libgdx|godot)\b"""
    )

  private val MOD_APK_FILENAME_REGEX =
    Regex("""(?:^|[^a-z])(?:mod|modded|modmenu|cheat|hack|trainer|patcher|unlocked|bypass)(?:[^a-z]|$)""", RegexOption.IGNORE_CASE)

  fun isCleanGameApkFileName(fileName: String): Boolean {
    val clean = fileName.trim()
    return clean.endsWith(".apk", ignoreCase = true) &&
      !MOD_APK_FILENAME_REGEX.containsMatchIn(clean)
  }

  fun isPureAndroidGameNotMod(
    title: String,
    bodyText: String = "",
    topics: List<String> = emptyList(),
    requirePositiveGameSignal: Boolean = false,
  ): Boolean {
    val cleanTitle = title.trim()
    if (cleanTitle.length < 2) return false
    val lowerTitle = cleanTitle.lowercase()
    val combined = "$cleanTitle $bodyText ${topics.joinToString(" ")}".lowercase()
    if (!isPolicyCompliantPg13(combined)) return false
    val sanitizedForModCheck = BENIGN_NEGATION_REGEX.replace(combined, " ")
    if (NON_GAME_OR_MOD_PATTERNS.any { it.containsMatchIn(sanitizedForModCheck) }) {
      return false
    }
    if (ENGINE_OR_FRAMEWORK_SELF_REGEX.containsMatchIn(lowerTitle)) {
      return false
    }
    if (ENGINE_OR_FRAMEWORK_SELF_REGEX.containsMatchIn(combined)) {
      val creditedAsToolUsed =
        Regex("""(?:made|built|created|powered|developed|written)\s+(?:with|in|using|by)\s+(?:the\s+)?[a-z0-9._-]*\s*(?:game[\s_-]*engine|game[\s_-]*framework)""")
          .containsMatchIn(combined)
      if (!creditedAsToolUsed) return false
    }
    if (requirePositiveGameSignal && !POSITIVE_GAME_SIGNAL_REGEX.containsMatchIn(combined)) {
      return false
    }
    return true
  }

  fun extractGitHubApkAssetsFromHtml(
    html: String,
    baseUrl: String = "https://github.com",
  ): List<GitHubApkAsset> {
    if (html.isBlank()) return emptyList()
    val doc = Jsoup.parse(html, baseUrl)
    val candidates = mutableListOf<GitHubApkAsset>()
    val seenUrls = mutableSetOf<String>()

    doc.select("a[href]").forEach { anchor ->
      val href = anchor.attr("abs:href").ifBlank { resolveUrl(anchor.attr("href"), baseUrl) }.trim()
      val pathOnly = href.substringBefore('?').substringBefore('#')
      if (!pathOnly.endsWith(".apk", ignoreCase = true)) return@forEach
      if (!pathOnly.contains("/releases/download/", ignoreCase = true)) return@forEach
      if (!seenUrls.add(href)) return@forEach

      val fileName = pathOnly.substringAfterLast('/').ifBlank { anchor.text().trim() }
      if (!isCleanGameApkFileName(fileName)) return@forEach

      val rowText = anchor.closest("li, div.Box-row, tr")?.text().orEmpty()
      val sizeMbMatch = Regex("""(\d+(?:\.\d+)?)\s*(MB|MiB|KB|KiB)""", RegexOption.IGNORE_CASE).find(rowText)
      val sizeBytes =
        sizeMbMatch?.let { m ->
          val num = m.groupValues[1].toDoubleOrNull() ?: 0.0
          val unit = m.groupValues[2].lowercase()
          if (unit.startsWith("m")) (num * 1024.0 * 1024.0).toLong() else (num * 1024.0).toLong()
        } ?: 0L

      candidates.add(GitHubApkAsset(name = fileName, downloadUrl = href, sizeBytes = sizeBytes))
    }

    return candidates.sortedByDescending { asset ->
      val lower = asset.name.lowercase()
      var score = 0
      if (lower.contains("release") || lower.contains("signed")) score += 4
      if (lower.contains("universal") || lower.contains("all")) score += 3
      if (lower.contains("arm64") || lower.contains("v8a")) score += 2
      if (!lower.contains("debug") && !lower.contains("unsigned")) score += 2
      if (asset.sizeBytes > 0L) score += 1
      score
    }
  }

  fun extractGitHubExpandedAssetsUrls(html: String, baseUrl: String = "https://github.com"): List<String> {
    if (html.isBlank()) return emptyList()
    val doc = Jsoup.parse(html, baseUrl)
    return doc.select("include-fragment[src*='expanded_assets'], turbo-frame[src*='expanded_assets']")
      .mapNotNull { el ->
        el.attr("abs:src").ifBlank { resolveUrl(el.attr("src"), baseUrl) }.takeIf { it.startsWith("http") }
      }
      .distinct()
  }

  fun extractOpenGraphImage(html: String): String? {
    if (html.isBlank()) return null
    val doc = Jsoup.parse(html)
    val candidates =
      listOfNotNull(
        doc.selectFirst("meta[property=og:image]")?.attr("content")?.trim(),
        doc.selectFirst("meta[name=twitter:image]")?.attr("content")?.trim(),
      )
    return filterCreatorImageUrls(candidates).firstOrNull()
  }

  fun filterCreatorImageUrls(rawUrls: Iterable<String>): List<String> {
    return rawUrls
      .map { it.trim() }
      .filter { url ->
        url.startsWith("http://") || url.startsWith("https://")
      }
      .filter { url ->
        val lower = url.lowercase()
        IGNORED_IMAGE_PATTERNS.none { lower.contains(it) }
      }
      .distinct()
      .take(8)
  }

  fun extractReadmeImageUrls(
    markdownOrHtml: String,
    rawBaseUrl: String,
  ): List<String> {
    val found = mutableListOf<String>()

    // Markdown image links: ![alt](url)
    val mdRegex = Regex("""!\[[^\]]*\]\(([^)\s]+)(?:\s+"[^"]*")?\)""")
    mdRegex.findAll(markdownOrHtml).forEach { match ->
      found.add(resolveUrl(match.groupValues[1], rawBaseUrl))
    }

    // HTML <img src="..."> or <source srcset="...">
    runCatching {
      val doc = Jsoup.parseBodyFragment(markdownOrHtml)
      doc.select("img[src]").forEach { img ->
        val src = img.attr("src").trim()
        if (src.isNotEmpty()) {
          found.add(resolveUrl(src, rawBaseUrl))
        }
      }
    }

    return filterCreatorImageUrls(found)
  }

  private fun resolveUrl(raw: String, baseUrl: String): String {
    val trimmed = raw.trim().removePrefix("<").removeSuffix(">")
    return when {
      trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
      trimmed.startsWith("//") -> "https:$trimmed"
      trimmed.startsWith("/") -> baseUrl.trimEnd('/') + trimmed
      else -> baseUrl.trimEnd('/') + "/" + trimmed.removePrefix("./")
    }
  }

  private val YOUTUBE_ID_REGEXES =
    listOf(
      Regex("""yt(?::|%3A)movie(?::|%3A)([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE),
      Regex("""(?:youtube\.com|youtube-nocookie\.com)/embed/([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE),
      Regex("""(?:youtube\.com|m\.youtube\.com)/watch\?(?:[^"'\s&]{1,64}&){0,6}v=([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE),
      Regex("""youtube\.com/shorts/([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE),
      Regex("""youtu\.be/([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE),
      Regex("""i\.ytimg\.com/vi/([A-Za-z0-9_-]{11})/""", RegexOption.IGNORE_CASE),
    )

  private val VIMEO_ID_REGEX =
    Regex("""(?:player\.)?vimeo\.com/(?:video/)?(\d{6,12})""", RegexOption.IGNORE_CASE)

  private val DIRECT_VIDEO_URL_REGEX =
    Regex("""https?://[^\s"'<>()]+?\.(?:mp4|webm|m3u8)(?:\?[^\s"'<>()]*)?""", RegexOption.IGNORE_CASE)

  private val GITHUB_USER_VIDEO_ATTACHMENT_REGEX =
    Regex("""https://github\.com/user-attachments/assets/[0-9a-fA-F-]{16,}""")

  fun extractYouTubeVideoId(url: String): String? {
    val clean = url.trim().replace("&amp;", "&").replace("\\u0026", "&")
    for (rx in YOUTUBE_ID_REGEXES) {
      val id = rx.find(clean)?.groupValues?.getOrNull(1)
      if (!id.isNullOrBlank()) return id
    }
    return null
  }

  fun youTubeWatchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

  fun youTubeEmbedUrl(videoId: String): String =
    "https://www.youtube-nocookie.com/embed/$videoId?playsinline=1&rel=0&modestbranding=1"

  fun youTubeThumbnailUrl(videoId: String): String =
    "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

  fun extractVimeoVideoId(url: String): String? =
    VIMEO_ID_REGEX.find(url.trim())?.groupValues?.getOrNull(1)

  fun vimeoEmbedUrl(videoId: String): String =
    "https://player.vimeo.com/video/$videoId"

  fun isDirectPlayableVideoUrl(url: String): Boolean {
    val path = url.trim().substringBefore('?').substringBefore('#').lowercase()
    return path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".m3u8")
  }

  fun normalizeGameplayVideoUrl(rawUrl: String, baseUrl: String = ""): String? {
    val trimmed = rawUrl.trim().replace("&amp;", "&").replace("\\u0026", "&")
    if (trimmed.isBlank()) return null
    val ytId = extractYouTubeVideoId(trimmed)
    if (ytId != null) return youTubeWatchUrl(ytId)
    val vimeoId = extractVimeoVideoId(trimmed)
    if (vimeoId != null) return "https://vimeo.com/$vimeoId"
    val resolved =
      if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("//")) {
        resolveUrl(trimmed, baseUrl)
      } else if (baseUrl.isNotBlank()) {
        resolveUrl(trimmed, baseUrl)
      } else {
        return null
      }
    val lower = resolved.lowercase()
    return when {
      !lower.startsWith("http://") && !lower.startsWith("https://") -> null
      isDirectPlayableVideoUrl(resolved) -> resolved
      else -> null
    }
  }

  fun extractGameplayVideoUrls(
    htmlOrMarkdown: String,
    baseUrl: String = "",
  ): List<String> {
    if (htmlOrMarkdown.isBlank()) return emptyList()
    val found = LinkedHashSet<String>()

    fun addRaw(raw: String?) {
      if (raw.isNullOrBlank()) return
      normalizeGameplayVideoUrl(raw, baseUrl)?.let { found.add(it) }
    }

    // 1. Parse structured HTML elements if HTML tags are present
    if (htmlOrMarkdown.contains('<')) {
      runCatching {
        val doc = Jsoup.parse(htmlOrMarkdown, baseUrl)
        doc.select("[data-trailer-url], [data-video-url]").forEach { el ->
          addRaw(el.attr("data-trailer-url"))
          addRaw(el.attr("data-video-url"))
        }
        doc.select("meta[property='og:video'], meta[property='og:video:url'], meta[property='og:video:secure_url']").forEach { meta ->
          addRaw(meta.attr("content"))
        }
        doc.select("iframe[src], iframe[data-src]").forEach { iframe ->
          addRaw(iframe.attr("src"))
          addRaw(iframe.attr("data-src"))
        }
        doc.select("video[src], video source[src]").forEach { v ->
          addRaw(v.attr("src"))
        }
      }
    }

    // 2. Regex scan for YouTube, Vimeo, Play Store yt:movie, and direct .mp4/.webm links in HTML/Markdown/JSON
    val unescaped =
      htmlOrMarkdown
        .replace("\\/", "/")
        .replace("\\u0026", "&")
        .replace("&amp;", "&")

    for (rx in YOUTUBE_ID_REGEXES) {
      rx.findAll(unescaped).forEach { match ->
        val id = match.groupValues.getOrNull(1)
        if (!id.isNullOrBlank()) found.add(youTubeWatchUrl(id))
      }
    }
    VIMEO_ID_REGEX.findAll(unescaped).forEach { match ->
      val id = match.groupValues.getOrNull(1)
      if (!id.isNullOrBlank()) found.add("https://vimeo.com/$id")
    }
    DIRECT_VIDEO_URL_REGEX.findAll(unescaped).forEach { match ->
      addRaw(match.value)
    }

    return found.take(5).toList()
  }

  fun inferVideoThumbnailUrl(
    videoUrls: List<String>,
    fallbackImageUrl: String? = null,
  ): String? {
    for (url in videoUrls) {
      val ytId = extractYouTubeVideoId(url)
      if (ytId != null) return youTubeThumbnailUrl(ytId)
    }
    return fallbackImageUrl
  }

  fun buildGameplayVideoSearchUrl(
    title: String,
    developer: String = "",
  ): String {
    val cleanTitle = title.trim()
    val query =
      if (developer.isNotBlank() &&
        !developer.contains("Developer", ignoreCase = true) &&
        !developer.contains("Publisher", ignoreCase = true) &&
        !developer.contains("Studio", ignoreCase = true) &&
        cleanTitle.length < 24
      ) {
        "$cleanTitle $developer Android gameplay trailer"
      } else {
        "$cleanTitle Android gameplay trailer"
      }
    val encoded = java.net.URLEncoder.encode(query, "UTF-8")
    return "https://www.youtube.com/results?search_query=$encoded"
  }

  fun inferGenre(text: String): GameGenre {
    val lower = text.lowercase()
    return when {
      lower.contains("metroidvania") -> GameGenre.METROIDVANIA
      lower.contains("rogue") || lower.contains("dungeon crawler") -> GameGenre.ROGUELIKE
      lower.contains("deckbuilder") || lower.contains("card game") || lower.contains("tcg") || lower.contains("ccg") || lower.contains("solitaire") ->
        GameGenre.CARD_DECKBUILDER
      lower.contains("rhythm") || lower.contains("music game") || lower.contains("beat saber") || lower.contains("cytus") ->
        GameGenre.RHYTHM
      lower.contains("fighting") || lower.contains("brawler") || lower.contains("beat 'em up") || lower.contains("beat em up") ->
        GameGenre.FIGHTING
      lower.contains("shooter") || lower.contains("fps") || lower.contains("tps") || lower.contains("bullet hell") || lower.contains("shmup") ->
        GameGenre.SHOOTER
      lower.contains("survival") || lower.contains("crafting") || lower.contains("zombie") ->
        GameGenre.SURVIVAL
      lower.contains("simulat") || lower.contains("tycoon") || lower.contains("farming") || lower.contains("life sim") ->
        GameGenre.SIMULATION
      lower.contains("rac") || lower.contains("drift") || lower.contains("kart") || lower.contains("rally") ->
        GameGenre.RACING
      lower.contains("rpg") || lower.contains("role-playing") || lower.contains("jrpg") || lower.contains("mmorpg") ->
        GameGenre.RPG
      lower.contains("platform") || lower.contains("jump") -> GameGenre.PLATFORMER
      lower.contains("puzzle") || lower.contains("chess") || lower.contains("sudoku") || lower.contains("logic") || lower.contains("match-3") ->
        GameGenre.PUZZLE
      lower.contains("strategy") || lower.contains("rts") || lower.contains("tower defense") || lower.contains("tactic") || lower.contains("moba") ->
        GameGenre.STRATEGY
      lower.contains("adventure") || lower.contains("exploration") || lower.contains("point-and-click") || lower.contains("visual novel") ->
        GameGenre.ADVENTURE
      else -> GameGenre.ACTION
    }
  }

  fun inferStyles(
    text: String,
    dimension: GameDimension = inferDimension(text),
    isPixelArt: Boolean = inferPixelArt(text),
    isOnlineOnly: Boolean = inferIsOnlineOnly(text),
  ): Set<GameStyle> {
    val lower = text.lowercase()
    return buildSet {
      if (isPixelArt) add(GameStyle.PIXEL_ART)
      if (
        lower.contains("retro") ||
          lower.contains("arcade") ||
          lower.contains("8-bit") ||
          lower.contains("16-bit") ||
          lower.contains("classic") ||
          lower.contains("shmup")
      ) {
        add(GameStyle.RETRO_ARCADE)
      }
      if (
        lower.contains("anime") ||
          lower.contains("cel-shad") ||
          lower.contains("cel shad") ||
          lower.contains("jrpg") ||
          lower.contains("manga") ||
          lower.contains("gacha")
      ) {
        add(GameStyle.ANIME_CEL)
      }
      if (
        lower.contains("cozy") ||
          lower.contains("relax") ||
          lower.contains("wholesome") ||
          lower.contains("farming") ||
          lower.contains("chill") ||
          lower.contains("casual")
      ) {
        add(GameStyle.COZY_CHILL)
      }
      if (
        lower.contains("hand-drawn") ||
          lower.contains("hand drawn") ||
          lower.contains("illustrated") ||
          lower.contains("cartoon") ||
          lower.contains("comic") ||
          lower.contains("watercolor")
      ) {
        add(GameStyle.HAND_DRAWN)
      }
      if (
        lower.contains("realistic") ||
          lower.contains("photoreal") ||
          lower.contains("simulat") ||
          lower.contains("ray trac") ||
          lower.contains("console graphics")
      ) {
        add(GameStyle.REALISTIC)
      }
      if (
        lower.contains("low-poly") ||
          lower.contains("low poly") ||
          lower.contains("stylized") ||
          lower.contains("voxel") ||
          lower.contains("isometric") ||
          (dimension == GameDimension.THREE_D && GameStyle.REALISTIC !in this)
      ) {
        add(GameStyle.STYLIZED_3D)
      }
      if (
        lower.contains("horror") ||
          lower.contains("dark") ||
          lower.contains("gothic") ||
          lower.contains("noir") ||
          lower.contains("spooky") ||
          lower.contains("atmospheric")
      ) {
        add(GameStyle.DARK_HORROR)
      }
      if (
        lower.contains("open world") ||
          lower.contains("open-world") ||
          lower.contains("sandbox") ||
          lower.contains("exploration")
      ) {
        add(GameStyle.OPEN_WORLD)
      }
      if (
        lower.contains("story") ||
          lower.contains("narrative") ||
          lower.contains("visual novel") ||
          lower.contains("choices matter") ||
          lower.contains("quest")
      ) {
        add(GameStyle.STORY_RICH)
      }
      if (
        isOnlineOnly ||
          lower.contains("multiplayer") ||
          lower.contains("co-op") ||
          lower.contains("coop") ||
          lower.contains("pvp") ||
          lower.contains("mmo") ||
          lower.contains("battle royale")
      ) {
        add(GameStyle.MULTIPLAYER_COOP)
      }
      if (
        lower.contains("minimal") ||
          lower.contains("zen") ||
          lower.contains("abstract") ||
          lower.contains("monochrome")
      ) {
        add(GameStyle.MINIMALIST)
      }
      if (isEmpty()) {
        add(
          if (dimension == GameDimension.THREE_D) GameStyle.STYLIZED_3D
          else GameStyle.RETRO_ARCADE
        )
      }
    }.take(4).toSet()
  }

  fun inferIsOnlineOnly(text: String): Boolean {
    val lower = text.lowercase()
    if (lower.contains("offline") && !lower.contains("online only")) return false
    return lower.contains("online only") ||
      lower.contains("requires internet") ||
      lower.contains("internet connection required") ||
      lower.contains("mmorpg") ||
      lower.contains("mmo ") ||
      lower.contains("battle royale") ||
      lower.contains("moba") ||
      lower.contains("pvp online") ||
      lower.contains("live service") ||
      lower.contains("server required") ||
      lower.contains("online multiplayer")
  }

  fun isPolicyCompliantPg13(text: String): Boolean {
    val lower = text.lowercase()
    val blocked = listOf("18+", "nsfw", "hentai", "adult only", "erotic", "porn", "xxx", "gambling", "real money casino")
    return blocked.none { lower.contains(it) }
  }

  fun inferLanguages(
    text: String,
    originCountry: String = "",
    primarySource: SourcePlatform = SourcePlatform.GITHUB,
  ): Set<GameLanguage> {
    val combined = "$text $originCountry"
    val lower = combined.lowercase()
    return buildSet {
      // Explicit English or default Latin script text
      if (
        lower.contains("english") ||
          lower.contains("multilingual") ||
          lower.contains("multi-language") ||
          lower.contains("global") ||
          Regex("""[a-zA-Z]{4,}""").containsMatchIn(text)
      ) {
        add(GameLanguage.ENGLISH)
      }

      // Unicode script detection
      if (text.any { it in '\u3040'..'\u30FF' }) add(GameLanguage.JAPANESE)
      if (text.any { it in '\uAC00'..'\uD7AF' || it in '\u1100'..'\u11FF' }) add(GameLanguage.KOREAN)
      if (text.any { it in '\u4E00'..'\u9FFF' }) {
        if (lower.contains("traditional") || lower.contains("繁體") || lower.contains("taiwan") || lower.contains("hong kong")) {
          add(GameLanguage.CHINESE_TRADITIONAL)
        } else {
          add(GameLanguage.CHINESE_SIMPLIFIED)
        }
      }
      if (text.any { it in '\u0400'..'\u04FF' }) {
        if (lower.contains("ukrain") || text.any { it == 'ї' || it == 'є' || it == 'і' || it == 'ґ' }) {
          add(GameLanguage.UKRAINIAN)
        } else {
          add(GameLanguage.RUSSIAN)
        }
      }
      if (text.any { it in '\u0600'..'\u06FF' }) add(GameLanguage.ARABIC)
      if (text.any { it in '\u0900'..'\u097F' }) add(GameLanguage.HINDI)
      if (text.any { it in '\u0E00'..'\u0E7F' }) add(GameLanguage.THAI)

      // Keyword / region detection
      if (lower.contains("spanish") || lower.contains("español") || lower.contains("espanol") || lower.contains("latam")) {
        add(GameLanguage.SPANISH)
      }
      if (lower.contains("japanese") || lower.contains("nihongo") || lower.contains("japan") || lower.contains("jrpg")) {
        add(GameLanguage.JAPANESE)
      }
      if (lower.contains("korean") || lower.contains("korea") || lower.contains("hangul")) {
        add(GameLanguage.KOREAN)
      }
      if (lower.contains("chinese") || lower.contains("mandarin") || lower.contains("简体") || lower.contains("china")) {
        add(GameLanguage.CHINESE_SIMPLIFIED)
      }
      if (lower.contains("traditional chinese") || lower.contains("繁體") || lower.contains("taiwan")) {
        add(GameLanguage.CHINESE_TRADITIONAL)
      }
      if (lower.contains("french") || lower.contains("français") || lower.contains("francais") || lower.contains("france")) {
        add(GameLanguage.FRENCH)
      }
      if (lower.contains("german") || lower.contains("deutsch") || lower.contains("germany")) {
        add(GameLanguage.GERMAN)
      }
      if (lower.contains("portuguese") || lower.contains("português") || lower.contains("brazil") || lower.contains("pt-br")) {
        add(GameLanguage.PORTUGUESE)
      }
      if (lower.contains("italian") || lower.contains("italiano") || lower.contains("italy")) {
        add(GameLanguage.ITALIAN)
      }
      if (lower.contains("russian") || lower.contains("русский")) {
        add(GameLanguage.RUSSIAN)
      }
      if (lower.contains("arabic") || lower.contains("العربية")) {
        add(GameLanguage.ARABIC)
      }
      if (lower.contains("hindi") || lower.contains("india")) {
        add(GameLanguage.HINDI)
      }
      if (lower.contains("indonesian") || lower.contains("bahasa")) {
        add(GameLanguage.INDONESIAN)
      }
      if (lower.contains("vietnamese") || lower.contains("tiếng việt") || lower.contains("vietnam")) {
        add(GameLanguage.VIETNAMESE)
      }
      if (lower.contains("thai") || lower.contains("thailand")) {
        add(GameLanguage.THAI)
      }
      if (lower.contains("turkish") || lower.contains("türkçe") || lower.contains("turkey")) {
        add(GameLanguage.TURKISH)
      }
      if (lower.contains("polish") || lower.contains("polski") || lower.contains("poland")) {
        add(GameLanguage.POLISH)
      }
      if (lower.contains("dutch") || lower.contains("nederlands") || lower.contains("netherlands")) {
        add(GameLanguage.DUTCH)
      }
      if (lower.contains("ukrainian") || lower.contains("українська") || lower.contains("ukraine")) {
        add(GameLanguage.UKRAINIAN)
      }

      // Global multi-region stores typically ship multilingual localizations
      if (
        lower.contains("multilingual") ||
          lower.contains("multi-language") ||
          primarySource == SourcePlatform.EPIC_GAMES
      ) {
        addAll(
          listOf(
            GameLanguage.ENGLISH,
            GameLanguage.SPANISH,
            GameLanguage.FRENCH,
            GameLanguage.GERMAN,
            GameLanguage.PORTUGUESE,
            GameLanguage.JAPANESE,
            GameLanguage.KOREAN,
            GameLanguage.CHINESE_SIMPLIFIED,
          )
        )
      } else if (primarySource == SourcePlatform.QOOAPP) {
        addAll(listOf(GameLanguage.JAPANESE, GameLanguage.CHINESE_TRADITIONAL, GameLanguage.KOREAN))
      } else if (primarySource == SourcePlatform.TAPTAP) {
        addAll(listOf(GameLanguage.ENGLISH, GameLanguage.CHINESE_SIMPLIFIED, GameLanguage.JAPANESE))
      }

      if (isEmpty()) {
        add(GameLanguage.ENGLISH)
      }
    }
  }

  fun inferControllerSupport(text: String): ControllerSupport {
    val lower = text.lowercase()
    return when {
      lower.contains("full controller") ||
        lower.contains("bluetooth controller") ||
        lower.contains("gamepad") ||
        lower.contains("controller support") ||
        lower.contains("joystick") ||
        lower.contains("xinput") ||
        lower.contains("hid") -> ControllerSupport.FULL_BLUETOOTH
      lower.contains("controller") || lower.contains("d-pad") || lower.contains("keyboard") ->
        ControllerSupport.PARTIAL_CONTROLLER
      else -> ControllerSupport.TOUCH_ONLY
    }
  }

  fun inferDimension(text: String): GameDimension {
    val lower = text.lowercase()
    return if (
      lower.contains("3d") ||
        lower.contains("vulkan") ||
        lower.contains("unreal") ||
        lower.contains("first-person") ||
        lower.contains("third-person") ||
        lower.contains("open world")
    ) {
      GameDimension.THREE_D
    } else {
      GameDimension.TWO_D
    }
  }

  fun inferOrientation(text: String): ScreenOrientationMode {
    val lower = text.lowercase()
    val portrait = lower.contains("portrait") || lower.contains("vertical")
    val landscape = lower.contains("landscape") || lower.contains("widescreen")
    return when {
      portrait && landscape -> ScreenOrientationMode.BOTH
      portrait -> ScreenOrientationMode.PORTRAIT
      else -> ScreenOrientationMode.LANDSCAPE
    }
  }

  fun inferPixelArt(text: String): Boolean {
    val lower = text.lowercase()
    return lower.contains("pixel") ||
      lower.contains("8-bit") ||
      lower.contains("16-bit") ||
      lower.contains("retro") ||
      lower.contains("sprites")
  }

  fun inferPaymentMethod(
    text: String,
    priceCents: Int,
    defaultMethod: CreatorPaymentMethod,
  ): Pair<CreatorPaymentMethod, String> {
    val lower = text.lowercase()
    return when {
      lower.contains("patreon.com") || lower.contains("patreon") ->
        CreatorPaymentMethod.PATREON_TIER to
          if (priceCents > 0) "Patreon / ${formatPrice(priceCents)}" else "Patreon Tier"
      lower.contains("ko-fi.com") || lower.contains("ko-fi") || lower.contains("paypal") ->
        CreatorPaymentMethod.KOFI_PAYPAL to
          if (priceCents > 0) "Ko-fi / ${formatPrice(priceCents)}" else "Ko-fi / PayPal"
      lower.contains("github.com/sponsors") || lower.contains("sponsors") ->
        CreatorPaymentMethod.GITHUB_SPONSORS to "GitHub Sponsors"
      else ->
        defaultMethod to
          if (priceCents > 0) "${defaultMethod.label} (${formatPrice(priceCents)})"
          else defaultMethod.label
    }
  }

  fun inferContentRating(text: String): ContentRating {
    val lower = text.lowercase()
    return if (
      lower.contains("teen") ||
        lower.contains("pg-13") ||
        lower.contains("12+") ||
        lower.contains("violence") ||
        lower.contains("shooter") ||
        lower.contains("combat")
    ) {
      ContentRating.TEEN_PG13
    } else {
      ContentRating.EVERYONE
    }
  }

  fun parsePriceCents(raw: String?): Int {
    if (raw.isNullOrBlank()) return 0
    val lower = raw.lowercase()
    if (lower.contains("free") || lower.contains("open source")) return 0
    val match = Regex("""\$(\d+(?:\.\d{1,2})?)""").find(raw) ?: return 0
    val dollars = match.groupValues[1].toDoubleOrNull() ?: return 0
    return (dollars * 100).toInt().coerceAtLeast(0)
  }

  fun isConfirmedAndroidRelease(
    text: String,
    explicitAndroidPlatform: Boolean = false,
  ): Boolean {
    val lower = text.lowercase()
    val explicitlyNonAndroidOnly =
      listOf(
          "ios only",
          "iphone only",
          "ipad only",
          "windows only",
          "pc only",
          "mac only",
          "macos only",
          "linux only",
          "desktop only",
          "no android",
          "not on android",
          "not available on android",
        )
        .any { lower.contains(it) }
    if (explicitlyNonAndroidOnly) return false

    if (explicitAndroidPlatform) return true

    return lower.contains("android") ||
      lower.contains(".apk") ||
      lower.contains("apk") ||
      lower.contains("play.google.com") ||
      lower.contains("store.epicgames.com/en-us/mobile") ||
      lower.contains("epicgames.com/mobile") ||
      lower.contains("taptap.io") ||
      lower.contains("minireview.io") ||
      lower.contains("uptodown.com") ||
      lower.contains("qoo-app.com") ||
      lower.contains("apkpure.com") ||
      lower.contains("aptoide.com") ||
      lower.contains("appbrain.com") ||
      lower.contains("apkcombo.com") ||
      lower.contains("apkmirror.com") ||
      lower.contains("indiedb.com/platforms/android") ||
      lower.contains("pocketgamer.com") ||
      lower.contains("droidgamers.com") ||
      lower.contains("f-droid") ||
      lower.contains("fdroid") ||
      lower.contains("izzyondroid")
  }

  fun extractSupportedPlatforms(
    text: String,
    includeAndroidDefault: Boolean = true,
  ): List<String> {
    val lower = text.lowercase()
    return buildList {
      if (includeAndroidDefault || lower.contains("android") || lower.contains("apk")) {
        add("Android")
      }
      if (lower.contains("windows") || lower.contains("pc") || lower.contains("steam")) add("PC")
      if (lower.contains("linux")) add("Linux")
      if (lower.contains("macos") || lower.contains("mac os")) add("macOS")
      if (lower.contains("ios") || lower.contains("iphone") || lower.contains("ipad")) add("iOS")
      if (lower.contains("web") || lower.contains("html5") || lower.contains("browser")) add("Web")
    }.distinct()
  }

  fun estimateRamAndStorage(
    text: String,
    dimension: GameDimension,
    baseStorageMb: Int,
  ): Triple<Int, Int, Int> {
    val lower = text.lowercase()
    val isHeavy3d =
      dimension == GameDimension.THREE_D ||
        lower.contains("unreal") ||
        lower.contains("vulkan") ||
        lower.contains("open world") ||
        lower.contains("console") ||
        lower.contains("high graphics") ||
        lower.contains("ray")
    val isMidUnity =
      lower.contains("unity") ||
        lower.contains("godot") ||
        lower.contains("3d") ||
        lower.contains("multiplayer")

    val minRam =
      when {
        isHeavy3d -> 4
        isMidUnity -> 3
        lower.contains("pixel") || lower.contains("retro") || lower.contains("8-bit") -> 1
        else -> 2
      }
    val recRam =
      when {
        isHeavy3d -> 8
        isMidUnity -> 4
        else -> (minRam + 2).coerceAtMost(4)
      }
    val estStorage =
      when {
        baseStorageMb >= 500 -> (baseStorageMb * 1.15).toInt()
        isHeavy3d -> maxOf(baseStorageMb, 920)
        isMidUnity -> maxOf(baseStorageMb, 280)
        else -> (baseStorageMb * 1.15).toInt().coerceAtLeast(baseStorageMb + 8)
      }
    return Triple(minRam, recRam, estStorage)
  }

  private fun formatPrice(priceCents: Int): String {
    val dollars = priceCents / 100
    val cents = priceCents % 100
    return String.format(java.util.Locale.US, "$%d.%02d", dollars, cents)
  }
}

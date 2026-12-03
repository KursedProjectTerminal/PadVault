package com.example.network

import com.example.model.ContentRating
import com.example.model.ControllerSupport
import com.example.model.CreatorPaymentMethod
import com.example.model.GameDimension
import com.example.model.GameGenre
import com.example.model.ScreenOrientationMode
import org.jsoup.Jsoup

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
      "favicon",
      "pixel.gif",
      "1x1",
      ".svg",
      "avatar",
      "emoji",
      "ic_repo_app_default",
    )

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
    val mdRegex = Regex("""!\[[^\]]*]\(([^)\s]+)(?:\s+"[^"]*")?\)""")
    mdRegex.findAll(markdownOrHtml).forEach { match ->
      found.add(resolveUrl(match.groupValues[1], rawBaseUrl))
    }

    // HTML <img src="...">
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

  fun inferGenre(text: String): GameGenre {
    val lower = text.lowercase()
    return when {
      lower.contains("metroidvania") -> GameGenre.METROIDVANIA
      lower.contains("rogue") -> GameGenre.ROGUELIKE
      lower.contains("rac") || lower.contains("drift") || lower.contains("kart") || lower.contains("rally") ->
        GameGenre.RACING
      lower.contains("rpg") || lower.contains("role-playing") || lower.contains("jrpg") ->
        GameGenre.RPG
      lower.contains("platform") || lower.contains("jump") -> GameGenre.PLATFORMER
      lower.contains("puzzle") || lower.contains("chess") || lower.contains("sudoku") || lower.contains("logic") ->
        GameGenre.PUZZLE
      lower.contains("strategy") || lower.contains("rts") || lower.contains("tower defense") || lower.contains("tactic") ->
        GameGenre.STRATEGY
      else -> GameGenre.ACTION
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

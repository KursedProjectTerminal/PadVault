package com.example.network

import com.example.model.ControllerSupport
import com.example.model.CreatorPaymentMethod
import com.example.model.GameReview
import com.example.model.GameSpecs
import com.example.model.LocalGame
import com.example.model.ReviewSource
import com.example.model.SourcePlatform
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@JsonClass(generateAdapter = true)
data class GitHubSearchResponse(
  @Json(name = "items") val items: List<GitHubRepoDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubRepoDto(
  @Json(name = "id") val id: Long,
  @Json(name = "name") val name: String,
  @Json(name = "full_name") val fullName: String,
  @Json(name = "description") val description: String? = null,
  @Json(name = "html_url") val htmlUrl: String,
  @Json(name = "homepage") val homepage: String? = null,
  @Json(name = "default_branch") val defaultBranch: String = "main",
  @Json(name = "stargazers_count") val stargazersCount: Int = 0,
  @Json(name = "size") val sizeKb: Int = 0,
  @Json(name = "topics") val topics: List<String> = emptyList(),
  @Json(name = "updated_at") val updatedAt: String = "",
  @Json(name = "owner") val owner: GitHubOwnerDto,
)

@JsonClass(generateAdapter = true)
data class GitHubOwnerDto(
  @Json(name = "login") val login: String,
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
  @Json(name = "tag_name") val tagName: String = "",
  @Json(name = "assets") val assets: List<GitHubAssetDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubAssetDto(
  @Json(name = "name") val name: String,
  @Json(name = "size") val sizeBytes: Long = 0L,
  @Json(name = "browser_download_url") val downloadUrl: String,
)

@JsonClass(generateAdapter = true)
data class GitHubIssueDto(
  @Json(name = "id") val id: Long,
  @Json(name = "title") val title: String,
  @Json(name = "body") val body: String? = null,
  @Json(name = "user") val user: GitHubOwnerDto? = null,
)

interface GitHubApi {
  @GET("search/repositories")
  suspend fun searchRepositories(
    @Query("q") query: String,
    @Query("sort") sort: String = "stars",
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): GitHubSearchResponse

  @GET("repos/{owner}/{repo}/releases")
  suspend fun getReleases(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 1,
  ): List<GitHubReleaseDto>

  @GET("repos/{owner}/{repo}/issues")
  suspend fun getIssues(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 2,
    @Query("state") state: String = "all",
  ): List<GitHubIssueDto>

  @GET("repos/{owner}/{repo}/readme")
  suspend fun getReadmeRaw(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Header("Accept") accept: String = "application/vnd.github.raw",
  ): okhttp3.ResponseBody
}

object MultiSourceDiscoveryClient {

  private const val BROWSER_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

  private val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  private val gitHubClient: OkHttpClient by lazy {
    okHttpClient
      .newBuilder()
      .addInterceptor { chain ->
        val req =
          chain
            .request()
            .newBuilder()
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "SweetBytes-Android/4.0")
            .build()
        chain.proceed(req)
      }
      .build()
  }

  private val moshi: Moshi by lazy {
    Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  }

  private val gitHubApi: GitHubApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.github.com/")
      .client(gitHubClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(GitHubApi::class.java)
  }

  suspend fun discoverAcrossAllSources(
    searchQuery: String = "",
    includeCloudGames: Boolean = false,
    page: Int = 1,
    onSourceBatch: suspend (sourceName: String, games: List<LocalGame>) -> Unit,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      runCatching {
        val totalFound = AtomicInteger(0)
        suspend fun emit(sourceName: String, list: List<LocalGame>) {
          if (list.isNotEmpty()) {
            totalFound.addAndGet(list.size)
            onSourceBatch(sourceName, list)
          }
        }

        coroutineScope {
          val jobs =
            mutableListOf(
              async {
                runCatching {
                  fetchItchIoGames(searchQuery, page) { batch -> emit("Itch.io", batch) }
                }
              },
              async {
                runCatching {
                  fetchGooglePlayGames(searchQuery, page) { batch -> emit("Google Play", batch) }
                }
              },
              async {
                runCatching {
                  fetchFDroidGames(searchQuery, page) { batch -> emit("F-Droid", batch) }
                }
              },
              async {
                val list = runCatching { fetchIzzyOnDroidGames(searchQuery) }.getOrDefault(emptyList())
                emit("IzzyOnDroid", list)
              },
              async {
                val list = runCatching { fetchGitHubGames(searchQuery, page) }.getOrDefault(emptyList())
                emit("GitHub", list)
              },
              async {
                val list = runCatching { fetchGitLabGames(searchQuery, page) }.getOrDefault(emptyList())
                emit("GitLab", list)
              },
              async {
                val list = runCatching { fetchCodebergGames(searchQuery, page) }.getOrDefault(emptyList())
                emit("Codeberg", list)
              },
              async {
                val list = runCatching { fetchGameJoltGames(searchQuery, page) }.getOrDefault(emptyList())
                emit("Game Jolt", list)
              },
              async {
                val list = runCatching { fetchArchiveOrgGames(searchQuery, page) }.getOrDefault(emptyList())
                emit("Archive.org", list)
              },
              async {
                val list = runCatching { fetchGamerPowerGames() }.getOrDefault(emptyList())
                emit("GamerPower", list)
              },
              async {
                val list = runCatching { fetchRedditCreatorGames(searchQuery) }.getOrDefault(emptyList())
                emit("Patreon/Reddit", list)
              },
            )

          if (includeCloudGames) {
            jobs.add(
              async {
                val list = runCatching { fetchGeForceNowCloudGames(searchQuery, page) }.getOrDefault(emptyList())
                emit("GeForce NOW", list)
              }
            )
            jobs.add(
              async {
                val list = runCatching { fetchFreeToGameCatalog(isBrowserCloud = true, page = page) }.getOrDefault(emptyList())
                emit("Browser Cloud", list)
              }
            )
          }

          jobs.awaitAll()
        }
        totalFound.get()
      }
    }

  private fun fetchUrlText(url: String, customUa: String = BROWSER_UA): String? {
    val req =
      Request.Builder()
        .url(url)
        .header("User-Agent", customUa)
        .header("Accept-Language", "en-US,en;q=0.9")
        .build()
    return okHttpClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) null else resp.body?.string()
    }
  }

  private suspend fun fetchItchIoGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val feeds =
      if (page <= 1) {
        listOf(
          "https://itch.io/games/platform-android.xml",
          "https://itch.io/games/tag-gamepad/platform-android.xml",
          "https://itch.io/games/top-rated/platform-android.xml",
          "https://itch.io/games/top-sellers/platform-android.xml",
          "https://itch.io/games/newest/platform-android.xml",
          "https://itch.io/games/free/platform-android.xml",
          "https://itch.io/games/on-sale/platform-android.xml",
          "https://itch.io/games/genre-rpg/platform-android.xml",
          "https://itch.io/games/genre-action/platform-android.xml",
          "https://itch.io/games/genre-platformer/platform-android.xml",
          "https://itch.io/games/genre-puzzle/platform-android.xml",
          "https://itch.io/games/genre-strategy/platform-android.xml",
          "https://itch.io/games/tag-pixel-art/platform-android.xml",
          "https://itch.io/games/tag-3d/platform-android.xml",
        )
      } else {
        listOf(
          "https://itch.io/games/tag-roguelike/platform-android.xml",
          "https://itch.io/games/tag-metroidvania/platform-android.xml",
          "https://itch.io/games/genre-racing/platform-android.xml",
          "https://itch.io/games/genre-adventure/platform-android.xml",
          "https://itch.io/games/tag-2d/platform-android.xml",
          "https://itch.io/games/tag-retro/platform-android.xml",
          "https://itch.io/games/tag-singleplayer/platform-android.xml",
          "https://itch.io/games/tag-controller/platform-android.xml",
        )
      }

    val stubs =
      feeds
        .map { url -> async { runCatching { fetchUrlText(url) }.getOrNull() } }
        .awaitAll()
        .filterNotNull()
        .flatMap { CatalogFeedParsers.parseItchRssXml(it) }
        .distinctBy { it.link }
        .let { all ->
          if (searchQuery.isNotBlank()) {
            all.filter {
              it.title.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true) ||
                it.creatorName.contains(searchQuery, ignoreCase = true)
            }
          } else {
            all
          }
        }

    if (stubs.isEmpty()) return@coroutineScope

    // Wave 1: emit all RSS-parsed Itch.io Android games immediately
    val initialGames = stubs.map { stub -> stubToBasicItchGame(stub) }.filter { it.hasAndroidVersion }
    if (initialGames.isNotEmpty()) {
      onBatch(initialGames)
    }

    // Wave 2: enrich top 16 with full creator page screenshots, Patreon/Ko-fi/Play links & comments
    val sem = Semaphore(8)
    val enriched =
      stubs.take(16)
        .map { stub ->
          async {
            sem.withPermit {
              val html = runCatching { fetchUrlText(stub.link) }.getOrNull()
              if (html != null) CatalogFeedParsers.parseItchGamePage(html, stub) else null
            }
          }
        }
        .awaitAll()
        .filterNotNull()
        .filter { it.hasAndroidVersion }
    if (enriched.isNotEmpty()) {
      onBatch(enriched)
    }
  }

  private fun stubToBasicItchGame(stub: ItchFeedStub): LocalGame {
    val imgs = DiscoveryInference.filterCreatorImageUrls(listOfNotNull(stub.rssImageUrl))
    val fullText = "${stub.title} ${stub.description}"
    val priceCents = DiscoveryInference.parsePriceCents(stub.priceText)
    val controller = DiscoveryInference.inferControllerSupport(fullText)
    val dim = DiscoveryInference.inferDimension(fullText)
    val (minRam, recRam, estStorage) = DiscoveryInference.estimateRamAndStorage(fullText, dim, 160)
    val hasAndroid = DiscoveryInference.isConfirmedAndroidRelease(fullText, explicitAndroidPlatform = true)
    val platforms = DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true)
    return LocalGame(
      id = "itch_${stub.link.hashCode()}",
      title = stub.title,
      developer = stub.creatorName,
      isIndie = true,
      controllerSupport = controller,
      isOfflinePlayable = !fullText.lowercase().contains("online only"),
      networkNote = "Itch.io Creator Release • ${platforms.joinToString(" + ")}",
      priceCents = priceCents,
      genre = DiscoveryInference.inferGenre(fullText),
      dimension = dim,
      screenOrientation = DiscoveryInference.inferOrientation(fullText),
      contentRating = DiscoveryInference.inferContentRating(fullText),
      isPixelArt = DiscoveryInference.inferPixelArt(fullText),
      rating = 4.5f,
      reviewCount = 1,
      releaseYear = 2026,
      shortTagline = stub.description.take(120).ifBlank { "Indie Android release on Itch.io." },
      description = stub.description.ifBlank { "Published directly by ${stub.creatorName} on Itch.io." },
      specs =
        GameSpecs(
          minRamGb = minRam,
          recRamGb = recRam,
          storageMb = 160,
          estimatedTotalStorageMb = estStorage,
          minAndroidSdk = 26,
          minAndroidLabel = "Android 8.0+",
          minSocTier = "ARM64 Device",
          graphicsApi = "OpenGL ES 3.0",
          targetFps = "60 FPS",
          testedControllers =
            if (controller == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth Gamepad", "USB-C Pad")
            else listOf("Touch / Basic Pad"),
          controllerFeatures = listOf("Itch.io Android Release"),
        ),
      creatorImageUrls = imgs,
      hasAndroidVersion = hasAndroid,
      supportedPlatforms = platforms,
      primarySource = SourcePlatform.ITCH_IO,
      paymentMethod =
        if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
        else CreatorPaymentMethod.ITCH_PAY_WHAT_YOU_WANT,
      paymentSummary = stub.priceText ?: "Itch.io Direct",
      originCountry = "Global (Indie)",
      regionCode = "GLOBAL",
      isRegionLocked = false,
      regionNote = "Global • Creator Direct",
      creatorUrl = stub.link,
    )
  }

  private suspend fun fetchGooglePlayGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val urls =
      if (searchQuery.isNotBlank()) {
        val enc = URLEncoder.encode(searchQuery, "UTF-8")
        val encGame = URLEncoder.encode("$searchQuery game", "UTF-8")
        listOf(
          "https://play.google.com/store/search?q=$enc&c=apps&hl=en&gl=US",
          "https://play.google.com/store/search?q=$encGame&c=apps&hl=en&gl=US",
        )
      } else if (page <= 1) {
        listOf(
          "https://play.google.com/store/apps/category/GAME_ACTION?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_ADVENTURE?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_ROLE_PLAYING?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_ARCADE?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_RACING?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_STRATEGY?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_PUZZLE?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_SIMULATION?hl=en&gl=US",
          "https://play.google.com/store/search?q=controller+support+indie+game&c=apps&hl=en&gl=US",
          "https://play.google.com/store/search?q=offline+action+rpg+game&c=apps&hl=en&gl=US",
          "https://play.google.com/store/search?q=metroidvania+roguelike+pixel+game&c=apps&hl=en&gl=US",
          "https://play.google.com/store/search?q=gamepad+platformer+retro+game&c=apps&hl=en&gl=US",
        )
      } else {
        listOf(
          "https://play.google.com/store/apps/category/GAME_CASUAL?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_CARD?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_SPORTS?hl=en&gl=US",
          "https://play.google.com/store/apps/category/GAME_BOARD?hl=en&gl=US",
          "https://play.google.com/store/search?q=paid+indie+offline+game&c=apps&hl=en&gl=US",
          "https://play.google.com/store/search?q=3d+open+world+racing+game&c=apps&hl=en&gl=US",
        )
      }

    val pageHtmls =
      urls
        .map { url -> async { runCatching { fetchUrlText(url) }.getOrNull() } }
        .awaitAll()
        .filterNotNull()

    if (pageHtmls.isEmpty()) return@coroutineScope

    // Wave 1: immediate cards parsed directly from Play Store search & category HTML
    val quickStubs =
      pageHtmls.flatMap { CatalogFeedParsers.parsePlayStoreListingStubs(it) }.distinctBy { it.id }
    if (quickStubs.isNotEmpty()) {
      onBatch(quickStubs)
    }

    // Wave 2: fetch full Play Store details (screenshots, price, IAP/ads, rating, reviews) for up to 54 packages
    val allPkgIds =
      pageHtmls
        .flatMap { CatalogFeedParsers.parsePlayStoreSearchPackageIds(it, limit = 40) }
        .distinct()
        .take(54)

    val sem = Semaphore(12)
    val detailed =
      allPkgIds
        .map { pkg ->
          async {
            sem.withPermit {
              val detailHtml =
                runCatching {
                  fetchUrlText("https://play.google.com/store/apps/details?id=$pkg&hl=en&gl=US")
                }.getOrNull() ?: return@withPermit null
              CatalogFeedParsers.parsePlayStoreDetailsHtml(pkg, detailHtml)
            }
          }
        }
        .awaitAll()
        .filterNotNull()

    if (detailed.isNotEmpty()) {
      onBatch(detailed)
    }
  }

  private suspend fun fetchFDroidGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val categoryUrls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode(searchQuery, "UTF-8")
        listOf("https://search.f-droid.org/?q=$q&lang=en")
      } else {
        val start = ((page - 1) * 5) + 1
        (start until start + 5).map { idx ->
          if (idx == 1) "https://f-droid.org/en/categories/games/"
          else "https://f-droid.org/en/categories/games/$idx/"
        }
      }

    val listingHtmls =
      categoryUrls
        .map { url -> async { runCatching { fetchUrlText(url) }.getOrNull() } }
        .awaitAll()
        .filterNotNull()

    if (listingHtmls.isEmpty()) return@coroutineScope

    // Wave 1: fast category listing cards (~100–150 F-Droid games in 5 requests)
    val listingGames =
      listingHtmls
        .flatMap { CatalogFeedParsers.parseFDroidCategoryListingHtml(it) }
        .distinctBy { it.id }
    if (listingGames.isNotEmpty()) {
      onBatch(listingGames)
    }

    // Wave 2: enrich top 16 package pages with full screenshots, APK links & exact MiB sizes
    val pkgs =
      listingHtmls
        .flatMap { CatalogFeedParsers.parseFDroidSearchPackageIds(it, limit = 25) }
        .distinct()
        .take(16)
    val sem = Semaphore(8)
    val enriched =
      pkgs
        .map { pkg ->
          async {
            sem.withPermit {
              val pageHtml =
                runCatching { fetchUrlText("https://f-droid.org/en/packages/$pkg/") }.getOrNull()
                  ?: return@withPermit null
              CatalogFeedParsers.parseFDroidPackagePage(pkg, pageHtml)
            }
          }
        }
        .awaitAll()
        .filterNotNull()
    if (enriched.isNotEmpty()) {
      onBatch(enriched)
    }
  }

  private fun fetchIzzyOnDroidGames(searchQuery: String): List<LocalGame> {
    val html =
      fetchUrlText("https://apt.izzysoft.de/fdroid/index/apk?cat=Games") ?: return emptyList()
    val parsed = CatalogFeedParsers.parseIzzyOnDroidHtml(html, limit = 45)
    return if (searchQuery.isNotBlank()) {
      parsed.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
          it.description.contains(searchQuery, ignoreCase = true)
      }
    } else {
      parsed
    }
  }

  private suspend fun fetchGitHubGames(searchQuery: String, page: Int): List<LocalGame> =
    coroutineScope {
      val queries =
        if (searchQuery.isNotBlank()) {
          listOf("$searchQuery android game in:name,description,topics")
        } else {
          listOf(
            "android game controller OR gamepad OR libgdx in:name,description,topics",
            "android game godot OR sdl2 OR apk in:name,description,topics",
            "android roguelike OR rpg OR platformer game in:name,description,topics",
          )
        }

      val repos =
        queries
          .map { q ->
            async {
              runCatching {
                gitHubApi.searchRepositories(query = q, sort = "stars", perPage = 30, page = page).items
              }.getOrDefault(emptyList())
            }
          }
          .awaitAll()
          .flatten()
          .distinctBy { it.id }

      val sem = Semaphore(12)
      repos
        .mapIndexed { index, repo ->
          async {
            sem.withPermit {
              // Fetch raw README directly from CDN (no REST API rate limit)
              val readmeRaw =
                runCatching {
                  fetchUrlText(
                    "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}/README.md"
                  )
                }.getOrNull().orEmpty()

              // Only query REST releases/issues for top 6 to stay well under GitHub's 60 req/hr unauth quota
              val release =
                if (index < 6) {
                  runCatching { gitHubApi.getReleases(repo.owner.login, repo.name).firstOrNull() }
                    .getOrNull()
                } else null
              val issues =
                if (index < 6) {
                  runCatching { gitHubApi.getIssues(repo.owner.login, repo.name) }
                    .getOrDefault(emptyList())
                } else emptyList()

              val rawBase = "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}"
              val readmeImages = DiscoveryInference.extractReadmeImageUrls(readmeRaw, rawBase)

              val combinedText =
                "${repo.name} ${repo.description.orEmpty()} ${repo.homepage.orEmpty()} ${repo.topics.joinToString(" ")} ${readmeRaw.take(3000)}"
              val apkAsset =
                release?.assets?.firstOrNull {
                  it.name.endsWith(".apk", ignoreCase = true)
                }
              if (
                apkAsset == null &&
                  !DiscoveryInference.isConfirmedAndroidRelease(
                    combinedText,
                    explicitAndroidPlatform = false,
                  )
              ) {
                return@async null
              }

              val baseStorageMb =
                if (apkAsset != null && apkAsset.sizeBytes > 0L) {
                  (apkAsset.sizeBytes / (1024L * 1024L)).toInt().coerceAtLeast(16)
                } else {
                  (repo.sizeKb / 1024).coerceIn(24, 380)
                }
              val dim = DiscoveryInference.inferDimension(combinedText)
              val (minRam, recRam, estStorage) =
                DiscoveryInference.estimateRamAndStorage(combinedText, dim, baseStorageMb)
              val platforms =
                DiscoveryInference.extractSupportedPlatforms(combinedText, includeAndroidDefault = true)

              val (paymentMethod, paymentSummary) =
                DiscoveryInference.inferPaymentMethod(
                  text = combinedText,
                  priceCents = 0,
                  defaultMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
                )
              val playUrl =
                Regex("""https://play\.google\.com/store/apps/details\?id=[a-zA-Z0-9_.]+""")
                  .find(combinedText)
                  ?.value
              val primarySource =
                when {
                  combinedText.contains("patreon.com", ignoreCase = true) -> SourcePlatform.PATREON
                  combinedText.contains("ko-fi.com", ignoreCase = true) -> SourcePlatform.KO_FI
                  else -> SourcePlatform.GITHUB
                }

              val reviews =
                issues.mapIndexed { idx, issue ->
                  GameReview(
                    id = "gh_issue_${repo.id}_${issue.id}",
                    gameId = "gh_${repo.id}",
                    author = issue.user?.login ?: "GitHub Contributor",
                    source = ReviewSource.CREATOR_HUB,
                    sourceDetail = "GitHub Issue #${idx + 1}",
                    rating = if (repo.stargazersCount > 500) 5 else 4,
                    comment =
                      issue.title + (issue.body?.take(140)?.let { " — $it" } ?: ""),
                  )
                }

              val controller = DiscoveryInference.inferControllerSupport(combinedText)
              LocalGame(
                id = "gh_${repo.id}",
                title =
                  repo.name.replace('-', ' ').replace('_', ' ').split(' ').joinToString(" ") { w ->
                    w.replaceFirstChar { it.uppercase() }
                  },
                developer = "${repo.owner.login} (GitHub)",
                isIndie = true,
                controllerSupport = controller,
                isOfflinePlayable = !combinedText.lowercase().contains("multiplayer-only"),
                isCloudGame = false,
                hasAndroidVersion = true,
                supportedPlatforms = platforms,
                networkNote = "GitHub Open Source • ${platforms.joinToString(" + ")}",
                priceCents = 0,
                genre = DiscoveryInference.inferGenre(combinedText),
                dimension = dim,
                screenOrientation = DiscoveryInference.inferOrientation(combinedText),
                contentRating = DiscoveryInference.inferContentRating(combinedText),
                isPixelArt = DiscoveryInference.inferPixelArt(combinedText),
                hasGacha = combinedText.lowercase().contains("gacha"),
                rating = (4.1f + (repo.stargazersCount.coerceAtMost(5000) / 5000f) * 0.8f),
                reviewCount = repo.stargazersCount.coerceAtLeast(1),
                releaseYear = repo.updatedAt.take(4).toIntOrNull() ?: 2026,
                shortTagline =
                  repo.description?.take(120) ?: "Open-source Android game hosted on GitHub.",
                description =
                  buildString {
                    append(repo.description ?: "Open-source Android game discovered on GitHub.")
                    if (!release?.tagName.isNullOrBlank()) {
                      append("\n\nLatest Release: ${release?.tagName}")
                    }
                    append("\nRepository: ${repo.fullName} (${repo.stargazersCount} stars)")
                  },
                specs =
                  GameSpecs(
                    minRamGb = minRam,
                    recRamGb = recRam,
                    storageMb = baseStorageMb,
                    estimatedTotalStorageMb = estStorage,
                    minAndroidSdk = 26,
                    minAndroidLabel = "Android 8.0+",
                    minSocTier = "ARM64 / Multi-ABI",
                    graphicsApi = "OpenGL ES 3.0+",
                    targetFps = "60 FPS",
                    testedControllers =
                      if (controller == ControllerSupport.FULL_BLUETOOTH) {
                        listOf("HID Bluetooth Pad", "USB-C Gamepad")
                      } else {
                        listOf("Touch / Basic D-Pad")
                      },
                    controllerFeatures =
                      if (controller == ControllerSupport.FULL_BLUETOOTH) {
                        listOf("HID Gamepad", "Open Source Input")
                      } else {
                        listOf("Open Source Build")
                      },
                  ),
                creatorImageUrls = readmeImages,
                primarySource = primarySource,
                additionalSources =
                  buildSet {
                    add(SourcePlatform.GITHUB)
                    if (playUrl != null) add(SourcePlatform.GOOGLE_PLAY)
                  },
                alsoOnGooglePlay = playUrl != null,
                paymentMethod = paymentMethod,
                paymentSummary = paymentSummary,
                originCountry = "Global (Open Source)",
                regionCode = "GLOBAL",
                isRegionLocked = false,
                regionNote = "Global • Open Source Release",
                creatorUrl = repo.homepage?.takeIf { it.startsWith("http") } ?: repo.htmlUrl,
                playStoreUrl = playUrl,
                downloadAssetUrl = apkAsset?.downloadUrl,
                downloadFileName = apkAsset?.name ?: "${repo.name}.sweetbytes.json",
                aggregatedReviews = reviews,
              )
            }
          }
        }
        .awaitAll()
        .filterNotNull()
    }

  private suspend fun fetchGitLabGames(searchQuery: String, page: Int): List<LocalGame> =
    coroutineScope {
      val terms =
        if (searchQuery.isNotBlank()) listOf(searchQuery)
        else listOf("android game", "godot game")
      terms
        .map { term ->
          async {
            val q = URLEncoder.encode(term, "UTF-8")
            val json =
              runCatching {
                fetchUrlText(
                  "https://gitlab.com/api/v4/projects?search=$q&visibility=public&order_by=star_count&per_page=25&page=$page"
                )
              }.getOrNull() ?: return@async emptyList()
            CatalogFeedParsers.parseGitLabProjectsJson(json, limit = 25)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    }

  private suspend fun fetchCodebergGames(searchQuery: String, page: Int): List<LocalGame> =
    coroutineScope {
      val terms =
        if (searchQuery.isNotBlank()) listOf(searchQuery)
        else listOf("android game", "godot game")
      terms
        .map { term ->
          async {
            val q = URLEncoder.encode(term, "UTF-8")
            val json =
              runCatching {
                fetchUrlText(
                  "https://codeberg.org/api/v1/repos/search?q=$q&is_private=false&limit=25&page=$page"
                )
              }.getOrNull() ?: return@async emptyList()
            CatalogFeedParsers.parseCodebergSearchJson(json, limit = 25)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    }

  private suspend fun fetchGameJoltGames(searchQuery: String, page: Int): List<LocalGame> =
    coroutineScope {
      val urls =
        if (searchQuery.isNotBlank()) {
          val q = URLEncoder.encode("$searchQuery android", "UTF-8")
          listOf("https://gamejolt.com/site-api/web/search/games?q=$q&page=$page") to false
        } else {
          listOf(
            "https://gamejolt.com/site-api/web/discover/games?section=featured&os=android&page=$page",
            "https://gamejolt.com/site-api/web/discover/games?section=best&os=android&page=$page",
            "https://gamejolt.com/site-api/web/discover/games?section=hot&os=android&page=$page",
          ) to true
        }
      urls.first
        .map { url ->
          async {
            val json = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            CatalogFeedParsers.parseGameJoltDiscoverJson(
              json = json,
              limit = 25,
              explicitAndroidFeed = urls.second,
            )
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    }

  private fun fetchArchiveOrgGames(searchQuery: String, page: Int): List<LocalGame> {
    val qRaw =
      if (searchQuery.isNotBlank()) "mediatype:software AND android AND game AND ($searchQuery)"
      else "mediatype:software AND android AND game"
    val q = URLEncoder.encode(qRaw, "UTF-8")
    val url =
      "https://archive.org/advancedsearch.php?q=$q&fl[]=identifier,title,creator,description,downloads&rows=40&page=$page&output=json"
    val json = fetchUrlText(url) ?: return emptyList()
    return CatalogFeedParsers.parseArchiveOrgJson(json, limit = 40)
  }

  private fun fetchGamerPowerGames(): List<LocalGame> {
    val androidJson =
      runCatching {
        fetchUrlText("https://www.gamerpower.com/api/giveaways?platform=android&type=game")
      }.getOrNull()
    if (androidJson.isNullOrBlank() || !androidJson.trim().startsWith("[")) return emptyList()
    return CatalogFeedParsers.parseGamerPowerJson(androidJson, limit = 30).distinctBy { it.id }
  }

  private suspend fun fetchRedditCreatorGames(searchQuery: String): List<LocalGame> =
    coroutineScope {
      val q =
        URLEncoder.encode(
          if (searchQuery.isBlank()) "patreon OR ko-fi OR itch.io OR controller OR google play"
          else "$searchQuery (patreon OR itch.io OR android OR play.google)",
          "UTF-8",
        )
      val redditUa = "android:com.aistudio.sweetbytes:v4.0 (by /u/sweetbytes_reader)"
      val endpoints =
        listOf(
          "https://www.reddit.com/r/AndroidGaming/search.json?q=$q&restrict_sr=1&sort=top&t=year&limit=25",
          "https://www.reddit.com/r/indiegames/search.json?q=$q&restrict_sr=1&sort=top&t=year&limit=20",
        )
      val stubs =
        endpoints
          .map { url -> async { runCatching { fetchUrlText(url, customUa = redditUa) }.getOrNull() } }
          .awaitAll()
          .filterNotNull()
          .flatMap { CatalogFeedParsers.parseRedditJson(it) }
          .filter { stub ->
            val url = stub.externalUrl.lowercase()
            url.contains("patreon.com") ||
              url.contains("ko-fi.com") ||
              url.contains("itch.io") ||
              url.contains("play.google.com") ||
              url.contains("f-droid.org") ||
              url.contains("apt.izzysoft.de") ||
              url.contains("github.com") ||
              url.contains("gamejolt.com")
          }
          .distinctBy { it.id }
          .take(24)

      val sem = Semaphore(8)
      stubs
        .map { stub ->
          async {
            sem.withPermit {
              val urlLower = stub.externalUrl.lowercase()
              val fullText = "${stub.title} ${stub.selfText} ${stub.externalUrl}"
              val explicitAndroidUrl =
                urlLower.contains("play.google.com") ||
                  urlLower.contains("f-droid.org") ||
                  urlLower.contains("apt.izzysoft.de")
              if (
                !DiscoveryInference.isConfirmedAndroidRelease(
                  text = fullText,
                  explicitAndroidPlatform = explicitAndroidUrl,
                )
              ) {
                return@withPermit null
              }

              val targetHtml = runCatching { fetchUrlText(stub.externalUrl) }.getOrNull()
              val ogImage =
                targetHtml?.let {
                  Jsoup.parse(it).selectFirst("meta[property=og:image]")?.attr("content")?.trim()
                }
              val images =
                DiscoveryInference.filterCreatorImageUrls(listOfNotNull(ogImage, stub.thumbnailUrl))
              val src =
                when {
                  urlLower.contains("patreon.com") -> SourcePlatform.PATREON
                  urlLower.contains("ko-fi.com") -> SourcePlatform.KO_FI
                  urlLower.contains("itch.io") -> SourcePlatform.ITCH_IO
                  urlLower.contains("play.google.com") -> SourcePlatform.GOOGLE_PLAY
                  urlLower.contains("f-droid.org") -> SourcePlatform.FDROID
                  urlLower.contains("apt.izzysoft.de") -> SourcePlatform.IZZY_ON_DROID
                  urlLower.contains("github.com") -> SourcePlatform.GITHUB
                  urlLower.contains("gamejolt.com") -> SourcePlatform.GAMEJOLT
                  else -> SourcePlatform.REDDIT_CREATOR
                }
              val (payMethod, paySummary) =
                DiscoveryInference.inferPaymentMethod(
                  text = fullText,
                  priceCents = 0,
                  defaultMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
                )
              val dim = DiscoveryInference.inferDimension(fullText)
              val (minRam, recRam, estStorage) =
                DiscoveryInference.estimateRamAndStorage(fullText, dim, 200)
              val platforms =
                DiscoveryInference.extractSupportedPlatforms(fullText, includeAndroidDefault = true)
              LocalGame(
                id = "reddit_${stub.id}",
                title = stub.title.take(72),
                developer = "u/${stub.author} / Creator",
                isIndie = true,
                controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
                isOfflinePlayable = !fullText.lowercase().contains("online only"),
                isCloudGame = false,
                hasAndroidVersion = true,
                supportedPlatforms = platforms,
                networkNote = "Discovered via Community → ${src.label} (${platforms.joinToString(" + ")})",
                priceCents = 0,
                genre = DiscoveryInference.inferGenre(fullText),
                dimension = dim,
                screenOrientation = DiscoveryInference.inferOrientation(fullText),
                contentRating = DiscoveryInference.inferContentRating(fullText),
                isPixelArt = DiscoveryInference.inferPixelArt(fullText),
                rating = 4.5f,
                reviewCount = stub.score.coerceAtLeast(1),
                releaseYear = 2026,
                shortTagline = stub.selfText.take(120).ifBlank { "Community-featured Android indie release." },
                description = stub.selfText.take(450).ifBlank { stub.title },
                specs =
                  GameSpecs(
                    minRamGb = minRam,
                    recRamGb = recRam,
                    storageMb = 200,
                    estimatedTotalStorageMb = estStorage,
                    minAndroidSdk = 26,
                    minAndroidLabel = "Android 8.0+",
                    minSocTier = "ARM64 Device",
                    graphicsApi = "OpenGL ES 3.0+",
                    targetFps = "60 FPS",
                    testedControllers = listOf("Bluetooth Controller / Touch"),
                    controllerFeatures = listOf("Creator Link"),
                  ),
                creatorImageUrls = images,
                primarySource = src,
                alsoOnGooglePlay = urlLower.contains("play.google.com"),
                paymentMethod = payMethod,
                paymentSummary = paySummary,
                creatorUrl = stub.externalUrl,
                playStoreUrl = if (urlLower.contains("play.google.com")) stub.externalUrl else null,
                aggregatedReviews =
                  listOf(
                    GameReview(
                      id = "red_rev_${stub.id}",
                      gameId = "reddit_${stub.id}",
                      author = "u/${stub.author}",
                      source = ReviewSource.CREATOR_HUB,
                      sourceDetail = "Community Post (${stub.score} upvotes)",
                      rating = 5,
                      comment = stub.title,
                    )
                  ),
              )
            }
          }
        }
        .awaitAll()
        .filterNotNull()
    }

  private fun fetchFreeToGameCatalog(isBrowserCloud: Boolean, page: Int): List<LocalGame> {
    val platform = if (isBrowserCloud) "browser" else "pc"
    val json =
      fetchUrlText("https://www.freetogame.com/api/games?platform=$platform&sort-by=popularity")
        ?: return emptyList()
    val perPage = if (isBrowserCloud) 40 else 70
    val all = CatalogFeedParsers.parseFreeToGameJson(json, isBrowserCloud = isBrowserCloud, limit = 300)
    val start = ((page - 1) * perPage).coerceAtLeast(0)
    return if (start < all.size) all.drop(start).take(perPage) else emptyList()
  }

  private suspend fun fetchGeForceNowCloudGames(searchQuery: String, page: Int): List<LocalGame> =
    coroutineScope {
      val json =
        runCatching {
          fetchUrlText(
            "https://static.nvidiagrid.net/supported-public-game-list/locales/gfnpc-en-US.json"
          )
        }.getOrNull()
          ?: runCatching {
            fetchUrlText("https://static.nvidiagrid.net/supported-public-game-list/gfnpc.json")
          }.getOrNull()
          ?: return@coroutineScope emptyList()

      val allStubs = CatalogFeedParsers.parseGeForceNowJson(json, limit = 250)
      val matching =
        if (searchQuery.isNotBlank()) {
          allStubs.filter { it.title.contains(searchQuery, ignoreCase = true) }
        } else {
          allStubs
        }
      val offset = ((page - 1) * 18).coerceAtLeast(0)
      val pageStubs = if (offset < matching.size) matching.drop(offset).take(18) else emptyList()

      val sem = Semaphore(8)
      pageStubs
        .map { stub ->
          async {
            sem.withPermit {
              val appId =
                stub.steamUrl?.let { url ->
                  Regex("""/app/(\d+)""").find(url)?.groupValues?.getOrNull(1)
                } ?: return@withPermit null
              val steamJson =
                runCatching {
                  fetchUrlText("https://store.steampowered.com/api/appdetails?appids=$appId&l=english")
                }.getOrNull() ?: return@withPermit null
              CatalogFeedParsers.parseSteamAppDetailsForCloudGame(appId, steamJson, stub)
            }
          }
        }
        .awaitAll()
        .filterNotNull()
    }
}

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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Dispatcher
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
import java.util.concurrent.atomic.AtomicReference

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
    @Query("per_page") perPage: Int = 3,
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
    val dispatcher =
      Dispatcher().apply {
        maxRequests = 96
        maxRequestsPerHost = 12
      }
    OkHttpClient.Builder()
      .dispatcher(dispatcher)
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  private val gitHubClient: OkHttpClient by lazy {
    val ghDispatcher =
      Dispatcher().apply {
        maxRequests = 24
        maxRequestsPerHost = 8
      }
    OkHttpClient.Builder()
      .dispatcher(ghDispatcher)
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .followRedirects(true)
      .addInterceptor { chain ->
        val original = chain.request()
        val reqBuilder = original.newBuilder()
        if (original.header("Accept") == null) {
          reqBuilder.header("Accept", "application/vnd.github+json")
        }
        if (original.header("User-Agent") == null) {
          reqBuilder.header("User-Agent", "SweetBytes-Android/4.0")
        }
        chain.proceed(reqBuilder.build())
      }
      .build()
  }

  private fun fetchGitHubHtml(url: String): String? {
    val req =
      Request.Builder()
        .url(url)
        .header("User-Agent", BROWSER_UA)
        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        .header("Accept-Language", "en-US,en;q=0.9")
        .build()
    return gitHubClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) return null
      resp.body?.string()
    }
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
    includeOnlineGames: Boolean = false,
    page: Int = 1,
    focusSource: SourcePlatform? = null,
    onSourceBatch: suspend (sourceName: String, games: List<LocalGame>) -> Unit,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      runCatching {
        val totalFound = AtomicInteger(0)
        val firstFailureMessage = AtomicReference<String?>(null)
        val googlePlayFocused = focusSource == SourcePlatform.GOOGLE_PLAY
        suspend fun emit(sourceName: String, list: List<LocalGame>) {
          val enriched =
            list
              .filter { it.hasAndroidVersion }
              .map { game ->
                val text =
                  "${game.title} ${game.shortTagline} ${game.description} ${game.genre.label} ${game.networkNote}"
                val nextStyles =
                  if (game.styles.isNotEmpty()) game.styles
                  else {
                    DiscoveryInference.inferStyles(
                      text = text,
                      dimension = game.dimension,
                      isPixelArt = game.isPixelArt,
                      isOnlineOnly = game.isOnlineOnly,
                    )
                  }
                val nextLanguages =
                  if (game.supportedLanguages.size > 1) game.supportedLanguages
                  else {
                    DiscoveryInference.inferLanguages(
                      text = text,
                      originCountry = game.originCountry,
                      primarySource = game.primarySource,
                    )
                  }
                game.copy(styles = nextStyles, supportedLanguages = nextLanguages)
              }
          if (enriched.isNotEmpty()) {
            totalFound.addAndGet(enriched.size)
            onSourceBatch(sourceName, enriched)
          }
        }

        coroutineScope {
          fun recordSourceFailure(sourceName: String, error: Throwable) {
            val detail = "${sourceName}: ${error.javaClass.simpleName}: ${error.message ?: "unknown error"}"
            firstFailureMessage.compareAndSet(null, detail)
            runCatching { android.util.Log.w("SweetBytesDiscovery", "Source failed ($detail)", error) }
          }

          suspend fun runSource(sourceName: String, block: suspend () -> List<LocalGame>) {
            try {
              val list = block()
              emit(sourceName, list)
            } catch (ce: CancellationException) {
              throw ce
            } catch (t: Throwable) {
              recordSourceFailure(sourceName, t)
            }
          }

          suspend fun runStreamingSource(sourceName: String, block: suspend () -> Unit) {
            try {
              block()
            } catch (ce: CancellationException) {
              throw ce
            } catch (t: Throwable) {
              recordSourceFailure(sourceName, t)
            }
          }

          val jobs =
            mutableListOf(
              async {
                runStreamingSource("Google Play") {
                  fetchGooglePlayGames(searchQuery, page, deepBoost = googlePlayFocused) { batch ->
                    emit("Google Play", batch)
                  }
                }
              },
              async {
                runStreamingSource("AppBrain") {
                  fetchAppBrainGames(searchQuery, page) { batch -> emit("AppBrain", batch) }
                }
              },
              async {
                runStreamingSource("APKCombo") {
                  fetchApkComboGames(searchQuery, page) { batch -> emit("APKCombo", batch) }
                }
              },
              async { runSource("Aptoide") { fetchAptoideGames(searchQuery, page) } },
              async {
                runStreamingSource("Epic Games Android") {
                  fetchEpicGamesAndroid(searchQuery, page) { batch -> emit("Epic Games Android", batch) }
                }
              },
              async {
                runStreamingSource("TapTap") {
                  fetchTapTapGames(searchQuery, page, includeOnlineGames) { batch -> emit("TapTap", batch) }
                }
              },
              async {
                runStreamingSource("MiniReview") {
                  fetchMiniReviewGames(searchQuery, page, includeOnlineGames) { batch -> emit("MiniReview", batch) }
                }
              },
              async {
                runStreamingSource("Uptodown") {
                  fetchUptodownGames(searchQuery, page) { batch -> emit("Uptodown", batch) }
                }
              },
              async {
                runStreamingSource("QooApp") {
                  fetchQooAppGames(searchQuery, page, includeOnlineGames) { batch -> emit("QooApp", batch) }
                }
              },
              async {
                runStreamingSource("APKPure") {
                  fetchApkPureGames(searchQuery, page) { batch -> emit("APKPure", batch) }
                }
              },
              async {
                runStreamingSource("APKMirror") {
                  fetchApkMirrorGames(searchQuery, page) { batch -> emit("APKMirror", batch) }
                }
              },
              async {
                runStreamingSource("Itch.io") {
                  fetchItchIoGames(searchQuery, page) { batch -> emit("Itch.io", batch) }
                }
              },
              async { runSource("IndieDB") { fetchIndieDbGames(searchQuery, page) } },
              async { runSource("Pocket Gamer") { fetchPocketGamerGames(searchQuery, page) } },
              async { runSource("DroidGamers") { fetchDroidGamersGames(searchQuery, page) } },
              async {
                runStreamingSource("F-Droid") {
                  fetchFDroidGames(searchQuery, page) { batch -> emit("F-Droid", batch) }
                }
              },
              async { runSource("IzzyOnDroid") { fetchIzzyOnDroidGames(searchQuery, page) } },
              async {
                runStreamingSource("GitHub") {
                  fetchGitHubGames(searchQuery, page) { batch -> emit("GitHub", batch) }
                }
              },
              async { runSource("GitLab") { fetchGitLabGames(searchQuery, page) } },
              async { runSource("Codeberg") { fetchCodebergGames(searchQuery, page) } },
              async { runSource("Game Jolt") { fetchGameJoltGames(searchQuery, page) } },
              async { runSource("Archive.org") { fetchArchiveOrgGames(searchQuery, page) } },
              async { runSource("GamerPower") { fetchGamerPowerGames(page) } },
              async { runSource("Patreon/Reddit") { fetchRedditCreatorGames(searchQuery, page) } },
            )

          if (includeCloudGames) {
            jobs.add(async { runSource("GeForce NOW") { fetchGeForceNowCloudGames(searchQuery, page) } })
            jobs.add(async { runSource("Browser Cloud") { fetchFreeToGameCatalog(isBrowserCloud = true, page = page) } })
          }

          jobs.awaitAll()
        }
        val count = totalFound.get()
        if (count == 0) {
          firstFailureMessage.get()?.let { failure ->
            throw IllegalStateException("Live discovery failed ($failure)")
          }
        }
        count
      }.also { result ->
        result.exceptionOrNull()?.let { if (it is CancellationException) throw it }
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
    // Wave 1: paginated HTML browse pages on Itch.io so continuous scrolling yields fresh batches past page 1
    val browseUrls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode(searchQuery, "UTF-8")
        listOf("https://itch.io/search?q=$q&classification=game&platform=android&page=$page")
      } else {
        listOf(
          "https://itch.io/games/platform-android?page=$page",
          "https://itch.io/games/top-rated/platform-android?page=$page",
          "https://itch.io/games/free/platform-android?page=$page",
          "https://itch.io/games/newest/platform-android?page=$page",
          "https://itch.io/games/tag-gamepad/platform-android?page=$page",
          "https://itch.io/games/genre-rpg/platform-android?page=$page",
          "https://itch.io/games/genre-action/platform-android?page=$page",
          "https://itch.io/games/genre-platformer/platform-android?page=$page",
        )
      }

    val browseGames =
      browseUrls
        .map { url ->
          async {
            val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            ExtraHubParsers.parseItchBrowseHtml(html, limit = 36)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }

    if (browseGames.isNotEmpty()) {
      onBatch(browseGames)
    }

    // Wave 2: RSS feeds rotated across pages for extra Patreon/Ko-fi/Play links & creator comments
    val allFeeds =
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
        "https://itch.io/games/tag-roguelike/platform-android.xml",
        "https://itch.io/games/tag-metroidvania/platform-android.xml",
        "https://itch.io/games/genre-racing/platform-android.xml",
        "https://itch.io/games/genre-adventure/platform-android.xml",
        "https://itch.io/games/tag-2d/platform-android.xml",
        "https://itch.io/games/tag-retro/platform-android.xml",
        "https://itch.io/games/tag-singleplayer/platform-android.xml",
        "https://itch.io/games/tag-controller/platform-android.xml",
      )
    val chunkSize = 8
    val startIdx = (((page - 1) * chunkSize) % allFeeds.size).coerceAtLeast(0)
    val rotatedFeeds = (0 until chunkSize).map { offset -> allFeeds[(startIdx + offset) % allFeeds.size] }

    val stubs =
      rotatedFeeds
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

    val initialGames = stubs.map { stub -> stubToBasicItchGame(stub) }.filter { it.hasAndroidVersion }
    if (initialGames.isNotEmpty()) {
      onBatch(initialGames)
    }

    val sem = Semaphore(8)
    val enriched =
      stubs.take(18)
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
    deepBoost: Boolean = false,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val urls = googlePlayUrlsForPage(searchQuery, page, deepBoost)

    val pageHtmls =
      urls
        .map { url -> async { runCatching { fetchUrlText(url) }.getOrNull() } }
        .awaitAll()
        .filterNotNull()

    if (pageHtmls.isEmpty()) return@coroutineScope

    // Wave 1: immediate cards parsed directly from Play Store search, top charts & category HTML
    val quickStubs =
      pageHtmls.flatMap { CatalogFeedParsers.parsePlayStoreListingStubs(it) }.distinctBy { it.id }
    if (quickStubs.isNotEmpty()) {
      onBatch(quickStubs)
    }

    // Wave 2: fetch full Play Store details (screenshots, price, IAP/ads, rating, reviews)
    val detailLimit = if (deepBoost) 120 else 85
    val allPkgIds =
      pageHtmls
        .flatMap { CatalogFeedParsers.parsePlayStoreSearchPackageIds(it, limit = 60) }
        .distinct()
        .take(detailLimit)

    val sem = Semaphore(14)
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

  private fun googlePlayUrlsForPage(
    searchQuery: String,
    page: Int,
    deepBoost: Boolean,
  ): List<String> {
    if (searchQuery.isNotBlank()) {
      val encGame = URLEncoder.encode("$searchQuery game", "UTF-8")
      val encAndroidGame = URLEncoder.encode("$searchQuery android game", "UTF-8")
      val encOffline = URLEncoder.encode("$searchQuery offline game", "UTF-8")
      val encController = URLEncoder.encode("$searchQuery controller game", "UTF-8")
      val queries =
        listOf(
          "https://play.google.com/store/search?q=$encGame&c=apps&hl=en&gl=US",
          "https://play.google.com/store/search?q=$encAndroidGame&c=apps&hl=en&gl=US",
          "https://play.google.com/store/search?q=$encOffline&c=apps&hl=en&gl=US",
          "https://play.google.com/store/search?q=$encController&c=apps&hl=en&gl=US",
        )
      return if (page <= 1) queries else listOf(queries[(page - 1) % queries.size], queries[0])
    }

    val allCatalogUrls =
      listOf(
        // Page 1 primary categories & charts
        "https://play.google.com/store/apps/category/GAME_ACTION?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_ADVENTURE?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_ROLE_PLAYING?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_ARCADE?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_RACING?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_STRATEGY?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_PUZZLE?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_SIMULATION?hl=en&gl=US",
        "https://play.google.com/store/apps/collection/topselling_free?clp=SjAKAggBKgIIBBIECAEQAA%3D%3D&hl=en&gl=US",
        "https://play.google.com/store/apps/collection/topselling_paid?clp=SjAKAggBKgIIBBIECAEQAA%3D%3D&hl=en&gl=US",
        "https://play.google.com/store/search?q=controller+support+indie+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=offline+action+rpg+game&c=apps&hl=en&gl=US",
        // Page 2 wave
        "https://play.google.com/store/apps/category/GAME_CASUAL?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_CARD?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_SPORTS?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_BOARD?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_MUSIC?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_EDUCATIONAL?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_WORD?hl=en&gl=US",
        "https://play.google.com/store/apps/category/GAME_TRIVIA?hl=en&gl=US",
        "https://play.google.com/store/search?q=metroidvania+roguelike+pixel+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=gamepad+platformer+retro+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=paid+indie+offline+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=3d+open+world+racing+game&c=apps&hl=en&gl=US",
        // Page 3+ waves (rotating genres, styles & languages)
        "https://play.google.com/store/search?q=pixel+art+dungeon+roguelike+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=cozy+farming+life+sim+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=deckbuilder+card+strategy+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=survival+crafting+sandbox+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=jrpg+turn+based+anime+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=bluetooth+controller+fighting+brawler&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=rhythm+music+arcade+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=online+multiplayer+coop+arena+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=premium+single+player+adventure+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=tower+defense+tactical+rpg+game&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=twin+stick+shooter+bullet+hell&c=apps&hl=en&gl=US",
        "https://play.google.com/store/search?q=minimalist+relaxing+puzzle+game&c=apps&hl=en&gl=US",
      )

    val batchSize = if (deepBoost) 16 else 12
    val startIdx = (((page - 1).coerceAtLeast(0)) * batchSize) % allCatalogUrls.size
    return (0 until batchSize).map { i -> allCatalogUrls[(startIdx + i) % allCatalogUrls.size] }
  }

  private suspend fun fetchFDroidGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val browseKeywords =
      listOf(
        "game",
        "arcade",
        "rpg",
        "puzzle",
        "roguelike",
        "platformer",
        "strategy",
        "action",
        "adventure",
        "shooter",
        "racing",
        "card",
      )
    val categoryUrls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode("$searchQuery game", "UTF-8")
        val qRaw = URLEncoder.encode(searchQuery, "UTF-8")
        listOf(
          "https://search.f-droid.org/?q=$q&page=$page&lang=en",
          "https://search.f-droid.org/?q=$qRaw&page=$page&lang=en",
        )
      } else {
        val start = (((page - 1).coerceAtLeast(0)) * 3) % browseKeywords.size
        val subPage = ((page - 1).coerceAtLeast(0) / 4) + 1
        (0 until 3).map { offset ->
          val term = URLEncoder.encode(browseKeywords[(start + offset) % browseKeywords.size], "UTF-8")
          "https://search.f-droid.org/?q=$term&page=$subPage&lang=en"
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

  private fun fetchIzzyOnDroidGames(searchQuery: String, page: Int): List<LocalGame> {
    val html =
      fetchUrlText("https://apt.izzysoft.de/fdroid/index/apk?cat=Games") ?: return emptyList()
    val parsed = CatalogFeedParsers.parseIzzyOnDroidHtml(html, limit = 180)
    val matching =
      if (searchQuery.isNotBlank()) {
        parsed.filter {
          it.title.contains(searchQuery, ignoreCase = true) ||
            it.description.contains(searchQuery, ignoreCase = true)
        }
      } else {
        parsed
      }
    val offset = ((page - 1) * 45).coerceAtLeast(0)
    return if (offset < matching.size) matching.drop(offset).take(45) else emptyList()
  }

  internal fun countGitHubBooleanOperators(query: String): Int =
    Regex("""\b(?:AND|OR|NOT)\b""").findAll(query).count()

  internal fun buildGitHubQueries(searchQuery: String, page: Int): List<String> {
    // GitHub Search REST API hard-rejects >5 AND/OR/NOT boolean operators per query with HTTP 422.
    val exclusions = "NOT mod NOT cheat NOT emulator NOT sdk"
    val allBrowseQueries =
      listOf(
        "topic:android-game $exclusions",
        "topic:android-games $exclusions",
        "android game $exclusions in:name,description,topics",
        "roguelike android $exclusions in:name,description,topics",
        "libgdx android game $exclusions in:name,description,topics",
        "godot android game $exclusions in:name,description,topics",
        "rpg android game $exclusions in:name,description,topics",
        "platformer android game $exclusions in:name,description,topics",
      )
    return if (searchQuery.isNotBlank()) {
      listOf(
        "$searchQuery topic:android-game $exclusions",
        "$searchQuery android game $exclusions in:name,description,topics",
      )
    } else {
      val start = (((page - 1).coerceAtLeast(0)) * 2) % allBrowseQueries.size
      (0 until 2).map { i -> allBrowseQueries[(start + i) % allBrowseQueries.size] }
    }
  }

  private fun parseGitHubTopicRepos(html: String): List<GitHubRepoDto> {
    if (html.isBlank()) return emptyList()
    val doc = Jsoup.parse(html, "https://github.com")
    val out = mutableListOf<GitHubRepoDto>()
    val seen = mutableSetOf<String>()
    doc.select("article").forEach { article ->
      val repoLink =
        article.selectFirst("h3 a[href*='/']:last-of-type, h3 a[href]")
          ?: return@forEach
      val href = repoLink.attr("href").trim().removePrefix("https://github.com").trim('/')
      val parts = href.split('/')
      if (parts.size != 2 || !seen.add(href)) return@forEach
      val owner = parts[0]
      val repo = parts[1]
      val desc = article.selectFirst("p")?.text()?.trim()
      val topics = article.select("a.topic-tag").map { it.text().trim() }.ifEmpty { listOf("android-game") }
      out.add(
        GitHubRepoDto(
          id = href.hashCode().toLong() and 0x7FFFFFFFL,
          name = repo,
          fullName = href,
          description = desc,
          htmlUrl = "https://github.com/$href",
          topics = topics,
          stargazersCount = 120,
          owner = GitHubOwnerDto(login = owner),
        )
      )
    }
    return out
  }

  internal suspend fun fetchGitHubGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit = {},
  ): List<LocalGame> =
    coroutineScope {
      val queries = buildGitHubQueries(searchQuery, page)
      val apiRepos =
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

      val combinedRepos =
        if (apiRepos.isNotEmpty() || searchQuery.isNotBlank()) {
          apiRepos
        } else {
          // Fallback to GitHub topic HTML when REST Search API hits unauthenticated quota
          val topicUrls =
            listOf(
              "https://github.com/topics/android-game?o=desc&s=stars&page=$page",
              "https://github.com/topics/android-games?o=desc&s=stars&page=$page",
              "https://github.com/topics/roguelike?o=desc&s=stars&page=$page",
            )
          topicUrls
            .map { u -> async { runCatching { fetchGitHubHtml(u) }.getOrNull().orEmpty() } }
            .awaitAll()
            .flatMap { parseGitHubTopicRepos(it) }
        }

      val repos =
        combinedRepos
          .distinctBy { it.fullName.lowercase() }
          .filter { repo ->
            DiscoveryInference.isPureAndroidGameNotMod(
              title = repo.name,
              bodyText = repo.description.orEmpty(),
              topics = repo.topics,
              requirePositiveGameSignal = true,
            )
          }
          .take(28)

      val sem = Semaphore(6)
      suspend fun resolveRepo(index: Int, repo: GitHubRepoDto): LocalGame? =
        sem.withPermit {
          // 1. Verify direct .apk release asset via GitHub HTML (zero REST quota) + REST fallback on top hits
          val releasesPageHtml =
            runCatching {
              fetchGitHubHtml("https://github.com/${repo.fullName}/releases")
            }.getOrNull().orEmpty()

          val htmlAssets =
            DiscoveryInference.extractGitHubApkAssetsFromHtml(releasesPageHtml).toMutableList()

          if (htmlAssets.isEmpty() && releasesPageHtml.isNotBlank()) {
            val expandedUrls =
              DiscoveryInference.extractGitHubExpandedAssetsUrls(releasesPageHtml).take(2)
            for (expUrl in expandedUrls) {
              val expHtml = runCatching { fetchGitHubHtml(expUrl) }.getOrNull().orEmpty()
              htmlAssets += DiscoveryInference.extractGitHubApkAssetsFromHtml(expHtml)
              if (htmlAssets.isNotEmpty()) break
            }
          }

          var releaseTag: String? =
            Regex("""/releases/tag/([^"'?#/\s]+)""")
              .find(releasesPageHtml)
              ?.groupValues
              ?.getOrNull(1)

          var bestApk: GitHubApkAsset? = htmlAssets.firstOrNull()
          val issues: List<GitHubIssueDto> = emptyList()

          if (bestApk == null && index < 3) {
            val rel =
              runCatching {
                gitHubApi.getReleases(repo.owner.login, repo.name, perPage = 3)
                  .firstOrNull { dto -> dto.assets.any { DiscoveryInference.isCleanGameApkFileName(it.name) } }
              }.getOrNull()
            if (rel != null) {
              releaseTag = releaseTag ?: rel.tagName.takeIf { it.isNotBlank() }
              bestApk =
                rel.assets
                  .filter { DiscoveryInference.isCleanGameApkFileName(it.name) }
                  .sortedByDescending { asset ->
                    val lower = asset.name.lowercase()
                    var score = 0
                    if (lower.contains("release") || lower.contains("signed")) score += 4
                    if (lower.contains("universal") || lower.contains("all")) score += 3
                    if (lower.contains("arm64") || lower.contains("v8a")) score += 2
                    if (!lower.contains("debug")) score += 2
                    score
                  }
                  .firstOrNull()
                  ?.let { dto ->
                    GitHubApkAsset(
                      name = dto.name,
                      downloadUrl = dto.downloadUrl,
                      sizeBytes = dto.sizeBytes,
                    )
                  }
            }
          }

          // GitHub must supply an actual playable .apk release (no source-only stubs or mods)
          if (bestApk == null) return@withPermit null

          // 2. Fetch raw README from CDN + fallback creator og:image if README has no screenshots
          val readmeRaw =
            runCatching {
              fetchUrlText(
                "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}/README.md"
              )
            }.getOrNull()
              ?.takeIf { it.isNotBlank() }
              ?: runCatching {
                fetchUrlText(
                  "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}/readme.md"
                )
              }.getOrNull().orEmpty()

          val rawBase = "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}"
          var readmeImages = DiscoveryInference.extractReadmeImageUrls(readmeRaw, rawBase)
          val repoHtmlForFallback =
            if (readmeImages.isEmpty()) {
              runCatching { fetchGitHubHtml(repo.htmlUrl) }.getOrNull().orEmpty()
            } else {
              ""
            }
          if (readmeImages.isEmpty() && repoHtmlForFallback.isNotBlank()) {
            val ogImg = DiscoveryInference.extractOpenGraphImage(repoHtmlForFallback)
            if (ogImg != null) {
              readmeImages = listOf(ogImg)
            }
          }
          val gameplayVideos =
            DiscoveryInference.extractGameplayVideoUrls(
              htmlOrMarkdown = "$readmeRaw\n${repo.homepage.orEmpty()}\n$repoHtmlForFallback",
              baseUrl = rawBase,
            )
          val videoThumb =
            DiscoveryInference.inferVideoThumbnailUrl(gameplayVideos, readmeImages.firstOrNull())

          val combinedText =
            "${repo.name} ${repo.description.orEmpty()} ${repo.homepage.orEmpty()} ${repo.topics.joinToString(" ")} ${readmeRaw.take(3000)}"
          if (
            !DiscoveryInference.isPureAndroidGameNotMod(
              title = repo.name,
              bodyText = combinedText,
              topics = repo.topics,
              requirePositiveGameSignal = true,
            )
          ) {
            return@withPermit null
          }

          val baseStorageMb =
            if (bestApk.sizeBytes > 0L) {
              (bestApk.sizeBytes / (1024L * 1024L)).toInt().coerceAtLeast(8)
            } else {
              (repo.sizeKb / 1024).coerceIn(18, 380)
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
            isOfflinePlayable = !DiscoveryInference.inferIsOnlineOnly(combinedText),
            isCloudGame = false,
            hasAndroidVersion = true,
            supportedPlatforms = platforms,
            networkNote = "GitHub Direct APK • ${platforms.joinToString(" + ")}",
            priceCents = 0,
            genre = DiscoveryInference.inferGenre(combinedText),
            dimension = dim,
            screenOrientation = DiscoveryInference.inferOrientation(combinedText),
            contentRating = DiscoveryInference.inferContentRating(combinedText),
            isPixelArt = DiscoveryInference.inferPixelArt(combinedText),
            hasGacha = combinedText.lowercase().contains("gacha"),
            rating = (4.2f + (repo.stargazersCount.coerceAtMost(5000) / 5000f) * 0.7f),
            reviewCount = repo.stargazersCount.coerceAtLeast(1),
            releaseYear = repo.updatedAt.take(4).toIntOrNull() ?: 2026,
            shortTagline =
              repo.description?.take(120)
                ?: "Android game with direct APK (${bestApk.name}) on GitHub.",
            description =
              buildString {
                append(repo.description ?: "Open-source Android game discovered on GitHub.")
                if (!releaseTag.isNullOrBlank()) {
                  append("\n\nLatest Release: $releaseTag")
                }
                append("\nDirect APK: ${bestApk.name}")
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
                    listOf("HID Gamepad", "Open Source APK")
                  } else {
                    listOf("Verified GitHub APK")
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
            regionNote = "Global • Direct APK Release",
            creatorUrl = repo.homepage?.takeIf { it.startsWith("http") } ?: repo.htmlUrl,
            playStoreUrl = playUrl,
            downloadAssetUrl = bestApk.downloadUrl,
            downloadFileName = bestApk.name,
            gameplayVideoUrls = gameplayVideos,
            gameplayVideoThumbnailUrl = videoThumb,
            aggregatedReviews = reviews,
          )
        }

      val wave1 =
        repos.take(14)
          .mapIndexed { index, repo -> async { resolveRepo(index, repo) } }
          .awaitAll()
          .filterNotNull()
      if (wave1.isNotEmpty()) {
        onBatch(wave1)
      }

      val wave2 =
        repos.drop(14)
          .mapIndexed { offset, repo -> async { resolveRepo(offset + 14, repo) } }
          .awaitAll()
          .filterNotNull()
      if (wave2.isNotEmpty()) {
        onBatch(wave2)
      }

      wave1 + wave2
    }

  private suspend fun fetchGitLabGames(searchQuery: String, page: Int): List<LocalGame> =
    coroutineScope {
      val terms =
        if (searchQuery.isNotBlank()) listOf("$searchQuery android game")
        else listOf("android game apk", "godot android game", "libgdx android game")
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

  private suspend fun fetchCodebergGames(searchQuery: String, page: Int): List<LocalGame> {
    val browseTerms = listOf("android game", "godot game", "libgdx", "roguelike android", "puzzle android")
    val term =
      if (searchQuery.isNotBlank()) "$searchQuery android game"
      else browseTerms[(page - 1).coerceAtLeast(0) % browseTerms.size]
    val q = URLEncoder.encode(term, "UTF-8")
    val apiPage = if (searchQuery.isNotBlank()) page else ((page - 1).coerceAtLeast(0) / browseTerms.size) + 1
    val json =
      runCatching {
        fetchUrlText(
          "https://codeberg.org/api/v1/repos/search?q=$q&is_private=false&limit=30&page=$apiPage"
        )
      }.getOrNull() ?: return emptyList()
    return CatalogFeedParsers.parseCodebergSearchJson(json, limit = 30)
  }

  private suspend fun fetchGameJoltGames(searchQuery: String, page: Int): List<LocalGame> =
    coroutineScope {
      val urls =
        if (searchQuery.isNotBlank()) {
          val q = URLEncoder.encode("$searchQuery android game", "UTF-8")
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
      if (searchQuery.isNotBlank()) {
        "mediatype:software AND android AND game AND ($searchQuery) AND NOT mod AND NOT cheat AND NOT hack AND NOT emulator AND NOT rom"
      } else {
        "mediatype:software AND android AND game AND NOT mod AND NOT cheat AND NOT hack AND NOT emulator AND NOT rom"
      }
    val q = URLEncoder.encode(qRaw, "UTF-8")
    val url =
      "https://archive.org/advancedsearch.php?q=$q&fl[]=identifier,title,creator,description,downloads&rows=40&page=$page&output=json"
    val json = fetchUrlText(url) ?: return emptyList()
    return CatalogFeedParsers.parseArchiveOrgJson(json, limit = 40)
  }

  private fun fetchGamerPowerGames(page: Int): List<LocalGame> {
    val androidJson =
      runCatching {
        fetchUrlText("https://www.gamerpower.com/api/giveaways?platform=android&type=game")
      }.getOrNull()
    if (androidJson.isNullOrBlank() || !androidJson.trim().startsWith("[")) return emptyList()
    val all = CatalogFeedParsers.parseGamerPowerJson(androidJson, limit = 100).distinctBy { it.id }
    val offset = ((page - 1) * 25).coerceAtLeast(0)
    return if (offset < all.size) all.drop(offset).take(25) else emptyList()
  }

  private suspend fun fetchRedditCreatorGames(searchQuery: String, page: Int): List<LocalGame> =
    coroutineScope {
      val q =
        URLEncoder.encode(
          if (searchQuery.isBlank()) {
            "(game OR rpg OR roguelike OR platformer OR indie) (itch.io OR \"google play\" OR apk OR patreon OR ko-fi) -mod -cheat -hack -emulator"
          } else {
            "$searchQuery game (itch.io OR android OR \"google play\" OR apk) -mod -cheat -hack -emulator"
          },
          "UTF-8",
        )
      val redditUa = "android:com.aistudio.sweetbytes:v7.0 (by /u/sweetbytes_reader)"
      val sortModes = listOf("top", "relevance", "new", "hot")
      val timeFrames = listOf("year", "month", "all", "week")
      val sortMode = sortModes[(page - 1).coerceAtLeast(0) % sortModes.size]
      val timeFrame = timeFrames[((page - 1) / sortModes.size).coerceAtLeast(0) % timeFrames.size]
      val endpoints =
        listOf(
          "https://www.reddit.com/r/AndroidGaming/search.json?q=$q&restrict_sr=1&sort=$sortMode&t=$timeFrame&limit=25",
          "https://www.reddit.com/r/indiegames/search.json?q=$q&restrict_sr=1&sort=$sortMode&t=$timeFrame&limit=20",
          "https://www.reddit.com/r/MobileGaming/search.json?q=$q&restrict_sr=1&sort=$sortMode&t=$timeFrame&limit=20",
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
              url.contains("taptap.io") ||
              url.contains("minireview.io") ||
              url.contains("uptodown.com") ||
              url.contains("qoo-app.com") ||
              url.contains("apkpure.com") ||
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
                  urlLower.contains("taptap.io") ||
                  urlLower.contains("minireview.io") ||
                  urlLower.contains("uptodown.com") ||
                  urlLower.contains("qoo-app.com") ||
                  urlLower.contains("apkpure.com") ||
                  urlLower.contains("f-droid.org") ||
                  urlLower.contains("apt.izzysoft.de")
              if (
                !DiscoveryInference.isConfirmedAndroidRelease(
                  text = fullText,
                  explicitAndroidPlatform = explicitAndroidUrl,
                ) ||
                !DiscoveryInference.isPureAndroidGameNotMod(
                  title = stub.title,
                  bodyText = stub.selfText,
                  requirePositiveGameSignal = true,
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
                  urlLower.contains("taptap.io") -> SourcePlatform.TAPTAP
                  urlLower.contains("minireview.io") -> SourcePlatform.MINIREVIEW
                  urlLower.contains("uptodown.com") -> SourcePlatform.UPTODOWN
                  urlLower.contains("qoo-app.com") -> SourcePlatform.QOOAPP
                  urlLower.contains("apkpure.com") -> SourcePlatform.APKPURE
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

  private suspend fun fetchTapTapGames(
    searchQuery: String,
    page: Int,
    includeOnlineGames: Boolean,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val from = ((page - 1) * 12).coerceAtLeast(0)
    val xua = URLEncoder.encode("V=1&PN=WebApp&LANG=en_US&VN_CODE=102&LOC=CN&PLT=PC&DS=Android", "UTF-8")
    val rotatingTypes = listOf("hot", "new", "upcoming")
    val typeA = rotatingTypes[(page - 1).coerceAtLeast(0) % rotatingTypes.size]
    val apiUrls =
      if (searchQuery.isNotBlank()) {
        val kw = URLEncoder.encode(searchQuery, "UTF-8")
        listOf(
          "https://www.taptap.io/webapiv2/search/v2/app?kw=$kw&from=$from&limit=12&X-UA=$xua" to false,
        )
      } else {
        buildList {
          add("https://www.taptap.io/webapiv2/app-top/v2/hits?type_name=$typeA&from=$from&limit=12&X-UA=$xua" to false)
          if (includeOnlineGames) {
            add("https://www.taptap.io/webapiv2/app-top/v2/hits?type_name=hot&from=$from&limit=12&X-UA=$xua" to true)
          }
        }
      }

    val apiGames =
      apiUrls
        .map { (url, defaultOnline) ->
          async {
            val text = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            if (text.trimStart().startsWith("{")) {
              MobileHubParsers.parseTapTapApiJson(text, defaultOnline = defaultOnline, limit = 24)
            } else {
              MobileHubParsers.parseTapTapHtml(text, defaultOnline = defaultOnline, limit = 24)
            }
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }

    if (apiGames.isNotEmpty()) {
      onBatch(apiGames)
    }

    val htmlUrls =
      if (searchQuery.isNotBlank()) {
        val kw = URLEncoder.encode(searchQuery, "UTF-8")
        listOf("https://www.taptap.io/search/$kw" to false)
      } else {
        buildList {
          add("https://www.taptap.io/charts?page=$page" to false)
          add("https://www.taptap.io/top/download?page=$page" to false)
          if (includeOnlineGames) {
            add("https://www.taptap.io/tag/Multiplayer?page=$page" to true)
          }
        }
      }
    val htmlGames =
      htmlUrls
        .map { (url, defaultOnline) ->
          async {
            val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            MobileHubParsers.parseTapTapHtml(html, defaultOnline = defaultOnline, limit = 24)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }

    if (htmlGames.isNotEmpty()) {
      onBatch(htmlGames)
    }
  }

  private suspend fun fetchMiniReviewGames(
    searchQuery: String,
    page: Int,
    includeOnlineGames: Boolean,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val genreCategories = listOf("action", "rpg", "adventure", "strategy", "puzzle", "roguelike", "platformer", "racing")
    val genreA = genreCategories[(page - 1) % genreCategories.size]
    val genreB = genreCategories[(page + 2) % genreCategories.size]
    val urls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode(searchQuery, "UTF-8")
        listOf("https://minireview.io/browse?search=$q&page=$page" to false)
      } else {
        buildList {
          add("https://minireview.io/offline-games?page=$page" to false)
          add("https://minireview.io/top-rated-games?page=$page" to false)
          add("https://minireview.io/browse?page=$page" to false)
          add("https://minireview.io/$genreA?page=$page" to false)
          add("https://minireview.io/$genreB?page=$page" to false)
          if (includeOnlineGames) {
            add("https://minireview.io/online-games?page=$page" to true)
            add("https://minireview.io/multiplayer-games?page=$page" to true)
          }
        }
      }

    val games =
      urls
        .map { (url, defaultOnline) ->
          async {
            val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            MobileHubParsers.parseMiniReviewHtml(html, defaultOnline = defaultOnline, limit = 25)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    if (games.isNotEmpty()) onBatch(games)
  }

  private suspend fun fetchUptodownGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val categories = listOf("games", "action", "rpg", "adventure", "arcade", "strategy", "racing", "puzzle", "simulation", "casual")
    val urls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode(searchQuery, "UTF-8")
        listOf("https://en.uptodown.com/android/search/$q" to searchQuery)
      } else {
        val pageSuffix = if (page > 1) "/$page" else ""
        val startIdx = ((page - 1) * 2) % categories.size
        (0 until 4).map { idx ->
          val cat = categories[(startIdx + idx) % categories.size]
          "https://en.uptodown.com/android/$cat$pageSuffix" to cat
        }
      }

    val games =
      urls
        .map { (url, hint) ->
          async {
            val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            MobileHubParsers.parseUptodownHtml(html, categoryHint = hint, limit = 25)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    if (games.isNotEmpty()) onBatch(games)
  }

  private suspend fun fetchQooAppGames(
    searchQuery: String,
    page: Int,
    includeOnlineGames: Boolean,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val urls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode(searchQuery, "UTF-8")
        listOf("https://apps.qoo-app.com/en/search?q=$q&source=1&page=$page")
      } else {
        buildList {
          add("https://apps.qoo-app.com/en/app/list?sort=hot&page=$page")
          if (includeOnlineGames) {
            add("https://apps.qoo-app.com/en/app/list?sort=new&page=$page")
          }
        }
      }

    val games =
      urls
        .map { url ->
          async {
            val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            MobileHubParsers.parseQooAppHtml(html, limit = 24)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    if (games.isNotEmpty()) onBatch(games)
  }

  private suspend fun fetchApkPureGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val categories =
      listOf(
        "game" to "indie",
        "game_action" to "action",
        "game_role_playing" to "rpg",
        "game_adventure" to "adventure",
        "game_strategy" to "strategy",
        "game_arcade" to "arcade",
        "game_puzzle" to "puzzle",
        "game_racing" to "racing",
      )
    val urls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode("$searchQuery game", "UTF-8")
        listOf("https://apkpure.com/search?q=$q&t=app&page=$page" to searchQuery)
      } else {
        val start = ((page - 1) * 2) % categories.size
        (0 until 4).map { idx ->
          val (cat, hint) = categories[(start + idx) % categories.size]
          "https://apkpure.com/$cat?page=$page" to hint
        }
      }

    val games =
      urls
        .map { (url, hint) ->
          async {
            val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            MobileHubParsers.parseApkPureHtml(html, categoryHint = hint, limit = 25)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    if (games.isNotEmpty()) onBatch(games)
  }

  private suspend fun fetchAptoideGames(searchQuery: String, page: Int): List<LocalGame> {
    val offset = ((page - 1) * 50).coerceAtLeast(0)
    val url =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode("$searchQuery game", "UTF-8")
        "https://ws75.aptoide.com/api/7/apps/search/query=$q/limit=40/offset=$offset"
      } else {
        "https://ws75.aptoide.com/api/7/listApps/store_name=apps/group_name=games/limit=50/offset=$offset"
      }
    val json = fetchUrlText(url) ?: return emptyList()
    return ExtraHubParsers.parseAptoideListJson(json, limit = 50)
  }

  private suspend fun fetchAppBrainGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val offset = ((page - 1) * 30).coerceAtLeast(0)
    val urls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode("$searchQuery game", "UTF-8")
        listOf("https://www.appbrain.com/search?q=$q&c=games&o=$offset" to searchQuery)
      } else {
        listOf(
          "https://www.appbrain.com/apps/hot-week/games/?o=$offset" to "hot",
          "https://www.appbrain.com/apps/popular/games/?o=$offset" to "popular",
          "https://www.appbrain.com/apps/new/games/?o=$offset" to "new",
        )
      }
    val games =
      urls
        .map { (url, hint) ->
          async {
            val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            ExtraHubParsers.parseAppBrainHtml(html, categoryHint = hint, limit = 35)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    if (games.isNotEmpty()) onBatch(games)
  }

  private suspend fun fetchApkComboGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val categories =
      listOf(
        "category/game" to "games",
        "category/game-action" to "action",
        "category/game-role-playing" to "rpg",
        "category/game-adventure" to "adventure",
        "category/game-arcade" to "arcade",
        "category/game-strategy" to "strategy",
      )
    val urls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode("$searchQuery game", "UTF-8")
        listOf("https://apkcombo.com/search/$q?page=$page" to searchQuery)
      } else {
        val start = ((page - 1) * 2) % categories.size
        (0 until 3).map { idx ->
          val (path, hint) = categories[(start + idx) % categories.size]
          "https://apkcombo.com/$path/?page=$page" to hint
        }
      }
    val games =
      urls
        .map { (url, hint) ->
          async {
            val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
            ExtraHubParsers.parseApkComboHtml(html, categoryHint = hint, limit = 35)
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }
    if (games.isNotEmpty()) onBatch(games)
  }

  private suspend fun fetchApkMirrorGames(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val url =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode("$searchQuery game", "UTF-8")
        "https://www.apkmirror.com/?post_type=app_release&searchtype=apk&s=$q&page=$page"
      } else {
        "https://www.apkmirror.com/apk-categories/games/page/$page/"
      }
    val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@coroutineScope
    val games = ExtraHubParsers.parseApkMirrorHtml(html, limit = 35)
    if (games.isNotEmpty()) onBatch(games)
  }

  private fun fetchIndieDbGames(searchQuery: String, page: Int): List<LocalGame> {
    val url =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode(searchQuery, "UTF-8")
        "https://www.indiedb.com/platforms/android/games/page/$page?filter=t&kw=$q"
      } else {
        "https://www.indiedb.com/platforms/android/games/page/$page"
      }
    val html = fetchUrlText(url) ?: return emptyList()
    return ExtraHubParsers.parseIndieDbAndroidHtml(html, limit = 35)
  }

  private fun fetchPocketGamerGames(searchQuery: String, page: Int): List<LocalGame> {
    val rssXml =
      if (page == 1) runCatching { fetchUrlText("https://www.pocketgamer.com/rss/") }.getOrNull()
      else null
    val rssGames =
      rssXml?.let { ExtraHubParsers.parsePocketGamerRssXml(it, limit = 30) }.orEmpty()
        .let { list ->
          if (searchQuery.isBlank()) list
          else list.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
              it.description.contains(searchQuery, ignoreCase = true)
          }
        }
    val url =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode(searchQuery, "UTF-8")
        "https://www.pocketgamer.com/search/?q=$q&p=$page"
      } else {
        "https://www.pocketgamer.com/games/?platform=android&p=$page"
      }
    val html = runCatching { fetchUrlText(url) }.getOrNull()
    val htmlGames = html?.let { ExtraHubParsers.parsePocketGamerHtml(it, limit = 35) }.orEmpty()
    return (rssGames + htmlGames).distinctBy { it.id }
  }

  private fun fetchDroidGamersGames(searchQuery: String, page: Int): List<LocalGame> {
    val url =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode(searchQuery, "UTF-8")
        "https://www.droidgamers.com/page/$page/?s=$q"
      } else {
        "https://www.droidgamers.com/page/$page/"
      }
    val html = fetchUrlText(url) ?: return emptyList()
    return ExtraHubParsers.parseDroidGamersHtml(html, limit = 30)
  }

  private suspend fun fetchEpicGamesAndroid(
    searchQuery: String,
    page: Int,
    onBatch: suspend (List<LocalGame>) -> Unit,
  ) = coroutineScope {
    val results = mutableListOf<LocalGame>()

    // 1. Epic Games Store Mobile Android web storefront & browse pages
    val htmlUrls =
      if (searchQuery.isNotBlank()) {
        val q = URLEncoder.encode(searchQuery, "UTF-8")
        listOf(
          "https://store.epicgames.com/en-US/browse?q=$q&platform=android&sortBy=relevancy",
          "https://store.epicgames.com/en-US/mobile/android",
        )
      } else {
        val start = ((page - 1) * 20).coerceAtLeast(0)
        listOf(
          "https://store.epicgames.com/en-US/mobile/android",
          "https://store.epicgames.com/en-US/browse?sortBy=releaseDate&sortDir=DESC&category=Game&platform=android&count=24&start=$start",
        )
      }

    val htmlDeferred =
      htmlUrls.map { url ->
        async {
          val html = runCatching { fetchUrlText(url) }.getOrNull() ?: return@async emptyList()
          MobileHubParsers.parseEpicGamesAndroidHtml(html, limit = 20)
        }
      }

    // 2. Epic Games Store freeGamesPromotions & Android mobile feed JSON
    val jsonDeferred = async {
      val json =
        runCatching {
            fetchUrlText(
              "https://store-site-backend-static-ipv4.ak.epicgames.com/freeGamesPromotions?locale=en-US&country=US&allowCountries=US"
            )
          }
          .getOrNull() ?: return@async emptyList()
      MobileHubParsers.parseEpicGamesAndroidJson(json, requireExplicitAndroid = true, limit = 15)
    }

    // 3. GamerPower Android + Epic Games Store Mobile giveaways feed
    val gamerPowerEpicDeferred = async {
      val raw =
        runCatching {
            fetchUrlText("https://www.gamerpower.com/api/giveaways?platform=android&type=game")
          }
          .getOrNull() ?: return@async emptyList()
      CatalogFeedParsers.parseGamerPowerJson(raw)
        .filter { g ->
          g.creatorUrl.contains("epicgames", ignoreCase = true) ||
            g.description.contains("epic games", ignoreCase = true) ||
            g.shortTagline.contains("epic", ignoreCase = true)
        }
        .map { g ->
          g.copy(
            id = "epic_gp_${g.id}",
            primarySource = SourcePlatform.EPIC_GAMES,
            paymentMethod =
              if (g.priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
              else CreatorPaymentMethod.EPIC_GAMES_STORE,
            paymentSummary = "Free • Epic Games Android",
            regionNote = "Global • Epic Games Store Android",
          )
        }
    }

    results.addAll(htmlDeferred.awaitAll().flatten())
    results.addAll(jsonDeferred.await())
    results.addAll(gamerPowerEpicDeferred.await())

    val filtered =
      results
        .distinctBy { it.id }
        .filter { g ->
          searchQuery.isBlank() ||
            g.title.contains(searchQuery, ignoreCase = true) ||
            g.description.contains(searchQuery, ignoreCase = true) ||
            g.genre.label.contains(searchQuery, ignoreCase = true)
        }
    if (filtered.isNotEmpty()) onBatch(filtered)
  }

  /**
   * Fetches official gameplay trailer / video embeds on demand when opening a game detail screen
   * whose listing stub did not include embedded video URLs.
   */
  suspend fun fetchGameplayVideosForGame(game: LocalGame): Pair<List<String>, String?> =
    withContext(Dispatchers.IO) {
      if (game.gameplayVideoUrls.isNotEmpty()) {
        return@withContext game.gameplayVideoUrls to
          (game.gameplayVideoThumbnailUrl
            ?: DiscoveryInference.inferVideoThumbnailUrl(game.gameplayVideoUrls, game.remoteImageUrl))
      }

      val candidatePages =
        listOfNotNull(
          game.playStoreUrl?.takeIf { it.startsWith("http") },
          game.creatorUrl.takeIf { it.startsWith("http") && !it.endsWith(".apk", ignoreCase = true) },
        ).distinct()

      val foundVideos = LinkedHashSet<String>()
      for (pageUrl in candidatePages.take(2)) {
        val html =
          runCatching {
            if (pageUrl.contains("github.com", ignoreCase = true)) fetchGitHubHtml(pageUrl)
            else fetchUrlText(pageUrl)
          }.getOrNull().orEmpty()
        if (html.isBlank()) continue
        foundVideos.addAll(DiscoveryInference.extractGameplayVideoUrls(html, pageUrl))
        if (foundVideos.size >= 3) break
      }

      val finalVideos = foundVideos.take(5).toList()
      val thumb = DiscoveryInference.inferVideoThumbnailUrl(finalVideos, game.remoteImageUrl)
      finalVideos to thumb
    }
}

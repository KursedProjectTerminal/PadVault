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
    @Query("per_page") perPage: Int = 7,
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
      .readTimeout(14, TimeUnit.SECONDS)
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
            .header("User-Agent", "PadVault-Android/1.0")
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
    onSourceBatch: suspend (sourceName: String, games: List<LocalGame>) -> Unit,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      runCatching {
        var totalFound = 0
        coroutineScope {
          val jobs =
            mutableListOf(
              async {
                val list = runCatching { fetchItchIoGames(searchQuery) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("Itch.io", list)
                }
              },
              async {
                val list = runCatching { fetchGitHubGames(searchQuery) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("GitHub", list)
                }
              },
              async {
                val list = runCatching { fetchFDroidGames(searchQuery) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("F-Droid", list)
                }
              },
              async {
                val list = runCatching { fetchGooglePlayGames(searchQuery) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("Google Play", list)
                }
              },
              async {
                val list = runCatching { fetchGitLabGames(searchQuery) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("GitLab", list)
                }
              },
              async {
                val list = runCatching { fetchCodebergGames(searchQuery) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("Codeberg", list)
                }
              },
              async {
                val list = runCatching { fetchGamerPowerGames() }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("GamerPower", list)
                }
              },
              async {
                val list = runCatching { fetchRedditCreatorGames(searchQuery) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("Patreon/Reddit", list)
                }
              },
              async {
                val list = runCatching { fetchFreeToGameCatalog(isBrowserCloud = false) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("FreeToGame", list)
                }
              },
            )

          if (includeCloudGames) {
            jobs.add(
              async {
                val list = runCatching { fetchGeForceNowCloudGames(searchQuery) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("GeForce NOW", list)
                }
              }
            )
            jobs.add(
              async {
                val list = runCatching { fetchFreeToGameCatalog(isBrowserCloud = true) }.getOrDefault(emptyList())
                if (list.isNotEmpty()) {
                  totalFound += list.size
                  onSourceBatch("Browser Cloud", list)
                }
              }
            )
          }

          jobs.awaitAll()
        }
        totalFound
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

  private suspend fun fetchItchIoGames(searchQuery: String): List<LocalGame> =
    coroutineScope {
      val feeds =
        listOf(
          "https://itch.io/games/platform-android.xml",
          "https://itch.io/games/tag-gamepad/platform-android.xml",
          "https://itch.io/games/top-rated/platform-android.xml",
        )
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
                  it.description.contains(searchQuery, ignoreCase = true)
              }
            } else {
              all
            }
          }
          .take(8)

      stubs
        .map { stub ->
          async {
            val html = runCatching { fetchUrlText(stub.link) }.getOrNull()
            if (html != null) {
              CatalogFeedParsers.parseItchGamePage(html, stub)
            } else {
              val imgs = DiscoveryInference.filterCreatorImageUrls(listOfNotNull(stub.rssImageUrl))
              LocalGame(
                id = "itch_${stub.link.hashCode()}",
                title = stub.title,
                developer = stub.creatorName,
                isIndie = true,
                controllerSupport = DiscoveryInference.inferControllerSupport("${stub.title} ${stub.description}"),
                isOfflinePlayable = true,
                networkNote = "Itch.io Creator Release",
                priceCents = DiscoveryInference.parsePriceCents(stub.priceText),
                genre = DiscoveryInference.inferGenre("${stub.title} ${stub.description}"),
                dimension = DiscoveryInference.inferDimension(stub.description),
                screenOrientation = DiscoveryInference.inferOrientation(stub.description),
                isPixelArt = DiscoveryInference.inferPixelArt(stub.description),
                rating = 4.5f,
                reviewCount = 1,
                releaseYear = 2026,
                shortTagline = stub.description.take(120),
                description = stub.description,
                specs =
                  GameSpecs(
                    minRamGb = 2,
                    recRamGb = 4,
                    storageMb = 160,
                    minAndroidSdk = 26,
                    minAndroidLabel = "Android 8.0+",
                    minSocTier = "ARM64 Device",
                    graphicsApi = "OpenGL ES 3.0",
                    targetFps = "60 FPS",
                    testedControllers = listOf("Bluetooth Gamepad / Touch"),
                    controllerFeatures = listOf("Itch.io Android Release"),
                  ),
                creatorImageUrls = imgs,
                primarySource = SourcePlatform.ITCH_IO,
                paymentMethod = CreatorPaymentMethod.ITCH_PAY_WHAT_YOU_WANT,
                paymentSummary = stub.priceText ?: "Itch.io Direct",
                creatorUrl = stub.link,
              )
            }
          }
        }
        .awaitAll()
    }

  private suspend fun fetchGitHubGames(searchQuery: String): List<LocalGame> =
    coroutineScope {
      val q =
        if (searchQuery.isNotBlank()) {
          "$searchQuery android game in:name,description,topics"
        } else {
          "android game controller OR gamepad OR libgdx OR godot in:name,description,topics"
        }
      val response = gitHubApi.searchRepositories(query = q, sort = "stars", perPage = 7)
      response.items
        .map { repo ->
          async {
            val release =
              runCatching { gitHubApi.getReleases(repo.owner.login, repo.name).firstOrNull() }
                .getOrNull()
            val issues =
              runCatching { gitHubApi.getIssues(repo.owner.login, repo.name) }
                .getOrDefault(emptyList())
            val readmeRaw =
              runCatching {
                gitHubApi.getReadmeRaw(repo.owner.login, repo.name).string()
              }.getOrNull()
                ?: runCatching {
                  fetchUrlText(
                    "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}/README.md"
                  )
                }.getOrNull().orEmpty()

            val rawBase = "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}"
            val readmeImages = DiscoveryInference.extractReadmeImageUrls(readmeRaw, rawBase)

            val combinedText =
              "${repo.name} ${repo.description.orEmpty()} ${repo.homepage.orEmpty()} ${repo.topics.joinToString(" ")} ${readmeRaw.take(3000)}"
            val apkAsset =
              release?.assets?.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true) ||
                  it.name.endsWith(".zip", ignoreCase = true)
              }
            val baseStorageMb =
              if (apkAsset != null && apkAsset.sizeBytes > 0L) {
                (apkAsset.sizeBytes / (1024L * 1024L)).toInt().coerceAtLeast(16)
              } else {
                (repo.sizeKb / 1024).coerceIn(24, 380)
              }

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
              networkNote = "GitHub Open Source • Local Build",
              priceCents = 0,
              genre = DiscoveryInference.inferGenre(combinedText),
              dimension = DiscoveryInference.inferDimension(combinedText),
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
                  minRamGb = 2,
                  recRamGb = 4,
                  storageMb = baseStorageMb,
                  estimatedTotalStorageMb =
                    (baseStorageMb * 1.2).toInt().coerceAtLeast(baseStorageMb + 10),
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
              downloadFileName = apkAsset?.name ?: "${repo.name}.padvault.json",
              aggregatedReviews = reviews,
            )
          }
        }
        .awaitAll()
    }

  private suspend fun fetchFDroidGames(searchQuery: String): List<LocalGame> =
    coroutineScope {
      val q = URLEncoder.encode(searchQuery.ifBlank { "game" }, "UTF-8")
      val searchHtml =
        runCatching { fetchUrlText("https://search.f-droid.org/?q=$q&lang=en") }.getOrNull()
          ?: runCatching { fetchUrlText("https://f-droid.org/en/categories/games/") }.getOrNull()
          ?: return@coroutineScope emptyList()

      val pkgs = CatalogFeedParsers.parseFDroidSearchPackageIds(searchHtml).take(8)
      pkgs
        .map { pkg ->
          async {
            val pageHtml =
              runCatching { fetchUrlText("https://f-droid.org/en/packages/$pkg/") }.getOrNull()
                ?: return@async null
            CatalogFeedParsers.parseFDroidPackagePage(pkg, pageHtml)
          }
        }
        .awaitAll()
        .filterNotNull()
    }

  private suspend fun fetchGooglePlayGames(searchQuery: String): List<LocalGame> =
    coroutineScope {
      val q =
        URLEncoder.encode(
          searchQuery.ifBlank { "controller offline indie game" },
          "UTF-8",
        )
      val searchHtml =
        runCatching {
            fetchUrlText("https://play.google.com/store/search?q=$q&c=apps&hl=en&gl=US")
          }
          .getOrNull() ?: return@coroutineScope emptyList()

      val pkgs = CatalogFeedParsers.parsePlayStoreSearchPackageIds(searchHtml).take(6)
      pkgs
        .map { pkg ->
          async {
            val detailHtml =
              runCatching {
                  fetchUrlText("https://play.google.com/store/apps/details?id=$pkg&hl=en&gl=US")
                }
                .getOrNull() ?: return@async null
            CatalogFeedParsers.parsePlayStoreDetailsHtml(pkg, detailHtml)
          }
        }
        .awaitAll()
        .filterNotNull()
    }

  private suspend fun fetchGitLabGames(searchQuery: String): List<LocalGame> {
    val q = URLEncoder.encode(searchQuery.ifBlank { "android game" }, "UTF-8")
    val json =
      fetchUrlText(
        "https://gitlab.com/api/v4/projects?search=$q&visibility=public&order_by=star_count&per_page=6"
      ) ?: return emptyList()
    return CatalogFeedParsers.parseGitLabProjectsJson(json)
  }

  private suspend fun fetchCodebergGames(searchQuery: String): List<LocalGame> {
    val q = URLEncoder.encode(searchQuery.ifBlank { "android game" }, "UTF-8")
    val json =
      fetchUrlText("https://codeberg.org/api/v1/repos/search?q=$q&is_private=false&limit=6")
        ?: return emptyList()
    return CatalogFeedParsers.parseCodebergSearchJson(json)
  }

  private fun fetchGamerPowerGames(): List<LocalGame> {
    val androidJson =
      runCatching {
        fetchUrlText("https://www.gamerpower.com/api/giveaways?platform=android&type=game")
      }.getOrNull()
    val allJson =
      runCatching {
        fetchUrlText("https://www.gamerpower.com/api/giveaways?type=game&sort-by=popularity")
      }.getOrNull()
    val list = mutableListOf<LocalGame>()
    if (!androidJson.isNullOrBlank() && androidJson.trim().startsWith("[")) {
      list.addAll(CatalogFeedParsers.parseGamerPowerJson(androidJson, limit = 6))
    }
    if (!allJson.isNullOrBlank() && allJson.trim().startsWith("[")) {
      list.addAll(CatalogFeedParsers.parseGamerPowerJson(allJson, limit = 4))
    }
    return list.distinctBy { it.id }
  }

  private suspend fun fetchRedditCreatorGames(searchQuery: String): List<LocalGame> =
    coroutineScope {
      val q =
        URLEncoder.encode(
          if (searchQuery.isBlank()) "patreon OR ko-fi OR itch.io OR controller"
          else "$searchQuery (patreon OR itch.io OR android)",
          "UTF-8",
        )
      val redditUa = "android:com.aistudio.padvault:v1.0 (by /u/padvault_reader)"
      val json =
        fetchUrlText(
          url =
            "https://www.reddit.com/r/AndroidGaming/search.json?q=$q&restrict_sr=1&sort=top&t=year&limit=8",
          customUa = redditUa,
        ) ?: return@coroutineScope emptyList()

      val stubs = CatalogFeedParsers.parseRedditJson(json)
      stubs
        .filter { stub ->
          val url = stub.externalUrl.lowercase()
          url.contains("patreon.com") ||
            url.contains("ko-fi.com") ||
            url.contains("itch.io") ||
            url.contains("play.google.com") ||
            url.contains("github.com")
        }
        .take(5)
        .map { stub ->
          async {
            val targetHtml = runCatching { fetchUrlText(stub.externalUrl) }.getOrNull()
            val ogImage =
              targetHtml?.let {
                Jsoup.parse(it).selectFirst("meta[property=og:image]")?.attr("content")?.trim()
              }
            val images =
              DiscoveryInference.filterCreatorImageUrls(listOfNotNull(ogImage, stub.thumbnailUrl))
            val urlLower = stub.externalUrl.lowercase()
            val src =
              when {
                urlLower.contains("patreon.com") -> SourcePlatform.PATREON
                urlLower.contains("ko-fi.com") -> SourcePlatform.KO_FI
                urlLower.contains("itch.io") -> SourcePlatform.ITCH_IO
                urlLower.contains("play.google.com") -> SourcePlatform.GOOGLE_PLAY
                urlLower.contains("github.com") -> SourcePlatform.GITHUB
                else -> SourcePlatform.REDDIT_CREATOR
              }
            val (payMethod, paySummary) =
              DiscoveryInference.inferPaymentMethod(
                text = "${stub.title} ${stub.externalUrl} ${stub.selfText}",
                priceCents = 0,
                defaultMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
              )
            val fullText = "${stub.title} ${stub.selfText}"
            LocalGame(
              id = "reddit_${stub.id}",
              title = stub.title.take(72),
              developer = "u/${stub.author} / Creator",
              isIndie = true,
              controllerSupport = DiscoveryInference.inferControllerSupport(fullText),
              isOfflinePlayable = !fullText.lowercase().contains("online only"),
              isCloudGame = false,
              networkNote = "Discovered via r/AndroidGaming → ${src.label}",
              priceCents = 0,
              genre = DiscoveryInference.inferGenre(fullText),
              dimension = DiscoveryInference.inferDimension(fullText),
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
                  minRamGb = 2,
                  recRamGb = 4,
                  storageMb = 200,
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
                    sourceDetail = "r/AndroidGaming (${stub.score} upvotes)",
                    rating = 5,
                    comment = stub.title,
                  )
                ),
            )
          }
        }
        .awaitAll()
    }

  private fun fetchFreeToGameCatalog(isBrowserCloud: Boolean): List<LocalGame> {
    val platform = if (isBrowserCloud) "browser" else "pc"
    val json =
      fetchUrlText("https://www.freetogame.com/api/games?platform=$platform&sort-by=popularity")
        ?: return emptyList()
    return CatalogFeedParsers.parseFreeToGameJson(json, isBrowserCloud = isBrowserCloud, limit = 7)
  }

  private suspend fun fetchGeForceNowCloudGames(searchQuery: String): List<LocalGame> =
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

      val allStubs = CatalogFeedParsers.parseGeForceNowJson(json, limit = 120)
      val filteredStubs =
        if (searchQuery.isNotBlank()) {
          allStubs.filter { it.title.contains(searchQuery, ignoreCase = true) }.take(6)
        } else {
          allStubs.take(6)
        }

      filteredStubs
        .map { stub ->
          async {
            val appId =
              stub.steamUrl?.let { url ->
                Regex("""/app/(\d+)""").find(url)?.groupValues?.getOrNull(1)
              } ?: return@async null
            val steamJson =
              runCatching {
                fetchUrlText("https://store.steampowered.com/api/appdetails?appids=$appId&l=english")
              }.getOrNull() ?: return@async null
            CatalogFeedParsers.parseSteamAppDetailsForCloudGame(appId, steamJson, stub)
          }
        }
        .awaitAll()
        .filterNotNull()
    }
}

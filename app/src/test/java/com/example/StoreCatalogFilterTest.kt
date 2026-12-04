package com.example

import com.example.data.GameSerialization
import com.example.data.PersonalizationPreferences
import com.example.data.PersonalizationSettings
import com.example.hardware.ConnectedController
import com.example.hardware.DeviceHardwareProfile
import com.example.model.AdsFilter
import com.example.model.AppThemeMode
import com.example.model.ContentRating
import com.example.model.ContentRatingFilter
import com.example.model.ControllerFilter
import com.example.model.ControllerSupport
import com.example.model.CreatorPaymentMethod
import com.example.model.DimensionFilter
import com.example.model.GachaFilter
import com.example.model.GameDimension
import com.example.model.GameGenre
import com.example.model.GameLanguage
import com.example.model.GameSpecs
import com.example.model.GameStyle
import com.example.model.IapFilter
import com.example.model.LocalGame
import com.example.model.MinRatingFilter
import com.example.model.OrientationFilter
import com.example.model.PictureFilter
import com.example.model.PixelArtFilter
import com.example.model.PlayStoreFilter
import com.example.model.PriceFilter
import com.example.model.ScreenOrientationMode
import com.example.model.SortOption
import com.example.model.SourcePlatform
import com.example.model.SpecIntensityFilter
import com.example.model.StorageSizeFilter
import com.example.network.CatalogFeedParsers
import com.example.network.DiscoveryInference
import com.example.network.ExtraHubParsers
import com.example.network.GeForceNowStub
import com.example.network.ItchFeedStub
import com.example.network.MobileHubParsers
import com.example.network.MultiSourceDiscoveryClient
import com.example.ui.PRICE_RANGE_MAX_DOLLARS
import com.example.ui.PadVaultUiState
import com.example.ui.PadVaultViewModel
import com.example.ui.StoreFilterState
import com.example.ui.components.PixelSpriteCatalog
import com.example.ui.theme.colorSchemeForTheme
import com.example.util.AndroidSystemLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StoreCatalogFilterTest {

  private fun fixtureSpecs(minRamGb: Int = 2, storageMb: Int = 120) =
    GameSpecs(
      minRamGb = minRamGb,
      recRamGb = minRamGb + 2,
      storageMb = storageMb,
      estimatedTotalStorageMb = storageMb + 20,
      minAndroidSdk = 26,
      minAndroidLabel = "Android 8.0+",
      minSocTier = "ARM64",
      graphicsApi = "Vulkan 1.1",
      targetFps = "60 FPS",
      testedControllers = listOf("Xbox Wireless"),
      controllerFeatures = listOf("HID"),
    )

  private val testFixtures: List<LocalGame> =
    listOf(
      LocalGame(
        id = "t1",
        title = "Indy Pad 2D",
        developer = "Studio A",
        isIndie = true,
        controllerSupport = ControllerSupport.FULL_BLUETOOTH,
        isOfflinePlayable = true,
        isCloudGame = false,
        networkNote = "Offline",
        priceCents = 0,
        genre = GameGenre.ACTION,
        dimension = GameDimension.TWO_D,
        screenOrientation = ScreenOrientationMode.LANDSCAPE,
        contentRating = ContentRating.EVERYONE,
        isPixelArt = true,
        hasGacha = false,
        hasInAppPurchases = false,
        hasAds = false,
        rating = 4.9f,
        reviewCount = 100,
        releaseYear = 2026,
        shortTagline = "Test",
        description = "Test",
        specs = fixtureSpecs(minRamGb = 2, storageMb = 100),
        creatorImageUrls = listOf("https://img.itch.zone/sample1.png"),
        primarySource = SourcePlatform.PATREON,
        alsoOnGooglePlay = false,
        paymentMethod = CreatorPaymentMethod.PATREON_TIER,
        creatorUrl = "https://www.patreon.com",
      ),
      LocalGame(
        id = "t2",
        title = "Studio 3D Racer",
        developer = "Studio B",
        isIndie = false,
        controllerSupport = ControllerSupport.FULL_BLUETOOTH,
        isOfflinePlayable = false,
        isCloudGame = false,
        networkNote = "LAN",
        priceCents = 1499,
        genre = GameGenre.RACING,
        dimension = GameDimension.THREE_D,
        screenOrientation = ScreenOrientationMode.LANDSCAPE,
        contentRating = ContentRating.TEEN_PG13,
        isPixelArt = false,
        hasGacha = false,
        hasInAppPurchases = true,
        hasAds = false,
        rating = 4.6f,
        reviewCount = 200,
        releaseYear = 2026,
        shortTagline = "Test",
        description = "Test",
        specs = fixtureSpecs(minRamGb = 8, storageMb = 3500),
        creatorImageUrls = listOf("https://play-lh.googleusercontent.com/sample2"),
        primarySource = SourcePlatform.GOOGLE_PLAY,
        alsoOnGooglePlay = true,
        isRegionLocked = true,
        paymentMethod = CreatorPaymentMethod.GOOGLE_PLAY_BILLING,
        creatorUrl = "https://play.google.com/store",
      ),
      LocalGame(
        id = "t3",
        title = "Portrait Capsule",
        developer = "Studio C",
        isIndie = true,
        controllerSupport = ControllerSupport.PARTIAL_CONTROLLER,
        isOfflinePlayable = true,
        isCloudGame = false,
        networkNote = "Offline",
        priceCents = 499,
        genre = GameGenre.RPG,
        dimension = GameDimension.TWO_D,
        screenOrientation = ScreenOrientationMode.PORTRAIT,
        contentRating = ContentRating.EVERYONE,
        isPixelArt = false,
        hasGacha = true,
        hasInAppPurchases = true,
        hasAds = true,
        rating = 4.3f,
        reviewCount = 50,
        releaseYear = 2025,
        shortTagline = "Test",
        description = "Test",
        specs = fixtureSpecs(minRamGb = 3, storageMb = 400),
        creatorImageUrls = emptyList(),
        primarySource = SourcePlatform.ITCH_IO,
        alsoOnGooglePlay = true,
        paymentMethod = CreatorPaymentMethod.ITCH_PAY_WHAT_YOU_WANT,
        creatorUrl = "https://itch.io",
      ),
      LocalGame(
        id = "t4",
        title = "Dual Orientation Deck",
        developer = "Studio D",
        isIndie = true,
        controllerSupport = ControllerSupport.TOUCH_ONLY,
        isOfflinePlayable = true,
        isCloudGame = false,
        networkNote = "Offline",
        priceCents = 299,
        genre = GameGenre.PUZZLE,
        dimension = GameDimension.TWO_D,
        screenOrientation = ScreenOrientationMode.BOTH,
        contentRating = ContentRating.TEEN_PG13,
        isPixelArt = false,
        hasGacha = false,
        hasInAppPurchases = false,
        hasAds = false,
        rating = 4.7f,
        reviewCount = 80,
        releaseYear = 2026,
        shortTagline = "Test",
        description = "Test",
        specs = fixtureSpecs(minRamGb = 2, storageMb = 50),
        creatorImageUrls = emptyList(),
        primarySource = SourcePlatform.FDROID,
        alsoOnGooglePlay = false,
        paymentMethod = CreatorPaymentMethod.FREE_OPEN_SOURCE,
        creatorUrl = "https://f-droid.org",
      ),
      LocalGame(
        id = "t5_cloud",
        title = "GeForce Cloud Streamer",
        developer = "Studio Cloud",
        isIndie = false,
        controllerSupport = ControllerSupport.FULL_BLUETOOTH,
        isOfflinePlayable = false,
        isCloudGame = true,
        cloudPlatformLabel = "GeForce NOW Cloud",
        networkNote = "Cloud Stream",
        priceCents = 1999,
        genre = GameGenre.ACTION,
        dimension = GameDimension.THREE_D,
        screenOrientation = ScreenOrientationMode.LANDSCAPE,
        contentRating = ContentRating.TEEN_PG13,
        isPixelArt = false,
        hasGacha = false,
        hasInAppPurchases = false,
        hasAds = false,
        rating = 4.8f,
        reviewCount = 500,
        releaseYear = 2026,
        shortTagline = "Cloud",
        description = "Cloud",
        specs = fixtureSpecs(minRamGb = 2, storageMb = 0),
        creatorImageUrls = listOf("https://shared.akamai.steamstatic.com/header.jpg"),
        primarySource = SourcePlatform.GEFORCE_NOW,
        alsoOnGooglePlay = false,
        paymentMethod = CreatorPaymentMethod.STEAM_STORE,
        creatorUrl = "https://store.steampowered.com",
      ),
    )

  @Test
  fun cloudGamesToggle_hidesCloudByDefaultAndIncludesWhenEnabled() {
    val defaultLocalOnly =
      PadVaultViewModel.applyFiltersAndSort(
        source = testFixtures,
        filters = StoreFilterState(),
        includeCloudGames = false,
      )
    assertFalse(defaultLocalOnly.any { it.isCloudGame })

    val withCloud =
      PadVaultViewModel.applyFiltersAndSort(
        source = testFixtures,
        filters = StoreFilterState(),
        includeCloudGames = true,
      )
    assertTrue(withCloud.any { it.isCloudGame })

    val offlineOverridesCloud =
      PadVaultViewModel.applyFiltersAndSort(
        source = testFixtures,
        filters = StoreFilterState(offlineOnly = true),
        includeCloudGames = true,
      )
    assertFalse(offlineOverridesCloud.any { it.isCloudGame })
    assertTrue(offlineOverridesCloud.all { it.isOfflinePlayable })
  }

  @Test
  fun defaultSort_prioritizesFullBluetoothControllerThenIndie() {
    val sorted =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(sortOption = SortOption.PRIORITY),
      )
    val first = sorted.first()
    assertEquals(ControllerSupport.FULL_BLUETOOTH, first.controllerSupport)
    assertTrue(first.isIndie)
    for (i in 0 until sorted.size - 1) {
      assertTrue(sorted[i].storePriorityTier <= sorted[i + 1].storePriorityTier)
    }
  }

  @Test
  fun priceSorting_ordersLowToHighAndHighToLow() {
    val lowToHigh =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(sortOption = SortOption.PRICE_LOW_HIGH),
      )
    for (i in 0 until lowToHigh.size - 1) {
      assertTrue(lowToHigh[i].priceCents <= lowToHigh[i + 1].priceCents)
    }
    assertEquals(0, lowToHigh.first().priceCents)

    val highToLow =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(sortOption = SortOption.PRICE_HIGH_LOW),
      )
    for (i in 0 until highToLow.size - 1) {
      assertTrue(highToLow[i].priceCents >= highToLow[i + 1].priceCents)
    }
  }

  @Test
  fun pictureFilter_separatesCreatorImagesVsNoPictures() {
    val withPics =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(pictureFilter = PictureFilter.WITH_PICTURES),
        includeCloudGames = true,
      )
    val noPics =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(pictureFilter = PictureFilter.NO_PICTURES),
        includeCloudGames = true,
      )

    assertTrue(withPics.all { it.hasPictures && it.creatorImageUrls.isNotEmpty() })
    assertTrue(noPics.all { !it.hasPictures && it.creatorImageUrls.isEmpty() })
    assertEquals(testFixtures.size, withPics.size + noPics.size)
  }

  @Test
  fun dimensionOrientationRatingPixelGachaIapAdsAndSourceFiltersWork() {
    val twoD =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(dimensionFilter = DimensionFilter.TWO_D),
      )
    val threeD =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(dimensionFilter = DimensionFilter.THREE_D),
      )
    assertTrue(twoD.all { it.dimension == GameDimension.TWO_D })
    assertTrue(threeD.all { it.dimension == GameDimension.THREE_D })

    val offPlay =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(notOnGooglePlayOnly = true),
      )
    assertTrue(offPlay.all { !it.isOnGooglePlay })

    val portrait =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(orientationFilter = OrientationFilter.PORTRAIT),
      )
    assertTrue(
      portrait.all {
        it.screenOrientation == ScreenOrientationMode.PORTRAIT ||
          it.screenOrientation == ScreenOrientationMode.BOTH
      }
    )

    val everyone =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(contentRatingFilter = ContentRatingFilter.EVERYONE_ONLY),
      )
    assertTrue(everyone.all { it.contentRating == ContentRating.EVERYONE })

    val pixel =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(pixelArtFilter = PixelArtFilter.PIXELATED_ONLY),
      )
    assertTrue(pixel.all { it.isPixelArt })

    val gacha =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(gachaFilter = GachaFilter.ONLY_GACHA),
      )
    assertTrue(gacha.all { it.hasGacha })

    val noIap =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(iapFilter = IapFilter.NO_IAP),
      )
    assertTrue(noIap.all { !it.hasInAppPurchases })

    val noAds =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(adsFilter = AdsFilter.NO_ADS),
      )
    assertTrue(noAds.all { !it.hasAds })

    val regionFree =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(hideRegionLocked = true),
      )
    assertFalse(regionFree.any { it.isRegionLocked })

    val fdroid =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(selectedSource = SourcePlatform.FDROID),
      )
    assertTrue(fdroid.all { it.primarySource == SourcePlatform.FDROID })
  }

  @Test
  fun recommendationScoring_boostsCompatiblePhoneSpecsAndPlayGenre() {
    val profile =
      DeviceHardwareProfile(
        deviceModel = "Test Compact Phone",
        totalRamGb = 4.0,
        availableStorageMb = 12288L,
        androidSdkInt = 30,
        androidVersionLabel = "Android 11 (API 30)",
        primaryAbi = "arm64-v8a",
        connectedControllers = listOf(ConnectedController(id = 1, name = "8BitDo Pro 2", isExternal = true)),
      )

    val heavy = testFixtures.first { it.id == "t2" }
    val light = testFixtures.first { it.id == "t1" }

    val settings =
      PersonalizationSettings(
        usePhoneSpecsForRecs = true,
        includeGooglePlayData = true,
        preferredPlayGenres = setOf(GameGenre.ACTION),
      )

    val heavyScore = PadVaultViewModel.scoreGame(heavy, profile, settings)
    val lightScore = PadVaultViewModel.scoreGame(light, profile, settings)

    assertTrue(lightScore.score > heavyScore.score)
    assertTrue(lightScore.reasonSummary.contains("Optimal for Test Compact Phone"))
    assertTrue(lightScore.reasonSummary.contains("Matches Play Action"))
    assertTrue(lightScore.reasonSummary.contains("Paired BT Pad Ready"))
  }

  @Test
  fun discoveryParsers_extractRealCreatorImagesAndIgnoreBadges() {
    val md =
      """
      ![Build](https://img.shields.io/badge/build-passing-green)
      ![Gameplay](./screenshots/gameplay.png)
      <img src="https://example.com/banner.jpg" />
      """.trimIndent()

    val extracted =
      DiscoveryInference.extractReadmeImageUrls(
        markdownOrHtml = md,
        rawBaseUrl = "https://raw.githubusercontent.com/user/game/main",
      )
    assertEquals(2, extracted.size)
    assertTrue(extracted.contains("https://raw.githubusercontent.com/user/game/main/screenshots/gameplay.png"))
    assertTrue(extracted.contains("https://example.com/banner.jpg"))
    assertFalse(extracted.any { it.contains("shields.io") })
  }

  @Test
  fun discoveryParsers_parseItchXmlAndGeForceNowJsonCleanly() {
    val rss =
      """
      <rss><channel>
        <item>
          <title>Voxel Quest [Free]</title>
          <link>https://creator.itch.io/voxel-quest</link>
          <description>&lt;img src="https://img.itch.zone/aW1nLzEyMzQucG5n/original/x.png"/&gt; Action roguelike with gamepad support.</description>
        </item>
      </channel></rss>
      """.trimIndent()
    val itchItems = CatalogFeedParsers.parseItchRssXml(rss)
    assertEquals(1, itchItems.size)
    assertEquals("Voxel Quest [Free]", itchItems[0].title)
    assertEquals("https://img.itch.zone/aW1nLzEyMzQucG5n/original/x.png", itchItems[0].rssImageUrl)

    val gfnJson =
      """
      [
        {
          "id": "999",
          "title": "Sample Cloud Title",
          "publisher": "Indie Pub",
          "genres": ["Action", "Indie"],
          "store": "Steam",
          "steamUrl": "https://store.steampowered.com/app/12345",
          "status": "AVAILABLE",
          "isFullyOptimized": true
        }
      ]
      """.trimIndent()
    val stubs = CatalogFeedParsers.parseGeForceNowJson(gfnJson)
    assertEquals(1, stubs.size)
    assertEquals("12345", Regex("""/app/(\d+)""").find(stubs[0].steamUrl!!)?.groupValues?.getOrNull(1))
    assertNotNull(stubs.firstOrNull())
  }

  @Test
  fun optionalFilters_filterPlayStoreControllerPriceRatingAndStorage() {
    val catalog = testFixtures
    val onPlayOnly =
      PadVaultViewModel.applyFiltersAndSort(
        catalog,
        StoreFilterState(playStoreFilter = PlayStoreFilter.ON_GOOGLE_PLAY),
      )
    assertTrue(onPlayOnly.isNotEmpty())
    assertTrue(onPlayOnly.all { it.isOnGooglePlay })

    val anyController =
      PadVaultViewModel.applyFiltersAndSort(
        catalog,
        StoreFilterState(controllerFilter = ControllerFilter.ANY_CONTROLLER),
      )
    assertTrue(
      anyController.all {
        it.controllerSupport == ControllerSupport.FULL_BLUETOOTH ||
          it.controllerSupport == ControllerSupport.PARTIAL_CONTROLLER
      }
    )

    val underFive =
      PadVaultViewModel.applyFiltersAndSort(
        catalog,
        StoreFilterState(priceFilter = PriceFilter.UNDER_5),
      )
    assertTrue(underFive.all { it.priceCents <= 499 })

    val paidOnly =
      PadVaultViewModel.applyFiltersAndSort(
        catalog,
        StoreFilterState(priceFilter = PriceFilter.PAID_ONLY),
      )
    assertTrue(paidOnly.isNotEmpty())
    assertTrue(paidOnly.all { it.priceCents > 0 })

    val fourFivePlus =
      PadVaultViewModel.applyFiltersAndSort(
        catalog,
        StoreFilterState(minRatingFilter = MinRatingFilter.FOUR_FIVE_PLUS),
      )
    assertTrue(fourFivePlus.all { it.rating >= 4.5f })

    val compactOnly =
      PadVaultViewModel.applyFiltersAndSort(
        catalog,
        StoreFilterState(storageFilter = StorageSizeFilter.COMPACT_UNDER_500MB),
      )
    assertTrue(compactOnly.all { it.specs.estimatedTotalStorageMb <= 500 })
  }

  @Test
  fun multiStoreParsers_parseFDroidListingPlayStubsArchiveAndDeals() {
    val fdroidHtml =
      """
      <a class="package-header" href="/en/packages/org.example.padgame/">
        <img class="package-icon" src="/repo/org.example.padgame/en-US/icon.png" />
        <h4 class="package-name">Pad Dungeon</h4>
        <span class="package-summary">Offline roguelike with gamepad support</span>
      </a>
      """.trimIndent()
    val fdroidGames = CatalogFeedParsers.parseFDroidCategoryListingHtml(fdroidHtml)
    assertEquals(1, fdroidGames.size)
    assertEquals("Pad Dungeon", fdroidGames[0].title)
    assertTrue(fdroidGames[0].hasPictures)

    val playHtml =
      """
      <div>
        <a href="/store/apps/details?id=com.studio.controllerquest">
          <img src="https://play-lh.googleusercontent.com/abc123=w240" />
          <span class="DdYX5">Controller Quest</span>
        </a>
      </div>
      """.trimIndent()
    val playStubs = CatalogFeedParsers.parsePlayStoreListingStubs(playHtml)
    assertEquals(1, playStubs.size)
    assertEquals("Controller Quest", playStubs[0].title)
    assertTrue(playStubs[0].isOnGooglePlay)

    val archiveJson =
      """
      {
        "response": {
          "docs": [
            {
              "identifier": "retro_pad_2025",
              "title": "Retro Pad Blaster Android",
              "creator": "Homebrew Dev",
              "description": "Android arcade action game with controller support",
              "downloads": 420
            },
            {
              "identifier": "dos_only_2025",
              "title": "DOS Only Adventure",
              "creator": "PC Dev",
              "description": "Windows only desktop release, no android",
              "downloads": 120
            }
          ]
        }
      }
      """.trimIndent()
    val archiveGames = CatalogFeedParsers.parseArchiveOrgJson(archiveJson)
    assertEquals(1, archiveGames.size)
    assertEquals(SourcePlatform.ARCHIVE_ORG, archiveGames[0].primarySource)
    assertTrue(archiveGames[0].hasAndroidVersion)
    assertTrue(archiveGames[0].hasPictures)

    val cheapSharkJson =
      """
      [
        {
          "title": "Dead Cells",
          "dealID": "d123",
          "gameID": "999",
          "salePrice": "4.99",
          "normalPrice": "24.99",
          "savings": "80.0",
          "steamAppID": "588650",
          "thumb": "https://cdn.example.com/dc.jpg",
          "metacriticScore": "89"
        }
      ]
      """.trimIndent()
    val dealGames = CatalogFeedParsers.parseCheapSharkDealsJson(cheapSharkJson)
    assertEquals(1, dealGames.size)
    assertFalse(dealGames[0].hasAndroidVersion)
    assertTrue(
      PadVaultViewModel.applyFiltersAndSort(dealGames, StoreFilterState(), includeCloudGames = true).isEmpty()
    )
  }

  @Test
  fun ramAndStorageSorting_ordersBothDirectionsAccurately() {
    val ramLowHigh =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(sortOption = SortOption.RAM_LOW_HIGH),
      )
    for (i in 0 until ramLowHigh.size - 1) {
      assertTrue(ramLowHigh[i].specs.minRamGb <= ramLowHigh[i + 1].specs.minRamGb)
    }

    val ramHighLow =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(sortOption = SortOption.RAM_HIGH_LOW),
      )
    for (i in 0 until ramHighLow.size - 1) {
      assertTrue(ramHighLow[i].specs.recRamGb >= ramHighLow[i + 1].specs.recRamGb)
    }
    assertEquals("t2", ramHighLow.first().id)

    val storageSmallest =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(sortOption = SortOption.STORAGE_SMALLEST),
      )
    for (i in 0 until storageSmallest.size - 1) {
      assertTrue(
        storageSmallest[i].specs.estimatedTotalStorageMb <=
          storageSmallest[i + 1].specs.estimatedTotalStorageMb
      )
    }

    val storageLargest =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(sortOption = SortOption.STORAGE_LARGEST),
      )
    for (i in 0 until storageLargest.size - 1) {
      assertTrue(
        storageLargest[i].specs.estimatedTotalStorageMb >=
          storageLargest[i + 1].specs.estimatedTotalStorageMb
      )
    }
    assertEquals("t2", storageLargest.first().id)
  }

  @Test
  fun specIntensityFilter_handlesAllOnlyAndNone() {
    val all =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(specIntensityFilter = SpecIntensityFilter.ALL),
      )
    val onlyIntense =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(specIntensityFilter = SpecIntensityFilter.ONLY_INTENSE),
      )
    val noneIntense =
      PadVaultViewModel.applyFiltersAndSort(
        testFixtures,
        StoreFilterState(specIntensityFilter = SpecIntensityFilter.NONE_INTENSE),
      )

    assertTrue(onlyIntense.isNotEmpty())
    assertTrue(onlyIntense.all { it.isSpecIntense })
    assertTrue(noneIntense.isNotEmpty())
    assertTrue(noneIntense.none { it.isSpecIntense })
    assertEquals(all.size, onlyIntense.size + noneIntense.size)
  }

  @Test
  fun androidOnlyInvariant_excludesPcAndIosOnlyAndKeepsMultiplatformAndroid() {
    assertFalse(DiscoveryInference.isConfirmedAndroidRelease("New RPG - iOS only release"))
    assertFalse(DiscoveryInference.isConfirmedAndroidRelease("Retro Shooter (Windows only / Steam)"))
    assertFalse(DiscoveryInference.isConfirmedAndroidRelease("Desktop only build, not on Android"))
    assertTrue(DiscoveryInference.isConfirmedAndroidRelease("Available on Android, PC, and Linux"))

    val pcOnly =
      testFixtures.first().copy(
        id = "pc_only_1",
        hasAndroidVersion = false,
        supportedPlatforms = listOf("PC"),
      )
    val multiPlatformAndroid =
      testFixtures.first().copy(
        id = "multi_android_1",
        hasAndroidVersion = true,
        supportedPlatforms = listOf("Android", "PC", "Linux"),
      )

    val results =
      PadVaultViewModel.applyFiltersAndSort(
        source = testFixtures + pcOnly + multiPlatformAndroid,
        filters = StoreFilterState(),
        includeCloudGames = true,
      )

    assertFalse(results.any { it.id == "pc_only_1" })
    assertTrue(results.any { it.id == "multi_android_1" })
    assertTrue(results.all { it.hasAndroidVersion })
  }

  @Test
  fun randomGamePicker_prefersSmallerDevsAndExcludesCurrentWhenPossible() {
    val smallIndie = testFixtures.first { it.id == "t1" }
    val bigPublisher =
      testFixtures.first { it.id == "t2" }.copy(
        id = "mega_pub",
        isIndie = false,
        reviewCount = 50_000,
      )

    val rng = Random(42)
    var smallPicks = 0
    repeat(100) {
      val picked =
        PadVaultViewModel.pickRandomGameWithSmallDevPreference(
          games = listOf(smallIndie, bigPublisher),
          random = rng,
        )
      if (picked?.id == smallIndie.id) smallPicks++
    }
    assertTrue("Expected heavy small-dev bias, got $smallPicks/100", smallPicks >= 80)

    val rerolled =
      PadVaultViewModel.pickRandomGameWithSmallDevPreference(
        games = listOf(smallIndie, bigPublisher),
        excludeId = smallIndie.id,
        random = rng,
      )
    assertEquals(bigPublisher.id, rerolled?.id)
  }

  @Test
  fun multiGenreAndStyleFilters_andStyleSearchMatchAccurately() {
    val cozyRhythm =
      testFixtures.first { it.id == "t1" }.copy(
        id = "cozy_rhythm",
        title = "Lo-Fi Pastry Beat",
        genre = GameGenre.RHYTHM,
        styles = setOf(GameStyle.COZY_CHILL, GameStyle.HAND_DRAWN),
      )
    val darkSurvival =
      testFixtures.first { it.id == "t2" }.copy(
        id = "dark_survival",
        title = "Hollow Ash Survival",
        genre = GameGenre.SURVIVAL,
        isOfflinePlayable = true,
        styles = setOf(GameStyle.DARK_HORROR, GameStyle.OPEN_WORLD),
      )
    val pool = testFixtures + cozyRhythm + darkSurvival

    val multiGenre =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(selectedGenres = setOf(GameGenre.RHYTHM, GameGenre.SURVIVAL)),
      )
    assertEquals(setOf("cozy_rhythm", "dark_survival"), multiGenre.map { it.id }.toSet())

    val multiStyle =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(selectedStyles = setOf(GameStyle.COZY_CHILL)),
      )
    assertEquals(listOf("cozy_rhythm"), multiStyle.map { it.id })

    val searchByStyle =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(searchQuery = "Dark & Horror"),
      )
    assertTrue(searchByStyle.any { it.id == "dark_survival" })
  }

  @Test
  fun includeOnlineGamesToggle_controlsOnlineOnlyAndroidGamesSeparatelyFromCloud() {
    val offlineGame = testFixtures.first { it.id == "t1" }.copy(isOfflinePlayable = true, isCloudGame = false)
    val onlineOnlyGame =
      testFixtures.first { it.id == "t2" }.copy(
        id = "online_taptap_1",
        isOfflinePlayable = false,
        isCloudGame = false,
        primarySource = SourcePlatform.TAPTAP,
      )
    val cloudGame =
      testFixtures.first { it.id == "t3" }.copy(
        id = "cloud_1",
        isOfflinePlayable = false,
        isCloudGame = true,
      )
    val pool = listOf(offlineGame, onlineOnlyGame, cloudGame)

    val defaultLocalOnly =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(),
        includeCloudGames = false,
        includeOnlineGames = false,
      )
    assertEquals(listOf(offlineGame.id), defaultLocalOnly.map { it.id })

    val withOnlineEnabled =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(),
        includeCloudGames = false,
        includeOnlineGames = true,
      )
    assertEquals(setOf(offlineGame.id, onlineOnlyGame.id), withOnlineEnabled.map { it.id }.toSet())

    val offlineOnlyOverridesOnline =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(offlineOnly = true),
        includeCloudGames = false,
        includeOnlineGames = true,
      )
    assertEquals(listOf(offlineGame.id), offlineOnlyOverridesOnline.map { it.id })
  }

  @Test
  fun mobileHubParsers_parseTapTapMiniReviewUptodownQooAppAndApkPureWithPg13Gate() {
    val tapTapJson =
      """
      {
        "data": {
          "list": [
            {
              "app": {
                "id": 90210,
                "title": "Starlight Pixel Drift",
                "developers": [{"name": "Mocha Indie"}],
                "description": {"text": "Offline pixel art retro racing game for Android with Bluetooth controller support."},
                "tags": [{"value": "Racing"}, {"value": "Pixel Art"}, {"value": "Offline"}],
                "icon": {"url": "https://img.tapimg.com/starlight-icon.png"},
                "banner": {"url": "https://img.tapimg.com/starlight-banner.jpg"},
                "stat": {"rating": {"score": 9.2}, "review_count": 140}
              }
            },
            {
              "app": {
                "id": 99999,
                "title": "Blocked 18+ NSFW Title",
                "description": {"text": "Explicit adult hentai content"},
                "tags": [{"value": "NSFW"}]
              }
            }
          ]
        }
      }
      """.trimIndent()
    val tapTapGames = MobileHubParsers.parseTapTapApiJson(tapTapJson)
    assertEquals(1, tapTapGames.size)
    assertEquals(SourcePlatform.TAPTAP, tapTapGames.first().primarySource)
    assertEquals(GameGenre.RACING, tapTapGames.first().genre)
    assertTrue(tapTapGames.first().effectiveStyles.contains(GameStyle.PIXEL_ART))
    assertTrue(tapTapGames.first().isOfflinePlayable)
    assertTrue(tapTapGames.first().hasPictures)

    val tapTapHtml =
      """
      <div class="tap-app-item">
        <a href="/app/54321" title="Mecha Arena Online">
          <img src="https://img.tapimg.com/mecha.jpg" />
          <h3>Mecha Arena Online</h3>
          <span>PvP online shooter 3D anime</span>
        </a>
      </div>
      """.trimIndent()
    val tapTapHtmlGames = MobileHubParsers.parseTapTapHtml(tapTapHtml)
    assertEquals(1, tapTapHtmlGames.size)
    assertEquals(SourcePlatform.TAPTAP, tapTapHtmlGames.first().primarySource)
    assertEquals(GameGenre.SHOOTER, tapTapHtmlGames.first().genre)
    assertTrue(tapTapHtmlGames.first().isOnlineOnly)

    val miniReviewHtml =
      """
      <article class="game-card">
        <a href="/roguelike/ember-dungeon">
          <img src="https://minireview.io/images/ember.jpg" />
          <h3>Ember Dungeon</h3>
          <p>Offline pixel art roguelike with full controller support</p>
        </a>
      </article>
      """.trimIndent()
    val miniGames = MobileHubParsers.parseMiniReviewHtml(miniReviewHtml)
    assertEquals(1, miniGames.size)
    assertEquals(SourcePlatform.MINIREVIEW, miniGames.first().primarySource)
    assertEquals(GameGenre.ROGUELIKE, miniGames.first().genre)
    assertTrue(miniGames.first().isOfflinePlayable)

    val uptodownHtml =
      """
      <div class="item">
        <figure><img src="https://img.utdstc.com/icon/card-quest.png" /></figure>
        <div class="name"><a href="https://card-quest.en.uptodown.com/android">Card Quest Deckbuilder</a></div>
        <div class="description">Offline indie deckbuilder card game with hand-drawn art.</div>
      </div>
      """.trimIndent()
    val uptodownGames = MobileHubParsers.parseUptodownHtml(uptodownHtml, categoryHint = "indie")
    assertEquals(1, uptodownGames.size)
    assertEquals(SourcePlatform.UPTODOWN, uptodownGames.first().primarySource)
    assertEquals(GameGenre.CARD_DECKBUILDER, uptodownGames.first().genre)
    assertTrue(uptodownGames.first().effectiveStyles.contains(GameStyle.HAND_DRAWN))

    val qooAppHtml =
      """
      <li class="game-item">
        <a href="/en/app/77889" title="Azure Rhythm Live">
          <img src="https://assets.qoo-app.com/azure.jpg" />
          <h4>Azure Rhythm Live</h4>
          <p>Anime rhythm music online game</p>
        </a>
      </li>
      """.trimIndent()
    val qooGames = MobileHubParsers.parseQooAppHtml(qooAppHtml)
    assertEquals(1, qooGames.size)
    assertEquals(SourcePlatform.QOOAPP, qooGames.first().primarySource)
    assertEquals(GameGenre.RHYTHM, qooGames.first().genre)
    assertTrue(qooGames.first().effectiveStyles.contains(GameStyle.ANIME_CEL))

    val apkPureHtml =
      """
      <li class="grid-col">
        <a class="apk-item" href="/cozy-farm/com.indie.cozyfarm" data-dt-app="com.indie.cozyfarm" title="Cozy Farm Valley">
          <img data-original="https://image.winudf.com/cozyfarm.png" />
          <div class="p1">Cozy Farm Valley</div>
          <span>Relaxing cozy simulation farming game</span>
        </a>
      </li>
      """.trimIndent()
    val apkPureGames = MobileHubParsers.parseApkPureHtml(apkPureHtml, categoryHint = "indie")
    assertEquals(1, apkPureGames.size)
    assertEquals(SourcePlatform.APKPURE, apkPureGames.first().primarySource)
    assertEquals(GameGenre.SIMULATION, apkPureGames.first().genre)
    assertTrue(apkPureGames.first().effectiveStyles.contains(GameStyle.COZY_CHILL))
  }

  @Test
  fun priceRangeSidebarFiltersMinMaxAndUnboundedMax() {
    val pricedGames =
      listOf(
        testFixtures[0].copy(id = "free_game", priceCents = 0),
        testFixtures[1].copy(id = "five_dollar", priceCents = 499),
        testFixtures[2].copy(id = "twelve_dollar", priceCents = 1199),
        testFixtures[3].copy(id = "premium_game", priceCents = 3999),
      )

    // $0 - $0 keeps only free games
    val freeOnly =
      PadVaultViewModel.applyFiltersAndSort(
        source = pricedGames,
        filters = StoreFilterState(minPriceDollars = 0, maxPriceDollars = 0),
      )
    assertEquals(listOf("free_game"), freeOnly.map { it.id })

    // $2 - $10 keeps only $4.99
    val midRange =
      PadVaultViewModel.applyFiltersAndSort(
        source = pricedGames,
        filters = StoreFilterState(minPriceDollars = 2, maxPriceDollars = 10),
      )
    assertEquals(listOf("five_dollar"), midRange.map { it.id })

    // $10 - $30+ (unbounded max) keeps $11.99 and $39.99
    val tenAndUp =
      PadVaultViewModel.applyFiltersAndSort(
        source = pricedGames,
        filters = StoreFilterState(minPriceDollars = 10, maxPriceDollars = PRICE_RANGE_MAX_DOLLARS),
      )
    assertEquals(setOf("twelve_dollar", "premium_game"), tenAndUp.map { it.id }.toSet())
  }

  @Test
  fun languageInferenceAndMultiSelectLanguageFilterWork() {
    val jpLangs = DiscoveryInference.inferLanguages("日本語対応 アクション RPG Android", "Japan", SourcePlatform.QOOAPP)
    assertTrue(jpLangs.contains(GameLanguage.JAPANESE))

    val esLangs = DiscoveryInference.inferLanguages("Juego indie en Español con mando Bluetooth", "Spain", SourcePlatform.ITCH_IO)
    assertTrue(esLangs.contains(GameLanguage.SPANISH))

    val koArHiUk =
      DiscoveryInference.inferLanguages(
        "한국어 العربية हिन्दी Українська multilingual Android indie",
        "Global",
        SourcePlatform.EPIC_GAMES,
      )
    assertTrue(koArHiUk.contains(GameLanguage.KOREAN))
    assertTrue(koArHiUk.contains(GameLanguage.ARABIC))
    assertTrue(koArHiUk.contains(GameLanguage.HINDI))
    assertTrue(koArHiUk.contains(GameLanguage.UKRAINIAN))
    assertTrue(koArHiUk.contains(GameLanguage.ENGLISH))

    val multiLangCatalog =
      listOf(
        testFixtures[0].copy(
          id = "en_only",
          supportedLanguages = setOf(GameLanguage.ENGLISH),
        ),
        testFixtures[1].copy(
          id = "jp_en",
          supportedLanguages = setOf(GameLanguage.ENGLISH, GameLanguage.JAPANESE),
        ),
        testFixtures[2].copy(
          id = "es_fr",
          supportedLanguages = setOf(GameLanguage.SPANISH, GameLanguage.FRENCH),
        ),
      )

    val jpFiltered =
      PadVaultViewModel.applyFiltersAndSort(
        source = multiLangCatalog,
        filters = StoreFilterState(selectedLanguages = setOf(GameLanguage.JAPANESE)),
      )
    assertEquals(listOf("jp_en"), jpFiltered.map { it.id })

    val searchByNativeLabel =
      PadVaultViewModel.applyFiltersAndSort(
        source = multiLangCatalog,
        filters = StoreFilterState(searchQuery = "Español"),
      )
    assertEquals(listOf("es_fr"), searchByNativeLabel.map { it.id })
  }

  @Test
  fun epicGamesAndroidParsersEnforceAndroidAndPg13AndExtractMetadata() {
    val epicJson =
      """
      {
        "data": {
          "Catalog": {
            "searchStore": {
              "elements": [
                {
                  "id": "epic-001",
                  "title": "Dungeon Tea Quest",
                  "description": "Offline cozy pixel art roguelike with Bluetooth controller support for Android.",
                  "productSlug": "dungeon-tea-quest",
                  "seller": { "name": "Teacup Indie Studio" },
                  "platforms": ["Android"],
                  "categories": [{ "path": "games/mobile" }],
                  "tags": [{ "name": "Indie" }, { "name": "Android" }],
                  "keyImages": [{ "type": "Thumbnail", "url": "https://cdn1.epicgames.com/tea-quest.jpg" }],
                  "price": { "totalPrice": { "originalPrice": 599, "discountPrice": 399 } }
                },
                {
                  "id": "epic-pc-only",
                  "title": "Desktop Only Simulator",
                  "description": "Windows PC exclusive.",
                  "productSlug": "desktop-only",
                  "platforms": ["Windows"],
                  "categories": [{ "path": "games" }]
                },
                {
                  "id": "epic-nsfw",
                  "title": "Adult Hentai 18+ Android",
                  "description": "Explicit adult content for Android",
                  "productSlug": "adult-nsfw",
                  "platforms": ["Android"]
                }
              ]
            }
          }
        }
      }
      """.trimIndent()

    val epicGames = MobileHubParsers.parseEpicGamesAndroidJson(epicJson, requireExplicitAndroid = true)
    assertEquals(1, epicGames.size)
    val game = epicGames.first()
    assertEquals(SourcePlatform.EPIC_GAMES, game.primarySource)
    assertEquals(CreatorPaymentMethod.EPIC_GAMES_STORE, game.paymentMethod)
    assertEquals(399, game.priceCents)
    assertTrue(game.hasAndroidVersion)
    assertTrue(game.isIndie)
    assertEquals(GameGenre.ROGUELIKE, game.genre)
    assertTrue(game.supportedLanguages.contains(GameLanguage.ENGLISH))

    val epicHtml =
      """
      <article data-testid="offer-card">
        <a href="/en-US/p/starlight-racer-mobile">
          <img src="https://cdn1.epicgames.com/starlight-racer.png" />
          <h3>Starlight Racer Mobile</h3>
          <span>Arcade racing game for Android • $4.99</span>
        </a>
      </article>
      """.trimIndent()
    val htmlGames = MobileHubParsers.parseEpicGamesAndroidHtml(epicHtml)
    assertEquals(1, htmlGames.size)
    assertEquals(SourcePlatform.EPIC_GAMES, htmlGames.first().primarySource)
    assertEquals(GameGenre.RACING, htmlGames.first().genre)
    assertEquals(499, htmlGames.first().priceCents)
  }

  @Test
  fun googlePayAndPlayOrderHistoryParserExtractsGenresAndOrderCount() {
    val sampleGooglePayJson =
      """
      [
        {
          "orderId": "GPA.3311-2200-4455-10001",
          "totalPrice": "$6.99",
          "paymentMethod": "Google Pay Visa",
          "title": "Dead Cells: Indie Roguelike Metroidvania"
        },
        {
          "orderId": "GPA.3311-2200-4455-10002",
          "totalPrice": "$4.99",
          "paymentMethod": "Google Play Balance",
          "title": "Stardew Valley Cozy Farming Simulation"
        }
      ]
      """.trimIndent()

    val (genres, summary) = PersonalizationPreferences.parseGooglePlayAndPayExportText(sampleGooglePayJson)
    assertTrue(genres.contains(GameGenre.ROGUELIKE))
    assertTrue(genres.contains(GameGenre.METROIDVANIA))
    assertTrue(genres.contains(GameGenre.SIMULATION))
    assertTrue(summary.contains("Google Pay / Play Orders"))
  }

  @Test
  fun allFourteenThemesHavePlainEyeEaseOptionsActiveSpritesCreatorCreditsAndValidColorSchemes() {
    assertEquals(14, AppThemeMode.entries.size)
    val plainThemes = AppThemeMode.entries.filter { it.isPlainEyeEase }
    assertTrue("Expected at least 5 plain eye-ease themes, got ${plainThemes.size}", plainThemes.size >= 5)
    assertTrue(plainThemes.any { !it.isLightTheme }) // Dark eye-ease themes
    assertTrue(plainThemes.any { it.isLightTheme })  // Muted daylight eye-ease themes

    AppThemeMode.entries.forEach { mode ->
      assertTrue("Missing sprite scene title for $mode", mode.spriteSceneTitle.isNotBlank())
      assertTrue("Missing sprite creator name for $mode", mode.spriteCreatorName.isNotBlank())
      assertTrue("Sprite license must certify Non-AI for $mode", mode.spriteLicense.contains("Non-AI"))
      assertNotNull(colorSchemeForTheme(mode))
      val bundle = PixelSpriteCatalog.bundleFor(mode)
      assertTrue("Expected 4-frame primary sprite for $mode", bundle.primaryFrames.size >= 4)
      assertTrue("Expected animated companion sprite for $mode", bundle.companionFrames.size >= 2)
      assertTrue("Expected animated prop for $mode", bundle.propFrames.size >= 2)
    }
  }

  @Test
  fun gameSerializationRoundTripsAndroidGameAndRejectsNonAndroidOrInvalidJson() {
    val original =
      testFixtures.first().copy(
        id = "cache-test-01",
        title = "Cozy Tea Dungeon",
        isOfflinePlayable = true,
        controllerSupport = ControllerSupport.FULL_BLUETOOTH,
        genre = GameGenre.ROGUELIKE,
        styles = setOf(GameStyle.PIXEL_ART, GameStyle.COZY_CHILL),
        supportedLanguages = setOf(GameLanguage.ENGLISH, GameLanguage.JAPANESE),
        primarySource = SourcePlatform.ITCH_IO,
      )
    val json = GameSerialization.toJson(original)
    val decoded: LocalGame? = GameSerialization.fromJson(json)
    assertNotNull(decoded)
    assertEquals(original.id, decoded?.id)
    assertEquals(original.title, decoded?.title)
    assertEquals(original.genre, decoded?.genre)
    assertEquals(original.effectiveStyles, decoded?.effectiveStyles)
    assertEquals(original.effectiveLanguages, decoded?.effectiveLanguages)
    assertEquals(original.specs.minRamGb, decoded?.specs?.minRamGb)
    assertEquals(original.primarySource, decoded?.primarySource)

    val nonAndroid = original.copy(hasAndroidVersion = false)
    assertNull(GameSerialization.fromJson(GameSerialization.toJson(nonAndroid)))
    assertNull(GameSerialization.fromJson("{not-valid-json"))
  }

  @Test
  fun createCustomAndroidGameHandlesDirectApkAndOnlineStorefrontLinks() {
    val offlineApk =
      PadVaultViewModel.createCustomAndroidGame(
        title = "Pocket Baker Quest",
        developer = "Mochi Byte Studio",
        creatorUrl = "https://example.org/releases/pocket-baker-v1.apk",
        genre = GameGenre.PLATFORMER,
        style = GameStyle.PIXEL_ART,
        language = GameLanguage.ENGLISH,
        source = SourcePlatform.ITCH_IO,
        controllerSupport = ControllerSupport.FULL_BLUETOOTH,
        isOfflinePlayable = true,
        priceDollarsText = "0",
        minRamGb = 2,
        storageMb = 180,
      )
    assertTrue(offlineApk.hasAndroidVersion)
    assertTrue(offlineApk.isOfflinePlayable)
    assertEquals("https://example.org/releases/pocket-baker-v1.apk", offlineApk.downloadAssetUrl)
    assertEquals("pocket-baker-v1.apk", offlineApk.downloadFileName)
    assertEquals(0, offlineApk.priceCents)
    assertEquals(2, offlineApk.specs.minRamGb)
    assertEquals(180, offlineApk.specs.storageMb)

    val epicOnline =
      PadVaultViewModel.createCustomAndroidGame(
        title = "Starlight Arena Mobile",
        developer = "Nova Dev",
        creatorUrl = "https://store.epicgames.com/p/starlight-arena",
        genre = GameGenre.ACTION,
        style = GameStyle.STYLIZED_3D,
        language = GameLanguage.JAPANESE,
        source = SourcePlatform.EPIC_GAMES,
        controllerSupport = ControllerSupport.PARTIAL_CONTROLLER,
        isOfflinePlayable = false,
        priceDollarsText = "4.99",
        minRamGb = 4,
        storageMb = 950,
      )
    assertTrue(epicOnline.isOnlineOnly)
    assertNull(epicOnline.downloadAssetUrl)
    assertEquals(499, epicOnline.priceCents)
    assertEquals(CreatorPaymentMethod.EPIC_GAMES_STORE, epicOnline.paymentMethod)
    assertTrue(epicOnline.supportedLanguages.contains(GameLanguage.JAPANESE))
  }

  @Test
  fun shareGameDetailsTextIncludesTitleSpecsOfflineStatusAndLinks() {
    val game =
      testFixtures.first().copy(
        id = "share-01",
        title = "Lantern Hollow",
        isOfflinePlayable = true,
        controllerSupport = ControllerSupport.FULL_BLUETOOTH,
        genre = GameGenre.METROIDVANIA,
        primarySource = SourcePlatform.TAPTAP,
        playStoreUrl = "https://play.google.com/store/apps/details?id=com.example.lantern",
      )
    val text = AndroidSystemLinks.buildShareText(game)
    assertTrue(text.contains("Lantern Hollow"))
    assertTrue(text.contains("Specs:"))
    assertTrue(text.contains("Offline Playable"))
    assertTrue(text.contains("TapTap"))
    assertTrue(text.contains("https://play.google.com/store/apps/details?id=com.example.lantern"))
  }

  @Test
  fun selectingGooglePlay_includesAllPlayStoreGamesEvenOnlineOnesUnlessOfflineOnlyIsActive() {
    val offlinePlay =
      testFixtures.first { it.id == "t1" }.copy(
        id = "gp_offline",
        isOfflinePlayable = true,
        primarySource = SourcePlatform.GOOGLE_PLAY,
        alsoOnGooglePlay = true,
      )
    val onlinePlay =
      testFixtures.first { it.id == "t2" }.copy(
        id = "gp_online",
        isOfflinePlayable = false,
        isCloudGame = false,
        primarySource = SourcePlatform.GOOGLE_PLAY,
        alsoOnGooglePlay = true,
      )
    val crossLinkedPlay =
      testFixtures.first { it.id == "t3" }.copy(
        id = "gp_crosslinked",
        isOfflinePlayable = false,
        isCloudGame = false,
        primarySource = SourcePlatform.APPBRAIN,
        additionalSources = emptySet(),
        alsoOnGooglePlay = false,
        playStoreUrl = "https://play.google.com/store/apps/details?id=com.example.crosslinked",
      )
    val nonPlayOnline =
      testFixtures.first { it.id == "t3" }.copy(
        id = "non_play_online",
        isOfflinePlayable = false,
        isCloudGame = false,
        primarySource = SourcePlatform.TAPTAP,
        alsoOnGooglePlay = false,
        playStoreUrl = null,
      )
    val pool = listOf(offlinePlay, onlinePlay, crossLinkedPlay, nonPlayOnline)

    // With default source (no Play filter) & includeOnlineGames = false, only offlinePlay shows
    val defaultFiltered =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(),
        includeOnlineGames = false,
      )
    assertEquals(listOf("gp_offline"), defaultFiltered.map { it.id })

    // Selecting Google Play source shows ALL Play Store titles (offline, online, and playStoreUrl-linked)
    val playSourceSelected =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(selectedSource = SourcePlatform.GOOGLE_PLAY),
        includeOnlineGames = false,
      )
    assertEquals(
      setOf("gp_offline", "gp_online", "gp_crosslinked"),
      playSourceSelected.map { it.id }.toSet(),
    )

    // Selecting PlayStoreFilter.ON_GOOGLE_PLAY also shows ALL Play Store titles
    val playFilterSelected =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(playStoreFilter = PlayStoreFilter.ON_GOOGLE_PLAY),
        includeOnlineGames = false,
      )
    assertEquals(
      setOf("gp_offline", "gp_online", "gp_crosslinked"),
      playFilterSelected.map { it.id }.toSet(),
    )

    // Explicit offlineOnly toggle still restricts to offline even with Google Play selected
    val playPlusOfflineOnly =
      PadVaultViewModel.applyFiltersAndSort(
        source = pool,
        filters = StoreFilterState(selectedSource = SourcePlatform.GOOGLE_PLAY, offlineOnly = true),
        includeOnlineGames = false,
      )
    assertEquals(listOf("gp_offline"), playPlusOfflineOnly.map { it.id })
  }

  @Test
  fun extraHubParsers_parseNewAndroidSitesAndEnforcePg13AndPlayLinks() {
    val itchHtml =
      """
      <div class="game_cell">
        <a class="title game_link" href="https://bakerydev.itch.io/sugar-knights">Sugar Knights</a>
        <div class="game_author"><a href="https://bakerydev.itch.io">Bakery Dev</a></div>
        <div class="game_text">Offline Android pixel platformer with controller support.</div>
        <div class="game_genre">Platformer</div>
        <div class="price_value">$2.99</div>
        <img data-lazy_src="https://img.itch.zone/sugarknights.png" />
      </div>
      """.trimIndent()
    val itchGames = ExtraHubParsers.parseItchBrowseHtml(itchHtml)
    assertEquals(1, itchGames.size)
    assertEquals(SourcePlatform.ITCH_IO, itchGames.first().primarySource)
    assertEquals(299, itchGames.first().priceCents)

    val aptoideJson =
      """
      {
        "datalist": {
          "list": [
            {
              "package": "com.indie.teaquest",
              "name": "Tea Quest RPG",
              "uname": "tea-quest-rpg",
              "size": 104857600,
              "developer": { "name": "Cozy Leaf Studio" },
              "icon": "https://pool.img.aptoide.com/teaquest/icon.png",
              "stats": { "downloads": 1200, "rating": { "avg": 4.7 } }
            }
          ]
        }
      }
      """.trimIndent()
    val aptoideGames = ExtraHubParsers.parseAptoideListJson(aptoideJson)
    assertEquals(1, aptoideGames.size)
    assertEquals(SourcePlatform.APTOIDE, aptoideGames.first().primarySource)
    assertTrue(aptoideGames.first().isOnGooglePlay)

    val appBrainHtml =
      """
      <div class="browse-app">
        <a href="/app/pixel-dungeon/com.watabou.pixeldungeon">
          <img src="https://cdn.appbrain.com/pd.png" />
          <div class="browse-app-title">Pixel Dungeon</div>
        </a>
        <span>Offline roguelike adventure</span>
      </div>
      """.trimIndent()
    val appBrainGames = ExtraHubParsers.parseAppBrainHtml(appBrainHtml, categoryHint = "roguelike")
    assertEquals(1, appBrainGames.size)
    assertEquals(SourcePlatform.APPBRAIN, appBrainGames.first().primarySource)
    assertTrue(appBrainGames.first().isOnGooglePlay)
    assertEquals(
      "https://play.google.com/store/apps/details?id=com.watabou.pixeldungeon",
      appBrainGames.first().playStoreUrl,
    )

    val apkComboHtml =
      """
      <a class="l_item" href="/cozy-kart/com.indie.cozykart/" title="Cozy Kart">
        <img src="https://cdn.apkcombo.com/cozykart.png" />
        <span class="name">Cozy Kart</span>
        <span>Arcade racing game</span>
      </a>
      """.trimIndent()
    val apkComboGames = ExtraHubParsers.parseApkComboHtml(apkComboHtml, categoryHint = "racing")
    assertEquals(1, apkComboGames.size)
    assertEquals(SourcePlatform.APKCOMBO, apkComboGames.first().primarySource)
    assertTrue(apkComboGames.first().isOnGooglePlay)

    val apkMirrorHtml =
      """
      <div class="appRow">
        <a class="fontBlack" href="/apk/indie-studio/drift-pad/drift-pad-1-0-release/">Drift Pad</a>
        <a class="byDeveloper" href="/apk/indie-studio/">Indie Studio</a>
      </div>
      """.trimIndent()
    val apkMirrorGames = ExtraHubParsers.parseApkMirrorHtml(apkMirrorHtml)
    assertEquals(1, apkMirrorGames.size)
    assertEquals(SourcePlatform.APKMIRROR, apkMirrorGames.first().primarySource)

    val indieDbHtml =
      """
      <div class="row rowcontent">
        <h4><a href="/games/lantern-rogue">Lantern Rogue</a></h4>
        <p>Pixel art roguelike for Android with Bluetooth controller support.</p>
      </div>
      """.trimIndent()
    val indieDbGames = ExtraHubParsers.parseIndieDbAndroidHtml(indieDbHtml)
    assertEquals(1, indieDbGames.size)
    assertEquals(SourcePlatform.INDIEDB, indieDbGames.first().primarySource)

    val pocketGamerHtml =
      """
      <article class="game">
        <a href="/games/081234/starlit-metroid/">
          <h3>Starlit Metroid</h3>
        </a>
        <span>Offline Android metroidvania action</span>
      </article>
      """.trimIndent()
    val pgGames = ExtraHubParsers.parsePocketGamerHtml(pocketGamerHtml)
    assertEquals(1, pgGames.size)
    assertEquals(SourcePlatform.POCKET_GAMER, pgGames.first().primarySource)

    val droidGamersHtml =
      """
      <article>
        <h2><a href="https://www.droidgamers.com/news/pocket-brawler-android/">Pocket Brawler Launches on Android</a></h2>
        <p>Cozy indie fighting game <a href="https://play.google.com/store/apps/details?id=com.indie.pocketbrawler">Get it on Play</a></p>
      </article>
      """.trimIndent()
    val dgGames = ExtraHubParsers.parseDroidGamersHtml(droidGamersHtml)
    assertEquals(1, dgGames.size)
    assertEquals(SourcePlatform.DROIDGAMERS, dgGames.first().primarySource)
    assertTrue(dgGames.first().isOnGooglePlay)
  }

  @Test
  fun batchPagination_loads50AtATimeAndExpandsDisplayedGames() {
    assertEquals(50, PadVaultViewModel.STORE_LOAD_BATCH_SIZE)

    val manyGames =
      (1..125).map { idx ->
        testFixtures.first().copy(
          id = "batch_$idx",
          title = "Android Game #$idx",
        )
      }

    val initialState = PadVaultUiState(filteredGames = manyGames)
    assertEquals(50, initialState.visibleGameLimit)
    assertEquals(50, initialState.displayedGames.size)
    assertTrue(initialState.hasMoreLocalGames)

    val secondLimit =
      PadVaultViewModel.nextVisibleBatchLimit(
        currentLimit = initialState.visibleGameLimit,
        totalMatching = manyGames.size,
      )
    assertEquals(100, secondLimit)
    val secondState = initialState.copy(visibleGameLimit = secondLimit)
    assertEquals(100, secondState.displayedGames.size)
    assertTrue(secondState.hasMoreLocalGames)

    val thirdLimit =
      PadVaultViewModel.nextVisibleBatchLimit(
        currentLimit = secondState.visibleGameLimit,
        totalMatching = manyGames.size,
      )
    assertEquals(150, thirdLimit)
    val thirdState = secondState.copy(visibleGameLimit = thirdLimit)
    assertEquals(125, thirdState.displayedGames.size)
    assertFalse(thirdState.hasMoreLocalGames)
  }

  @Test
  fun pureAndroidGameFilter_rejectsModsCheatsToolsAndExtractsCleanGitHubApks() {
    // Rejects mods, mod menus, cheats, trainers, save editors, companions, SDKs, and emulators
    assertFalse(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "BlockCraft Mod Menu APK",
        bodyText = "Unlimited coins mod apk for Android",
        requirePositiveGameSignal = true,
      )
    )
    assertFalse(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Dungeon Quest Mod",
        bodyText = "Minecraft mod and texture pack installer",
        requirePositiveGameSignal = true,
      )
    )
    assertFalse(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "GBA Emulator Android",
        bodyText = "Play retro ROMs with this Android emulator",
        requirePositiveGameSignal = true,
      )
    )
    assertFalse(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Pixel Engine SDK",
        bodyText = "Open source 2D game engine boilerplate and tutorial for Android",
        requirePositiveGameSignal = true,
      )
    )
    assertFalse(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Save Editor & Cheat Trainer",
        bodyText = "Android patcher and auto clicker tool",
        requirePositiveGameSignal = true,
      )
    )
    assertFalse(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Open Notes Utility",
        bodyText = "Lightweight markdown notepad app for Android",
        requirePositiveGameSignal = true,
      )
    )

    // Keeps real playable Android games (including safe words like "modern" or "game mode")
    assertTrue(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Shattered Pixel Dungeon",
        bodyText = "Traditional roguelike RPG Android game with modern touch & gamepad controls",
        topics = listOf("android-game", "roguelike"),
        requirePositiveGameSignal = true,
      )
    )
    assertTrue(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Skyline Drift Arcade",
        bodyText = "Offline racing game with story mode and no mods required",
        requirePositiveGameSignal = true,
      )
    )

    // GitHub releases HTML extracts real .apk releases and rejects mod/cheat APKs
    val releasesHtml =
      """
      <div>
        <include-fragment src="/indie/sky-knight/releases/expanded_assets/v1.4.0"></include-fragment>
        <a href="/indie/sky-knight/releases/download/v1.4.0/sky-knight-debug.apk">sky-knight-debug.apk</a>
        <a href="/indie/sky-knight/releases/download/v1.4.0/sky-knight-universal-release.apk">sky-knight-universal-release.apk</a>
        <a href="/indie/sky-knight/releases/download/v1.4.0/sky-knight-mod-menu.apk">sky-knight-mod-menu.apk</a>
      </div>
      """.trimIndent()
    val expanded = DiscoveryInference.extractGitHubExpandedAssetsUrls(releasesHtml)
    assertEquals(1, expanded.size)
    assertTrue(expanded.first().endsWith("/releases/expanded_assets/v1.4.0"))

    val assets = DiscoveryInference.extractGitHubApkAssetsFromHtml(releasesHtml)
    assertEquals(2, assets.size)
    assertFalse(assets.any { it.name.contains("mod-menu") })
    assertEquals("sky-knight-universal-release.apk", assets.first().name)

    // LocalGame.hasDirectApk + Priority sort tie-breaker favors direct APK builds
    val noApkGame = testFixtures.first { it.id == "t1" }.copy(id = "no_apk", downloadAssetUrl = null)
    val apkGame =
      testFixtures.first { it.id == "t1" }.copy(
        id = "with_apk",
        downloadAssetUrl = "https://github.com/indie/sky-knight/releases/download/v1.4.0/sky-knight-universal-release.apk",
        downloadFileName = "sky-knight-universal-release.apk",
      )
    assertFalse(noApkGame.hasDirectApk)
    assertTrue(apkGame.hasDirectApk)
    val sorted = PadVaultViewModel.applyFiltersAndSort(listOf(noApkGame, apkGame), StoreFilterState())
    assertEquals("with_apk", sorted.first().id)
  }

  @Test
  fun gameplayVideoExtractionAndFilter_supportsPlayTrailerItchSteamTapTapAndWithVideoFilter() {
    // 1. Google Play yt:movie data-trailer-url extraction
    val playHtml =
      """
      <html>
        <head><meta property="og:image" content="https://play-lh.googleusercontent.com/cover.png" /></head>
        <body>
          <h1 itemprop="name">Lantern Spire</h1>
          <a href="/store/apps/dev?id=123">Cozy Forge</a>
          <meta name="description" content="Offline roguelike Android adventure." />
          <button data-trailer-url="https://play.google.com/video/lava/web/player/yt:movie:dQw4w9WgXcQ?autoplay=1&embed=play">Play trailer</button>
        </body>
      </html>
      """.trimIndent()
    val playGame = CatalogFeedParsers.parsePlayStoreDetailsHtml("com.cozy.lanternspire", playHtml)
    assertNotNull(playGame)
    assertTrue(playGame!!.hasGameplayVideo)
    assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", playGame.primaryGameplayVideoUrl)
    assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", playGame.gameplayVideoThumbnailUrl)

    // 2. Itch.io YouTube iframe + direct MP4 extraction
    val itchHtml =
      """
      <html>
        <body>
          <div class="formatted_description">Offline Android pixel platformer!</div>
          <iframe src="https://www.youtube.com/embed/abcDEF12345"></iframe>
          <video><source src="https://cdn.example.org/gameplay/demo.mp4" type="video/mp4" /></video>
        </body>
      </html>
      """.trimIndent()
    val itchGame =
      CatalogFeedParsers.parseItchGamePage(
        html = itchHtml,
        stub = ItchFeedStub("Mocha Hop", "https://dev.itch.io/mocha-hop", "Android platformer", "MochaDev", null, null),
      )
    assertEquals(2, itchGame.gameplayVideoUrls.size)
    assertTrue(itchGame.gameplayVideoUrls.contains("https://www.youtube.com/watch?v=abcDEF12345"))
    assertTrue(itchGame.gameplayVideoUrls.contains("https://cdn.example.org/gameplay/demo.mp4"))

    // 3. Steam / GeForce NOW movies JSON extraction
    val steamJson =
      """
      {
        "12345": {
          "success": true,
          "data": {
            "name": "Cloud Knight",
            "is_free": false,
            "short_description": "Action RPG on cloud.",
            "developers": ["Sky Dev"],
            "header_image": "https://cdn.akamai.steamstatic.com/header.jpg",
            "movies": [
              {
                "thumbnail": "http://cdn.akamai.steamstatic.com/movie_thumb.jpg",
                "mp4": { "480": "http://cdn.akamai.steamstatic.com/trailer480.mp4" }
              }
            ]
          }
        }
      }
      """.trimIndent()
    val gfnGame =
      CatalogFeedParsers.parseSteamAppDetailsForCloudGame(
        appId = "12345",
        json = steamJson,
        gfnStub = GeForceNowStub("g1", "Cloud Knight", "Sky Dev", listOf("Action"), "Steam", "https://store.steampowered.com/app/12345", true),
      )
    assertNotNull(gfnGame)
    assertTrue(gfnGame!!.hasGameplayVideo)
    assertEquals("https://cdn.akamai.steamstatic.com/trailer480.mp4", gfnGame.primaryGameplayVideoUrl)
    assertEquals("https://cdn.akamai.steamstatic.com/movie_thumb.jpg", gfnGame.gameplayVideoThumbnailUrl)

    // 4. TapTap API JSON video extraction
    val tapTapVideoJson =
      """
      {
        "data": {
          "list": [
            {
              "app": {
                "id": 77112,
                "title": "Biscuit Kart",
                "developers": [{"name": "Oven Works"}],
                "description": {"text": "Offline Android arcade racing game."},
                "video": {
                  "play_url": "https://video.tapimg.com/biscuit-kart-gameplay.mp4",
                  "cover": {"url": "https://img.tapimg.com/biscuit-cover.jpg"}
                }
              }
            }
          ]
        }
      }
      """.trimIndent()
    val tapTapGames = MobileHubParsers.parseTapTapApiJson(tapTapVideoJson)
    assertEquals(1, tapTapGames.size)
    assertTrue(tapTapGames.first().hasGameplayVideo)
    assertEquals("https://video.tapimg.com/biscuit-kart-gameplay.mp4", tapTapGames.first().primaryGameplayVideoUrl)

    // 5. PictureFilter.WITH_VIDEO filter + Moshi serialization round-trip
    val noVideoGame = testFixtures.first { it.id == "t1" }.copy(id = "no_vid", gameplayVideoUrls = emptyList())
    val withVideoGame =
      testFixtures.first { it.id == "t1" }.copy(
        id = "has_vid",
        gameplayVideoUrls = listOf("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
        gameplayVideoThumbnailUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
      )
    val videoOnly =
      PadVaultViewModel.applyFiltersAndSort(
        source = listOf(noVideoGame, withVideoGame),
        filters = StoreFilterState(pictureFilter = PictureFilter.WITH_VIDEO),
      )
    assertEquals(listOf("has_vid"), videoOnly.map { it.id })

    val roundTripped = GameSerialization.fromJson(GameSerialization.toJson(withVideoGame))
    assertNotNull(roundTripped)
    assertEquals(withVideoGame.gameplayVideoUrls, roundTripped?.gameplayVideoUrls)
    assertEquals(withVideoGame.gameplayVideoThumbnailUrl, roundTripped?.gameplayVideoThumbnailUrl)
  }

  @Test
  fun liveDiscoveryGuards_capGitHubBooleanOperatorsAndCleanLiveHubFeeds() {
    // GitHub Search API rejects queries with more than 5 AND/OR/NOT operators
    val booleanOpRegex = Regex("""\b(?:AND|OR|NOT)\b""")
    listOf("", "roguelike", "pixel art").forEach { search ->
      listOf(1, 2, 3).forEach { page ->
        val queries = MultiSourceDiscoveryClient.buildGitHubQueries(search, page)
        assertTrue(queries.isNotEmpty())
        queries.forEach { q ->
          val opCount = booleanOpRegex.findAll(q).count()
          assertTrue("GitHub query exceeded 5 boolean operators ($opCount): $q", opCount <= 5)
        }
      }
    }

    // Engine credit allowed, standalone engine rejected
    assertTrue(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Lantern Quest",
        bodyText = "Offline roguelike RPG Android game built with Godot game engine",
        requirePositiveGameSignal = true,
      )
    )
    assertFalse(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Open 2D Game Engine",
        bodyText = "A lightweight 2D game engine for Android developers",
        requirePositiveGameSignal = true,
      )
    )

    // APKCombo excludes its own self-promo package
    val apkComboSelfPromoHtml =
      """
      <a class="l_item" href="/apkcombo-installer/com.apkcombo.app/" title="APKCombo Installer"><span class="name">APKCombo</span></a>
      <a class="l_item" href="/star-dash/com.indie.stardash/" title="Star Dash"><span class="name">Star Dash</span></a>
      """.trimIndent()
    val comboGames = ExtraHubParsers.parseApkComboHtml(apkComboSelfPromoHtml)
    assertEquals(1, comboGames.size)
    assertEquals("Star Dash", comboGames.first().title)

    // Pocket Gamer RSS drops iOS-only headlines lacking Android
    val pgRssXml =
      """
      <rss><channel>
        <item>
          <title>Apple Arcade exclusive puzzle drops on iPhone only</title>
          <link>https://www.pocketgamer.com/apple-only/1/</link>
          <description>Only for iOS and iPad subscribers.</description>
        </item>
        <item>
          <title>Pixel Cavern launches on Android today</title>
          <link>https://www.pocketgamer.com/pixel-cavern/2/</link>
          <description>Offline roguelike action on Android devices.</description>
        </item>
      </channel></rss>
      """.trimIndent()
    val pgGames = ExtraHubParsers.parsePocketGamerRssXml(pgRssXml)
    assertEquals(1, pgGames.size)
    assertTrue(pgGames.first().title.contains("Pixel Cavern"))
  }

  @Test
  fun androidIcuRegexSafety_noUnboundedLookbehindsAndEncodedVideoExtraction() {
    // Android's ICU4C regex engine throws PatternSyntaxException (U_REGEX_LOOK_BEHIND_LIMIT)
    // if '*' or '+' appears inside a lookbehind (?<=...) or (?<!...). Verify all DiscoveryInference
    // static Regex patterns are strictly ICU4C-safe so DiscoveryInference.<clinit> never fails on Android.
    val lookbehindWithUnboundedQuantifier = Regex("""\(\?<[=!][^)]*[*+]""")
    DiscoveryInference::class.java.declaredFields.forEach { field ->
      field.isAccessible = true
      val value = field.get(DiscoveryInference)
      val patterns =
        when (value) {
          is Regex -> listOf(value.pattern)
          is List<*> -> value.filterIsInstance<Regex>().map { it.pattern }
          else -> emptyList()
        }
      patterns.forEach { pattern ->
        assertFalse(
          "Regex '${field.name}' contains an unbounded lookbehind that crashes Android ICU4C: $pattern",
          lookbehindWithUnboundedQuantifier.containsMatchIn(pattern),
        )
      }
    }

    // Benign negation phrases pass, actual mods/emulators are rejected
    assertTrue(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Pocket Cavern",
        bodyText = "Pure native indie roguelike, not an android emulator and playable without mods.",
      )
    )
    assertTrue(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Classic Pixel Runner",
        bodyText = "Pure offline game with no mod required.",
      )
    )
    assertFalse(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Fast GBA Emulator",
        bodyText = "Play retro ROMs with this gba emulator.",
      )
    )
    assertFalse(
      DiscoveryInference.isPureAndroidGameNotMod(
        title = "Block Craft Mod APK",
        bodyText = "Unlimited coins mod menu for Android.",
      )
    )

    // Encoded Play Store yt%3Amovie%3A and i.ytimg.com trailer thumbnail IDs extract cleanly
    val encodedPlayHtml =
      """
      <script>
        ["https://play.google.com/video/lava/web/player/yt%3Amovie%3AXyZ12345678?autoplay=1",
         "https://i.ytimg.com/vi/AbC98765432/hqdefault.jpg"]
      </script>
      """.trimIndent()
    val extractedVideos = DiscoveryInference.extractGameplayVideoUrls(encodedPlayHtml, "https://play.google.com")
    assertTrue(extractedVideos.contains("https://www.youtube.com/watch?v=XyZ12345678"))
    assertTrue(extractedVideos.contains("https://www.youtube.com/watch?v=AbC98765432"))
  }
}

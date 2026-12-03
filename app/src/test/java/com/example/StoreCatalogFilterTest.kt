package com.example

import com.example.data.PersonalizationSettings
import com.example.hardware.ConnectedController
import com.example.hardware.DeviceHardwareProfile
import com.example.model.AdsFilter
import com.example.model.ContentRating
import com.example.model.ContentRatingFilter
import com.example.model.ControllerSupport
import com.example.model.CreatorPaymentMethod
import com.example.model.DimensionFilter
import com.example.model.GachaFilter
import com.example.model.GameDimension
import com.example.model.GameGenre
import com.example.model.GameSpecs
import com.example.model.IapFilter
import com.example.model.LocalGame
import com.example.model.OrientationFilter
import com.example.model.PictureFilter
import com.example.model.PixelArtFilter
import com.example.model.ScreenOrientationMode
import com.example.model.SortOption
import com.example.model.SourcePlatform
import com.example.network.CatalogFeedParsers
import com.example.network.DiscoveryInference
import com.example.ui.PadVaultViewModel
import com.example.ui.StoreFilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
}

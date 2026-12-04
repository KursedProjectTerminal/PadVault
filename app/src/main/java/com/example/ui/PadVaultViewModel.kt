package com.example.ui

import android.app.Application
import android.content.Context
import android.hardware.input.InputManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VoiceRecorderState
import com.example.audio.VoiceReviewManager
import com.example.data.GameUserState
import com.example.data.PersonalizationPreferences
import com.example.data.PersonalizationSettings
import com.example.data.VaultRepository
import com.example.data.local.VaultDatabase
import com.example.download.DownloadDestination
import com.example.download.DownloadFolderManager
import com.example.download.DownloadProgressState
import com.example.hardware.CheckStatus
import com.example.hardware.DeviceHardwareChecker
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
import com.example.model.GameReview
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
import com.example.network.DiscoveryInference
import com.example.network.MultiSourceDiscoveryClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

enum class StoreTab(val label: String) {
  STORE("Store"),
  RANDOM("Sweet Spin"),
  SPECS("Specs Lab"),
  VAULT("My Stash"),
}

data class RecommendationMatch(
  val game: LocalGame,
  val score: Int,
  val reasonSummary: String,
)

const val PRICE_RANGE_MAX_DOLLARS = 30

data class StoreFilterState(
  val searchQuery: String = "",
  val offlineOnly: Boolean = false,
  val btControllerOnly: Boolean = false,
  val indieOnly: Boolean = false,
  val freeOnly: Boolean = false,
  val hideRegionLocked: Boolean = false,
  val notOnGooglePlayOnly: Boolean = false,
  val playStoreFilter: PlayStoreFilter = PlayStoreFilter.ALL,
  val controllerFilter: ControllerFilter = ControllerFilter.ALL,
  val priceFilter: PriceFilter = PriceFilter.ALL,
  val minPriceDollars: Int = 0,
  val maxPriceDollars: Int = PRICE_RANGE_MAX_DOLLARS,
  val minRatingFilter: MinRatingFilter = MinRatingFilter.ALL,
  val storageFilter: StorageSizeFilter = StorageSizeFilter.ALL,
  val pictureFilter: PictureFilter = PictureFilter.ALL,
  val dimensionFilter: DimensionFilter = DimensionFilter.ALL,
  val orientationFilter: OrientationFilter = OrientationFilter.ALL,
  val contentRatingFilter: ContentRatingFilter = ContentRatingFilter.ALL_PG13,
  val pixelArtFilter: PixelArtFilter = PixelArtFilter.ALL,
  val gachaFilter: GachaFilter = GachaFilter.ALL,
  val iapFilter: IapFilter = IapFilter.ALL,
  val adsFilter: AdsFilter = AdsFilter.ALL,
  val specIntensityFilter: SpecIntensityFilter = SpecIntensityFilter.ALL,
  val selectedSource: SourcePlatform? = null,
  val selectedGenre: GameGenre? = null,
  val selectedGenres: Set<GameGenre> = emptySet(),
  val selectedStyles: Set<GameStyle> = emptySet(),
  val selectedLanguages: Set<GameLanguage> = emptySet(),
  val sortOption: SortOption = SortOption.PRIORITY,
) {
  val hasCustomPriceRange: Boolean
    get() = minPriceDollars > 0 || maxPriceDollars < PRICE_RANGE_MAX_DOLLARS

  val hasActiveFilters: Boolean
    get() =
      searchQuery.isNotBlank() ||
        offlineOnly ||
        btControllerOnly ||
        indieOnly ||
        freeOnly ||
        hideRegionLocked ||
        notOnGooglePlayOnly ||
        playStoreFilter != PlayStoreFilter.ALL ||
        controllerFilter != ControllerFilter.ALL ||
        priceFilter != PriceFilter.ALL ||
        hasCustomPriceRange ||
        minRatingFilter != MinRatingFilter.ALL ||
        storageFilter != StorageSizeFilter.ALL ||
        pictureFilter != PictureFilter.ALL ||
        dimensionFilter != DimensionFilter.ALL ||
        orientationFilter != OrientationFilter.ALL ||
        contentRatingFilter != ContentRatingFilter.ALL_PG13 ||
        pixelArtFilter != PixelArtFilter.ALL ||
        gachaFilter != GachaFilter.ALL ||
        iapFilter != IapFilter.ALL ||
        adsFilter != AdsFilter.ALL ||
        specIntensityFilter != SpecIntensityFilter.ALL ||
        selectedSource != null ||
        selectedGenre != null ||
        selectedGenres.isNotEmpty() ||
        selectedStyles.isNotEmpty() ||
        selectedLanguages.isNotEmpty() ||
        sortOption != SortOption.PRIORITY
}

sealed interface LiveDiscoveryState {
  data object Idle : LiveDiscoveryState
  data class Loading(val discoveredSoFar: Int = 0, val sourcesCompleted: List<String> = emptyList()) :
    LiveDiscoveryState
  data class Ready(val syncedCount: Int, val sourceNames: List<String>) : LiveDiscoveryState
  data class Error(val message: String) : LiveDiscoveryState
}

data class PadVaultUiState(
  val selectedTab: StoreTab = StoreTab.STORE,
  val selectedGameId: String? = null,
  val currentRandomGame: LocalGame? = null,
  val randomRespectsFilters: Boolean = false,
  val isPullRefreshing: Boolean = false,
  val filters: StoreFilterState = StoreFilterState(),
  val allGames: List<LocalGame> = emptyList(),
  val filteredGames: List<LocalGame> = emptyList(),
  val recommendedMatches: List<RecommendationMatch> = emptyList(),
  val userStates: Map<String, GameUserState> = emptyMap(),
  val userReviewsByGame: Map<String, List<GameReview>> = emptyMap(),
  val customGameIds: Set<String> = emptySet(),
  val deviceProfile: DeviceHardwareProfile? = null,
  val personalization: PersonalizationSettings = PersonalizationSettings(),
  val liveDiscoveryState: LiveDiscoveryState = LiveDiscoveryState.Loading(),
  val discoveryPage: Int = 1,
  val visibleGameLimit: Int = PadVaultViewModel.STORE_LOAD_BATCH_SIZE,
  val downloadDestination: DownloadDestination = DownloadDestination(),
  val downloadProgress: DownloadProgressState = DownloadProgressState.Idle,
  val voiceRecorderState: VoiceRecorderState = VoiceRecorderState(),
  val playImportFeedback: String? = null,
  val isLoadingGameplayVideo: Boolean = false,
) {
  val displayedGames: List<LocalGame>
    get() = filteredGames.take(visibleGameLimit)

  val hasMoreLocalGames: Boolean
    get() = filteredGames.size > visibleGameLimit

  val selectedGame: LocalGame?
    get() = selectedGameId?.let { id -> allGames.firstOrNull { it.id == id } }

  val vaultCount: Int
    get() = userStates.values.count { it.isInVault }

  val wishlistCount: Int
    get() = userStates.values.count { it.isWishlisted }
}

class PadVaultViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: VaultRepository =
    VaultRepository(VaultDatabase.getInstance(application).vaultDao())

  private val voiceReviewManager = VoiceReviewManager(application)

  private val inputManager =
    application.getSystemService(Context.INPUT_SERVICE) as? InputManager

  private val _selectedTab = MutableStateFlow(StoreTab.STORE)
  private val _selectedGameId = MutableStateFlow<String?>(null)
  private val _currentRandomGameId = MutableStateFlow<String?>(null)
  private val _randomRespectsFilters = MutableStateFlow(false)
  private val _isPullRefreshing = MutableStateFlow(false)
  private val _filters = MutableStateFlow(StoreFilterState())
  private val _deviceProfile =
    MutableStateFlow(DeviceHardwareChecker.inspectDevice(application))
  private val _discoveredGames = MutableStateFlow<List<LocalGame>>(emptyList())
  private val _liveDiscoveryState =
    MutableStateFlow<LiveDiscoveryState>(LiveDiscoveryState.Loading())
  private val _downloadProgress =
    MutableStateFlow<DownloadProgressState>(DownloadProgressState.Idle)
  private val _playImportFeedback = MutableStateFlow<String?>(null)
  private val _discoveryPage = MutableStateFlow(1)
  private val _visibleGameLimit = MutableStateFlow(STORE_LOAD_BATCH_SIZE)
  private val _loadingGameplayVideoGameId = MutableStateFlow<String?>(null)

  private var discoveryJob: Job? = null
  private var gameplayVideoJob: Job? = null
  private val discoveryMergeMutex = Mutex()

  private val inputDeviceListener =
    object : InputManager.InputDeviceListener {
      override fun onInputDeviceAdded(deviceId: Int) = refreshHardwareProfile()

      override fun onInputDeviceRemoved(deviceId: Int) = refreshHardwareProfile()

      override fun onInputDeviceChanged(deviceId: Int) = refreshHardwareProfile()
    }

  init {
    inputManager?.registerInputDeviceListener(inputDeviceListener, null)
    viewModelScope.launch {
      val cached = runCatching { repository.loadCachedGames() }.getOrDefault(emptyList())
      if (cached.isNotEmpty() && _discoveredGames.value.isEmpty()) {
        _discoveredGames.value = cached
        _liveDiscoveryState.value =
          LiveDiscoveryState.Ready(
            syncedCount = cached.size,
            sourceNames = listOf("Local Offline Cache"),
          )
      }
      syncLiveGames()
    }
  }

  override fun onCleared() {
    super.onCleared()
    inputManager?.unregisterInputDeviceListener(inputDeviceListener)
    voiceReviewManager.release()
  }

  private val hardwareAndPrefsFlow =
    combine(
      _deviceProfile,
      PersonalizationPreferences.observe(application),
      _liveDiscoveryState,
      DownloadFolderManager.observeDestination(application),
      _downloadProgress,
      voiceReviewManager.state,
      _playImportFeedback,
      _currentRandomGameId,
      _randomRespectsFilters,
      _isPullRefreshing,
      _discoveryPage,
      _visibleGameLimit,
      _loadingGameplayVideoGameId,
    ) { values -> values }

  val uiState: StateFlow<PadVaultUiState> =
    combine(
      _selectedTab,
      _selectedGameId,
      _filters,
      _discoveredGames,
      repository.userStates,
      repository.userReviewsByGame,
      repository.customGameIds,
      hardwareAndPrefsFlow,
    ) { outer ->
      val tab = outer[0] as StoreTab
      val gameId = outer[1] as String?
      val filters = outer[2] as StoreFilterState
      @Suppress("UNCHECKED_CAST")
      val allGames = (outer[3] as List<LocalGame>).filter { it.hasAndroidVersion }
      @Suppress("UNCHECKED_CAST")
      val userStates = outer[4] as Map<String, GameUserState>
      @Suppress("UNCHECKED_CAST")
      val userReviews = outer[5] as Map<String, List<GameReview>>
      @Suppress("UNCHECKED_CAST")
      val customGameIds = outer[6] as Set<String>
      @Suppress("UNCHECKED_CAST")
      val inner = outer[7] as Array<Any?>
      val deviceProfile = inner[0] as DeviceHardwareProfile?
      val personalization = inner[1] as PersonalizationSettings
      val liveState = inner[2] as LiveDiscoveryState
      val downloadDest = inner[3] as DownloadDestination
      val dlProgress = inner[4] as DownloadProgressState
      val voiceState = inner[5] as VoiceRecorderState
      val importFeedback = inner[6] as String?
      val randomGameId = inner[7] as String?
      val randomRespectsFilters = inner[8] as Boolean
      val isPullRefreshing = inner[9] as Boolean
      val discoveryPage = inner[10] as Int
      val visibleGameLimit = inner[11] as Int
      val loadingVideoGameId = inner[12] as String?

      val filtered =
        applyFiltersAndSort(
          source = allGames,
          filters = filters,
          includeCloudGames = personalization.includeCloudGames,
          includeOnlineGames = personalization.includeOnlineGames,
          deviceProfile = deviceProfile,
          personalization = personalization,
        )
      val eligibleForRecs =
        allGames.filter { game ->
          (personalization.includeCloudGames || !game.isCloudGame) &&
            (personalization.includeOnlineGames || !game.isOnlineOnly)
        }
      val recs =
        if (personalization.usePhoneSpecsForRecs || personalization.includeGooglePlayData) {
          computeRecommendations(eligibleForRecs, deviceProfile, personalization).take(5)
        } else {
          emptyList()
        }

      val randomPool =
        if (randomRespectsFilters) filtered
        else eligibleForRecs
      val resolvedRandomGame =
        randomGameId?.let { id -> randomPool.firstOrNull { it.id == id } }
          ?: randomPool.firstOrNull { it.isSmallDev }
          ?: randomPool.firstOrNull()

      PadVaultUiState(
        selectedTab = tab,
        selectedGameId = gameId,
        currentRandomGame = resolvedRandomGame,
        randomRespectsFilters = randomRespectsFilters,
        isPullRefreshing = isPullRefreshing,
        filters = filters,
        allGames = allGames,
        filteredGames = filtered,
        recommendedMatches = recs,
        userStates = userStates,
        userReviewsByGame = userReviews,
        customGameIds = customGameIds,
        deviceProfile = deviceProfile,
        personalization = personalization,
        liveDiscoveryState = liveState,
        discoveryPage = discoveryPage,
        visibleGameLimit = visibleGameLimit,
        downloadDestination = downloadDest,
        downloadProgress = dlProgress,
        voiceRecorderState = voiceState,
        playImportFeedback = importFeedback,
        isLoadingGameplayVideo = gameId != null && loadingVideoGameId == gameId,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = PadVaultUiState(deviceProfile = _deviceProfile.value),
    )

  fun syncLiveGames(
    queryOverride: String? = null,
    includeCloudOverride: Boolean? = null,
    includeOnlineOverride: Boolean? = null,
    focusSourceOverride: SourcePlatform? = null,
    pageOverride: Int = 1,
    clearBeforeScan: Boolean = false,
  ) {
    discoveryJob?.cancel()
    _discoveryPage.value = pageOverride
    discoveryJob =
      viewModelScope.launch {
        try {
          val currentPrefs = PersonalizationPreferences.observe(getApplication()).first()
          val includeCloud = includeCloudOverride ?: currentPrefs.includeCloudGames
          val includeOnline = includeOnlineOverride ?: currentPrefs.includeOnlineGames
          val activeFilters = _filters.value
          val query = (queryOverride ?: activeFilters.searchQuery).trim()
          val focusSource =
            focusSourceOverride
              ?: activeFilters.selectedSource
              ?: if (
                activeFilters.playStoreFilter == PlayStoreFilter.ON_GOOGLE_PLAY &&
                  !activeFilters.notOnGooglePlayOnly
              ) {
                SourcePlatform.GOOGLE_PLAY
              } else {
                null
              }

          if (clearBeforeScan) {
            val cachedCustomAndStashed =
              runCatching { repository.loadCachedGames() }.getOrDefault(emptyList())
                .filter { game ->
                  val state = uiState.value.userStates[game.id]
                  game.id in uiState.value.customGameIds || state?.isInVault == true || state?.isWishlisted == true
                }
            _discoveredGames.value = cachedCustomAndStashed
          }

          val completedSources = mutableListOf<String>()
          _liveDiscoveryState.value =
            LiveDiscoveryState.Loading(
              discoveredSoFar = _discoveredGames.value.size,
              sourcesCompleted = emptyList(),
            )

          val result =
            MultiSourceDiscoveryClient.discoverAcrossAllSources(
              searchQuery = query,
              includeCloudGames = includeCloud,
              includeOnlineGames = includeOnline,
              page = pageOverride,
              focusSource = focusSource,
            ) { sourceName, batch ->
              discoveryMergeMutex.withLock {
                val mergedMap = LinkedHashMap<String, LocalGame>()
                for (g in _discoveredGames.value) {
                  if (g.hasAndroidVersion) mergedMap[g.id] = g
                }
                for (g in batch) {
                  if (!g.hasAndroidVersion) continue
                  if (!DiscoveryInference.isPureAndroidGameNotMod(g.title, "${g.shortTagline} ${g.description}")) continue
                  val existing = mergedMap[g.id]
                  if (existing == null) {
                    mergedMap[g.id] = g
                  } else if (
                    g.creatorImageUrls.size > existing.creatorImageUrls.size ||
                    g.gameplayVideoUrls.size > existing.gameplayVideoUrls.size ||
                    g.aggregatedReviews.size > existing.aggregatedReviews.size ||
                    g.description.length > existing.description.length + 20
                  ) {
                    val preservedVideos =
                      if (g.gameplayVideoUrls.isNotEmpty()) g.gameplayVideoUrls
                      else existing.gameplayVideoUrls
                    val preservedVideoThumb =
                      g.gameplayVideoThumbnailUrl ?: existing.gameplayVideoThumbnailUrl
                    mergedMap[g.id] =
                      g.copy(
                        gameplayVideoUrls = preservedVideos,
                        gameplayVideoThumbnailUrl = preservedVideoThumb,
                      )
                  }
                }
                val merged = mergedMap.values.toList()
                _discoveredGames.value = merged
                if (_currentRandomGameId.value == null && merged.isNotEmpty()) {
                  val eligible =
                    merged.filter { g ->
                      (includeCloud || !g.isCloudGame) && (includeOnline || !g.isOnlineOnly)
                    }
                  _currentRandomGameId.value = pickRandomGameWithSmallDevPreference(eligible)?.id
                }
                if (sourceName !in completedSources) completedSources.add(sourceName)
                _liveDiscoveryState.value =
                  LiveDiscoveryState.Loading(
                    discoveredSoFar = merged.size,
                    sourcesCompleted = completedSources.toList(),
                  )
              }
            }

          result.fold(
            onSuccess = {
              val allNow = _discoveredGames.value
              if (allNow.isNotEmpty()) {
                val toCache =
                  allNow
                    .filter { game ->
                      val state = uiState.value.userStates[game.id]
                      state?.isInVault == true || state?.isWishlisted == true || game.id in uiState.value.customGameIds
                    } + allNow.take(300)
                runCatching { repository.cacheGames(toCache.distinctBy { it.id }) }
              }
              val total = allNow.size
              if (total == 0) {
                _liveDiscoveryState.value =
                  LiveDiscoveryState.Error("No live results returned. Check internet connection and tap Refresh.")
              } else {
                _liveDiscoveryState.value =
                  LiveDiscoveryState.Ready(
                    syncedCount = total,
                    sourceNames = completedSources.toList(),
                  )
              }
            },
            onFailure = { err ->
              if (err is CancellationException) throw err
              if (_discoveredGames.value.isNotEmpty()) {
                _liveDiscoveryState.value =
                  LiveDiscoveryState.Ready(
                    syncedCount = _discoveredGames.value.size,
                    sourceNames = completedSources.toList(),
                  )
              } else {
                _liveDiscoveryState.value =
                  LiveDiscoveryState.Error(
                    err.localizedMessage ?: "Unable to reach game discovery sources.",
                  )
              }
            },
          )
        } catch (ce: CancellationException) {
          throw ce
        } finally {
          _isPullRefreshing.value = false
        }
      }
  }

  fun pullToRefreshStore() {
    _isPullRefreshing.value = true
    syncLiveGames(pageOverride = 1, clearBeforeScan = false)
  }

  fun setRandomRespectsFilters(enabled: Boolean) {
    _randomRespectsFilters.value = enabled
    rerollRandomGame()
  }

  fun rerollRandomGame() {
    val state = uiState.value
    val pool =
      if (_randomRespectsFilters.value) state.filteredGames
      else {
        state.allGames.filter { game ->
          (state.personalization.includeCloudGames || !game.isCloudGame) &&
            (state.personalization.includeOnlineGames || !game.isOnlineOnly)
        }
      }
    val picked =
      pickRandomGameWithSmallDevPreference(
        games = pool,
        excludeId = state.currentRandomGame?.id ?: _currentRandomGameId.value,
      )
    _currentRandomGameId.value = picked?.id
  }

  fun pullToRefreshRandom() {
    _isPullRefreshing.value = true
    rerollRandomGame()
    if (_discoveredGames.value.isEmpty()) {
      syncLiveGames(pageOverride = 1, clearBeforeScan = false)
    } else {
      viewModelScope.launch {
        delay(260L)
        _isPullRefreshing.value = false
      }
    }
  }

  fun loadMoreLiveGames() {
    val totalMatching = uiState.value.filteredGames.size
    val currentLimit = _visibleGameLimit.value
    if (discoveryJob?.isActive == true) {
      if (currentLimit < totalMatching) {
        _visibleGameLimit.value =
          nextVisibleBatchLimit(currentLimit, totalMatching, STORE_LOAD_BATCH_SIZE)
      }
      return
    }
    _visibleGameLimit.value =
      if (currentLimit < totalMatching) {
        nextVisibleBatchLimit(currentLimit, totalMatching, STORE_LOAD_BATCH_SIZE)
      } else {
        currentLimit + STORE_LOAD_BATCH_SIZE
      }
    val nextPage = _discoveryPage.value + 1
    syncLiveGames(pageOverride = nextPage, clearBeforeScan = false)
  }

  fun loadNextBatchOrLiveGames() {
    val currentLimit = _visibleGameLimit.value
    val totalMatching = uiState.value.filteredGames.size
    val nextLimit =
      nextVisibleBatchLimit(
        currentLimit = currentLimit,
        totalMatching = totalMatching,
        batchSize = STORE_LOAD_BATCH_SIZE,
      )
    if (nextLimit != currentLimit) {
      _visibleGameLimit.value = nextLimit
    }
    val remainingBuffered = totalMatching - nextLimit
    val isCurrentlyLoading =
      _liveDiscoveryState.value is LiveDiscoveryState.Loading || discoveryJob?.isActive == true
    val isInError = _liveDiscoveryState.value is LiveDiscoveryState.Error
    if (remainingBuffered < 25 && !isCurrentlyLoading && !isInError) {
      val nextPage = _discoveryPage.value + 1
      syncLiveGames(pageOverride = nextPage, clearBeforeScan = false)
    }
  }

  fun refreshHardwareProfile() {
    _deviceProfile.value = DeviceHardwareChecker.inspectDevice(getApplication())
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { PersonalizationPreferences.setThemeMode(getApplication(), mode) }
  }

  fun setEnablePixelSprites(enabled: Boolean) {
    viewModelScope.launch { PersonalizationPreferences.setEnablePixelSprites(getApplication(), enabled) }
  }

  fun setUsePhoneSpecsForRecs(enabled: Boolean) {
    viewModelScope.launch {
      PersonalizationPreferences.setUsePhoneSpecs(getApplication(), enabled)
      if (!enabled && _filters.value.sortOption == SortOption.BEST_FOR_PHONE) {
        _filters.value = _filters.value.copy(sortOption = SortOption.PRIORITY)
      }
    }
  }

  fun setIncludeGooglePlayData(enabled: Boolean) {
    viewModelScope.launch {
      PersonalizationPreferences.setIncludeGooglePlayData(getApplication(), enabled)
    }
  }

  fun linkGooglePlayStore(accountLabel: String, syncDetail: String) {
    viewModelScope.launch {
      PersonalizationPreferences.linkGooglePlayStore(getApplication(), accountLabel, syncDetail)
      _playImportFeedback.value = syncDetail
    }
  }

  fun unlinkGooglePlayStore() {
    viewModelScope.launch {
      PersonalizationPreferences.unlinkGooglePlayStore(getApplication())
      _playImportFeedback.value = "Google Play Store link disconnected."
    }
  }

  fun setIncludeCloudGames(enabled: Boolean) {
    viewModelScope.launch {
      PersonalizationPreferences.setIncludeCloudGames(getApplication(), enabled)
      if (enabled && _discoveredGames.value.none { it.isCloudGame }) {
        syncLiveGames(includeCloudOverride = true, clearBeforeScan = false)
      }
    }
  }

  fun setIncludeOnlineGames(enabled: Boolean) {
    viewModelScope.launch {
      PersonalizationPreferences.setIncludeOnlineGames(getApplication(), enabled)
      if (enabled) {
        if (_filters.value.offlineOnly) {
          _filters.value = _filters.value.copy(offlineOnly = false)
        }
        if (_discoveredGames.value.count { it.isOnlineOnly } < 5) {
          syncLiveGames(includeOnlineOverride = true, clearBeforeScan = false)
        }
      }
    }
  }

  fun togglePlayPreferredGenre(genre: GameGenre) {
    viewModelScope.launch { PersonalizationPreferences.togglePlayGenre(getApplication(), genre) }
  }

  fun importGooglePlayTakeout(uri: Uri) {
    viewModelScope.launch {
      val result = PersonalizationPreferences.importGooglePlayTakeoutFile(getApplication(), uri)
      _playImportFeedback.value =
        result.fold(
          onSuccess = { summary -> summary },
          onFailure = { err -> err.localizedMessage ?: "Could not parse Play Takeout file" },
        )
    }
  }

  fun clearGooglePlayData() {
    viewModelScope.launch {
      PersonalizationPreferences.clearImportedPlayData(getApplication())
      _playImportFeedback.value = null
    }
  }

  fun selectTab(tab: StoreTab) {
    voiceReviewManager.stopPlayback()
    _selectedTab.value = tab
    _selectedGameId.value = null
  }

  fun openGame(gameId: String) {
    voiceReviewManager.stopPlayback()
    _downloadProgress.value = DownloadProgressState.Idle
    _selectedGameId.value = gameId

    val currentGame = _discoveredGames.value.firstOrNull { it.id == gameId }
    gameplayVideoJob?.cancel()
    if (currentGame != null && currentGame.gameplayVideoUrls.isEmpty()) {
      _loadingGameplayVideoGameId.value = gameId
      gameplayVideoJob =
        viewModelScope.launch {
          try {
            val (videos, thumb) =
              runCatching { MultiSourceDiscoveryClient.fetchGameplayVideosForGame(currentGame) }
                .getOrDefault(emptyList<String>() to null)
            if (videos.isNotEmpty()) {
              discoveryMergeMutex.withLock {
                _discoveredGames.value =
                  _discoveredGames.value.map { g ->
                    if (g.id == gameId) {
                      g.copy(
                        gameplayVideoUrls = videos,
                        gameplayVideoThumbnailUrl = thumb ?: g.gameplayVideoThumbnailUrl,
                      )
                    } else {
                      g
                    }
                  }
              }
            }
          } finally {
            if (_loadingGameplayVideoGameId.value == gameId) {
              _loadingGameplayVideoGameId.value = null
            }
          }
        }
    } else {
      _loadingGameplayVideoGameId.value = null
    }
  }

  fun closeGameDetail() {
    voiceReviewManager.stopPlayback()
    voiceReviewManager.cancelRecording()
    gameplayVideoJob?.cancel()
    _loadingGameplayVideoGameId.value = null
    _selectedGameId.value = null
  }

  private fun resetVisibleLimit() {
    _visibleGameLimit.value = STORE_LOAD_BATCH_SIZE
  }

  private fun maybeBoostGooglePlayDiscovery(selectedGooglePlay: Boolean) {
    if (!selectedGooglePlay) return
    val playCount = _discoveredGames.value.count { it.isOnGooglePlay }
    if (playCount < STORE_LOAD_BATCH_SIZE && discoveryJob?.isActive != true) {
      syncLiveGames(
        focusSourceOverride = SourcePlatform.GOOGLE_PLAY,
        pageOverride = 1,
        clearBeforeScan = false,
      )
    }
  }

  fun updateSearchQuery(query: String) {
    _filters.value = _filters.value.copy(searchQuery = query)
    resetVisibleLimit()
  }

  fun toggleOfflineOnly() {
    _filters.value = _filters.value.copy(offlineOnly = !_filters.value.offlineOnly)
    resetVisibleLimit()
  }

  fun toggleBtControllerOnly() {
    val next = !_filters.value.btControllerOnly
    _filters.value =
      _filters.value.copy(
        btControllerOnly = next,
        controllerFilter = if (next) ControllerFilter.FULL_BLUETOOTH else ControllerFilter.ALL,
      )
    resetVisibleLimit()
  }

  fun toggleIndieOnly() {
    _filters.value = _filters.value.copy(indieOnly = !_filters.value.indieOnly)
    resetVisibleLimit()
  }

  fun toggleFreeOnly() {
    val next = !_filters.value.freeOnly
    _filters.value =
      _filters.value.copy(
        freeOnly = next,
        priceFilter = if (next) PriceFilter.FREE_ONLY else PriceFilter.ALL,
      )
    resetVisibleLimit()
  }

  fun toggleHideRegionLocked() {
    _filters.value = _filters.value.copy(hideRegionLocked = !_filters.value.hideRegionLocked)
    resetVisibleLimit()
  }

  fun toggleNotOnGooglePlayOnly() {
    val next = !_filters.value.notOnGooglePlayOnly
    _filters.value =
      _filters.value.copy(
        notOnGooglePlayOnly = next,
        playStoreFilter = if (next) PlayStoreFilter.NOT_ON_GOOGLE_PLAY else PlayStoreFilter.ALL,
      )
    resetVisibleLimit()
  }

  fun selectPlayStoreFilter(filter: PlayStoreFilter) {
    _filters.value =
      _filters.value.copy(
        playStoreFilter = filter,
        notOnGooglePlayOnly = filter == PlayStoreFilter.NOT_ON_GOOGLE_PLAY,
      )
    resetVisibleLimit()
    maybeBoostGooglePlayDiscovery(filter == PlayStoreFilter.ON_GOOGLE_PLAY)
  }

  fun selectControllerFilter(filter: ControllerFilter) {
    _filters.value =
      _filters.value.copy(
        controllerFilter = filter,
        btControllerOnly = filter == ControllerFilter.FULL_BLUETOOTH,
      )
    resetVisibleLimit()
  }

  fun selectPriceFilter(filter: PriceFilter) {
    val (minD, maxD) =
      when (filter) {
        PriceFilter.ALL -> 0 to PRICE_RANGE_MAX_DOLLARS
        PriceFilter.FREE_ONLY -> 0 to 0
        PriceFilter.UNDER_5 -> 0 to 5
        PriceFilter.PAID_ONLY -> 1 to PRICE_RANGE_MAX_DOLLARS
      }
    _filters.value =
      _filters.value.copy(
        priceFilter = filter,
        freeOnly = filter == PriceFilter.FREE_ONLY,
        minPriceDollars = minD,
        maxPriceDollars = maxD,
      )
    resetVisibleLimit()
  }

  fun setPriceRange(minDollars: Int, maxDollars: Int) {
    val clampedMin = minDollars.coerceIn(0, PRICE_RANGE_MAX_DOLLARS)
    val clampedMax = maxDollars.coerceIn(clampedMin, PRICE_RANGE_MAX_DOLLARS)
    val inferredPreset =
      when {
        clampedMin == 0 && clampedMax == PRICE_RANGE_MAX_DOLLARS -> PriceFilter.ALL
        clampedMin == 0 && clampedMax == 0 -> PriceFilter.FREE_ONLY
        clampedMin == 0 && clampedMax == 5 -> PriceFilter.UNDER_5
        clampedMin >= 1 && clampedMax == PRICE_RANGE_MAX_DOLLARS -> PriceFilter.PAID_ONLY
        else -> PriceFilter.ALL
      }
    _filters.value =
      _filters.value.copy(
        minPriceDollars = clampedMin,
        maxPriceDollars = clampedMax,
        priceFilter = inferredPreset,
        freeOnly = clampedMin == 0 && clampedMax == 0,
      )
    resetVisibleLimit()
  }

  fun selectMinRatingFilter(filter: MinRatingFilter) {
    _filters.value = _filters.value.copy(minRatingFilter = filter)
    resetVisibleLimit()
  }

  fun selectStorageFilter(filter: StorageSizeFilter) {
    _filters.value = _filters.value.copy(storageFilter = filter)
    resetVisibleLimit()
  }

  fun selectPictureFilter(filter: PictureFilter) {
    _filters.value = _filters.value.copy(pictureFilter = filter)
    resetVisibleLimit()
  }

  fun selectDimensionFilter(filter: DimensionFilter) {
    _filters.value = _filters.value.copy(dimensionFilter = filter)
    resetVisibleLimit()
  }

  fun selectOrientationFilter(filter: OrientationFilter) {
    _filters.value = _filters.value.copy(orientationFilter = filter)
    resetVisibleLimit()
  }

  fun selectContentRatingFilter(filter: ContentRatingFilter) {
    _filters.value = _filters.value.copy(contentRatingFilter = filter)
    resetVisibleLimit()
  }

  fun selectPixelArtFilter(filter: PixelArtFilter) {
    _filters.value = _filters.value.copy(pixelArtFilter = filter)
    resetVisibleLimit()
  }

  fun selectGachaFilter(filter: GachaFilter) {
    _filters.value = _filters.value.copy(gachaFilter = filter)
    resetVisibleLimit()
  }

  fun selectIapFilter(filter: IapFilter) {
    _filters.value = _filters.value.copy(iapFilter = filter)
    resetVisibleLimit()
  }

  fun selectAdsFilter(filter: AdsFilter) {
    _filters.value = _filters.value.copy(adsFilter = filter)
    resetVisibleLimit()
  }

  fun selectSpecIntensityFilter(filter: SpecIntensityFilter) {
    _filters.value = _filters.value.copy(specIntensityFilter = filter)
    resetVisibleLimit()
  }

  fun selectSource(source: SourcePlatform?) {
    val nextSource = if (_filters.value.selectedSource == source) null else source
    _filters.value = _filters.value.copy(selectedSource = nextSource)
    resetVisibleLimit()
    maybeBoostGooglePlayDiscovery(nextSource == SourcePlatform.GOOGLE_PLAY)
  }

  fun selectGenre(genre: GameGenre?) {
    if (genre == null) {
      _filters.value = _filters.value.copy(selectedGenre = null, selectedGenres = emptySet())
      resetVisibleLimit()
      return
    }
    toggleGenre(genre)
  }

  fun toggleGenre(genre: GameGenre) {
    val current = _filters.value.selectedGenres.toMutableSet()
    _filters.value.selectedGenre?.let { current.add(it) }
    if (!current.add(genre)) {
      current.remove(genre)
    }
    _filters.value =
      _filters.value.copy(
        selectedGenre = current.singleOrNull(),
        selectedGenres = current,
      )
    resetVisibleLimit()
  }

  fun toggleStyle(style: GameStyle) {
    val current = _filters.value.selectedStyles.toMutableSet()
    if (!current.add(style)) {
      current.remove(style)
    }
    _filters.value = _filters.value.copy(selectedStyles = current)
    resetVisibleLimit()
  }

  fun toggleLanguage(language: GameLanguage) {
    val current = _filters.value.selectedLanguages.toMutableSet()
    if (!current.add(language)) {
      current.remove(language)
    }
    _filters.value = _filters.value.copy(selectedLanguages = current)
    resetVisibleLimit()
  }

  fun setSortOption(option: SortOption) {
    _filters.value = _filters.value.copy(sortOption = option)
    resetVisibleLimit()
  }

  fun clearFilters() {
    _filters.value = StoreFilterState()
    resetVisibleLimit()
  }

  fun openStoreFilteredByGenre(genre: GameGenre) {
    _filters.value = StoreFilterState(selectedGenre = genre, selectedGenres = setOf(genre))
    resetVisibleLimit()
    _selectedGameId.value = null
    _selectedTab.value = StoreTab.STORE
  }

  fun openStoreFilteredByStyle(style: GameStyle) {
    _filters.value = StoreFilterState(selectedStyles = setOf(style))
    resetVisibleLimit()
    _selectedGameId.value = null
    _selectedTab.value = StoreTab.STORE
  }

  fun openStoreFilteredBySource(source: SourcePlatform) {
    _filters.value = StoreFilterState(selectedSource = source)
    resetVisibleLimit()
    _selectedGameId.value = null
    _selectedTab.value = StoreTab.STORE
    maybeBoostGooglePlayDiscovery(source == SourcePlatform.GOOGLE_PLAY)
  }

  fun openStoreFilteredByLanguage(language: GameLanguage) {
    _filters.value = StoreFilterState(selectedLanguages = setOf(language))
    resetVisibleLimit()
    _selectedGameId.value = null
    _selectedTab.value = StoreTab.STORE
  }

  fun addCustomGame(
    title: String,
    developer: String,
    creatorUrl: String,
    genre: GameGenre,
    style: GameStyle,
    language: GameLanguage,
    source: SourcePlatform,
    controllerSupport: ControllerSupport,
    isOfflinePlayable: Boolean,
    priceDollarsText: String,
    minRamGb: Int,
    storageMb: Int,
  ) {
    val game =
      createCustomAndroidGame(
        title = title,
        developer = developer,
        creatorUrl = creatorUrl,
        genre = genre,
        style = style,
        language = language,
        source = source,
        controllerSupport = controllerSupport,
        isOfflinePlayable = isOfflinePlayable,
        priceDollarsText = priceDollarsText,
        minRamGb = minRamGb,
        storageMb = storageMb,
      )
    viewModelScope.launch {
      repository.saveCustomGameToStash(game)
      val current = _discoveredGames.value.filterNot { it.id == game.id }
      _discoveredGames.value = listOf(game) + current
      if (!isOfflinePlayable && !uiState.value.personalization.includeOnlineGames) {
        PersonalizationPreferences.setIncludeOnlineGames(getApplication(), true)
      }
    }
  }

  fun deleteCustomGame(gameId: String) {
    viewModelScope.launch {
      repository.deleteCustomGame(gameId)
      _discoveredGames.value = _discoveredGames.value.filterNot { it.id == gameId }
      if (_selectedGameId.value == gameId) {
        _selectedGameId.value = null
      }
    }
  }

  fun toggleWishlist(gameId: String) {
    val snapshot = _discoveredGames.value.firstOrNull { it.id == gameId }
    viewModelScope.launch { repository.toggleWishlist(gameId, snapshot) }
  }

  fun addToVault(gameId: String) {
    val snapshot = _discoveredGames.value.firstOrNull { it.id == gameId }
    viewModelScope.launch { repository.addToVault(gameId, snapshot) }
  }

  fun removeFromVault(gameId: String) {
    viewModelScope.launch { repository.removeFromVault(gameId) }
  }

  fun saveControllerNote(gameId: String, note: String) {
    viewModelScope.launch { repository.saveControllerNote(gameId, note) }
  }

  fun onDownloadFolderSelected(uri: Uri) {
    viewModelScope.launch { DownloadFolderManager.saveSelectedFolder(getApplication(), uri) }
  }

  fun resetDownloadFolder() {
    viewModelScope.launch { DownloadFolderManager.resetToDefaultFolder(getApplication()) }
  }

  fun downloadGameToChosenFolder(game: LocalGame) {
    viewModelScope.launch {
      val dest = uiState.value.downloadDestination
      _downloadProgress.value =
        DownloadProgressState.Downloading(
          game.id,
          if (game.downloadAssetUrl != null) "Downloading release asset to ${dest.displayLabel}…"
          else "Saving package info to ${dest.displayLabel}…",
        )
      val res = DownloadFolderManager.downloadToDestination(getApplication(), game, dest)
      res.fold(
        onSuccess = { saved ->
          repository.addToVault(game.id, game)
          _downloadProgress.value =
            DownloadProgressState.Completed(
              gameId = game.id,
              savedLocation = saved.savedLocation,
              savedUriString = saved.savedUriString,
            )
        },
        onFailure = { err ->
          _downloadProgress.value =
            DownloadProgressState.Failed(
              game.id,
              err.localizedMessage ?: "Failed to save to folder",
            )
        },
      )
    }
  }

  fun submitTextReview(gameId: String, author: String, rating: Int, comment: String) {
    if (comment.isBlank()) return
    viewModelScope.launch {
      repository.addUserReview(
        gameId = gameId,
        author = author,
        rating = rating,
        comment = comment,
      )
    }
  }

  fun startVoiceRecording(gameId: String): Boolean = voiceReviewManager.startRecording(gameId)

  fun stopAndSaveVoiceReview(gameId: String, author: String, rating: Int, caption: String) {
    val result = voiceReviewManager.stopRecordingAndGetResult() ?: return
    val (file, durationSec) = result
    viewModelScope.launch {
      repository.addUserReview(
        gameId = gameId,
        author = author,
        rating = rating,
        comment = caption.ifBlank { "Recorded audio review (${durationSec}s)" },
        audioFilePath = file.absolutePath,
        audioDurationSec = durationSec,
      )
    }
  }

  fun cancelVoiceRecording() = voiceReviewManager.cancelRecording()

  fun toggleReviewPlayback(reviewId: String, filePath: String) =
    voiceReviewManager.togglePlayback(reviewId, filePath)

  fun deleteUserReview(reviewId: String, audioFilePath: String?) {
    viewModelScope.launch { repository.deleteUserReview(reviewId, audioFilePath) }
  }

  companion object {

    const val STORE_LOAD_BATCH_SIZE = 50

    fun nextVisibleBatchLimit(
      currentLimit: Int,
      totalMatching: Int,
      batchSize: Int = STORE_LOAD_BATCH_SIZE,
    ): Int {
      return if (currentLimit < totalMatching) {
        currentLimit + batchSize
      } else {
        currentLimit
      }
    }

    fun createCustomAndroidGame(
      title: String,
      developer: String,
      creatorUrl: String,
      genre: GameGenre,
      style: GameStyle,
      language: GameLanguage,
      source: SourcePlatform,
      controllerSupport: ControllerSupport,
      isOfflinePlayable: Boolean,
      priceDollarsText: String,
      minRamGb: Int = 2,
      storageMb: Int = 180,
    ): LocalGame {
      val cleanTitle = title.trim().ifBlank { "Custom Android Indie Game" }
      val cleanDev = developer.trim().ifBlank { "Indie Creator" }
      val cleanUrl =
        creatorUrl.trim().let { raw ->
          when {
            raw.isBlank() -> "https://itch.io/games/platform-android"
            raw.startsWith("http://") || raw.startsWith("https://") -> raw
            else -> "https://$raw"
          }
        }
      val parsedPrice =
        priceDollarsText.trim().replace("$", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
      val priceCents = (parsedPrice * 100).toInt()
      val isDirectApk = cleanUrl.endsWith(".apk", ignoreCase = true)
      val paymentMethod =
        when (source) {
          SourcePlatform.GOOGLE_PLAY -> CreatorPaymentMethod.GOOGLE_PLAY_BILLING
          SourcePlatform.EPIC_GAMES -> CreatorPaymentMethod.EPIC_GAMES_STORE
          SourcePlatform.ITCH_IO -> CreatorPaymentMethod.ITCH_PAY_WHAT_YOU_WANT
          SourcePlatform.PATREON -> CreatorPaymentMethod.PATREON_TIER
          SourcePlatform.KO_FI -> CreatorPaymentMethod.KOFI_PAYPAL
          else ->
            if (priceCents == 0) CreatorPaymentMethod.FREE_OPEN_SOURCE
            else CreatorPaymentMethod.STRIPE_DIRECT
        }
      val safeId =
        "custom_${cleanTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)}_${System.currentTimeMillis()}"

      return LocalGame(
        id = safeId,
        title = cleanTitle.take(72),
        developer = cleanDev.take(48),
        isIndie = true,
        controllerSupport = controllerSupport,
        isOfflinePlayable = isOfflinePlayable,
        isCloudGame = false,
        networkNote =
          if (isOfflinePlayable) "User-Added Offline Android Release"
          else "User-Added Online Android Release",
        priceCents = priceCents,
        genre = genre,
        styles = setOf(style),
        dimension = if (style == GameStyle.STYLIZED_3D || style == GameStyle.REALISTIC) GameDimension.THREE_D else GameDimension.TWO_D,
        screenOrientation = ScreenOrientationMode.LANDSCAPE,
        contentRating = ContentRating.EVERYONE,
        isPixelArt = style == GameStyle.PIXEL_ART,
        rating = 5.0f,
        reviewCount = 1,
        releaseYear = 2026,
        shortTagline = "Custom Android title saved to your SweetBytes stash (${source.label}).",
        description = "Added manually to SweetBytes from ${source.label}: $cleanUrl",
        specs =
          GameSpecs(
            minRamGb = minRamGb.coerceIn(1, 16),
            recRamGb = (minRamGb + 2).coerceIn(2, 16),
            storageMb = storageMb.coerceIn(10, 12_000),
            estimatedTotalStorageMb = (storageMb.coerceIn(10, 12_000) * 1.15).toInt(),
            minAndroidSdk = 24,
            minAndroidLabel = "Android 7.0+",
            minSocTier = "ARM64 Android",
            graphicsApi = "Vulkan / OpenGL ES 3.0+",
            targetFps = "60 FPS",
            testedControllers =
              if (controllerSupport == ControllerSupport.FULL_BLUETOOTH) listOf("Bluetooth Controller")
              else listOf("Touch / Basic Pad"),
            controllerFeatures = listOf("Custom User Entry", source.label),
          ),
        creatorImageUrls = emptyList(),
        hasAndroidVersion = true,
        supportedPlatforms = listOf("Android"),
        primarySource = source,
        alsoOnGooglePlay = source == SourcePlatform.GOOGLE_PLAY,
        paymentMethod = paymentMethod,
        paymentSummary =
          if (priceCents == 0) "Free • ${source.label}"
          else "${source.label} (${String.format(java.util.Locale.US, "$%.2f", priceCents / 100.0)})",
        originCountry = "User Added",
        regionCode = "GLOBAL",
        isRegionLocked = false,
        regionNote = "Custom Local Entry",
        creatorUrl = cleanUrl,
        playStoreUrl = if (source == SourcePlatform.GOOGLE_PLAY) cleanUrl else null,
        downloadAssetUrl = if (isDirectApk) cleanUrl else null,
        downloadFileName =
          if (isDirectApk) cleanUrl.substringAfterLast('/').ifBlank { "$safeId.apk" }
          else "${safeId}_package.json",
        supportedLanguages = setOf(language),
      )
    }

    fun pickRandomGameWithSmallDevPreference(
      games: List<LocalGame>,
      excludeId: String? = null,
      random: Random = Random.Default,
    ): LocalGame? {
      val androidGames = games.filter { it.hasAndroidVersion }
      if (androidGames.isEmpty()) return null
      val candidates =
        androidGames.filter { it.id != excludeId }.ifEmpty { androidGames }

      val weighted =
        candidates.map { game ->
          val weight =
            when {
              game.isSmallDev -> {
                var w = 10
                if (game.primarySource in setOf(
                    SourcePlatform.ITCH_IO,
                    SourcePlatform.TAPTAP,
                    SourcePlatform.MINIREVIEW,
                    SourcePlatform.UPTODOWN,
                    SourcePlatform.PATREON,
                    SourcePlatform.KO_FI,
                    SourcePlatform.GITHUB,
                    SourcePlatform.GITLAB,
                    SourcePlatform.CODEBERG,
                    SourcePlatform.FDROID,
                    SourcePlatform.IZZY_ON_DROID,
                    SourcePlatform.GAMEJOLT,
                  )
                ) {
                  w += 6
                }
                if (game.reviewCount < 250) w += 4
                if (!game.isOnGooglePlay) w += 3
                w
              }
              game.isIndie -> 2
              else -> 1
            }
          game to weight
        }

      val totalWeight = weighted.sumOf { it.second }.coerceAtLeast(1)
      var ticket = random.nextInt(totalWeight)
      for ((game, weight) in weighted) {
        ticket -= weight
        if (ticket < 0) return game
      }
      return candidates.last()
    }

    fun computeRecommendations(
      games: List<LocalGame>,
      deviceProfile: DeviceHardwareProfile?,
      personalization: PersonalizationSettings,
    ): List<RecommendationMatch> {
      return games
        .filter { it.hasAndroidVersion }
        .map { game ->
          scoreGame(game, deviceProfile, personalization)
        }
        .sortedByDescending { it.score }
    }

    fun scoreGame(
      game: LocalGame,
      deviceProfile: DeviceHardwareProfile?,
      personalization: PersonalizationSettings,
    ): RecommendationMatch {
      var score = (7 - game.storePriorityTier) * 15 + (game.rating * 10).toInt()
      val reasons = mutableListOf<String>()

      if (personalization.usePhoneSpecsForRecs && deviceProfile != null) {
        val compat =
          DeviceHardwareChecker.evaluateCompatibility(
            specs = game.specs,
            controllerSupport = game.controllerSupport,
            profile = deviceProfile,
          )
        when (compat.overallStatus) {
          CheckStatus.PASS -> {
            score += 40
            reasons.add("Optimal for ${deviceProfile.deviceModel}")
          }
          CheckStatus.WARN -> {
            score += 18
            reasons.add("Fits ${deviceProfile.formattedRam} RAM")
          }
          CheckStatus.FAIL -> {
            score -= 60
            reasons.add("Heavy for current device")
          }
        }
        if (
          deviceProfile.connectedControllers.isNotEmpty() &&
            game.controllerSupport == ControllerSupport.FULL_BLUETOOTH
        ) {
          score += 20
          reasons.add("Paired BT Pad Ready")
        }
      }

      if (personalization.includeGooglePlayData) {
        if (game.genre in personalization.preferredPlayGenres) {
          score += 35
          reasons.add("Matches Play ${game.genre.label}")
        } else if (game.isOnGooglePlay) {
          score += 10
          reasons.add("Google Play Synced")
        }
      }

      if (reasons.isEmpty()) {
        reasons.add(game.priorityBadgeLabel)
      }

      return RecommendationMatch(
        game = game,
        score = score,
        reasonSummary = reasons.joinToString(" • "),
      )
    }

    fun applyFiltersAndSort(
      source: List<LocalGame>,
      filters: StoreFilterState,
      includeCloudGames: Boolean = false,
      includeOnlineGames: Boolean = true,
      deviceProfile: DeviceHardwareProfile? = null,
      personalization: PersonalizationSettings = PersonalizationSettings(),
    ): List<LocalGame> {
      val query = filters.searchQuery.trim()
      val activeGenres =
        buildSet {
          addAll(filters.selectedGenres)
          filters.selectedGenre?.let { add(it) }
        }
      val isGooglePlaySelected =
        filters.selectedSource == SourcePlatform.GOOGLE_PLAY ||
          (filters.playStoreFilter == PlayStoreFilter.ON_GOOGLE_PLAY && !filters.notOnGooglePlayOnly)
      val filtered =
        source.filter { game ->
          val matchesAndroid = game.hasAndroidVersion
          val matchesCloud = includeCloudGames || !game.isCloudGame
          val matchesOnline =
            includeOnlineGames ||
              !game.isOnlineOnly ||
              (isGooglePlaySelected && game.isOnGooglePlay)
          val matchesQuery =
            query.isEmpty() ||
              game.title.contains(query, ignoreCase = true) ||
              game.developer.contains(query, ignoreCase = true) ||
              game.genre.label.contains(query, ignoreCase = true) ||
              game.effectiveStyles.any { it.label.contains(query, ignoreCase = true) } ||
              game.effectiveLanguages.any {
                it.label.contains(query, ignoreCase = true) || it.code.equals(query, ignoreCase = true)
              } ||
              game.originCountry.contains(query, ignoreCase = true) ||
              game.paymentSummary.contains(query, ignoreCase = true) ||
              game.primarySource.label.contains(query, ignoreCase = true) ||
              game.shortTagline.contains(query, ignoreCase = true)
          val matchesOffline = !filters.offlineOnly || (!game.isCloudGame && game.isOfflinePlayable)
          val matchesBt =
            if (filters.btControllerOnly) {
              game.controllerSupport == ControllerSupport.FULL_BLUETOOTH
            } else {
              when (filters.controllerFilter) {
                ControllerFilter.ALL, ControllerFilter.TOUCH_INCLUDED -> true
                ControllerFilter.FULL_BLUETOOTH ->
                  game.controllerSupport == ControllerSupport.FULL_BLUETOOTH
                ControllerFilter.ANY_CONTROLLER ->
                  game.controllerSupport == ControllerSupport.FULL_BLUETOOTH ||
                    game.controllerSupport == ControllerSupport.PARTIAL_CONTROLLER
              }
            }
          val matchesIndie = !filters.indieOnly || game.isIndie
          val matchesPresetPrice =
            if (filters.freeOnly) {
              game.priceCents == 0
            } else {
              when (filters.priceFilter) {
                PriceFilter.ALL -> true
                PriceFilter.FREE_ONLY -> game.priceCents == 0
                PriceFilter.UNDER_5 -> game.priceCents <= 499
                PriceFilter.PAID_ONLY -> game.priceCents > 0
              }
            }
          val matchesPriceRange =
            if (!filters.hasCustomPriceRange) {
              true
            } else {
              val minCents = filters.minPriceDollars * 100
              val meetsMin =
                if (filters.minPriceDollars == 0) true
                else if (filters.minPriceDollars == 1 && filters.priceFilter == PriceFilter.PAID_ONLY) game.priceCents > 0
                else game.priceCents >= minCents
              val meetsMax =
                if (filters.maxPriceDollars >= PRICE_RANGE_MAX_DOLLARS) true
                else if (filters.maxPriceDollars == 0) game.priceCents == 0
                else game.priceCents <= filters.maxPriceDollars * 100
              meetsMin && meetsMax
            }
          val matchesPrice = matchesPresetPrice && matchesPriceRange
          val matchesRegion = !filters.hideRegionLocked || !game.isRegionLocked
          val matchesPlayStore =
            if (filters.notOnGooglePlayOnly) {
              !game.isOnGooglePlay
            } else {
              when (filters.playStoreFilter) {
                PlayStoreFilter.ALL -> true
                PlayStoreFilter.ON_GOOGLE_PLAY -> game.isOnGooglePlay
                PlayStoreFilter.NOT_ON_GOOGLE_PLAY -> !game.isOnGooglePlay
              }
            }
          val matchesRating = game.rating >= filters.minRatingFilter.minRating
          val matchesStorage =
            filters.storageFilter == StorageSizeFilter.ALL ||
              game.specs.estimatedTotalStorageMb <= filters.storageFilter.maxMb
          val matchesPictures =
            when (filters.pictureFilter) {
              PictureFilter.ALL -> true
              PictureFilter.WITH_PICTURES -> game.hasPictures
              PictureFilter.NO_PICTURES -> !game.hasPictures
              PictureFilter.WITH_VIDEO -> game.hasGameplayVideo
            }
          val matchesDimension =
            when (filters.dimensionFilter) {
              DimensionFilter.ALL -> true
              DimensionFilter.TWO_D -> game.dimension == GameDimension.TWO_D
              DimensionFilter.THREE_D -> game.dimension == GameDimension.THREE_D
            }
          val matchesOrientation =
            when (filters.orientationFilter) {
              OrientationFilter.ALL -> true
              OrientationFilter.LANDSCAPE ->
                game.screenOrientation == ScreenOrientationMode.LANDSCAPE ||
                  game.screenOrientation == ScreenOrientationMode.BOTH
              OrientationFilter.PORTRAIT ->
                game.screenOrientation == ScreenOrientationMode.PORTRAIT ||
                  game.screenOrientation == ScreenOrientationMode.BOTH
              OrientationFilter.BOTH ->
                game.screenOrientation == ScreenOrientationMode.BOTH
            }
          val matchesContentRating =
            when (filters.contentRatingFilter) {
              ContentRatingFilter.ALL_PG13 -> true
              ContentRatingFilter.EVERYONE_ONLY -> game.contentRating == ContentRating.EVERYONE
              ContentRatingFilter.TEEN_ONLY -> game.contentRating == ContentRating.TEEN_PG13
            }
          val matchesPixel =
            when (filters.pixelArtFilter) {
              PixelArtFilter.ALL -> true
              PixelArtFilter.PIXELATED_ONLY -> game.isPixelArt
              PixelArtFilter.NON_PIXELATED -> !game.isPixelArt
            }
          val matchesGacha =
            when (filters.gachaFilter) {
              GachaFilter.ALL -> true
              GachaFilter.ONLY_GACHA -> game.hasGacha
              GachaFilter.NO_GACHA -> !game.hasGacha
            }
          val matchesIap =
            when (filters.iapFilter) {
              IapFilter.ALL -> true
              IapFilter.ONLY_IAP -> game.hasInAppPurchases
              IapFilter.NO_IAP -> !game.hasInAppPurchases
            }
          val matchesAds =
            when (filters.adsFilter) {
              AdsFilter.ALL -> true
              AdsFilter.ONLY_ADS -> game.hasAds
              AdsFilter.NO_ADS -> !game.hasAds
            }
          val matchesSpecIntensity =
            when (filters.specIntensityFilter) {
              SpecIntensityFilter.ALL -> true
              SpecIntensityFilter.ONLY_INTENSE -> game.isSpecIntense
              SpecIntensityFilter.NONE_INTENSE -> !game.isSpecIntense
            }
          val matchesSource =
            when (filters.selectedSource) {
              null -> true
              SourcePlatform.GOOGLE_PLAY -> game.isOnGooglePlay
              else ->
                game.primarySource == filters.selectedSource ||
                  filters.selectedSource in game.additionalSources
            }
          val matchesGenre = activeGenres.isEmpty() || game.genre in activeGenres
          val matchesStyle =
            filters.selectedStyles.isEmpty() ||
              filters.selectedStyles.any { it in game.effectiveStyles }
          val matchesLanguage =
            filters.selectedLanguages.isEmpty() ||
              filters.selectedLanguages.any { it in game.effectiveLanguages }

          matchesAndroid &&
            matchesCloud &&
            matchesOnline &&
            matchesQuery &&
            matchesOffline &&
            matchesBt &&
            matchesIndie &&
            matchesPrice &&
            matchesRegion &&
            matchesPlayStore &&
            matchesRating &&
            matchesStorage &&
            matchesPictures &&
            matchesDimension &&
            matchesOrientation &&
            matchesContentRating &&
            matchesPixel &&
            matchesGacha &&
            matchesIap &&
            matchesAds &&
            matchesSpecIntensity &&
            matchesSource &&
            matchesGenre &&
            matchesStyle &&
            matchesLanguage
        }

      return when (filters.sortOption) {
        SortOption.PRIORITY ->
          filtered.sortedWith(
            compareBy<LocalGame> { it.storePriorityTier }
              .thenByDescending { it.hasDirectApk }
              .thenByDescending { it.hasPictures }
              .thenByDescending { it.rating }
              .thenBy { it.priceCents }
          )
        SortOption.BEST_FOR_PHONE ->
          filtered.sortedByDescending { game ->
            scoreGame(game, deviceProfile, personalization).score
          }
        SortOption.RAM_LOW_HIGH ->
          filtered.sortedWith(
            compareBy<LocalGame> { it.specs.minRamGb }
              .thenBy { it.specs.recRamGb }
              .thenBy { it.storePriorityTier }
              .thenByDescending { it.rating }
          )
        SortOption.RAM_HIGH_LOW ->
          filtered.sortedWith(
            compareByDescending<LocalGame> { it.specs.recRamGb }
              .thenByDescending { it.specs.minRamGb }
              .thenBy { it.storePriorityTier }
              .thenByDescending { it.rating }
          )
        SortOption.STORAGE_SMALLEST ->
          filtered.sortedWith(
            compareBy<LocalGame> { it.specs.estimatedTotalStorageMb }
              .thenBy { it.storePriorityTier }
          )
        SortOption.STORAGE_LARGEST ->
          filtered.sortedWith(
            compareByDescending<LocalGame> { it.specs.estimatedTotalStorageMb }
              .thenBy { it.storePriorityTier }
          )
        SortOption.PRICE_LOW_HIGH ->
          filtered.sortedWith(
            compareBy<LocalGame> { it.priceCents }
              .thenBy { it.storePriorityTier }
              .thenByDescending { it.rating }
          )
        SortOption.PRICE_HIGH_LOW ->
          filtered.sortedWith(
            compareByDescending<LocalGame> { it.priceCents }
              .thenBy { it.storePriorityTier }
              .thenByDescending { it.rating }
          )
        SortOption.TOP_RATED ->
          filtered.sortedWith(
            compareByDescending<LocalGame> { it.rating }
              .thenBy { it.storePriorityTier }
          )
      }
    }
  }
}

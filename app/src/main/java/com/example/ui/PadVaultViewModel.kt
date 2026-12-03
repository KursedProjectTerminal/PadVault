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
import com.example.model.ControllerSupport
import com.example.model.DimensionFilter
import com.example.model.GachaFilter
import com.example.model.GameDimension
import com.example.model.GameGenre
import com.example.model.GameReview
import com.example.model.IapFilter
import com.example.model.LocalGame
import com.example.model.OrientationFilter
import com.example.model.PictureFilter
import com.example.model.PixelArtFilter
import com.example.model.ScreenOrientationMode
import com.example.model.SortOption
import com.example.model.SourcePlatform
import com.example.network.MultiSourceDiscoveryClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StoreTab(val label: String) {
  STORE("Store"),
  SPECS("Specs Lab"),
  VAULT("My Vault"),
}

data class RecommendationMatch(
  val game: LocalGame,
  val score: Int,
  val reasonSummary: String,
)

data class StoreFilterState(
  val searchQuery: String = "",
  val offlineOnly: Boolean = false,
  val btControllerOnly: Boolean = false,
  val indieOnly: Boolean = false,
  val freeOnly: Boolean = false,
  val hideRegionLocked: Boolean = false,
  val notOnGooglePlayOnly: Boolean = false,
  val pictureFilter: PictureFilter = PictureFilter.ALL,
  val dimensionFilter: DimensionFilter = DimensionFilter.ALL,
  val orientationFilter: OrientationFilter = OrientationFilter.ALL,
  val contentRatingFilter: ContentRatingFilter = ContentRatingFilter.ALL_PG13,
  val pixelArtFilter: PixelArtFilter = PixelArtFilter.ALL,
  val gachaFilter: GachaFilter = GachaFilter.ALL,
  val iapFilter: IapFilter = IapFilter.ALL,
  val adsFilter: AdsFilter = AdsFilter.ALL,
  val selectedSource: SourcePlatform? = null,
  val selectedGenre: GameGenre? = null,
  val sortOption: SortOption = SortOption.PRIORITY,
) {
  val hasActiveFilters: Boolean
    get() =
      searchQuery.isNotBlank() ||
        offlineOnly ||
        btControllerOnly ||
        indieOnly ||
        freeOnly ||
        hideRegionLocked ||
        notOnGooglePlayOnly ||
        pictureFilter != PictureFilter.ALL ||
        dimensionFilter != DimensionFilter.ALL ||
        orientationFilter != OrientationFilter.ALL ||
        contentRatingFilter != ContentRatingFilter.ALL_PG13 ||
        pixelArtFilter != PixelArtFilter.ALL ||
        gachaFilter != GachaFilter.ALL ||
        iapFilter != IapFilter.ALL ||
        adsFilter != AdsFilter.ALL ||
        selectedSource != null ||
        selectedGenre != null ||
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
  val filters: StoreFilterState = StoreFilterState(),
  val allGames: List<LocalGame> = emptyList(),
  val filteredGames: List<LocalGame> = emptyList(),
  val recommendedMatches: List<RecommendationMatch> = emptyList(),
  val userStates: Map<String, GameUserState> = emptyMap(),
  val userReviewsByGame: Map<String, List<GameReview>> = emptyMap(),
  val deviceProfile: DeviceHardwareProfile? = null,
  val personalization: PersonalizationSettings = PersonalizationSettings(),
  val liveDiscoveryState: LiveDiscoveryState = LiveDiscoveryState.Loading(),
  val downloadDestination: DownloadDestination = DownloadDestination(),
  val downloadProgress: DownloadProgressState = DownloadProgressState.Idle,
  val voiceRecorderState: VoiceRecorderState = VoiceRecorderState(),
  val playImportFeedback: String? = null,
) {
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
  private val _filters = MutableStateFlow(StoreFilterState())
  private val _deviceProfile =
    MutableStateFlow(DeviceHardwareChecker.inspectDevice(application))
  private val _discoveredGames = MutableStateFlow<List<LocalGame>>(emptyList())
  private val _liveDiscoveryState =
    MutableStateFlow<LiveDiscoveryState>(LiveDiscoveryState.Loading())
  private val _downloadProgress =
    MutableStateFlow<DownloadProgressState>(DownloadProgressState.Idle)
  private val _playImportFeedback = MutableStateFlow<String?>(null)

  private var discoveryJob: Job? = null

  private val inputDeviceListener =
    object : InputManager.InputDeviceListener {
      override fun onInputDeviceAdded(deviceId: Int) = refreshHardwareProfile()

      override fun onInputDeviceRemoved(deviceId: Int) = refreshHardwareProfile()

      override fun onInputDeviceChanged(deviceId: Int) = refreshHardwareProfile()
    }

  init {
    inputManager?.registerInputDeviceListener(inputDeviceListener, null)
    syncLiveGames()
  }

  override fun onCleared() {
    super.onCleared()
    inputManager?.unregisterInputDeviceListener(inputDeviceListener)
    voiceReviewManager.release()
  }

  val uiState: StateFlow<PadVaultUiState> =
    combine(
      _selectedTab,
      _selectedGameId,
      _filters,
      _discoveredGames,
      repository.userStates,
      repository.userReviewsByGame,
      _deviceProfile,
      PersonalizationPreferences.observe(application),
      _liveDiscoveryState,
      DownloadFolderManager.observeDestination(application),
      _downloadProgress,
      voiceReviewManager.state,
      _playImportFeedback,
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      val tab = values[0] as StoreTab
      val gameId = values[1] as String?
      val filters = values[2] as StoreFilterState
      @Suppress("UNCHECKED_CAST")
      val allGames = values[3] as List<LocalGame>
      @Suppress("UNCHECKED_CAST")
      val userStates = values[4] as Map<String, GameUserState>
      @Suppress("UNCHECKED_CAST")
      val userReviews = values[5] as Map<String, List<GameReview>>
      val deviceProfile = values[6] as DeviceHardwareProfile?
      val personalization = values[7] as PersonalizationSettings
      val liveState = values[8] as LiveDiscoveryState
      val downloadDest = values[9] as DownloadDestination
      val dlProgress = values[10] as DownloadProgressState
      val voiceState = values[11] as VoiceRecorderState
      val importFeedback = values[12] as String?

      val filtered =
        applyFiltersAndSort(
          source = allGames,
          filters = filters,
          includeCloudGames = personalization.includeCloudGames,
          deviceProfile = deviceProfile,
          personalization = personalization,
        )
      val eligibleForRecs =
        if (personalization.includeCloudGames) allGames
        else allGames.filter { !it.isCloudGame }
      val recs =
        if (personalization.usePhoneSpecsForRecs || personalization.includeGooglePlayData) {
          computeRecommendations(eligibleForRecs, deviceProfile, personalization).take(5)
        } else {
          emptyList()
        }

      PadVaultUiState(
        selectedTab = tab,
        selectedGameId = gameId,
        filters = filters,
        allGames = allGames,
        filteredGames = filtered,
        recommendedMatches = recs,
        userStates = userStates,
        userReviewsByGame = userReviews,
        deviceProfile = deviceProfile,
        personalization = personalization,
        liveDiscoveryState = liveState,
        downloadDestination = downloadDest,
        downloadProgress = dlProgress,
        voiceRecorderState = voiceState,
        playImportFeedback = importFeedback,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = PadVaultUiState(deviceProfile = _deviceProfile.value),
    )

  fun syncLiveGames(
    queryOverride: String? = null,
    includeCloudOverride: Boolean? = null,
    clearBeforeScan: Boolean = false,
  ) {
    discoveryJob?.cancel()
    discoveryJob =
      viewModelScope.launch {
        val currentPrefs = PersonalizationPreferences.observe(getApplication()).first()
        val includeCloud = includeCloudOverride ?: currentPrefs.includeCloudGames
        val query = (queryOverride ?: _filters.value.searchQuery).trim()

        if (clearBeforeScan) {
          _discoveredGames.value = emptyList()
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
          ) { sourceName, batch ->
            val merged = (_discoveredGames.value + batch).distinctBy { it.id }
            _discoveredGames.value = merged
            synchronized(completedSources) {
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
            val total = _discoveredGames.value.size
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
      }
  }

  fun refreshHardwareProfile() {
    _deviceProfile.value = DeviceHardwareChecker.inspectDevice(getApplication())
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { PersonalizationPreferences.setThemeMode(getApplication(), mode) }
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

  fun setIncludeCloudGames(enabled: Boolean) {
    viewModelScope.launch {
      PersonalizationPreferences.setIncludeCloudGames(getApplication(), enabled)
      if (enabled && _discoveredGames.value.none { it.isCloudGame }) {
        syncLiveGames(includeCloudOverride = true, clearBeforeScan = false)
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
  }

  fun closeGameDetail() {
    voiceReviewManager.stopPlayback()
    voiceReviewManager.cancelRecording()
    _selectedGameId.value = null
  }

  fun updateSearchQuery(query: String) {
    _filters.value = _filters.value.copy(searchQuery = query)
  }

  fun toggleOfflineOnly() {
    _filters.value = _filters.value.copy(offlineOnly = !_filters.value.offlineOnly)
  }

  fun toggleBtControllerOnly() {
    _filters.value = _filters.value.copy(btControllerOnly = !_filters.value.btControllerOnly)
  }

  fun toggleIndieOnly() {
    _filters.value = _filters.value.copy(indieOnly = !_filters.value.indieOnly)
  }

  fun toggleFreeOnly() {
    _filters.value = _filters.value.copy(freeOnly = !_filters.value.freeOnly)
  }

  fun toggleHideRegionLocked() {
    _filters.value = _filters.value.copy(hideRegionLocked = !_filters.value.hideRegionLocked)
  }

  fun toggleNotOnGooglePlayOnly() {
    _filters.value = _filters.value.copy(notOnGooglePlayOnly = !_filters.value.notOnGooglePlayOnly)
  }

  fun selectPictureFilter(filter: PictureFilter) {
    _filters.value = _filters.value.copy(pictureFilter = filter)
  }

  fun selectDimensionFilter(filter: DimensionFilter) {
    _filters.value = _filters.value.copy(dimensionFilter = filter)
  }

  fun selectOrientationFilter(filter: OrientationFilter) {
    _filters.value = _filters.value.copy(orientationFilter = filter)
  }

  fun selectContentRatingFilter(filter: ContentRatingFilter) {
    _filters.value = _filters.value.copy(contentRatingFilter = filter)
  }

  fun selectPixelArtFilter(filter: PixelArtFilter) {
    _filters.value = _filters.value.copy(pixelArtFilter = filter)
  }

  fun selectGachaFilter(filter: GachaFilter) {
    _filters.value = _filters.value.copy(gachaFilter = filter)
  }

  fun selectIapFilter(filter: IapFilter) {
    _filters.value = _filters.value.copy(iapFilter = filter)
  }

  fun selectAdsFilter(filter: AdsFilter) {
    _filters.value = _filters.value.copy(adsFilter = filter)
  }

  fun selectSource(source: SourcePlatform?) {
    _filters.value =
      _filters.value.copy(
        selectedSource = if (_filters.value.selectedSource == source) null else source
      )
  }

  fun selectGenre(genre: GameGenre?) {
    _filters.value =
      _filters.value.copy(
        selectedGenre = if (_filters.value.selectedGenre == genre) null else genre
      )
  }

  fun setSortOption(option: SortOption) {
    _filters.value = _filters.value.copy(sortOption = option)
  }

  fun clearFilters() {
    _filters.value = StoreFilterState()
  }

  fun toggleWishlist(gameId: String) {
    viewModelScope.launch { repository.toggleWishlist(gameId) }
  }

  fun addToVault(gameId: String) {
    viewModelScope.launch { repository.addToVault(gameId) }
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
        onSuccess = { path ->
          repository.addToVault(game.id)
          _downloadProgress.value = DownloadProgressState.Completed(game.id, path)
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

    fun computeRecommendations(
      games: List<LocalGame>,
      deviceProfile: DeviceHardwareProfile?,
      personalization: PersonalizationSettings,
    ): List<RecommendationMatch> {
      return games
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
      deviceProfile: DeviceHardwareProfile? = null,
      personalization: PersonalizationSettings = PersonalizationSettings(),
    ): List<LocalGame> {
      val query = filters.searchQuery.trim()
      val filtered =
        source.filter { game ->
          val matchesCloud = includeCloudGames || !game.isCloudGame
          val matchesQuery =
            query.isEmpty() ||
              game.title.contains(query, ignoreCase = true) ||
              game.developer.contains(query, ignoreCase = true) ||
              game.genre.label.contains(query, ignoreCase = true) ||
              game.originCountry.contains(query, ignoreCase = true) ||
              game.paymentSummary.contains(query, ignoreCase = true) ||
              game.primarySource.label.contains(query, ignoreCase = true) ||
              game.shortTagline.contains(query, ignoreCase = true)
          val matchesOffline = !filters.offlineOnly || (!game.isCloudGame && game.isOfflinePlayable)
          val matchesBt =
            !filters.btControllerOnly ||
              game.controllerSupport == ControllerSupport.FULL_BLUETOOTH
          val matchesIndie = !filters.indieOnly || game.isIndie
          val matchesFree = !filters.freeOnly || game.priceCents == 0
          val matchesRegion = !filters.hideRegionLocked || !game.isRegionLocked
          val matchesNotOnPlay = !filters.notOnGooglePlayOnly || !game.isOnGooglePlay
          val matchesPictures =
            when (filters.pictureFilter) {
              PictureFilter.ALL -> true
              PictureFilter.WITH_PICTURES -> game.hasPictures
              PictureFilter.NO_PICTURES -> !game.hasPictures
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
          val matchesSource =
            when (filters.selectedSource) {
              null -> true
              SourcePlatform.GOOGLE_PLAY -> game.isOnGooglePlay
              else ->
                game.primarySource == filters.selectedSource ||
                  filters.selectedSource in game.additionalSources
            }
          val matchesGenre = filters.selectedGenre == null || game.genre == filters.selectedGenre

          matchesCloud &&
            matchesQuery &&
            matchesOffline &&
            matchesBt &&
            matchesIndie &&
            matchesFree &&
            matchesRegion &&
            matchesNotOnPlay &&
            matchesPictures &&
            matchesDimension &&
            matchesOrientation &&
            matchesContentRating &&
            matchesPixel &&
            matchesGacha &&
            matchesIap &&
            matchesAds &&
            matchesSource &&
            matchesGenre
        }

      return when (filters.sortOption) {
        SortOption.PRIORITY ->
          filtered.sortedWith(
            compareBy<LocalGame> { it.storePriorityTier }
              .thenByDescending { it.rating }
              .thenBy { it.priceCents }
          )
        SortOption.BEST_FOR_PHONE ->
          filtered.sortedByDescending { game ->
            scoreGame(game, deviceProfile, personalization).score
          }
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
        SortOption.STORAGE_SMALLEST ->
          filtered.sortedWith(
            compareBy<LocalGame> { it.specs.estimatedTotalStorageMb }
              .thenBy { it.storePriorityTier }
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

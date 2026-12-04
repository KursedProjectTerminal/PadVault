package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameUserState
import com.example.model.AdsFilter
import com.example.model.AppThemeMode
import com.example.model.ContentRatingFilter
import com.example.model.ControllerFilter
import com.example.model.ControllerSupport
import com.example.model.DimensionFilter
import com.example.model.GachaFilter
import com.example.model.GameGenre
import com.example.model.GameLanguage
import com.example.model.GameStyle
import com.example.model.IapFilter
import com.example.model.LocalGame
import com.example.model.MinRatingFilter
import com.example.model.OrientationFilter
import com.example.model.PictureFilter
import com.example.model.PixelArtFilter
import com.example.model.PlayStoreFilter
import com.example.model.PriceFilter
import com.example.model.SortOption
import com.example.model.SourcePlatform
import com.example.model.SpecIntensityFilter
import com.example.model.StorageSizeFilter
import com.example.ui.PadVaultUiState
import com.example.ui.PadVaultViewModel
import com.example.ui.StoreTab
import com.example.ui.components.AddCustomGameDialog
import com.example.ui.components.AllFiltersDialog
import com.example.ui.components.PersonalizationDialog
import com.example.ui.components.PixelEdgeSpritesOverlay
import com.example.ui.components.SweetAwningStrip
import com.example.ui.components.ThemeStudioDialog
import com.example.ui.screens.GameDetailScreen
import com.example.ui.screens.RandomGameScreen
import com.example.ui.screens.SpecsLabScreen
import com.example.ui.screens.StorefrontScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.SweetBytesTheme
import com.example.ui.theme.colorSchemeForTheme
import com.example.util.AndroidSystemLinks

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: PadVaultViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val themeMode = uiState.personalization.themeMode

      SideEffect {
        val cs = colorSchemeForTheme(themeMode)
        val isLight =
          themeMode == AppThemeMode.LIGHT ||
            themeMode == AppThemeMode.COZY_TEA_TIME ||
            themeMode == AppThemeMode.SUNNY_PICNIC
        enableEdgeToEdge(
          statusBarStyle =
            if (isLight) SystemBarStyle.light(cs.background.toArgb(), cs.background.toArgb())
            else SystemBarStyle.dark(cs.background.toArgb()),
          navigationBarStyle =
            if (isLight) SystemBarStyle.light(cs.surface.toArgb(), cs.surface.toArgb())
            else SystemBarStyle.dark(cs.surface.toArgb()),
        )
      }

      SweetBytesTheme(themeMode = themeMode) {
        val folderPickerLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
            if (uri != null) {
              viewModel.onDownloadFolderSelected(uri)
            }
          }

        val playTakeoutLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
              viewModel.importGooglePlayTakeout(uri)
            }
          }

        SweetBytesRoot(
          uiState = uiState,
          onSelectTab = viewModel::selectTab,
          onOpenGame = viewModel::openGame,
          onCloseGame = viewModel::closeGameDetail,
          onSelectTheme = viewModel::setThemeMode,
          onTogglePixelSprites = viewModel::setEnablePixelSprites,
          onTogglePhoneSpecsRecs = viewModel::setUsePhoneSpecsForRecs,
          onToggleIncludeGooglePlayData = viewModel::setIncludeGooglePlayData,
          onLinkGooglePlayStoreDirect = { url ->
            AndroidSystemLinks.openGooglePlayDirectUrl(this@MainActivity, url)
            viewModel.linkGooglePlayStore(
              accountLabel = "Google Play Store App",
              syncDetail = "Linked directly to Google Play Store • Order & Google Pay history opened",
            )
          },
          onOpenGooglePlayUrl = { url ->
            AndroidSystemLinks.openGooglePlayDirectUrl(this@MainActivity, url)
          },
          onUnlinkGooglePlayStore = viewModel::unlinkGooglePlayStore,
          onToggleIncludeOnlineGames = viewModel::setIncludeOnlineGames,
          onToggleIncludeCloudGames = viewModel::setIncludeCloudGames,
          onTogglePlayGenre = viewModel::togglePlayPreferredGenre,
          onImportPlayTakeout = {
            playTakeoutLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
          },
          onClearPlayData = viewModel::clearGooglePlayData,
          onSyncLiveGames = { viewModel.syncLiveGames(clearBeforeScan = false) },
          onPullRefreshStore = viewModel::pullToRefreshStore,
          onPullRefreshRandom = viewModel::pullToRefreshRandom,
          onRerollRandom = viewModel::rerollRandomGame,
          onToggleRandomRespectsFilters = viewModel::setRandomRespectsFilters,
          onLoadMoreLiveGames = viewModel::loadMoreLiveGames,
          onRequestNext50 = viewModel::loadNextBatchOrLiveGames,
          onChooseDownloadFolder = { folderPickerLauncher.launch(null) },
          onResetDownloadFolder = viewModel::resetDownloadFolder,
          onDownloadToFolder = viewModel::downloadGameToChosenFolder,
          onSearchChange = viewModel::updateSearchQuery,
          onToggleOfflineOnly = viewModel::toggleOfflineOnly,
          onToggleBtControllerOnly = viewModel::toggleBtControllerOnly,
          onToggleIndieOnly = viewModel::toggleIndieOnly,
          onToggleFreeOnly = viewModel::toggleFreeOnly,
          onToggleHideRegionLocked = viewModel::toggleHideRegionLocked,
          onToggleNotOnGooglePlayOnly = viewModel::toggleNotOnGooglePlayOnly,
          onSelectPlayStoreFilter = viewModel::selectPlayStoreFilter,
          onSelectControllerFilter = viewModel::selectControllerFilter,
          onSelectPriceFilter = viewModel::selectPriceFilter,
          onSetPriceRange = viewModel::setPriceRange,
          onSelectMinRatingFilter = viewModel::selectMinRatingFilter,
          onSelectStorageFilter = viewModel::selectStorageFilter,
          onSelectPictureFilter = viewModel::selectPictureFilter,
          onSelectDimensionFilter = viewModel::selectDimensionFilter,
          onSelectOrientationFilter = viewModel::selectOrientationFilter,
          onSelectContentRatingFilter = viewModel::selectContentRatingFilter,
          onSelectPixelArtFilter = viewModel::selectPixelArtFilter,
          onSelectGachaFilter = viewModel::selectGachaFilter,
          onSelectIapFilter = viewModel::selectIapFilter,
          onSelectAdsFilter = viewModel::selectAdsFilter,
          onSelectSpecIntensityFilter = viewModel::selectSpecIntensityFilter,
          onSelectSource = viewModel::selectSource,
          onToggleGenre = viewModel::toggleGenre,
          onToggleStyle = viewModel::toggleStyle,
          onToggleLanguage = viewModel::toggleLanguage,
          onSelectSort = viewModel::setSortOption,
          onClearFilters = viewModel::clearFilters,
          onFilterByGenre = viewModel::openStoreFilteredByGenre,
          onFilterByStyle = viewModel::openStoreFilteredByStyle,
          onFilterBySource = viewModel::openStoreFilteredBySource,
          onFilterByLanguage = viewModel::openStoreFilteredByLanguage,
          onAddCustomGame = viewModel::addCustomGame,
          onDeleteCustomGame = viewModel::deleteCustomGame,
          onToggleWishlist = viewModel::toggleWishlist,
          onAddToVault = viewModel::addToVault,
          onRemoveFromVault = viewModel::removeFromVault,
          onSaveControllerNote = viewModel::saveControllerNote,
          onSubmitTextReview = viewModel::submitTextReview,
          onStartVoiceRecording = viewModel::startVoiceRecording,
          onStopAndSaveVoiceReview = viewModel::stopAndSaveVoiceReview,
          onCancelVoiceRecording = viewModel::cancelVoiceRecording,
          onToggleReviewPlayback = viewModel::toggleReviewPlayback,
          onDeleteUserReview = viewModel::deleteUserReview,
          onRefreshHardware = viewModel::refreshHardwareProfile,
        )
      }
    }
  }
}

@Composable
fun SweetBytesRoot(
  uiState: PadVaultUiState,
  onSelectTab: (StoreTab) -> Unit,
  onOpenGame: (String) -> Unit,
  onCloseGame: () -> Unit,
  onSelectTheme: (AppThemeMode) -> Unit,
  onTogglePixelSprites: (Boolean) -> Unit,
  onTogglePhoneSpecsRecs: (Boolean) -> Unit,
  onToggleIncludeGooglePlayData: (Boolean) -> Unit,
  onLinkGooglePlayStoreDirect: (String) -> Unit,
  onOpenGooglePlayUrl: (String) -> Unit,
  onUnlinkGooglePlayStore: () -> Unit,
  onToggleIncludeOnlineGames: (Boolean) -> Unit,
  onToggleIncludeCloudGames: (Boolean) -> Unit,
  onTogglePlayGenre: (GameGenre) -> Unit,
  onImportPlayTakeout: () -> Unit,
  onClearPlayData: () -> Unit,
  onSyncLiveGames: () -> Unit,
  onPullRefreshStore: () -> Unit,
  onPullRefreshRandom: () -> Unit,
  onRerollRandom: () -> Unit,
  onToggleRandomRespectsFilters: (Boolean) -> Unit,
  onLoadMoreLiveGames: () -> Unit,
  onRequestNext50: () -> Unit,
  onChooseDownloadFolder: () -> Unit,
  onResetDownloadFolder: () -> Unit,
  onDownloadToFolder: (LocalGame) -> Unit,
  onSearchChange: (String) -> Unit,
  onToggleOfflineOnly: () -> Unit,
  onToggleBtControllerOnly: () -> Unit,
  onToggleIndieOnly: () -> Unit,
  onToggleFreeOnly: () -> Unit,
  onToggleHideRegionLocked: () -> Unit,
  onToggleNotOnGooglePlayOnly: () -> Unit,
  onSelectPlayStoreFilter: (PlayStoreFilter) -> Unit,
  onSelectControllerFilter: (ControllerFilter) -> Unit,
  onSelectPriceFilter: (PriceFilter) -> Unit,
  onSetPriceRange: (Int, Int) -> Unit,
  onSelectMinRatingFilter: (MinRatingFilter) -> Unit,
  onSelectStorageFilter: (StorageSizeFilter) -> Unit,
  onSelectPictureFilter: (PictureFilter) -> Unit,
  onSelectDimensionFilter: (DimensionFilter) -> Unit,
  onSelectOrientationFilter: (OrientationFilter) -> Unit,
  onSelectContentRatingFilter: (ContentRatingFilter) -> Unit,
  onSelectPixelArtFilter: (PixelArtFilter) -> Unit,
  onSelectGachaFilter: (GachaFilter) -> Unit,
  onSelectIapFilter: (IapFilter) -> Unit,
  onSelectAdsFilter: (AdsFilter) -> Unit,
  onSelectSpecIntensityFilter: (SpecIntensityFilter) -> Unit,
  onSelectSource: (SourcePlatform?) -> Unit,
  onToggleGenre: (GameGenre) -> Unit,
  onToggleStyle: (GameStyle) -> Unit,
  onToggleLanguage: (GameLanguage) -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onClearFilters: () -> Unit,
  onFilterByGenre: (GameGenre) -> Unit,
  onFilterByStyle: (GameStyle) -> Unit,
  onFilterBySource: (SourcePlatform) -> Unit,
  onFilterByLanguage: (GameLanguage) -> Unit,
  onAddCustomGame: (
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
  ) -> Unit,
  onDeleteCustomGame: (String) -> Unit,
  onToggleWishlist: (String) -> Unit,
  onAddToVault: (String) -> Unit,
  onRemoveFromVault: (String) -> Unit,
  onSaveControllerNote: (String, String) -> Unit,
  onSubmitTextReview: (String, String, Int, String) -> Unit,
  onStartVoiceRecording: (String) -> Boolean,
  onStopAndSaveVoiceReview: (String, String, Int, String) -> Unit,
  onCancelVoiceRecording: () -> Unit,
  onToggleReviewPlayback: (String, String) -> Unit,
  onDeleteUserReview: (String, String?) -> Unit,
  onRefreshHardware: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  var showThemeStudio by remember { mutableStateOf(false) }
  var showPersonalization by remember { mutableStateOf(false) }
  var showAllFilters by remember { mutableStateOf(false) }
  var showAddCustomGame by remember { mutableStateOf(false) }

  if (showThemeStudio) {
    ThemeStudioDialog(
      currentTheme = uiState.personalization.themeMode,
      enablePixelSprites = uiState.personalization.enablePixelSprites,
      onSelectTheme = onSelectTheme,
      onTogglePixelSprites = onTogglePixelSprites,
      onDismiss = { showThemeStudio = false },
    )
  }

  if (showPersonalization) {
    PersonalizationDialog(
      personalization = uiState.personalization,
      deviceProfile = uiState.deviceProfile,
      playImportFeedback = uiState.playImportFeedback,
      onTogglePhoneSpecs = onTogglePhoneSpecsRecs,
      onToggleGooglePlayData = onToggleIncludeGooglePlayData,
      onLinkGooglePlayStoreDirect = onLinkGooglePlayStoreDirect,
      onOpenGooglePlayUrl = onOpenGooglePlayUrl,
      onUnlinkGooglePlayStore = onUnlinkGooglePlayStore,
      onToggleOnlineGames = onToggleIncludeOnlineGames,
      onToggleCloudGames = onToggleIncludeCloudGames,
      onTogglePlayGenre = onTogglePlayGenre,
      onImportPlayTakeout = onImportPlayTakeout,
      onClearPlayData = onClearPlayData,
      onDismiss = { showPersonalization = false },
    )
  }

  if (showAllFilters) {
    AllFiltersDialog(
      filters = uiState.filters,
      includeCloudGames = uiState.personalization.includeCloudGames,
      includeOnlineGames = uiState.personalization.includeOnlineGames,
      onToggleIncludeCloudGames = {
        onToggleIncludeCloudGames(!uiState.personalization.includeCloudGames)
      },
      onToggleIncludeOnlineGames = {
        onToggleIncludeOnlineGames(!uiState.personalization.includeOnlineGames)
      },
      onToggleOfflineOnly = onToggleOfflineOnly,
      onToggleBtControllerOnly = onToggleBtControllerOnly,
      onToggleIndieOnly = onToggleIndieOnly,
      onToggleFreeOnly = onToggleFreeOnly,
      onToggleHideRegionLocked = onToggleHideRegionLocked,
      onToggleNotOnGooglePlayOnly = onToggleNotOnGooglePlayOnly,
      onSelectPlayStoreFilter = onSelectPlayStoreFilter,
      onSelectControllerFilter = onSelectControllerFilter,
      onSelectPriceFilter = onSelectPriceFilter,
      onSetPriceRange = onSetPriceRange,
      onSelectMinRatingFilter = onSelectMinRatingFilter,
      onSelectStorageFilter = onSelectStorageFilter,
      onSelectPictureFilter = onSelectPictureFilter,
      onSelectDimensionFilter = onSelectDimensionFilter,
      onSelectOrientationFilter = onSelectOrientationFilter,
      onSelectContentRatingFilter = onSelectContentRatingFilter,
      onSelectPixelArtFilter = onSelectPixelArtFilter,
      onSelectGachaFilter = onSelectGachaFilter,
      onSelectIapFilter = onSelectIapFilter,
      onSelectAdsFilter = onSelectAdsFilter,
      onSelectSpecIntensityFilter = onSelectSpecIntensityFilter,
      onSelectSource = onSelectSource,
      onToggleGenre = onToggleGenre,
      onToggleStyle = onToggleStyle,
      onToggleLanguage = onToggleLanguage,
      onClearFilters = onClearFilters,
      onDismiss = { showAllFilters = false },
    )
  }

  if (showAddCustomGame) {
    AddCustomGameDialog(
      onAddGame = {
        title,
        developer,
        creatorUrl,
        genre,
        style,
        language,
        source,
        controllerSupport,
        isOfflinePlayable,
        priceDollarsText,
        minRamGb,
        storageMb ->
        onAddCustomGame(
          title,
          developer,
          creatorUrl,
          genre,
          style,
          language,
          source,
          controllerSupport,
          isOfflinePlayable,
          priceDollarsText,
          minRamGb,
          storageMb,
        )
        showAddCustomGame = false
      },
      onDismiss = { showAddCustomGame = false },
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = cs.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (!useRail && uiState.selectedGame == null) {
          SweetBytesBottomBar(
            selectedTab = uiState.selectedTab,
            vaultBadgeCount = uiState.vaultCount + uiState.wishlistCount,
            onSelectTab = onSelectTab,
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail && uiState.selectedGame == null) {
          SweetBytesNavigationRail(
            selectedTab = uiState.selectedTab,
            vaultBadgeCount = uiState.vaultCount + uiState.wishlistCount,
            onSelectTab = onSelectTab,
          )
        }

        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          val selectedGame = uiState.selectedGame
          if (selectedGame != null) {
            GameDetailScreen(
              game = selectedGame,
              userState = uiState.userStates[selectedGame.id] ?: GameUserState(),
              userReviews = uiState.userReviewsByGame[selectedGame.id].orEmpty(),
              deviceProfile = uiState.deviceProfile,
              downloadDestination = uiState.downloadDestination,
              downloadProgress = uiState.downloadProgress,
              voiceRecorderState = uiState.voiceRecorderState,
              onBack = onCloseGame,
              onToggleWishlist = { onToggleWishlist(selectedGame.id) },
              onAddToVault = { onAddToVault(selectedGame.id) },
              onRemoveFromVault = { onRemoveFromVault(selectedGame.id) },
              onSaveControllerNote = { note -> onSaveControllerNote(selectedGame.id, note) },
              onChooseDownloadFolder = onChooseDownloadFolder,
              onDownloadToFolder = { onDownloadToFolder(selectedGame) },
              onSubmitTextReview = { author, rating, comment ->
                onSubmitTextReview(selectedGame.id, author, rating, comment)
              },
              onStartVoiceRecording = { onStartVoiceRecording(selectedGame.id) },
              onStopAndSaveVoiceReview = { author, rating, caption ->
                onStopAndSaveVoiceReview(selectedGame.id, author, rating, caption)
              },
              onCancelVoiceRecording = onCancelVoiceRecording,
              onToggleReviewPlayback = onToggleReviewPlayback,
              onDeleteUserReview = onDeleteUserReview,
              isCustomGame = selectedGame.id in uiState.customGameIds,
              onDeleteCustomGame = { onDeleteCustomGame(selectedGame.id) },
              onFilterByGenre = onFilterByGenre,
              onFilterByStyle = onFilterByStyle,
              onFilterBySource = onFilterBySource,
              onFilterByLanguage = onFilterByLanguage,
              modifier = Modifier.widthIn(max = 840.dp).fillMaxHeight(),
            )
          } else {
            Crossfade(
              targetState = uiState.selectedTab,
              label = "tab_crossfade",
              modifier = Modifier.widthIn(max = 840.dp).fillMaxHeight(),
            ) { tab ->
              when (tab) {
                StoreTab.STORE ->
                  StorefrontScreen(
                    games = uiState.displayedGames,
                    totalMatchingCount = uiState.filteredGames.size,
                    totalCatalogCount = uiState.allGames.size,
                    recommendedMatches = uiState.recommendedMatches,
                    filters = uiState.filters,
                    userStates = uiState.userStates,
                    deviceProfile = uiState.deviceProfile,
                    personalization = uiState.personalization,
                    liveDiscoveryState = uiState.liveDiscoveryState,
                    isPullRefreshing = uiState.isPullRefreshing,
                    discoveryPage = uiState.discoveryPage,
                    downloadDestination = uiState.downloadDestination,
                    onOpenThemeStudio = { showThemeStudio = true },
                    onOpenPersonalization = { showPersonalization = true },
                    onOpenAllFilters = { showAllFilters = true },
                    onSyncLiveGames = onSyncLiveGames,
                    onPullRefreshStore = onPullRefreshStore,
                    onLoadMoreLiveGames = onLoadMoreLiveGames,
                    onRequestNext50 = onRequestNext50,
                    onChooseDownloadFolder = onChooseDownloadFolder,
                    onSearchChange = onSearchChange,
                    onToggleIncludeCloudGames = {
                      onToggleIncludeCloudGames(!uiState.personalization.includeCloudGames)
                    },
                    onToggleIncludeOnlineGames = {
                      onToggleIncludeOnlineGames(!uiState.personalization.includeOnlineGames)
                    },
                    onToggleOfflineOnly = onToggleOfflineOnly,
                    onToggleBtControllerOnly = onToggleBtControllerOnly,
                    onToggleIndieOnly = onToggleIndieOnly,
                    onToggleHideRegionLocked = onToggleHideRegionLocked,
                    onToggleNotOnGooglePlayOnly = onToggleNotOnGooglePlayOnly,
                    onSelectPlayStoreFilter = onSelectPlayStoreFilter,
                    onSelectControllerFilter = onSelectControllerFilter,
                    onSelectPriceFilter = onSelectPriceFilter,
                    onSetPriceRange = onSetPriceRange,
                    onSelectMinRatingFilter = onSelectMinRatingFilter,
                    onSelectStorageFilter = onSelectStorageFilter,
                    onSelectPictureFilter = onSelectPictureFilter,
                    onSelectDimensionFilter = onSelectDimensionFilter,
                    onSelectOrientationFilter = onSelectOrientationFilter,
                    onSelectContentRatingFilter = onSelectContentRatingFilter,
                    onSelectPixelArtFilter = onSelectPixelArtFilter,
                    onSelectGachaFilter = onSelectGachaFilter,
                    onSelectIapFilter = onSelectIapFilter,
                    onSelectAdsFilter = onSelectAdsFilter,
                    onSelectSpecIntensityFilter = onSelectSpecIntensityFilter,
                    onSelectSource = onSelectSource,
                    onToggleGenre = onToggleGenre,
                    onToggleStyle = onToggleStyle,
                    onToggleLanguage = onToggleLanguage,
                    onSelectSort = onSelectSort,
                    onClearFilters = onClearFilters,
                    onOpenGame = onOpenGame,
                    onToggleWishlist = onToggleWishlist,
                    onOpenSpecsLab = { onSelectTab(StoreTab.SPECS) },
                    onOpenAddCustomGame = { showAddCustomGame = true },
                  )
                StoreTab.RANDOM -> {
                  val randomPool =
                    if (uiState.randomRespectsFilters) uiState.filteredGames
                    else {
                      uiState.allGames.filter { game ->
                        (uiState.personalization.includeCloudGames || !game.isCloudGame) &&
                          (uiState.personalization.includeOnlineGames || !game.isOnlineOnly)
                      }
                    }
                  RandomGameScreen(
                    game = uiState.currentRandomGame,
                    eligibleCount = randomPool.size,
                    randomRespectsFilters = uiState.randomRespectsFilters,
                    isPullRefreshing = uiState.isPullRefreshing,
                    userState =
                      uiState.currentRandomGame?.let { uiState.userStates[it.id] }
                        ?: GameUserState(),
                    deviceProfile = uiState.deviceProfile,
                    liveDiscoveryState = uiState.liveDiscoveryState,
                    onPullRefreshRandom = onPullRefreshRandom,
                    onRerollRandom = onRerollRandom,
                    onToggleRandomRespectsFilters = onToggleRandomRespectsFilters,
                    onOpenGame = onOpenGame,
                    onToggleWishlist = onToggleWishlist,
                    onSyncLiveGames = onSyncLiveGames,
                  )
                }
                StoreTab.SPECS ->
                  SpecsLabScreen(
                    allGames = uiState.allGames,
                    deviceProfile = uiState.deviceProfile,
                    personalization = uiState.personalization,
                    onOpenPersonalization = { showPersonalization = true },
                    onRefreshHardware = onRefreshHardware,
                    onOpenGame = onOpenGame,
                  )
                StoreTab.VAULT ->
                  VaultScreen(
                    allGames = uiState.allGames,
                    userStates = uiState.userStates,
                    customGameIds = uiState.customGameIds,
                    deviceProfile = uiState.deviceProfile,
                    personalization = uiState.personalization,
                    playImportFeedback = uiState.playImportFeedback,
                    downloadDestination = uiState.downloadDestination,
                    onSelectTheme = onSelectTheme,
                    onTogglePixelSprites = onTogglePixelSprites,
                    onToggleOnlineGames = onToggleIncludeOnlineGames,
                    onToggleCloudGames = onToggleIncludeCloudGames,
                    onLinkGooglePlayStoreDirect = onLinkGooglePlayStoreDirect,
                    onOpenGooglePlayUrl = onOpenGooglePlayUrl,
                    onUnlinkGooglePlayStore = onUnlinkGooglePlayStore,
                    onImportPlayTakeout = onImportPlayTakeout,
                    onChooseDownloadFolder = onChooseDownloadFolder,
                    onResetDownloadFolder = onResetDownloadFolder,
                    onOpenAddCustomGame = { showAddCustomGame = true },
                    onDeleteCustomGame = onDeleteCustomGame,
                    onOpenGame = onOpenGame,
                    onToggleWishlist = onToggleWishlist,
                    onExploreStore = { onSelectTab(StoreTab.STORE) },
                  )
              }
            }
          }
        }
      }
    }

    // Optional cute moving non-AI pixel sprites playing around the screen edges
    PixelEdgeSpritesOverlay(
      themeMode = uiState.personalization.themeMode,
      enabled = uiState.personalization.enablePixelSprites,
    )
  }
}

@Composable
private fun SweetBytesBottomBar(
  selectedTab: StoreTab,
  vaultBadgeCount: Int,
  onSelectTab: (StoreTab) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Column {
    SweetAwningStrip()
    NavigationBar(
      containerColor = cs.surface,
      tonalElevation = 0.dp,
    ) {
      StoreTab.entries.forEach { tab ->
        val selected = selectedTab == tab
        val icon =
          when (tab) {
            StoreTab.STORE ->
              if (selected) Icons.Rounded.SportsEsports else Icons.Outlined.SportsEsports
            StoreTab.RANDOM -> if (selected) Icons.Rounded.Shuffle else Icons.Outlined.Shuffle
            StoreTab.SPECS -> if (selected) Icons.Rounded.Memory else Icons.Outlined.Memory
            StoreTab.VAULT ->
              if (selected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
          }
        NavigationBarItem(
          selected = selected,
          onClick = { onSelectTab(tab) },
          modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
          icon = {
            if (tab == StoreTab.VAULT && vaultBadgeCount > 0) {
              BadgedBox(
                badge = {
                  Badge(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                  ) {
                    Text(vaultBadgeCount.toString())
                  }
                }
              ) {
                Icon(imageVector = icon, contentDescription = tab.label)
              }
            } else {
              Icon(imageVector = icon, contentDescription = tab.label)
            }
          },
          label = { Text(tab.label) },
          colors =
            NavigationBarItemDefaults.colors(
              selectedIconColor = cs.primary,
              selectedTextColor = cs.primary,
              indicatorColor = cs.primaryContainer,
              unselectedIconColor = cs.onSurfaceVariant,
              unselectedTextColor = cs.onSurfaceVariant,
            ),
        )
      }
    }
  }
}

@Composable
private fun SweetBytesNavigationRail(
  selectedTab: StoreTab,
  vaultBadgeCount: Int,
  onSelectTab: (StoreTab) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  NavigationRail(containerColor = cs.surface) {
    StoreTab.entries.forEach { tab ->
      val selected = selectedTab == tab
      val icon =
        when (tab) {
          StoreTab.STORE ->
            if (selected) Icons.Rounded.SportsEsports else Icons.Outlined.SportsEsports
          StoreTab.RANDOM -> if (selected) Icons.Rounded.Shuffle else Icons.Outlined.Shuffle
          StoreTab.SPECS -> if (selected) Icons.Rounded.Memory else Icons.Outlined.Memory
          StoreTab.VAULT ->
            if (selected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
        }
      NavigationRailItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
        icon = {
          if (tab == StoreTab.VAULT && vaultBadgeCount > 0) {
            BadgedBox(
              badge = {
                Badge(
                  containerColor = cs.primary,
                  contentColor = cs.onPrimary,
                ) {
                  Text(vaultBadgeCount.toString())
                }
              }
            ) {
              Icon(imageVector = icon, contentDescription = tab.label)
            }
          } else {
            Icon(imageVector = icon, contentDescription = tab.label)
          }
        },
        label = { Text(tab.label) },
        colors =
          NavigationRailItemDefaults.colors(
            selectedIconColor = cs.primary,
            selectedTextColor = cs.primary,
            indicatorColor = cs.primaryContainer,
            unselectedIconColor = cs.onSurfaceVariant,
            unselectedTextColor = cs.onSurfaceVariant,
          ),
      )
    }
  }
}

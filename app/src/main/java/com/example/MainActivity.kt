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
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Memory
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
import com.example.model.DimensionFilter
import com.example.model.GachaFilter
import com.example.model.GameGenre
import com.example.model.IapFilter
import com.example.model.LocalGame
import com.example.model.OrientationFilter
import com.example.model.PictureFilter
import com.example.model.PixelArtFilter
import com.example.model.SortOption
import com.example.model.SourcePlatform
import com.example.ui.PadVaultUiState
import com.example.ui.PadVaultViewModel
import com.example.ui.StoreTab
import com.example.ui.components.AllFiltersDialog
import com.example.ui.components.PersonalizationDialog
import com.example.ui.components.ThemeStudioDialog
import com.example.ui.screens.GameDetailScreen
import com.example.ui.screens.SpecsLabScreen
import com.example.ui.screens.StorefrontScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.PadVaultTheme
import com.example.ui.theme.colorSchemeForTheme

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
        val isLight = themeMode == AppThemeMode.LIGHT
        enableEdgeToEdge(
          statusBarStyle =
            if (isLight) SystemBarStyle.light(cs.background.toArgb(), cs.background.toArgb())
            else SystemBarStyle.dark(cs.background.toArgb()),
          navigationBarStyle =
            if (isLight) SystemBarStyle.light(cs.surface.toArgb(), cs.surface.toArgb())
            else SystemBarStyle.dark(cs.surface.toArgb()),
        )
      }

      PadVaultTheme(themeMode = themeMode) {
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

        PadVaultRoot(
          uiState = uiState,
          onSelectTab = viewModel::selectTab,
          onOpenGame = viewModel::openGame,
          onCloseGame = viewModel::closeGameDetail,
          onSelectTheme = viewModel::setThemeMode,
          onTogglePhoneSpecsRecs = viewModel::setUsePhoneSpecsForRecs,
          onToggleIncludeGooglePlayData = viewModel::setIncludeGooglePlayData,
          onToggleIncludeCloudGames = viewModel::setIncludeCloudGames,
          onTogglePlayGenre = viewModel::togglePlayPreferredGenre,
          onImportPlayTakeout = {
            playTakeoutLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
          },
          onClearPlayData = viewModel::clearGooglePlayData,
          onSyncLiveGames = { viewModel.syncLiveGames(clearBeforeScan = false) },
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
          onSelectPictureFilter = viewModel::selectPictureFilter,
          onSelectDimensionFilter = viewModel::selectDimensionFilter,
          onSelectOrientationFilter = viewModel::selectOrientationFilter,
          onSelectContentRatingFilter = viewModel::selectContentRatingFilter,
          onSelectPixelArtFilter = viewModel::selectPixelArtFilter,
          onSelectGachaFilter = viewModel::selectGachaFilter,
          onSelectIapFilter = viewModel::selectIapFilter,
          onSelectAdsFilter = viewModel::selectAdsFilter,
          onSelectSource = viewModel::selectSource,
          onSelectGenre = viewModel::selectGenre,
          onSelectSort = viewModel::setSortOption,
          onClearFilters = viewModel::clearFilters,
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
fun PadVaultRoot(
  uiState: PadVaultUiState,
  onSelectTab: (StoreTab) -> Unit,
  onOpenGame: (String) -> Unit,
  onCloseGame: () -> Unit,
  onSelectTheme: (AppThemeMode) -> Unit,
  onTogglePhoneSpecsRecs: (Boolean) -> Unit,
  onToggleIncludeGooglePlayData: (Boolean) -> Unit,
  onToggleIncludeCloudGames: (Boolean) -> Unit,
  onTogglePlayGenre: (GameGenre) -> Unit,
  onImportPlayTakeout: () -> Unit,
  onClearPlayData: () -> Unit,
  onSyncLiveGames: () -> Unit,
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
  onSelectPictureFilter: (PictureFilter) -> Unit,
  onSelectDimensionFilter: (DimensionFilter) -> Unit,
  onSelectOrientationFilter: (OrientationFilter) -> Unit,
  onSelectContentRatingFilter: (ContentRatingFilter) -> Unit,
  onSelectPixelArtFilter: (PixelArtFilter) -> Unit,
  onSelectGachaFilter: (GachaFilter) -> Unit,
  onSelectIapFilter: (IapFilter) -> Unit,
  onSelectAdsFilter: (AdsFilter) -> Unit,
  onSelectSource: (SourcePlatform?) -> Unit,
  onSelectGenre: (GameGenre?) -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onClearFilters: () -> Unit,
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

  if (showThemeStudio) {
    ThemeStudioDialog(
      currentTheme = uiState.personalization.themeMode,
      onSelectTheme = onSelectTheme,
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
      onToggleIncludeCloudGames = {
        onToggleIncludeCloudGames(!uiState.personalization.includeCloudGames)
      },
      onToggleOfflineOnly = onToggleOfflineOnly,
      onToggleBtControllerOnly = onToggleBtControllerOnly,
      onToggleIndieOnly = onToggleIndieOnly,
      onToggleFreeOnly = onToggleFreeOnly,
      onToggleHideRegionLocked = onToggleHideRegionLocked,
      onToggleNotOnGooglePlayOnly = onToggleNotOnGooglePlayOnly,
      onSelectPictureFilter = onSelectPictureFilter,
      onSelectDimensionFilter = onSelectDimensionFilter,
      onSelectOrientationFilter = onSelectOrientationFilter,
      onSelectContentRatingFilter = onSelectContentRatingFilter,
      onSelectPixelArtFilter = onSelectPixelArtFilter,
      onSelectGachaFilter = onSelectGachaFilter,
      onSelectIapFilter = onSelectIapFilter,
      onSelectAdsFilter = onSelectAdsFilter,
      onSelectSource = onSelectSource,
      onSelectGenre = onSelectGenre,
      onClearFilters = onClearFilters,
      onDismiss = { showAllFilters = false },
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = cs.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (!useRail && uiState.selectedGame == null) {
          PadVaultBottomBar(
            selectedTab = uiState.selectedTab,
            vaultBadgeCount = uiState.vaultCount + uiState.wishlistCount,
            onSelectTab = onSelectTab,
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail && uiState.selectedGame == null) {
          PadVaultNavigationRail(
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
                    games = uiState.filteredGames,
                    totalCatalogCount = uiState.allGames.size,
                    recommendedMatches = uiState.recommendedMatches,
                    filters = uiState.filters,
                    userStates = uiState.userStates,
                    deviceProfile = uiState.deviceProfile,
                    personalization = uiState.personalization,
                    liveDiscoveryState = uiState.liveDiscoveryState,
                    downloadDestination = uiState.downloadDestination,
                    onOpenThemeStudio = { showThemeStudio = true },
                    onOpenPersonalization = { showPersonalization = true },
                    onOpenAllFilters = { showAllFilters = true },
                    onSyncLiveGames = onSyncLiveGames,
                    onChooseDownloadFolder = onChooseDownloadFolder,
                    onSearchChange = onSearchChange,
                    onToggleIncludeCloudGames = {
                      onToggleIncludeCloudGames(!uiState.personalization.includeCloudGames)
                    },
                    onToggleOfflineOnly = onToggleOfflineOnly,
                    onToggleBtControllerOnly = onToggleBtControllerOnly,
                    onToggleNotOnGooglePlayOnly = onToggleNotOnGooglePlayOnly,
                    onSelectDimensionFilter = onSelectDimensionFilter,
                    onSelectOrientationFilter = onSelectOrientationFilter,
                    onSelectSort = onSelectSort,
                    onClearFilters = onClearFilters,
                    onOpenGame = onOpenGame,
                    onToggleWishlist = onToggleWishlist,
                    onOpenSpecsLab = { onSelectTab(StoreTab.SPECS) },
                  )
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
                    deviceProfile = uiState.deviceProfile,
                    downloadDestination = uiState.downloadDestination,
                    onChooseDownloadFolder = onChooseDownloadFolder,
                    onResetDownloadFolder = onResetDownloadFolder,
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
  }
}

@Composable
private fun PadVaultBottomBar(
  selectedTab: StoreTab,
  vaultBadgeCount: Int,
  onSelectTab: (StoreTab) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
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

@Composable
private fun PadVaultNavigationRail(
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

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.GameUserState
import com.example.data.PersonalizationSettings
import com.example.download.DownloadDestination
import com.example.hardware.CheckStatus
import com.example.hardware.DeviceHardwareChecker
import com.example.hardware.DeviceHardwareProfile
import com.example.model.AdsFilter
import com.example.model.AppThemeMode
import com.example.model.ContentRatingFilter
import com.example.model.ControllerFilter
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
import com.example.ui.LiveDiscoveryState
import com.example.ui.PRICE_RANGE_MAX_DOLLARS
import com.example.ui.RecommendationMatch
import com.example.ui.StoreFilterState
import com.example.ui.components.DirectApkBadge
import com.example.ui.components.GameCoverArt
import com.example.ui.components.GameplayVideoBadge
import com.example.ui.components.GenrePill
import com.example.ui.components.OfflineTag
import com.example.ui.components.PaymentMethodPill
import com.example.ui.components.PriorityPill
import com.example.ui.components.RegionPill
import com.example.ui.components.SpecBadgeChip
import com.example.ui.components.StoreFilterSidebar
import com.example.ui.components.StylePill
import com.example.ui.components.SweetAwningStrip
import com.example.ui.components.ThemeAmbientDecor
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusWarn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorefrontScreen(
  games: List<LocalGame>,
  totalMatchingCount: Int = games.size,
  totalCatalogCount: Int,
  recommendedMatches: List<RecommendationMatch>,
  filters: StoreFilterState,
  userStates: Map<String, GameUserState>,
  deviceProfile: DeviceHardwareProfile?,
  personalization: PersonalizationSettings,
  liveDiscoveryState: LiveDiscoveryState,
  isPullRefreshing: Boolean,
  discoveryPage: Int,
  downloadDestination: DownloadDestination,
  onOpenThemeStudio: () -> Unit,
  onOpenPersonalization: () -> Unit,
  onOpenAllFilters: () -> Unit,
  onSyncLiveGames: () -> Unit,
  onPullRefreshStore: () -> Unit,
  onLoadMoreLiveGames: () -> Unit,
  onRequestNext50: () -> Unit = onLoadMoreLiveGames,
  onChooseDownloadFolder: () -> Unit,
  onSearchChange: (String) -> Unit,
  onToggleIncludeCloudGames: () -> Unit,
  onToggleIncludeOnlineGames: () -> Unit,
  onToggleOfflineOnly: () -> Unit,
  onToggleBtControllerOnly: () -> Unit,
  onToggleIndieOnly: () -> Unit,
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
  onOpenGame: (String) -> Unit,
  onToggleWishlist: (String) -> Unit,
  onOpenSpecsLab: () -> Unit,
  onOpenAddCustomGame: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val themeMode = LocalAppThemeMode.current
  var isSidebarExpanded by rememberSaveable { mutableStateOf(false) }
  val listState = rememberLazyListState()

  BackHandler(enabled = isSidebarExpanded) {
    isSidebarExpanded = false
  }

  LaunchedEffect(listState, games.size, totalMatchingCount) {
    snapshotFlow {
      val layoutInfo = listState.layoutInfo
      val totalItems = layoutInfo.totalItemsCount
      val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
      val hasLocalBuffer = games.size < totalMatchingCount
      val nearBottom = totalItems > 0 && lastVisible >= (totalItems - 10).coerceAtLeast(0)
      nearBottom && (hasLocalBuffer || lastVisible >= 12 || listState.isScrollInProgress)
    }
      .distinctUntilChanged()
      .collect { shouldLoadNext ->
        if (shouldLoadNext && games.isNotEmpty()) {
          onRequestNext50()
        }
      }
  }

  val activeFilterCount =
    remember(filters) {
      val baseCount =
        listOf(
            filters.offlineOnly,
            filters.controllerFilter != ControllerFilter.ALL || filters.btControllerOnly,
            filters.indieOnly,
            filters.priceFilter != PriceFilter.ALL || filters.freeOnly || filters.hasCustomPriceRange,
            filters.hideRegionLocked,
            filters.playStoreFilter != PlayStoreFilter.ALL || filters.notOnGooglePlayOnly,
            filters.minRatingFilter != MinRatingFilter.ALL,
            filters.storageFilter != StorageSizeFilter.ALL,
            filters.pictureFilter != PictureFilter.ALL,
            filters.dimensionFilter != DimensionFilter.ALL,
            filters.orientationFilter != OrientationFilter.ALL,
            filters.contentRatingFilter != ContentRatingFilter.ALL_PG13,
            filters.pixelArtFilter != PixelArtFilter.ALL,
            filters.gachaFilter != GachaFilter.ALL,
            filters.iapFilter != IapFilter.ALL,
            filters.adsFilter != AdsFilter.ALL,
            filters.specIntensityFilter != SpecIntensityFilter.ALL,
            filters.selectedSource != null,
          )
          .count { it }
      val genreCount =
        if (filters.selectedGenres.isNotEmpty()) filters.selectedGenres.size
        else if (filters.selectedGenre != null) 1
        else 0
      baseCount + genreCount + filters.selectedStyles.size + filters.selectedLanguages.size
    }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val dockSidebarInline = maxWidth >= 760.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (dockSidebarInline) {
        AnimatedVisibility(
          visible = isSidebarExpanded,
          enter = slideInHorizontally(initialOffsetX = { -it }),
          exit = slideOutHorizontally(targetOffsetX = { -it }),
        ) {
          StoreFilterSidebar(
            filters = filters,
            activeFilterCount = activeFilterCount,
            themeMode = themeMode,
            deviceProfile = deviceProfile,
            personalization = personalization,
            liveDiscoveryState = liveDiscoveryState,
            downloadDestination = downloadDestination,
            includeCloudGames = personalization.includeCloudGames,
            includeOnlineGames = personalization.includeOnlineGames,
            onSyncLiveGames = onSyncLiveGames,
            onChooseDownloadFolder = onChooseDownloadFolder,
            onOpenThemeStudio = onOpenThemeStudio,
            onOpenPersonalization = onOpenPersonalization,
            onOpenSpecsLab = onOpenSpecsLab,
            onOpenAddCustomGame = onOpenAddCustomGame,
            onToggleIncludeCloudGames = onToggleIncludeCloudGames,
            onToggleIncludeOnlineGames = onToggleIncludeOnlineGames,
            onToggleOfflineOnly = onToggleOfflineOnly,
            onToggleBtControllerOnly = onToggleBtControllerOnly,
            onToggleIndieOnly = onToggleIndieOnly,
            onToggleHideRegionLocked = onToggleHideRegionLocked,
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
            onCollapse = { isSidebarExpanded = false },
            modifier = Modifier.width(304.dp),
          )
        }
      }

      PullToRefreshBox(
        isRefreshing = isPullRefreshing,
        onRefresh = onPullRefreshStore,
        modifier = Modifier.weight(1f).fillMaxHeight().testTag("store_pull_to_refresh"),
      ) {
        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize().testTag("store_games_lazy_column"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
    // Minimal Header (Brand + Single Sidebar Toggle Button)
    item(key = "header") {
      StoreTopHeader(
        shownCount = games.size,
        totalMatchingCount = totalMatchingCount,
        sortLabel = filters.sortOption.label,
        activeFilterCount = activeFilterCount,
        isSidebarExpanded = isSidebarExpanded,
        onToggleSidebar = { isSidebarExpanded = !isSidebarExpanded },
      )
    }

    // Search Bar (searches local filter + IME Search triggers live web re-scan)
    item(key = "search") {
      OutlinedTextField(
        value = filters.searchQuery,
        onValueChange = onSearchChange,
        modifier = Modifier.fillMaxWidth().testTag("search_games_input"),
        placeholder = {
          Text(
            "Search Android games, devs, genres…",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Search games",
            tint = cs.primary,
          )
        },
        trailingIcon = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (filters.searchQuery.isNotBlank()) {
              IconButton(
                onClick = onSyncLiveGames,
                modifier = Modifier.testTag("live_search_submit_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = "Search live across web sources",
                  tint = cs.primary,
                )
              }
              IconButton(
                onClick = { onSearchChange("") },
                modifier = Modifier.testTag("clear_search_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Clear search",
                )
              }
            }
          }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSyncLiveGames() }),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = cs.surface,
            unfocusedContainerColor = cs.surface,
            focusedBorderColor = cs.primary,
            unfocusedBorderColor = cs.outline,
          ),
      )
    }

    // Active Filters Strip (only visible when filters or custom sort are active in the sidebar)
    if (filters.hasActiveFilters) {
      item(key = "active_filters_strip") {
        val activeChips = buildList<Pair<String, () -> Unit>> {
          if (filters.searchQuery.isNotBlank()) {
            add("\"${filters.searchQuery.trim()}\"" to { onSearchChange("") })
          }
          if (filters.sortOption != SortOption.PRIORITY) {
            add("Sort: ${filters.sortOption.label}" to { onSelectSort(SortOption.PRIORITY) })
          }
          if (filters.hasCustomPriceRange) {
            val minLabel = if (filters.minPriceDollars == 0) "$0" else "$${filters.minPriceDollars}"
            val maxLabel =
              if (filters.maxPriceDollars >= PRICE_RANGE_MAX_DOLLARS) "$${PRICE_RANGE_MAX_DOLLARS}+"
              else "$${filters.maxPriceDollars}"
            add("Price $minLabel–$maxLabel" to { onSetPriceRange(0, PRICE_RANGE_MAX_DOLLARS) })
          } else if (filters.priceFilter != PriceFilter.ALL || filters.freeOnly) {
            add(filters.priceFilter.label to { onSelectPriceFilter(PriceFilter.ALL) })
          }
          filters.selectedSource?.let { src ->
            add("Source: ${src.label}" to { onSelectSource(null) })
          }
          if (filters.offlineOnly) {
            add("Offline Only" to onToggleOfflineOnly)
          }
          if (filters.controllerFilter != ControllerFilter.ALL || filters.btControllerOnly) {
            val label =
              if (filters.controllerFilter != ControllerFilter.ALL) filters.controllerFilter.label
              else "BT Controller"
            add(label to { onSelectControllerFilter(ControllerFilter.ALL) })
          }
          if (filters.indieOnly) {
            add("Indie Only" to onToggleIndieOnly)
          }
          if (filters.hideRegionLocked) {
            add("Hide Region Locked" to onToggleHideRegionLocked)
          }
          if (filters.playStoreFilter != PlayStoreFilter.ALL || filters.notOnGooglePlayOnly) {
            val label =
              if (filters.playStoreFilter != PlayStoreFilter.ALL) filters.playStoreFilter.label
              else "Not on Play"
            add(label to { onSelectPlayStoreFilter(PlayStoreFilter.ALL) })
          }
          val activeGenres =
            if (filters.selectedGenres.isNotEmpty()) filters.selectedGenres
            else listOfNotNull(filters.selectedGenre)
          activeGenres.forEach { genre ->
            add(genre.label to { onToggleGenre(genre) })
          }
          filters.selectedStyles.forEach { style ->
            add(style.label to { onToggleStyle(style) })
          }
          filters.selectedLanguages.forEach { lang ->
            add("Lang: ${lang.label}" to { onToggleLanguage(lang) })
          }
          if (filters.minRatingFilter != MinRatingFilter.ALL) {
            add(filters.minRatingFilter.label to { onSelectMinRatingFilter(MinRatingFilter.ALL) })
          }
          if (filters.storageFilter != StorageSizeFilter.ALL) {
            add(filters.storageFilter.label to { onSelectStorageFilter(StorageSizeFilter.ALL) })
          }
          if (filters.pictureFilter != PictureFilter.ALL) {
            add(filters.pictureFilter.label to { onSelectPictureFilter(PictureFilter.ALL) })
          }
          if (filters.dimensionFilter != DimensionFilter.ALL) {
            add(filters.dimensionFilter.label to { onSelectDimensionFilter(DimensionFilter.ALL) })
          }
          if (filters.orientationFilter != OrientationFilter.ALL) {
            add(filters.orientationFilter.label to { onSelectOrientationFilter(OrientationFilter.ALL) })
          }
          if (filters.contentRatingFilter != ContentRatingFilter.ALL_PG13) {
            add(filters.contentRatingFilter.label to { onSelectContentRatingFilter(ContentRatingFilter.ALL_PG13) })
          }
          if (filters.pixelArtFilter != PixelArtFilter.ALL) {
            add(filters.pixelArtFilter.label to { onSelectPixelArtFilter(PixelArtFilter.ALL) })
          }
          if (filters.gachaFilter != GachaFilter.ALL) {
            add(filters.gachaFilter.label to { onSelectGachaFilter(GachaFilter.ALL) })
          }
          if (filters.iapFilter != IapFilter.ALL) {
            add(filters.iapFilter.label to { onSelectIapFilter(IapFilter.ALL) })
          }
          if (filters.adsFilter != AdsFilter.ALL) {
            add(filters.adsFilter.label to { onSelectAdsFilter(AdsFilter.ALL) })
          }
          if (filters.specIntensityFilter != SpecIntensityFilter.ALL) {
            add(filters.specIntensityFilter.label to { onSelectSpecIntensityFilter(SpecIntensityFilter.ALL) })
          }
        }

        if (activeChips.isNotEmpty()) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("active_filters_strip"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            activeChips.forEach { (label, onRemove) ->
              FilterChip(
                selected = true,
                onClick = onRemove,
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                trailingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove $label filter",
                    modifier = Modifier.size(13.dp),
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = cs.primaryContainer,
                    selectedLabelColor = cs.primary,
                    selectedTrailingIconColor = cs.primary,
                  ),
              )
            }
            TextButton(
              onClick = onClearFilters,
              modifier = Modifier.testTag("active_filters_clear_all"),
            ) {
              Text("Clear All", color = cs.secondary, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }

    // Real Creator-Image Spotlight Banner (only when unfiltered)
    val spotlightGame = games.firstOrNull { it.hasPictures }
    if (
      spotlightGame != null &&
        !filters.hasActiveFilters &&
        filters.pictureFilter != PictureFilter.NO_PICTURES
    ) {
      item(key = "hero") {
        StoreHeroBanner(
          featuredGame = spotlightGame,
          totalCatalogCount = totalCatalogCount,
          themeMode = themeMode,
          onSpotlightClick = { onOpenGame(spotlightGame.id) },
        )
      }
    }

    // Clean Sweet Picks Carousel (no configuration chrome on main page)
    if (recommendedMatches.isNotEmpty() && !filters.hasActiveFilters) {
      item(key = "phone_play_recommendations") {
        PhoneAndPlayRecommendationsSection(
          matches = recommendedMatches,
          onOpenGame = onOpenGame,
        )
      }
    }

    // Loading / Empty State or Game Cards
    if (games.isEmpty()) {
      item(key = "empty_state") {
        Surface(
          modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
          shape = RoundedCornerShape(20.dp),
          color = cs.surface,
          border = BorderStroke(1.dp, cs.outline),
        ) {
          Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (liveDiscoveryState is LiveDiscoveryState.Loading) {
              CircularProgressIndicator(color = cs.primary)
              Text(
                text = "Discovering Android Games Across the Web…",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text =
                  "Checking Google Play, Epic Games Android, TapTap, MiniReview, Uptodown, Aptoide, AppBrain, APKCombo, APKMirror, QooApp, APKPure, Itch.io, IndieDB, Pocket Gamer, DroidGamers, F-Droid, IzzyOnDroid, GitHub, Game Jolt & Reddit.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
              )
            } else if (totalCatalogCount == 0) {
              Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = cs.secondary,
                modifier = Modifier.size(44.dp),
              )
              Text(
                text = "No live games loaded",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text =
                  (liveDiscoveryState as? LiveDiscoveryState.Error)?.message
                    ?: "Connect to the internet and tap Scan Web to fetch real games from creator hubs and stores.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = onSyncLiveGames,
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                modifier = Modifier.testTag("retry_live_scan_button"),
              ) {
                Text("Scan Live Sources", color = cs.onPrimary)
              }
            } else {
              Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = cs.secondary,
                modifier = Modifier.size(44.dp),
              )
              Text(
                text = "No matching games",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text =
                  "Adjust your filters or tap Search Web in the search bar to query live sources.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = onClearFilters,
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                modifier = Modifier.testTag("reset_filters_button"),
              ) {
                Text("Reset Filters", color = cs.onPrimary)
              }
            }
          }
        }
      }
    } else {
      items(games, key = { it.id }) { game ->
        val userState = userStates[game.id] ?: GameUserState()
        GameStoreCard(
          game = game,
          userState = userState,
          deviceProfile = deviceProfile,
          onClick = { onOpenGame(game.id) },
          onToggleWishlist = { onToggleWishlist(game.id) },
        )
      }

      item(key = "load_more_footer") {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = cs.surfaceVariant,
          border = BorderStroke(1.dp, cs.outline),
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text =
                "Showing ${games.size} of $totalMatchingCount matching games ($totalCatalogCount loaded across ${if (personalization.includeCloudGames) "26+" else "24+"} stores & hubs • 50/batch • Page #$discoveryPage)",
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
            )
            Button(
              onClick = onLoadMoreLiveGames,
              enabled = liveDiscoveryState !is LiveDiscoveryState.Loading,
              colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
              modifier = Modifier.fillMaxWidth().testTag("load_more_games_button"),
            ) {
              if (liveDiscoveryState is LiveDiscoveryState.Loading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = cs.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  "Loading Next 50 Games (${liveDiscoveryState.discoveredSoFar} discovered)…",
                  color = cs.onPrimary,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = null,
                  tint = cs.onPrimary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Load Next 50 Games (Play Store & Web)", color = cs.onPrimary)
              }
            }
          }
        }
      }
    }

    item(key = "footer_spacer") {
      Spacer(modifier = Modifier.height(12.dp))
    }
        }
      }
    }

    // Subtle left-edge collapsible sidebar handle when collapsed
    AnimatedVisibility(
      visible = !isSidebarExpanded,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.CenterStart),
    ) {
      Surface(
        shape = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp),
        color = if (activeFilterCount > 0) cs.primaryContainer else cs.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, if (activeFilterCount > 0) cs.primary else cs.outline),
        tonalElevation = 4.dp,
        modifier =
          Modifier.clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
            .clickable { isSidebarExpanded = true }
            .testTag("edge_expand_filter_sidebar_handle"),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Expand filters sidebar",
            tint = cs.primary,
            modifier = Modifier.size(16.dp),
          )
          if (activeFilterCount > 0) {
            Text(
              text = activeFilterCount.toString(),
              style = MaterialTheme.typography.labelSmall,
              color = cs.primary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    // Compact-screen collapsible slide-out overlay sidebar with dim scrim
    if (!dockSidebarInline) {
      AnimatedVisibility(
        visible = isSidebarExpanded,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(Color.Black.copy(alpha = 0.45f))
              .clickable { isSidebarExpanded = false }
              .testTag("filter_sidebar_scrim")
        )
      }

      AnimatedVisibility(
        visible = isSidebarExpanded,
        enter = slideInHorizontally(initialOffsetX = { -it }),
        exit = slideOutHorizontally(targetOffsetX = { -it }),
        modifier = Modifier.align(Alignment.CenterStart),
      ) {
        StoreFilterSidebar(
          filters = filters,
          activeFilterCount = activeFilterCount,
          themeMode = themeMode,
          deviceProfile = deviceProfile,
          personalization = personalization,
          liveDiscoveryState = liveDiscoveryState,
          downloadDestination = downloadDestination,
          includeCloudGames = personalization.includeCloudGames,
          includeOnlineGames = personalization.includeOnlineGames,
          onSyncLiveGames = onSyncLiveGames,
          onChooseDownloadFolder = onChooseDownloadFolder,
          onOpenThemeStudio = onOpenThemeStudio,
          onOpenPersonalization = onOpenPersonalization,
          onOpenSpecsLab = onOpenSpecsLab,
          onOpenAddCustomGame = onOpenAddCustomGame,
          onToggleIncludeCloudGames = onToggleIncludeCloudGames,
          onToggleIncludeOnlineGames = onToggleIncludeOnlineGames,
          onToggleOfflineOnly = onToggleOfflineOnly,
          onToggleBtControllerOnly = onToggleBtControllerOnly,
          onToggleIndieOnly = onToggleIndieOnly,
          onToggleHideRegionLocked = onToggleHideRegionLocked,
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
          onCollapse = { isSidebarExpanded = false },
          modifier = Modifier.widthIn(max = 312.dp).fillMaxWidth(0.84f),
        )
      }
    }
  }
}

@Composable
private fun StoreTopHeader(
  shownCount: Int,
  totalMatchingCount: Int,
  sortLabel: String,
  activeFilterCount: Int,
  isSidebarExpanded: Boolean,
  onToggleSidebar: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = "SweetBytes",
          style = MaterialTheme.typography.headlineMedium,
          color = cs.onBackground,
        )
        Text(
          text =
            if (shownCount < totalMatchingCount) {
              "Showing $shownCount of $totalMatchingCount Android games • $sortLabel"
            } else {
              "$totalMatchingCount Android games • $sortLabel"
            },
          style = MaterialTheme.typography.bodySmall,
          color = cs.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSidebarExpanded || activeFilterCount > 0) cs.primaryContainer else cs.surfaceVariant,
        border = BorderStroke(1.dp, if (isSidebarExpanded || activeFilterCount > 0) cs.primary else cs.outline),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggleSidebar)
            .testTag("open_all_filters_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = "Open filters and configuration sidebar",
            tint = cs.primary,
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters & Config",
            style = MaterialTheme.typography.labelLarge,
            color = if (isSidebarExpanded || activeFilterCount > 0) cs.primary else cs.onSurface,
          )
        }
      }
    }

    SweetAwningStrip(modifier = Modifier.padding(top = 2.dp))
  }
}

@Composable
private fun PhoneAndPlayRecommendationsSection(
  matches: List<RecommendationMatch>,
  onOpenGame: (String) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "Sweet Picks",
      style = MaterialTheme.typography.titleMedium,
      color = cs.onBackground,
    )
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(matches, key = { "rec_${it.game.id}" }) { match ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cs.surface,
          border = BorderStroke(1.dp, cs.outline),
          modifier =
            Modifier.width(204.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { onOpenGame(match.game.id) }
              .testTag("rec_card_${match.game.id}"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = match.game.genre.label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 6.dp),
              )
              Text(
                text = match.game.formattedPrice,
                style = MaterialTheme.typography.labelSmall,
                color = cs.primary,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = match.game.title,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = match.reasonSummary,
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StoreHeroBanner(
  featuredGame: LocalGame,
  totalCatalogCount: Int,
  themeMode: AppThemeMode,
  onSpotlightClick: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .clickable(onClick = onSpotlightClick)
        .testTag("hero_spotlight_banner"),
    shape = RoundedCornerShape(22.dp),
    color = cs.surface,
    border = BorderStroke(1.dp, cs.outline),
  ) {
    Box(modifier = Modifier.fillMaxWidth().height(186.dp)) {
      if (!featuredGame.remoteImageUrl.isNullOrBlank()) {
        AsyncImage(
          model = featuredGame.remoteImageUrl,
          contentDescription = "${featuredGame.title} creator spotlight image",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        ThemeAmbientDecor(modifier = Modifier.fillMaxSize())
      }

      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.horizontalGradient(
                colors =
                  listOf(
                    cs.background.copy(alpha = 0.94f),
                    cs.background.copy(alpha = 0.78f),
                    cs.background.copy(alpha = 0.25f),
                  )
              )
            )
      )
      ThemeAmbientDecor(modifier = Modifier.fillMaxSize())
      Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = cs.primary,
        ) {
          Text(
            text = "${featuredGame.primarySource.label.uppercase()} SPOTLIGHT • ${themeMode.label.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = featuredGame.title,
            style = MaterialTheme.typography.headlineSmall,
            color = cs.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              "${featuredGame.developer} • $totalCatalogCount live real titles discovered across stores & hubs.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 270.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          GenrePill(genre = featuredGame.genre)
          SpecBadgeChip(
            label = "${featuredGame.dimension.label} • ${featuredGame.screenOrientation.shortLabel}",
            accent = cs.tertiary,
          )
          SpecBadgeChip(
            label = featuredGame.specs.formattedEstimatedStorage,
            accent = cs.secondary,
          )
          SpecBadgeChip(label = featuredGame.formattedPrice, accent = cs.primary)
        }
      }
    }
  }
}

@Composable
fun GameStoreCard(
  game: LocalGame,
  userState: GameUserState,
  deviceProfile: DeviceHardwareProfile?,
  onClick: () -> Unit,
  onToggleWishlist: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val compatibility =
    remember(game.id, deviceProfile) {
      deviceProfile?.let {
        DeviceHardwareChecker.evaluateCompatibility(
          specs = game.specs,
          controllerSupport = game.controllerSupport,
          profile = it,
        )
      }
    }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .clickable(onClick = onClick)
        .testTag("game_card_${game.id}"),
    shape = RoundedCornerShape(22.dp),
    color = cs.surface,
    tonalElevation = if (game.hasDirectApk) 3.dp else 1.dp,
    border =
      BorderStroke(
        width = if (game.hasDirectApk) 1.5.dp else 1.dp,
        color = if (game.hasDirectApk) cs.primary.copy(alpha = 0.55f) else cs.outline,
      ),
  ) {
    Column {
      if (game.hasPictures) {
        Box(modifier = Modifier.fillMaxWidth().height(156.dp)) {
          GameCoverArt(game = game, modifier = Modifier.fillMaxSize())

          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            PriorityPill(game = game)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              RegionPill(regionCode = game.regionCode, isRegionLocked = game.isRegionLocked)
              OfflineTag(
                isOfflinePlayable = game.isOfflinePlayable,
                isCloudGame = game.isCloudGame,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
              Text(
                text = game.title,
                style = MaterialTheme.typography.titleLarge,
                color = cs.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  buildString {
                    append("${game.developer} • ${game.primarySource.label}")
                    if (game.hasDirectApk) {
                      append(" • ${game.downloadFileName}")
                    } else if (game.isOnGooglePlay && game.primarySource != SourcePlatform.GOOGLE_PLAY) {
                      append(" + Play")
                    } else if (!game.isOnGooglePlay) {
                      append(" • Not on Play")
                    }
                  },
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            PriceBadge(game = game)
          }
        }
      } else {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      cs.primaryContainer.copy(alpha = 0.42f),
                      cs.surfaceVariant,
                      cs.tertiaryContainer.copy(alpha = 0.34f),
                    )
                )
              )
              .padding(horizontal = 14.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              PriorityPill(game = game)
              if (game.hasDirectApk) {
                DirectApkBadge()
              } else {
                Surface(
                  shape = RoundedCornerShape(7.dp),
                  color = cs.surface.copy(alpha = 0.9f),
                  border = BorderStroke(1.dp, cs.outline),
                ) {
                  Text(
                    text = "TEXT LISTING",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                  )
                }
              }
            }
            RegionPill(regionCode = game.regionCode, isRegionLocked = game.isRegionLocked)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = cs.surface.copy(alpha = 0.94f),
              border = BorderStroke(1.dp, if (game.hasDirectApk) cs.primary.copy(alpha = 0.55f) else cs.outline),
              modifier = Modifier.size(44.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector =
                    if (game.hasDirectApk) Icons.Rounded.Android
                    else Icons.Rounded.SportsEsports,
                  contentDescription = null,
                  tint = if (game.hasDirectApk) cs.primary else cs.secondary,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = game.title,
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  if (game.hasDirectApk) {
                    "${game.developer} • ${game.downloadFileName}"
                  } else {
                    "${game.developer} • ${game.primarySource.label} • ${game.originCountry}"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            PriceBadge(game = game)
          }
        }
      }

      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
      ) {
        // Genre + Style + APK + Payment Pills (concise, scannable)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (game.hasDirectApk && game.hasPictures) {
            DirectApkBadge()
          }
          if (game.hasGameplayVideo) {
            GameplayVideoBadge(clipCount = game.gameplayVideoUrls.size)
          }
          GenrePill(genre = game.genre)
          game.effectiveStyles.take(2).forEach { style ->
            StylePill(style = style)
          }
          PaymentMethodPill(paymentSummary = game.paymentSummary)
          if (!game.hasPictures) {
            OfflineTag(
              isOfflinePlayable = game.isOfflinePlayable,
              isCloudGame = game.isCloudGame,
            )
          }
        }

        Text(
          text = game.shortTagline,
          style = MaterialTheme.typography.bodyMedium,
          color = cs.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        // Core Hardware Specs Strip
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          SpecBadgeChip(
            label = game.specs.formattedEstimatedStorage,
            icon = Icons.Rounded.SdStorage,
            accent = cs.secondary,
          )
          SpecBadgeChip(
            label = "${game.specs.minRamGb} GB RAM",
            icon = Icons.Rounded.Memory,
            accent = cs.primary,
          )
          SpecBadgeChip(
            label = game.specs.minAndroidLabel,
            icon = Icons.Rounded.Smartphone,
            accent = cs.tertiary,
          )
        }

        // Bottom Status Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = cs.secondary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = String.format(java.util.Locale.US, "%.1f", game.rating),
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurface,
              )
            }

            if (compatibility != null) {
              val (dotColor, statusText) =
                when (compatibility.overallStatus) {
                  CheckStatus.PASS -> StatusPass to "Device Ready"
                  CheckStatus.WARN -> StatusWarn to "Check Pad / RAM"
                  CheckStatus.FAIL -> StatusFail to "Below Specs"
                }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Box(
                  modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor)
                )
                Text(
                  text = statusText,
                  style = MaterialTheme.typography.labelSmall,
                  color = dotColor,
                )
              }
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (userState.isInVault) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(end = 4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "In Stash",
                  tint = cs.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "In Stash",
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.primary,
                )
              }
            }

            IconButton(
              onClick = onToggleWishlist,
              modifier = Modifier.testTag("wishlist_button_${game.id}"),
            ) {
              Icon(
                imageVector =
                  if (userState.isWishlisted) Icons.Rounded.Bookmark
                  else Icons.Rounded.BookmarkBorder,
                contentDescription =
                  if (userState.isWishlisted) "Remove from wishlist" else "Bookmark game",
                tint = if (userState.isWishlisted) cs.secondary else cs.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PriceBadge(game: LocalGame) {
  val cs = MaterialTheme.colorScheme
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (game.priceCents == 0) cs.primary else cs.surfaceVariant,
    border = BorderStroke(1.dp, if (game.priceCents == 0) cs.primary else cs.outline),
  ) {
    Text(
      text = game.formattedPrice,
      style = MaterialTheme.typography.labelLarge,
      color = if (game.priceCents == 0) cs.onPrimary else cs.onSurface,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    )
  }
}

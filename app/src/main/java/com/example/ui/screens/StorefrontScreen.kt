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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.ui.RecommendationMatch
import com.example.ui.StoreFilterState
import com.example.ui.components.GameCoverArt
import com.example.ui.components.GenrePill
import com.example.ui.components.OfflineTag
import com.example.ui.components.OrientationPill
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
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val themeMode = LocalAppThemeMode.current
  var sortMenuExpanded by remember { mutableStateOf(false) }
  var isSidebarExpanded by rememberSaveable { mutableStateOf(false) }

  BackHandler(enabled = isSidebarExpanded) {
    isSidebarExpanded = false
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
            includeCloudGames = personalization.includeCloudGames,
            includeOnlineGames = personalization.includeOnlineGames,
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
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
    // Header Brand + Theme Studio + Pad Status
    item(key = "header") {
      StoreTopHeader(
        themeMode = themeMode,
        deviceProfile = deviceProfile,
        onOpenThemeStudio = onOpenThemeStudio,
        onOpenSpecsLab = onOpenSpecsLab,
      )
    }

    // Live Multi-Source Discovery + Chosen Download Folder Status Strip
    item(key = "discovery_and_folder_bar") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = cs.surface,
          border = BorderStroke(1.dp, cs.outline),
          modifier =
            Modifier.weight(1.1f)
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onSyncLiveGames)
              .testTag("sync_live_sources_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            when (liveDiscoveryState) {
              is LiveDiscoveryState.Loading ->
                CircularProgressIndicator(
                  modifier = Modifier.size(14.dp),
                  strokeWidth = 2.dp,
                  color = cs.primary,
                )
              else ->
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = "Refresh live discovery across web sources",
                  tint = cs.primary,
                  modifier = Modifier.size(16.dp),
                )
            }
            Text(
              text =
                when (liveDiscoveryState) {
                  is LiveDiscoveryState.Loading ->
                    if (liveDiscoveryState.discoveredSoFar > 0) {
                      "Scanning (${liveDiscoveryState.discoveredSoFar} found)…"
                    } else {
                      "Scanning Web…"
                    }
                  is LiveDiscoveryState.Ready ->
                    "Live: ${liveDiscoveryState.syncedCount} (${liveDiscoveryState.sourceNames.size} hubs)"
                  is LiveDiscoveryState.Error -> "Retry Scan"
                  LiveDiscoveryState.Idle -> "Scan Web"
                },
              style = MaterialTheme.typography.labelSmall,
              color = cs.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = cs.surface,
          border = BorderStroke(1.dp, cs.outline),
          modifier =
            Modifier.weight(1.25f)
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onChooseDownloadFolder)
              .testTag("choose_download_folder_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.FolderOpen,
              contentDescription = "Choose download folder",
              tint = cs.secondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Dir: ${downloadDestination.displayLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = cs.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // Best for Your Phone & Google Play Data Recommendation Carousel
    item(key = "phone_play_recommendations") {
      PhoneAndPlayRecommendationsSection(
        deviceProfile = deviceProfile,
        personalization = personalization,
        matches = recommendedMatches,
        onOpenPersonalization = onOpenPersonalization,
        onOpenGame = onOpenGame,
      )
    }

    // Real Creator-Image Spotlight Banner (no generated photos)
    val spotlightGame = games.firstOrNull { it.hasPictures }
    if (
      spotlightGame != null &&
        filters.searchQuery.isBlank() &&
        filters.selectedGenre == null &&
        filters.selectedGenres.isEmpty() &&
        filters.selectedStyles.isEmpty() &&
        filters.selectedLanguages.isEmpty() &&
        !filters.hasCustomPriceRange &&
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

    // Search Bar (searches local filter + IME Search triggers live web re-scan)
    item(key = "search") {
      OutlinedTextField(
        value = filters.searchQuery,
        onValueChange = onSearchChange,
        modifier = Modifier.fillMaxWidth().testTag("search_games_input"),
        placeholder = {
          Text(
            "Search Epic Games, TapTap, MiniReview, Itch, Play, Uptodown…",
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

    // Compact Quick Filters + "All Filters (N)" Button
    item(key = "quick_filters") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = isSidebarExpanded || activeFilterCount > 0,
            onClick = { isSidebarExpanded = !isSidebarExpanded },
            modifier = Modifier.testTag("open_all_filters_button"),
            label = {
              Text(
                if (activeFilterCount > 0) "Filters Sidebar ($activeFilterCount)"
                else if (isSidebarExpanded) "Hide Filters"
                else "Filters Sidebar",
                fontWeight = FontWeight.SemiBold,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            colors =
              FilterChipDefaults.filterChipColors(
                containerColor = cs.surfaceVariant,
                selectedContainerColor = cs.primaryContainer,
                selectedLabelColor = cs.primary,
                selectedLeadingIconColor = cs.primary,
              ),
            border =
              FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isSidebarExpanded || activeFilterCount > 0,
                borderColor = cs.outline,
                selectedBorderColor = cs.primary,
              ),
          )

          FilterChip(
            selected = personalization.includeOnlineGames,
            onClick = onToggleIncludeOnlineGames,
            modifier = Modifier.testTag("filter_include_online_games"),
            label = { Text("Include Online") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Wifi,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
            },
          )

          FilterChip(
            selected = personalization.includeCloudGames,
            onClick = onToggleIncludeCloudGames,
            modifier = Modifier.testTag("filter_include_cloud_games"),
            label = { Text("Include Cloud") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.CloudQueue,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
            },
          )

          FilterChip(
            selected = filters.offlineOnly,
            onClick = onToggleOfflineOnly,
            modifier = Modifier.testTag("filter_offline_only"),
            label = { Text("Offline Only") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
            },
          )

          FilterChip(
            selected = filters.btControllerOnly,
            onClick = onToggleBtControllerOnly,
            modifier = Modifier.testTag("filter_bt_controller"),
            label = { Text("BT Controller") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
            },
          )

          FilterChip(
            selected = filters.playStoreFilter == PlayStoreFilter.ON_GOOGLE_PLAY,
            onClick = {
              onSelectPlayStoreFilter(
                if (filters.playStoreFilter == PlayStoreFilter.ON_GOOGLE_PLAY) {
                  PlayStoreFilter.ALL
                } else {
                  PlayStoreFilter.ON_GOOGLE_PLAY
                }
              )
            },
            modifier = Modifier.testTag("filter_on_google_play"),
            label = { Text("On Play Store") },
          )

          FilterChip(
            selected = filters.notOnGooglePlayOnly,
            onClick = onToggleNotOnGooglePlayOnly,
            modifier = Modifier.testTag("filter_not_on_google_play"),
            label = { Text("Not on Google Play") },
          )

          FilterChip(
            selected = filters.priceFilter == PriceFilter.FREE_ONLY,
            onClick = {
              onSelectPriceFilter(
                if (filters.priceFilter == PriceFilter.FREE_ONLY) PriceFilter.ALL
                else PriceFilter.FREE_ONLY
              )
            },
            modifier = Modifier.testTag("quick_filter_free"),
            label = { Text("Free") },
          )

          FilterChip(
            selected = filters.priceFilter == PriceFilter.UNDER_5,
            onClick = {
              onSelectPriceFilter(
                if (filters.priceFilter == PriceFilter.UNDER_5) PriceFilter.ALL
                else PriceFilter.UNDER_5
              )
            },
            modifier = Modifier.testTag("quick_filter_under5"),
            label = { Text("Under $5") },
          )

          DimensionFilter.entries.filter { it != DimensionFilter.ALL }.forEach { dim ->
            FilterChip(
              selected = filters.dimensionFilter == dim,
              onClick = {
                onSelectDimensionFilter(
                  if (filters.dimensionFilter == dim) DimensionFilter.ALL else dim
                )
              },
              modifier = Modifier.testTag("quick_filter_${dim.name.lowercase()}"),
              label = { Text(dim.label) },
            )
          }

          OrientationFilter.entries.filter { it != OrientationFilter.ALL }.forEach { orient ->
            FilterChip(
              selected = filters.orientationFilter == orient,
              onClick = {
                onSelectOrientationFilter(
                  if (filters.orientationFilter == orient) OrientationFilter.ALL else orient
                )
              },
              modifier = Modifier.testTag("quick_filter_${orient.name.lowercase()}"),
              label = { Text(orient.label) },
            )
          }

          SpecIntensityFilter.entries.filter { it != SpecIntensityFilter.ALL }.forEach { specFilter ->
            FilterChip(
              selected = filters.specIntensityFilter == specFilter,
              onClick = {
                onSelectSpecIntensityFilter(
                  if (filters.specIntensityFilter == specFilter) SpecIntensityFilter.ALL
                  else specFilter
                )
              },
              modifier = Modifier.testTag("quick_filter_${specFilter.name.lowercase()}"),
              label = { Text(specFilter.label) },
            )
          }
        }

        // Game Genre Filter Pills Row
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Genres:",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
          )
          GameGenre.entries.forEach { genre ->
            val selected = filters.selectedGenres.contains(genre) || filters.selectedGenre == genre
            FilterChip(
              selected = selected,
              onClick = { onToggleGenre(genre) },
              modifier = Modifier.testTag("quick_genre_${genre.name.lowercase()}"),
              label = { Text(genre.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = cs.surface,
                  selectedContainerColor = cs.primaryContainer,
                  selectedLabelColor = cs.primary,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = cs.outline,
                  selectedBorderColor = cs.primary,
                ),
            )
          }
        }

        // Game Style / Visual Vibe Filter Pills Row
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Styles:",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
          )
          GameStyle.entries.forEach { style ->
            val selected = filters.selectedStyles.contains(style)
            FilterChip(
              selected = selected,
              onClick = { onToggleStyle(style) },
              modifier = Modifier.testTag("quick_style_${style.name.lowercase()}"),
              label = { Text(style.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = cs.surface,
                  selectedContainerColor = cs.secondaryContainer,
                  selectedLabelColor = cs.onSecondaryContainer,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = cs.outline,
                  selectedBorderColor = cs.secondary,
                ),
            )
          }
        }
      }
    }

    // Sort & Result Count Bar
    item(key = "sort_bar") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text =
              when {
                personalization.includeOnlineGames && personalization.includeCloudGames ->
                  "${games.size} Android Games (Offline + Online + Cloud)"
                personalization.includeOnlineGames ->
                  "${games.size} Android Games (Offline + Online)"
                personalization.includeCloudGames ->
                  "${games.size} Android Games (Local + Cloud)"
                else -> "${games.size} Android Local Games"
              },
            style = MaterialTheme.typography.titleMedium,
            color = cs.onBackground,
          )
          Text(
            text = "Sorted by ${filters.sortOption.label} • Pull down to refresh",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
          )
        }

        Box {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = cs.surfaceVariant,
            border = BorderStroke(1.dp, cs.outline),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable { sortMenuExpanded = true }
                .testTag("sort_selector_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Sort,
                contentDescription = "Sort options",
                tint = cs.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = filters.sortOption.label,
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSurface,
              )
            }
          }

          DropdownMenu(
            expanded = sortMenuExpanded,
            onDismissRequest = { sortMenuExpanded = false },
            containerColor = cs.surfaceVariant,
          ) {
            SortOption.entries.forEach { option ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = option.label,
                    color =
                      if (filters.sortOption == option) cs.primary else cs.onSurface,
                    fontWeight =
                      if (filters.sortOption == option) FontWeight.Bold else FontWeight.Normal,
                  )
                },
                onClick = {
                  onSelectSort(option)
                  sortMenuExpanded = false
                },
                modifier = Modifier.testTag("sort_option_${option.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    // Quick Sort Pills
    item(key = "quick_sort_pills") {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
            SortOption.PRIORITY,
            SortOption.BEST_FOR_PHONE,
            SortOption.RAM_LOW_HIGH,
            SortOption.RAM_HIGH_LOW,
            SortOption.STORAGE_SMALLEST,
            SortOption.STORAGE_LARGEST,
            SortOption.PRICE_LOW_HIGH,
            SortOption.PRICE_HIGH_LOW,
          )
          .forEach { option ->
            val active = filters.sortOption == option
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (active) cs.primaryContainer else cs.surface,
              border = BorderStroke(1.dp, if (active) cs.primary else cs.outline),
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .clickable { onSelectSort(option) }
                  .testTag("quick_sort_${option.name.lowercase()}"),
            ) {
              Text(
                text = option.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) cs.primary else cs.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              )
            }
          }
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
                  "Checking Epic Games Android, TapTap, MiniReview, Uptodown, QooApp, APKPure, Google Play, Itch.io, F-Droid, IzzyOnDroid, GitHub, Game Jolt & Reddit.",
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
                "Showing ${games.size} matching games (${totalCatalogCount} loaded across ${if (personalization.includeCloudGames) "21+" else "18+"} stores & creator hubs • Batch #$discoveryPage)",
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
                Text("Scanning More Stores (${liveDiscoveryState.discoveredSoFar})…", color = cs.onPrimary)
              } else {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = null,
                  tint = cs.onPrimary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Load More Games from Play Store & Web", color = cs.onPrimary)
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
          includeCloudGames = personalization.includeCloudGames,
          includeOnlineGames = personalization.includeOnlineGames,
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
  themeMode: AppThemeMode,
  deviceProfile: DeviceHardwareProfile?,
  onOpenThemeStudio: () -> Unit,
  onOpenSpecsLab: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val controllerCount = deviceProfile?.connectedControllers?.size ?: 0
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "SweetBytes",
            style = MaterialTheme.typography.headlineMedium,
            color = cs.onBackground,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = cs.primaryContainer,
            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
          ) {
            Text(
              text = "LOCAL",
              style = MaterialTheme.typography.labelSmall,
              color = cs.primary,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
          }
        }
        Text(
          text = "${themeMode.label} • ${themeMode.subtitle}",
          style = MaterialTheme.typography.bodySmall,
          color = cs.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cs.surfaceVariant,
          border = BorderStroke(1.dp, cs.outline),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .clickable(onClick = onOpenThemeStudio)
              .testTag("open_theme_studio_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Palette,
              contentDescription = "Switch UI theme",
              tint = cs.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Theme",
              style = MaterialTheme.typography.labelMedium,
              color = cs.onSurface,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (controllerCount > 0) cs.primaryContainer else cs.surface,
          border = BorderStroke(1.dp, if (controllerCount > 0) cs.primary else cs.outline),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .clickable(onClick = onOpenSpecsLab)
              .testTag("header_pad_status_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier.size(8.dp)
                  .clip(CircleShape)
                  .background(if (controllerCount > 0) cs.primary else cs.secondary)
            )
            Text(
              text = if (controllerCount > 0) "$controllerCount Pad" else "Specs",
              style = MaterialTheme.typography.labelMedium,
              color = if (controllerCount > 0) cs.primary else cs.onSurface,
            )
          }
        }
      }
    }

    SweetAwningStrip(modifier = Modifier.padding(top = 2.dp))
  }
}

@Composable
private fun PhoneAndPlayRecommendationsSection(
  deviceProfile: DeviceHardwareProfile?,
  personalization: PersonalizationSettings,
  matches: List<RecommendationMatch>,
  onOpenPersonalization: () -> Unit,
  onOpenGame: (String) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = cs.surface,
    border = BorderStroke(1.dp, cs.outline),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = cs.primary,
            modifier = Modifier.size(18.dp),
          )
          Column {
            Text(
              text =
                if (personalization.usePhoneSpecsForRecs && deviceProfile != null) {
                  "Sweet Picks for ${deviceProfile.deviceModel}"
                } else {
                  "Sweet Picks • Phone & Play"
                },
              style = MaterialTheme.typography.titleSmall,
              color = cs.onSurface,
            )
            Text(
              text =
                buildString {
                  append(
                    if (personalization.usePhoneSpecsForRecs) "Phone specs active"
                    else "Phone specs off"
                  )
                  append(" • ")
                  append(
                    if (personalization.includeGooglePlayData) "Google Play data included"
                    else "Play data excluded"
                  )
                },
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
            )
          }
        }

        TextButton(
          onClick = onOpenPersonalization,
          modifier = Modifier.testTag("configure_recommendations_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.PhoneAndroid,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Configure", color = cs.primary)
        }
      }

      if (matches.isNotEmpty()) {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(matches, key = { "rec_${it.game.id}" }) { match ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = cs.surfaceVariant,
              border = BorderStroke(1.dp, cs.outline),
              modifier =
                Modifier.width(210.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onOpenGame(match.game.id) }
                  .testTag("rec_card_${match.game.id}"),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${match.game.genre.label} • ${match.game.dimension.label} • ${match.game.screenOrientation.shortLabel}",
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
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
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
    border = BorderStroke(1.dp, cs.outline),
  ) {
    Column {
      if (game.hasPictures) {
        Box(modifier = Modifier.fillMaxWidth().height(148.dp)) {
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
                  "${game.developer} • ${game.primarySource.label}" +
                    if (game.isOnGooglePlay && game.primarySource != SourcePlatform.GOOGLE_PLAY) {
                      " + Play"
                    } else if (!game.isOnGooglePlay) {
                      " • Not on Play"
                    } else {
                      ""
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
              .background(cs.surfaceVariant)
              .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              PriorityPill(game = game)
              Surface(
                shape = RoundedCornerShape(7.dp),
                color = cs.background,
                border = BorderStroke(1.dp, cs.outline),
              ) {
                Text(
                  text = "NO PICTURES",
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )
              }
            }
            RegionPill(regionCode = game.regionCode, isRegionLocked = game.isRegionLocked)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
              Text(
                text = game.title,
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  "${game.developer} • ${game.primarySource.label} • ${game.originCountry}",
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
        // Genre + Style + Payment Method + Orientation + 2D/3D + Monetization Tags
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          GenrePill(genre = game.genre)
          val visibleStyles = game.effectiveStyles.take(2)
          visibleStyles.forEach { style ->
            StylePill(style = style)
          }
          PaymentMethodPill(paymentSummary = game.paymentSummary)
          OrientationPill(orientation = game.screenOrientation)
          SpecBadgeChip(label = game.dimension.label, accent = cs.tertiary)
          if (game.isPixelArt && GameStyle.PIXEL_ART !in visibleStyles) {
            SpecBadgeChip(label = "Pixel Art", accent = cs.secondary)
          }
          if (game.hasGacha) {
            SpecBadgeChip(label = "Gacha", accent = cs.secondary)
          }
          if (game.hasInAppPurchases) {
            SpecBadgeChip(label = "IAP", accent = cs.onSurfaceVariant)
          }
          if (game.hasAds) {
            SpecBadgeChip(label = "Ads", accent = cs.onSurfaceVariant)
          }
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

        // Required Hardware Specs + Estimated Storage Row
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
          if (game.isSpecIntense) {
            SpecBadgeChip(
              label = "Spec-Intense",
              accent = cs.secondary,
            )
          }
          SpecBadgeChip(
            label = game.supportedPlatforms.joinToString(" + "),
            accent = cs.primary,
          )
          SpecBadgeChip(
            label = game.specs.minAndroidLabel,
            icon = Icons.Rounded.Smartphone,
            accent = cs.tertiary,
          )
          SpecBadgeChip(
            label =
              game.effectiveLanguages.take(2).joinToString("/") { it.code } +
                if (game.effectiveLanguages.size > 2) " +${game.effectiveLanguages.size - 2}" else "",
            icon = Icons.Rounded.Language,
            accent = cs.primary,
          )
          SpecBadgeChip(
            label = game.contentRating.label,
            accent = cs.onSurfaceVariant,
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

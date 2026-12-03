package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdsFilter
import com.example.model.ContentRatingFilter
import com.example.model.ControllerFilter
import com.example.model.DimensionFilter
import com.example.model.GachaFilter
import com.example.model.GameGenre
import com.example.model.GameLanguage
import com.example.model.GameStyle
import com.example.model.IapFilter
import com.example.model.MinRatingFilter
import com.example.model.OrientationFilter
import com.example.model.PictureFilter
import com.example.model.PixelArtFilter
import com.example.model.PlayStoreFilter
import com.example.model.PriceFilter
import com.example.model.SourcePlatform
import com.example.model.SpecIntensityFilter
import com.example.model.StorageSizeFilter
import com.example.ui.PRICE_RANGE_MAX_DOLLARS
import com.example.ui.StoreFilterState
import kotlin.math.roundToInt

/**
 * Collapsible Storefront Filter Sidebar containing the Price Range Bar,
 * Language filter across 20 languages, Genres, Styles, Hubs (Epic Games Android, TapTap, etc.),
 * and all hardware/media/monetization controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreFilterSidebar(
  filters: StoreFilterState,
  activeFilterCount: Int,
  includeCloudGames: Boolean,
  includeOnlineGames: Boolean,
  onToggleIncludeCloudGames: () -> Unit,
  onToggleIncludeOnlineGames: () -> Unit,
  onToggleOfflineOnly: () -> Unit,
  onToggleBtControllerOnly: () -> Unit,
  onToggleIndieOnly: () -> Unit,
  onToggleHideRegionLocked: () -> Unit,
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
  onClearFilters: () -> Unit,
  onCollapse: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  var languageQuery by remember { mutableStateOf("") }

  Surface(
    modifier = modifier.fillMaxHeight().testTag("collapsible_filter_sidebar"),
    shape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
    color = cs.surface,
    border = BorderStroke(1.dp, cs.outline),
    tonalElevation = 4.dp,
  ) {
    Column(modifier = Modifier.fillMaxHeight()) {
      // Sidebar Top Header
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = null,
            tint = cs.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (activeFilterCount > 0) {
            TextButton(
              onClick = onClearFilters,
              modifier = Modifier.testTag("sidebar_reset_filters_button"),
            ) {
              Text("Reset", color = cs.secondary)
            }
          }
          IconButton(
            onClick = onCollapse,
            modifier = Modifier.testTag("collapse_filter_sidebar_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ChevronLeft,
              contentDescription = "Collapse filters sidebar",
              tint = cs.onSurface,
            )
          }
        }
      }

      SweetAwningStrip()

      Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // 1. Price Range Bar (Interactive RangeSlider)
        SidebarCollapsibleSection(
          title = "Price Range",
          badgeText = formatPriceRangeBadge(filters.minPriceDollars, filters.maxPriceDollars),
          initiallyExpanded = true,
        ) {
          val sliderRange = filters.minPriceDollars.toFloat()..filters.maxPriceDollars.toFloat()
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Payments,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = if (filters.minPriceDollars == 0) "Free ($0)" else "$${filters.minPriceDollars}",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurface,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Text(
              text =
                if (filters.maxPriceDollars >= PRICE_RANGE_MAX_DOLLARS) "$${PRICE_RANGE_MAX_DOLLARS}+ (Any)"
                else if (filters.maxPriceDollars == 0) "Free Only"
                else "Up to $${filters.maxPriceDollars}",
              style = MaterialTheme.typography.labelMedium,
              color = cs.primary,
              fontWeight = FontWeight.Bold,
            )
          }

          RangeSlider(
            value = sliderRange,
            onValueChange = { range ->
              onSetPriceRange(range.start.roundToInt(), range.endInclusive.roundToInt())
            },
            valueRange = 0f..PRICE_RANGE_MAX_DOLLARS.toFloat(),
            steps = PRICE_RANGE_MAX_DOLLARS - 1,
            colors =
              SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = cs.surfaceVariant,
              ),
            modifier = Modifier.fillMaxWidth().testTag("sidebar_price_range_slider"),
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            PriceFilter.entries.forEach { preset ->
              FilterChip(
                selected = filters.priceFilter == preset && (preset != PriceFilter.ALL || !filters.hasCustomPriceRange),
                onClick = { onSelectPriceFilter(preset) },
                modifier = Modifier.testTag("sidebar_price_${preset.name.lowercase()}"),
                label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        HorizontalDivider(color = cs.outline.copy(alpha = 0.6f))

        // 2. Core & Online / Cloud Toggles
        SidebarCollapsibleSection(
          title = "Play Mode & Priority",
          initiallyExpanded = true,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            FilterChip(
              selected = includeOnlineGames,
              onClick = onToggleIncludeOnlineGames,
              modifier = Modifier.testTag("sidebar_filter_include_online"),
              label = { Text("Include Online", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
              selected = includeCloudGames,
              onClick = onToggleIncludeCloudGames,
              modifier = Modifier.testTag("sidebar_filter_include_cloud"),
              label = { Text("Include Cloud", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
              selected = filters.offlineOnly,
              onClick = onToggleOfflineOnly,
              modifier = Modifier.testTag("sidebar_filter_offline"),
              label = { Text("Offline Only", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
              selected = filters.btControllerOnly,
              onClick = onToggleBtControllerOnly,
              modifier = Modifier.testTag("sidebar_filter_bt_pad"),
              label = { Text("BT Controller", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
              selected = filters.indieOnly,
              onClick = onToggleIndieOnly,
              modifier = Modifier.testTag("sidebar_filter_indie"),
              label = { Text("Indie Only", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
              selected = filters.hideRegionLocked,
              onClick = onToggleHideRegionLocked,
              modifier = Modifier.testTag("sidebar_filter_region_free"),
              label = { Text("Region-Free", style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        HorizontalDivider(color = cs.outline.copy(alpha = 0.6f))

        // 3. Languages (20 Most-Spoken World Languages)
        SidebarCollapsibleSection(
          title = "Languages",
          badgeText = if (filters.selectedLanguages.isEmpty()) "All" else "${filters.selectedLanguages.size} active",
          initiallyExpanded = true,
        ) {
          OutlinedTextField(
            value = languageQuery,
            onValueChange = { languageQuery = it },
            placeholder = { Text("Find language (EN, ES, JA, KO…)", style = MaterialTheme.typography.bodySmall) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(16.dp),
              )
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("sidebar_language_search_input"),
          )
          Spacer(modifier = Modifier.height(4.dp))
          val visibleLanguages =
            remember(languageQuery) {
              val q = languageQuery.trim()
              if (q.isEmpty()) GameLanguage.entries
              else GameLanguage.entries.filter {
                it.label.contains(q, ignoreCase = true) ||
                  it.code.contains(q, ignoreCase = true) ||
                  it.name.contains(q, ignoreCase = true)
              }
            }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            visibleLanguages.forEach { lang ->
              val selected = lang in filters.selectedLanguages
              FilterChip(
                selected = selected,
                onClick = { onToggleLanguage(lang) },
                modifier = Modifier.testTag("sidebar_lang_${lang.name.lowercase()}"),
                label = {
                  Text(
                    text = "${lang.code} • ${lang.label}",
                    style = MaterialTheme.typography.labelSmall,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = cs.primaryContainer,
                    selectedLabelColor = cs.primary,
                  ),
              )
            }
          }
        }

        HorizontalDivider(color = cs.outline.copy(alpha = 0.6f))

        // 4. Game Genres
        SidebarCollapsibleSection(
          title = "Game Genres",
          badgeText = if (filters.selectedGenres.isEmpty()) "All" else "${filters.selectedGenres.size}",
          initiallyExpanded = true,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            GameGenre.entries.forEach { genre ->
              val selected = genre in filters.selectedGenres || filters.selectedGenre == genre
              FilterChip(
                selected = selected,
                onClick = { onToggleGenre(genre) },
                modifier = Modifier.testTag("sidebar_genre_${genre.name.lowercase()}"),
                label = { Text(genre.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        HorizontalDivider(color = cs.outline.copy(alpha = 0.6f))

        // 5. Game Styles & Visual Vibe
        SidebarCollapsibleSection(
          title = "Game Styles",
          badgeText = if (filters.selectedStyles.isEmpty()) "All" else "${filters.selectedStyles.size}",
          initiallyExpanded = false,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            GameStyle.entries.forEach { style ->
              FilterChip(
                selected = style in filters.selectedStyles,
                onClick = { onToggleStyle(style) },
                modifier = Modifier.testTag("sidebar_style_${style.name.lowercase()}"),
                label = { Text(style.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        HorizontalDivider(color = cs.outline.copy(alpha = 0.6f))

        // 6. Storefronts & Mobile Hubs (Epic Games Android, TapTap, MiniReview, etc.)
        SidebarCollapsibleSection(
          title = "Stores & Mobile Hubs",
          badgeText = filters.selectedSource?.label ?: "All",
          initiallyExpanded = true,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            SourcePlatform.entries
              .filter { it != SourcePlatform.CHEAPSHARK && it != SourcePlatform.STEAM }
              .forEach { src ->
                FilterChip(
                  selected = filters.selectedSource == src,
                  onClick = { onSelectSource(src) },
                  modifier = Modifier.testTag("sidebar_source_${src.name.lowercase()}"),
                  label = { Text(src.label, style = MaterialTheme.typography.labelSmall) },
                )
              }
          }
        }

        HorizontalDivider(color = cs.outline.copy(alpha = 0.6f))

        // 7. Hardware, Specs & Input
        SidebarCollapsibleSection(
          title = "Specs, Controller & Size",
          initiallyExpanded = false,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            ControllerFilter.entries.forEach { cf ->
              FilterChip(
                selected = filters.controllerFilter == cf,
                onClick = { onSelectControllerFilter(cf) },
                label = { Text(cf.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            SpecIntensityFilter.entries.forEach { si ->
              FilterChip(
                selected = filters.specIntensityFilter == si,
                onClick = { onSelectSpecIntensityFilter(si) },
                label = { Text(si.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            StorageSizeFilter.entries.forEach { sf ->
              FilterChip(
                selected = filters.storageFilter == sf,
                onClick = { onSelectStorageFilter(sf) },
                label = { Text(sf.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            MinRatingFilter.entries.forEach { mr ->
              FilterChip(
                selected = filters.minRatingFilter == mr,
                onClick = { onSelectMinRatingFilter(mr) },
                label = { Text(mr.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        HorizontalDivider(color = cs.outline.copy(alpha = 0.6f))

        // 8. Visuals, Orientation, Play Store & Monetization
        SidebarCollapsibleSection(
          title = "Play Store, Art & Monetization",
          initiallyExpanded = false,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            PlayStoreFilter.entries.forEach { pf ->
              FilterChip(
                selected = filters.playStoreFilter == pf,
                onClick = { onSelectPlayStoreFilter(pf) },
                label = { Text(pf.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            DimensionFilter.entries.forEach { d ->
              FilterChip(
                selected = filters.dimensionFilter == d,
                onClick = { onSelectDimensionFilter(d) },
                label = { Text(d.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            OrientationFilter.entries.forEach { o ->
              FilterChip(
                selected = filters.orientationFilter == o,
                onClick = { onSelectOrientationFilter(o) },
                label = { Text(o.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            PixelArtFilter.entries.forEach { p ->
              FilterChip(
                selected = filters.pixelArtFilter == p,
                onClick = { onSelectPixelArtFilter(p) },
                label = { Text(p.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            PictureFilter.entries.forEach { pf ->
              FilterChip(
                selected = filters.pictureFilter == pf,
                onClick = { onSelectPictureFilter(pf) },
                label = { Text(pf.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            GachaFilter.entries.forEach { g ->
              FilterChip(
                selected = filters.gachaFilter == g,
                onClick = { onSelectGachaFilter(g) },
                label = { Text(g.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            IapFilter.entries.forEach { iap ->
              FilterChip(
                selected = filters.iapFilter == iap,
                onClick = { onSelectIapFilter(iap) },
                label = { Text(iap.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            AdsFilter.entries.forEach { ad ->
              FilterChip(
                selected = filters.adsFilter == ad,
                onClick = { onSelectAdsFilter(ad) },
                label = { Text(ad.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
            ContentRatingFilter.entries.forEach { cr ->
              FilterChip(
                selected = filters.contentRatingFilter == cr,
                onClick = { onSelectContentRatingFilter(cr) },
                label = { Text(cr.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun SidebarCollapsibleSection(
  title: String,
  badgeText: String? = null,
  initiallyExpanded: Boolean = true,
  content: @Composable () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  var expanded by remember { mutableStateOf(initiallyExpanded) }
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(8.dp))
          .clickable { expanded = !expanded }
          .padding(vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = cs.primary,
          fontWeight = FontWeight.Bold,
        )
        if (!badgeText.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = cs.primaryContainer,
          ) {
            Text(
              text = badgeText,
              style = MaterialTheme.typography.labelSmall,
              color = cs.primary,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }
      Icon(
        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
        contentDescription = if (expanded) "Collapse $title" else "Expand $title",
        tint = cs.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }

    AnimatedVisibility(
      visible = expanded,
      enter = expandVertically(),
      exit = shrinkVertically(),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        content()
      }
    }
  }
}

private fun formatPriceRangeBadge(minDollars: Int, maxDollars: Int): String =
  when {
    minDollars == 0 && maxDollars >= PRICE_RANGE_MAX_DOLLARS -> "Any"
    minDollars == 0 && maxDollars == 0 -> "Free"
    maxDollars >= PRICE_RANGE_MAX_DOLLARS -> "$$minDollars+"
    minDollars == 0 -> "Free–$$maxDollars"
    else -> "$$minDollars–$$maxDollars"
  }

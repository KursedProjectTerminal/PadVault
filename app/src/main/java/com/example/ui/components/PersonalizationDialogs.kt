package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PersonalizationSettings
import com.example.hardware.DeviceHardwareProfile
import com.example.model.AdsFilter
import com.example.model.AppThemeMode
import com.example.model.ContentRatingFilter
import com.example.model.ControllerFilter
import com.example.model.DimensionFilter
import com.example.model.GachaFilter
import com.example.model.GameGenre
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
import com.example.ui.StoreFilterState
import com.example.ui.theme.colorSchemeForTheme

@Composable
fun ThemeStudioDialog(
  currentTheme: AppThemeMode,
  onSelectTheme: (AppThemeMode) -> Unit,
  onDismiss: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = cs.surface,
      border = BorderStroke(1.dp, cs.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Palette,
              contentDescription = null,
              tint = cs.primary,
            )
            Text(
              text = "Flavor & Theme Studio",
              style = MaterialTheme.typography.titleLarge,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close theme studio")
          }
        }

        SweetAwningStrip()

        AppThemeMode.entries.forEach { mode ->
          val palette = colorSchemeForTheme(mode)
          val selected = mode == currentTheme
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) cs.primaryContainer else cs.surfaceVariant,
            border = BorderStroke(1.5.dp, if (selected) cs.primary else cs.outline),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSelectTheme(mode) }
                .testTag("theme_option_${mode.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Box(
                    modifier =
                      Modifier.size(16.dp).clip(CircleShape).background(palette.background)
                  )
                  Box(
                    modifier =
                      Modifier.size(16.dp).clip(CircleShape).background(palette.primary)
                  )
                  Box(
                    modifier =
                      Modifier.size(16.dp).clip(CircleShape).background(palette.secondary)
                  )
                }
                Column {
                  Text(
                    text = mode.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                  )
                  Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                  )
                }
              }
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Selected theme",
                  tint = cs.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalizationDialog(
  personalization: PersonalizationSettings,
  deviceProfile: DeviceHardwareProfile?,
  playImportFeedback: String?,
  onTogglePhoneSpecs: (Boolean) -> Unit,
  onToggleGooglePlayData: (Boolean) -> Unit,
  onToggleCloudGames: (Boolean) -> Unit,
  onTogglePlayGenre: (GameGenre) -> Unit,
  onImportPlayTakeout: () -> Unit,
  onClearPlayData: () -> Unit,
  onDismiss: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = cs.surface,
      border = BorderStroke(1.dp, cs.outline),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 620.dp),
    ) {
      Column(
        modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PhoneAndroid,
              contentDescription = null,
              tint = cs.primary,
            )
            Text(
              text = "Phone & Play Recommendations",
              style = MaterialTheme.typography.titleLarge,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
          }
        }

        // Option 1: Phone Model & Hardware Specs
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = cs.surfaceVariant,
          border = BorderStroke(1.dp, cs.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = "Use Phone Specs for Recommendations",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text =
                    deviceProfile?.let {
                      "${it.deviceModel} • ${it.formattedRam} RAM • ${it.formattedAvailableStorage} free"
                    } ?: "Inspect local phone model & hardware",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
              }
              Switch(
                checked = personalization.usePhoneSpecsForRecs,
                onCheckedChange = onTogglePhoneSpecs,
                modifier = Modifier.testTag("toggle_phone_specs_recs"),
              )
            }
          }
        }

        // Option 2: Include Cloud Games
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = cs.surfaceVariant,
          border = BorderStroke(1.dp, cs.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = "Include Cloud Streaming Games",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "Include live GeForce NOW & browser cloud games alongside local installs.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
              )
            }
            Switch(
              checked = personalization.includeCloudGames,
              onCheckedChange = onToggleCloudGames,
              modifier = Modifier.testTag("toggle_include_cloud_games"),
            )
          }
        }

        // Option 3: Include Google Play Data
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = cs.surfaceVariant,
          border = BorderStroke(1.dp, cs.outline),
          modifier = Modifier.fillMaxWidth(),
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
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = "Include Google Play Data",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text =
                    "Boost recommendations using your Google Play Takeout history or played genres.",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
              }
              Switch(
                checked = personalization.includeGooglePlayData,
                onCheckedChange = onToggleGooglePlayData,
                modifier = Modifier.testTag("toggle_google_play_data"),
              )
            }

            if (personalization.includeGooglePlayData) {
              HorizontalDivider(color = cs.outline)

              if (personalization.importedPlaySummary.isNotBlank()) {
                Text(
                  text = personalization.importedPlaySummary,
                  style = MaterialTheme.typography.labelMedium,
                  color = cs.primary,
                )
              } else if (playImportFeedback != null) {
                Text(
                  text = playImportFeedback,
                  style = MaterialTheme.typography.labelMedium,
                  color = cs.primary,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = onImportPlayTakeout,
                  modifier = Modifier.weight(1f).testTag("import_play_takeout_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Import Play Takeout")
                }
                if (
                  personalization.importedPlaySummary.isNotBlank() ||
                    personalization.preferredPlayGenres.isNotEmpty()
                ) {
                  TextButton(onClick = onClearPlayData) {
                    Text("Clear", color = cs.secondary)
                  }
                }
              }

              Text(
                text = "Your Google Play Genres",
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSurfaceVariant,
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                GameGenre.entries.forEach { genre ->
                  val selected = genre in personalization.preferredPlayGenres
                  FilterChip(
                    selected = selected,
                    onClick = { onTogglePlayGenre(genre) },
                    label = { Text(genre.label, style = MaterialTheme.typography.bodySmall) },
                  )
                }
              }
            }
          }
        }

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Done", color = cs.onPrimary, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllFiltersDialog(
  filters: StoreFilterState,
  includeCloudGames: Boolean,
  onToggleIncludeCloudGames: () -> Unit,
  onToggleOfflineOnly: () -> Unit,
  onToggleBtControllerOnly: () -> Unit,
  onToggleIndieOnly: () -> Unit,
  onToggleFreeOnly: () -> Unit,
  onToggleHideRegionLocked: () -> Unit,
  onToggleNotOnGooglePlayOnly: () -> Unit,
  onSelectPlayStoreFilter: (PlayStoreFilter) -> Unit,
  onSelectControllerFilter: (ControllerFilter) -> Unit,
  onSelectPriceFilter: (PriceFilter) -> Unit,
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
  onSelectGenre: (GameGenre?) -> Unit,
  onClearFilters: () -> Unit,
  onDismiss: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = cs.surface,
      border = BorderStroke(1.dp, cs.outline),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).heightIn(max = 680.dp),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Store Filters",
            style = MaterialTheme.typography.titleLarge,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
              onClick = onClearFilters,
              modifier = Modifier.testTag("dialog_reset_filters_button"),
            ) {
              Text("Reset All", color = cs.secondary)
            }
            IconButton(onClick = onDismiss) {
              Icon(Icons.Rounded.Close, contentDescription = "Close filters")
            }
          }
        }

        Column(
          modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          FilterSectionTitle("Core & Store Availability")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = includeCloudGames,
              onClick = onToggleIncludeCloudGames,
              modifier = Modifier.testTag("dialog_filter_include_cloud"),
              label = { Text("Include Cloud Games") },
            )
            FilterChip(
              selected = filters.offlineOnly,
              onClick = onToggleOfflineOnly,
              label = { Text("Offline Only") },
            )
            FilterChip(
              selected = filters.hideRegionLocked,
              onClick = onToggleHideRegionLocked,
              label = { Text("Region-Free Only") },
            )
            FilterChip(
              selected = filters.indieOnly,
              onClick = onToggleIndieOnly,
              label = { Text("Indie Only") },
            )
          }

          FilterSectionTitle("Google Play Store Availability")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PlayStoreFilter.entries.forEach { pf ->
              FilterChip(
                selected = filters.playStoreFilter == pf,
                onClick = { onSelectPlayStoreFilter(pf) },
                modifier = Modifier.testTag("filter_playstore_${pf.name.lowercase()}"),
                label = { Text(pf.label) },
              )
            }
          }

          FilterSectionTitle("Controller & Input Support")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ControllerFilter.entries.forEach { cf ->
              FilterChip(
                selected = filters.controllerFilter == cf,
                onClick = { onSelectControllerFilter(cf) },
                modifier = Modifier.testTag("filter_controller_${cf.name.lowercase()}"),
                label = { Text(cf.label) },
              )
            }
          }

          FilterSectionTitle("Price, Rating & Storage Size")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PriceFilter.entries.forEach { pr ->
              FilterChip(
                selected = filters.priceFilter == pr,
                onClick = { onSelectPriceFilter(pr) },
                modifier = Modifier.testTag("filter_price_${pr.name.lowercase()}"),
                label = { Text(pr.label) },
              )
            }
            MinRatingFilter.entries.forEach { mr ->
              FilterChip(
                selected = filters.minRatingFilter == mr,
                onClick = { onSelectMinRatingFilter(mr) },
                modifier = Modifier.testTag("filter_minrating_${mr.name.lowercase()}"),
                label = { Text(mr.label) },
              )
            }
            StorageSizeFilter.entries.forEach { sf ->
              FilterChip(
                selected = filters.storageFilter == sf,
                onClick = { onSelectStorageFilter(sf) },
                modifier = Modifier.testTag("filter_storage_${sf.name.lowercase()}"),
                label = { Text(sf.label) },
              )
            }
          }

          FilterSectionTitle("Hardware Spec Intensity")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SpecIntensityFilter.entries.forEach { si ->
              FilterChip(
                selected = filters.specIntensityFilter == si,
                onClick = { onSelectSpecIntensityFilter(si) },
                modifier = Modifier.testTag("filter_spec_intensity_${si.name.lowercase()}"),
                label = { Text(si.label) },
              )
            }
          }

          FilterSectionTitle("2D / 3D & Art Style")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            DimensionFilter.entries.forEach { d ->
              FilterChip(
                selected = filters.dimensionFilter == d,
                onClick = { onSelectDimensionFilter(d) },
                modifier = Modifier.testTag("filter_dim_${d.name.lowercase()}"),
                label = { Text(d.label) },
              )
            }
            PixelArtFilter.entries.forEach { p ->
              FilterChip(
                selected = filters.pixelArtFilter == p,
                onClick = { onSelectPixelArtFilter(p) },
                modifier = Modifier.testTag("filter_pixel_${p.name.lowercase()}"),
                label = { Text(p.label) },
              )
            }
          }

          FilterSectionTitle("Screen Orientation")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OrientationFilter.entries.forEach { o ->
              FilterChip(
                selected = filters.orientationFilter == o,
                onClick = { onSelectOrientationFilter(o) },
                modifier = Modifier.testTag("filter_orient_${o.name.lowercase()}"),
                label = { Text(o.label) },
              )
            }
          }

          FilterSectionTitle("Pictures & Media")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PictureFilter.entries.forEach { pf ->
              FilterChip(
                selected = filters.pictureFilter == pf,
                onClick = { onSelectPictureFilter(pf) },
                label = { Text(pf.label) },
              )
            }
          }

          FilterSectionTitle("Monetization (Gacha, IAP, Ads)")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            GachaFilter.entries.forEach { g ->
              FilterChip(
                selected = filters.gachaFilter == g,
                onClick = { onSelectGachaFilter(g) },
                modifier = Modifier.testTag("filter_gacha_${g.name.lowercase()}"),
                label = { Text(g.label) },
              )
            }
            IapFilter.entries.forEach { iap ->
              FilterChip(
                selected = filters.iapFilter == iap,
                onClick = { onSelectIapFilter(iap) },
                modifier = Modifier.testTag("filter_iap_${iap.name.lowercase()}"),
                label = { Text(iap.label) },
              )
            }
            AdsFilter.entries.forEach { ad ->
              FilterChip(
                selected = filters.adsFilter == ad,
                onClick = { onSelectAdsFilter(ad) },
                modifier = Modifier.testTag("filter_ads_${ad.name.lowercase()}"),
                label = { Text(ad.label) },
              )
            }
          }

          FilterSectionTitle("Content Rating (PG-13 Policy Compliant)")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ContentRatingFilter.entries.forEach { cr ->
              FilterChip(
                selected = filters.contentRatingFilter == cr,
                onClick = { onSelectContentRatingFilter(cr) },
                modifier = Modifier.testTag("filter_rating_${cr.name.lowercase()}"),
                label = { Text(cr.label) },
              )
            }
          }
          Text(
            text = "Note: 18+ adult titles are excluded under the Google Play Creator Program PG-13 ceiling.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
          )

          FilterSectionTitle("Creator Source & Genre (Android Only)")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SourcePlatform.entries
              .filter { it != SourcePlatform.CHEAPSHARK && it != SourcePlatform.STEAM }
              .forEach { src ->
                FilterChip(
                  selected = filters.selectedSource == src,
                  onClick = { onSelectSource(src) },
                  label = { Text(src.label) },
                )
              }
            GameGenre.entries.forEach { genre ->
              FilterChip(
                selected = filters.selectedGenre == genre,
                onClick = { onSelectGenre(genre) },
                label = { Text(genre.label) },
              )
            }
          }
        }

        Spacer(modifier = Modifier.size(12.dp))
        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
          modifier = Modifier.fillMaxWidth().testTag("apply_filters_done_button"),
        ) {
          Text("Show Matching Games", color = cs.onPrimary, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun FilterSectionTitle(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
  )
}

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.model.ControllerSupport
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
import com.example.ui.theme.colorSchemeForTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeStudioDialog(
  currentTheme: AppThemeMode,
  enablePixelSprites: Boolean,
  onSelectTheme: (AppThemeMode) -> Unit,
  onTogglePixelSprites: (Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  var filterIndex by remember { mutableIntStateOf(0) } // 0 = All, 1 = Eye-Ease Plain, 2 = Playful
  val plainCount = remember { AppThemeMode.entries.count { it.isPlainEyeEase } }
  val playfulCount = remember { AppThemeMode.entries.count { !it.isPlainEyeEase } }
  val visibleThemes =
    remember(filterIndex) {
      when (filterIndex) {
        1 -> AppThemeMode.entries.filter { it.isPlainEyeEase }
        2 -> AppThemeMode.entries.filter { !it.isPlainEyeEase }
        else -> AppThemeMode.entries
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = cs.surface,
      border = BorderStroke(1.dp, cs.outline),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 680.dp),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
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
          ) {
            Icon(
              imageVector = Icons.Rounded.Palette,
              contentDescription = null,
              tint = cs.primary,
            )
            Text(
              text = "Themes & Active Pixel Studio",
              style = MaterialTheme.typography.titleLarge,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close theme studio")
          }
        }

        SweetAwningStrip()

        // Optional Non-AI Active Pixel Sprites Toggle
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cs.surfaceVariant,
          border = BorderStroke(1.dp, cs.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = "Active Edge Pixel Sprites (Optional)",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "Hand-coded Non-AI pixel duos sprinting, leaping, tossing snacks & having tea along screen edges (Free / CC0).",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
              )
            }
            Switch(
              checked = enablePixelSprites,
              onCheckedChange = onTogglePixelSprites,
              modifier = Modifier.testTag("dialog_toggle_pixel_sprites"),
            )
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = filterIndex == 0,
            onClick = { filterIndex = 0 },
            modifier = Modifier.testTag("dialog_theme_filter_all"),
            label = { Text("All (${AppThemeMode.entries.size})", style = MaterialTheme.typography.labelMedium) },
          )
          FilterChip(
            selected = filterIndex == 1,
            onClick = { filterIndex = 1 },
            modifier = Modifier.testTag("dialog_theme_filter_plain"),
            label = { Text("Eye-Ease Plain ($plainCount)", style = MaterialTheme.typography.labelMedium) },
          )
          FilterChip(
            selected = filterIndex == 2,
            onClick = { filterIndex = 2 },
            modifier = Modifier.testTag("dialog_theme_filter_playful"),
            label = { Text("Playful ($playfulCount)", style = MaterialTheme.typography.labelMedium) },
          )
        }

        Column(
          modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          visibleThemes.forEach { mode ->
            val selected = mode == currentTheme
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (selected) cs.primaryContainer else cs.surfaceVariant,
              border = BorderStroke(1.5.dp, if (selected) cs.primary else cs.outline),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { onSelectTheme(mode) }
                  .testTag("theme_option_${mode.name.lowercase()}"),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ThemePixelPreviewStage(
                  themeMode = mode,
                  showSprites = enablePixelSprites,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = mode.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                        fontWeight = FontWeight.Bold,
                      )
                      if (mode.isPlainEyeEase) {
                        Surface(
                          shape = RoundedCornerShape(6.dp),
                          color = cs.secondaryContainer,
                          border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.45f)),
                        ) {
                          Text(
                            text = "Eye-Ease Plain",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                          )
                        }
                      }
                    }
                    Text(
                      text = "${mode.subtitle} • ${mode.spriteSceneTitle}",
                      style = MaterialTheme.typography.bodySmall,
                      color = cs.onSurfaceVariant,
                    )
                    Text(
                      text = "Created by: ${mode.spriteCreatorName} • ${mode.spriteLicense}",
                      style = MaterialTheme.typography.labelSmall,
                      color = cs.primary,
                    )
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
  onLinkGooglePlayStoreDirect: (String) -> Unit,
  onOpenGooglePlayUrl: (String) -> Unit,
  onUnlinkGooglePlayStore: () -> Unit,
  onToggleOnlineGames: (Boolean) -> Unit,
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

        // Option 2: Include Online Android Games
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
                text = "Include Online Android Games",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "Optionally add online-required multiplayer & live Android games alongside offline-ready local titles.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
              )
            }
            Switch(
              checked = personalization.includeOnlineGames,
              onCheckedChange = onToggleOnlineGames,
              modifier = Modifier.testTag("toggle_include_online_games"),
            )
          }
        }

        // Option 3: Include Cloud Games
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

        // Option 4: Link Google Play Store Directly for Google Pay & Play Data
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
                  text = "Google Play Store & Google Pay Data",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text =
                    if (personalization.googlePlayLinked) {
                      "Linked directly to Google Play Store (${personalization.googlePlayAccountLabel.ifBlank { "Active" }})."
                    } else {
                      "Link Google Play Store directly to access your Google Pay order history, Play library & played genres."
                    },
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

            // Direct Google Play Store + Google Pay link action
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  onLinkGooglePlayStoreDirect("https://play.google.com/store/account/orderhistory")
                },
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                modifier = Modifier.weight(1f).testTag("link_google_play_direct_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Link,
                  contentDescription = null,
                  tint = cs.onPrimary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    if (personalization.googlePlayLinked) "Open Play & Pay History"
                    else "Link Google Play Store",
                  color = cs.onPrimary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              if (personalization.googlePlayLinked) {
                OutlinedButton(
                  onClick = onUnlinkGooglePlayStore,
                  modifier = Modifier.testTag("unlink_google_play_button"),
                ) {
                  Text("Unlink")
                }
              }
            }

            if (personalization.includeGooglePlayData || personalization.googlePlayLinked) {
              HorizontalDivider(color = cs.outline)

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FilterChip(
                  selected = false,
                  onClick = { onOpenGooglePlayUrl("https://play.google.com/store/account/orderhistory") },
                  modifier = Modifier.testTag("open_google_pay_orders_chip"),
                  label = { Text("Google Pay Orders", style = MaterialTheme.typography.labelSmall) },
                  leadingIcon = {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(14.dp))
                  },
                )
                FilterChip(
                  selected = false,
                  onClick = { onOpenGooglePlayUrl("https://play.google.com/store/paymentmethods") },
                  modifier = Modifier.testTag("open_google_pay_methods_chip"),
                  label = { Text("Play Payment Methods", style = MaterialTheme.typography.labelSmall) },
                  leadingIcon = {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                  },
                )
                FilterChip(
                  selected = false,
                  onClick = { onOpenGooglePlayUrl("https://play.google.com/apps") },
                  modifier = Modifier.testTag("open_google_play_library_chip"),
                  label = { Text("Play Library", style = MaterialTheme.typography.labelSmall) },
                  leadingIcon = {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                  },
                )
                FilterChip(
                  selected = false,
                  onClick = { onOpenGooglePlayUrl("https://takeout.google.com/settings/takeout/custom/google_play_store") },
                  modifier = Modifier.testTag("open_google_play_takeout_chip"),
                  label = { Text("Export Play / Pay Data", style = MaterialTheme.typography.labelSmall) },
                  leadingIcon = {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                  },
                )
              }

              val statusMsg =
                personalization.importedPlaySummary.ifBlank {
                  personalization.googlePayLastSyncLabel.ifBlank { playImportFeedback.orEmpty() }
                }
              if (statusMsg.isNotBlank()) {
                Text(
                  text = statusMsg,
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
                  Text("Import Play / Pay JSON")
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
  includeOnlineGames: Boolean,
  onToggleIncludeCloudGames: () -> Unit,
  onToggleIncludeOnlineGames: () -> Unit,
  onToggleOfflineOnly: () -> Unit,
  onToggleBtControllerOnly: () -> Unit,
  onToggleIndieOnly: () -> Unit,
  onToggleFreeOnly: () -> Unit,
  onToggleHideRegionLocked: () -> Unit,
  onToggleNotOnGooglePlayOnly: () -> Unit,
  onSelectPlayStoreFilter: (PlayStoreFilter) -> Unit,
  onSelectControllerFilter: (ControllerFilter) -> Unit,
  onSelectPriceFilter: (PriceFilter) -> Unit,
  onSetPriceRange: (Int, Int) -> Unit = { _, _ -> },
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
  onToggleLanguage: (GameLanguage) -> Unit = {},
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
              selected = includeOnlineGames,
              onClick = onToggleIncludeOnlineGames,
              modifier = Modifier.testTag("dialog_filter_include_online"),
              label = { Text("Include Online Games") },
            )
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

          FilterSectionTitle("Game Genres")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            GameGenre.entries.forEach { genre ->
              val isSelected = genre in filters.selectedGenres || filters.selectedGenre == genre
              FilterChip(
                selected = isSelected,
                onClick = { onToggleGenre(genre) },
                modifier = Modifier.testTag("dialog_filter_genre_${genre.name.lowercase()}"),
                label = { Text(genre.label) },
              )
            }
          }

          FilterSectionTitle("Game Styles & Visual Vibe")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            GameStyle.entries.forEach { style ->
              val isSelected = style in filters.selectedStyles
              FilterChip(
                selected = isSelected,
                onClick = { onToggleStyle(style) },
                modifier = Modifier.testTag("dialog_filter_style_${style.name.lowercase()}"),
                label = { Text(style.label) },
              )
            }
          }

          FilterSectionTitle("Languages")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            GameLanguage.entries.forEach { lang ->
              val isSelected = lang in filters.selectedLanguages
              FilterChip(
                selected = isSelected,
                onClick = { onToggleLanguage(lang) },
                modifier = Modifier.testTag("dialog_filter_lang_${lang.name.lowercase()}"),
                label = { Text("${lang.code} • ${lang.label}") },
              )
            }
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

          FilterSectionTitle("Price Range, Rating & Storage Size")
          val sliderRange = filters.minPriceDollars.toFloat()..filters.maxPriceDollars.toFloat()
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = if (filters.minPriceDollars == 0) "Min: Free ($0)" else "Min: $${filters.minPriceDollars}",
              style = MaterialTheme.typography.labelSmall,
              color = cs.onSurfaceVariant,
            )
            Text(
              text =
                if (filters.maxPriceDollars >= PRICE_RANGE_MAX_DOLLARS) "Max: $${PRICE_RANGE_MAX_DOLLARS}+ (Any)"
                else if (filters.maxPriceDollars == 0) "Max: Free Only"
                else "Max: $${filters.maxPriceDollars}",
              style = MaterialTheme.typography.labelSmall,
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
            modifier = Modifier.fillMaxWidth().testTag("dialog_price_range_slider"),
          )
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

          FilterSectionTitle("Mobile & Creator Hubs (Epic Games, TapTap, MiniReview, Itch, Play & More)")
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
                  modifier = Modifier.testTag("dialog_filter_source_${src.name.lowercase()}"),
                  label = { Text(src.label) },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomGameDialog(
  onAddGame: (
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
  onDismiss: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  var title by remember { mutableStateOf("") }
  var developer by remember { mutableStateOf("") }
  var creatorUrl by remember { mutableStateOf("") }
  var priceText by remember { mutableStateOf("0") }
  var selectedGenre by remember { mutableStateOf(GameGenre.ACTION) }
  var selectedStyle by remember { mutableStateOf(GameStyle.PIXEL_ART) }
  var selectedLanguage by remember { mutableStateOf(GameLanguage.ENGLISH) }
  var selectedSource by remember { mutableStateOf(SourcePlatform.ITCH_IO) }
  var selectedController by remember { mutableStateOf(ControllerSupport.FULL_BLUETOOTH) }
  var isOfflinePlayable by remember { mutableStateOf(true) }
  var minRamGb by remember { mutableIntStateOf(2) }
  var storageMb by remember { mutableIntStateOf(180) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = cs.surface,
      border = BorderStroke(1.dp, cs.outline),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 660.dp),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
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
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = cs.primary)
            Text("Add Custom Android Game", style = MaterialTheme.typography.titleLarge)
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close add game dialog")
          }
        }

        SweetAwningStrip()

        Column(
          modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Game Title *") },
            placeholder = { Text("e.g., Pixel Tea Odyssey") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("custom_game_title_input"),
          )
          OutlinedTextField(
            value = developer,
            onValueChange = { developer = it },
            label = { Text("Indie Developer / Studio") },
            placeholder = { Text("e.g., Teacup Studio") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("custom_game_dev_input"),
          )
          OutlinedTextField(
            value = creatorUrl,
            onValueChange = { creatorUrl = it },
            label = { Text("Creator / Store / APK URL") },
            placeholder = { Text("https://creator.itch.io/game or direct .apk URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("custom_game_url_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = priceText,
              onValueChange = { priceText = it },
              label = { Text("Price ($)") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("custom_game_price_input"),
            )
            OutlinedTextField(
              value = minRamGb.toString(),
              onValueChange = { minRamGb = it.toIntOrNull()?.coerceIn(1, 16) ?: 2 },
              label = { Text("Min RAM (GB)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = storageMb.toString(),
              onValueChange = { storageMb = it.toIntOrNull()?.coerceIn(10, 12000) ?: 180 },
              label = { Text("Size (MB)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (isOfflinePlayable) "Play Mode: 100% Offline" else "Play Mode: Online Required",
              style = MaterialTheme.typography.titleSmall,
            )
            Switch(
              checked = isOfflinePlayable,
              onCheckedChange = { isOfflinePlayable = it },
              modifier = Modifier.testTag("custom_game_offline_switch"),
            )
          }

          FilterSectionTitle("Controller Support")
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ControllerSupport.entries.forEach { ctrl ->
              FilterChip(
                selected = selectedController == ctrl,
                onClick = { selectedController = ctrl },
                label = { Text(ctrl.shortLabel, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }

          FilterSectionTitle("Storefront / Source")
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
              SourcePlatform.ITCH_IO,
              SourcePlatform.EPIC_GAMES,
              SourcePlatform.GOOGLE_PLAY,
              SourcePlatform.TAPTAP,
              SourcePlatform.GITHUB,
              SourcePlatform.FDROID,
              SourcePlatform.PATREON,
            ).forEach { src ->
              FilterChip(
                selected = selectedSource == src,
                onClick = { selectedSource = src },
                label = { Text(src.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }

          FilterSectionTitle("Genre")
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GameGenre.entries.forEach { genre ->
              FilterChip(
                selected = selectedGenre == genre,
                onClick = { selectedGenre = genre },
                label = { Text(genre.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }

          FilterSectionTitle("Style")
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GameStyle.entries.forEach { style ->
              FilterChip(
                selected = selectedStyle == style,
                onClick = { selectedStyle = style },
                label = { Text(style.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }

          FilterSectionTitle("Primary Language")
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GameLanguage.entries.take(10).forEach { lang ->
              FilterChip(
                selected = selectedLanguage == lang,
                onClick = { selectedLanguage = lang },
                label = { Text("${lang.code} • ${lang.label}", style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        Button(
          onClick = {
            onAddGame(
              title,
              developer,
              creatorUrl,
              selectedGenre,
              selectedStyle,
              selectedLanguage,
              selectedSource,
              selectedController,
              isOfflinePlayable,
              priceText,
              minRamGb,
              storageMb,
            )
            onDismiss()
          },
          enabled = title.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
          modifier = Modifier.fillMaxWidth().testTag("save_custom_game_button"),
        ) {
          Text("Save Android Game to Stash", color = cs.onPrimary, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

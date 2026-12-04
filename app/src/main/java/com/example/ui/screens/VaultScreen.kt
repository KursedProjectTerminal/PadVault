package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameUserState
import com.example.data.PersonalizationSettings
import com.example.download.DownloadDestination
import com.example.download.DownloadFolderManager
import com.example.hardware.DeviceHardwareProfile
import com.example.model.AppThemeMode
import com.example.model.LocalGame
import com.example.ui.components.SweetAwningStrip
import com.example.ui.components.ThemePixelPreviewStage

private enum class VaultSubTab(val label: String) {
  STASH("My Games"),
  THEMES_SETTINGS("Themes & Settings"),
}

private enum class ThemeGalleryFilter(val label: String) {
  ALL("All"),
  PLAIN_EYE_EASE("Eye-Ease Plain"),
  PLAYFUL("Playful"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultScreen(
  allGames: List<LocalGame>,
  userStates: Map<String, GameUserState>,
  customGameIds: Set<String>,
  deviceProfile: DeviceHardwareProfile?,
  personalization: PersonalizationSettings,
  playImportFeedback: String?,
  downloadDestination: DownloadDestination,
  onSelectTheme: (AppThemeMode) -> Unit,
  onTogglePixelSprites: (Boolean) -> Unit,
  onToggleOnlineGames: (Boolean) -> Unit,
  onToggleCloudGames: (Boolean) -> Unit,
  onLinkGooglePlayStoreDirect: (String) -> Unit,
  onOpenGooglePlayUrl: (String) -> Unit,
  onUnlinkGooglePlayStore: () -> Unit,
  onImportPlayTakeout: () -> Unit,
  onChooseDownloadFolder: () -> Unit,
  onResetDownloadFolder: () -> Unit,
  onOpenAddCustomGame: () -> Unit,
  onDeleteCustomGame: (String) -> Unit,
  onOpenGame: (String) -> Unit,
  onToggleWishlist: (String) -> Unit,
  onExploreStore: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val context = LocalContext.current
  var vaultOfflineOnly by remember { mutableStateOf(false) }
  var selectedSubTab by remember { mutableStateOf(VaultSubTab.STASH) }
  var themeGalleryFilter by remember { mutableStateOf(ThemeGalleryFilter.ALL) }

  val filteredThemes =
    remember(themeGalleryFilter) {
      when (themeGalleryFilter) {
        ThemeGalleryFilter.ALL -> AppThemeMode.entries
        ThemeGalleryFilter.PLAIN_EYE_EASE -> AppThemeMode.entries.filter { it.isPlainEyeEase }
        ThemeGalleryFilter.PLAYFUL -> AppThemeMode.entries.filter { !it.isPlainEyeEase }
      }
    }

  val inVaultGames =
    remember(allGames, userStates, vaultOfflineOnly) {
      allGames
        .filter { game ->
          val state = userStates[game.id]
          (state?.isInVault == true) && (!vaultOfflineOnly || game.isOfflinePlayable)
        }
        .sortedBy { it.storePriorityTier }
    }

  val wishlistedGames =
    remember(allGames, userStates, vaultOfflineOnly) {
      allGames
        .filter { game ->
          val state = userStates[game.id]
          (state?.isWishlisted == true && state.isInVault != true) &&
            (!vaultOfflineOnly || game.isOfflinePlayable)
        }
        .sortedBy { it.storePriorityTier }
    }

  val totalStorageMb =
    remember(inVaultGames) { inVaultGames.sumOf { it.specs.estimatedTotalStorageMb } }
  val formattedTotalStorage =
    if (totalStorageMb >= 1024) {
      String.format(java.util.Locale.US, "~%.1f GB est.", totalStorageMb / 1024.0)
    } else {
      "~$totalStorageMb MB est."
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "vault_header") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "My Stash & Settings",
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = "${inVaultGames.size} saved • $formattedTotalStorage • ${personalization.themeMode.label}",
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
            )
          }

          if (selectedSubTab == VaultSubTab.STASH) {
            FilterChip(
              selected = vaultOfflineOnly,
              onClick = { vaultOfflineOnly = !vaultOfflineOnly },
              modifier = Modifier.testTag("vault_offline_filter"),
              label = { Text("Offline Only") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.WifiOff,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
            )
          }
        }

        // Sub-page Switcher: My Games vs Themes, Pixel Sprites & Settings
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          VaultSubTab.entries.forEach { tab ->
            val selected = selectedSubTab == tab
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (selected) cs.primaryContainer else cs.surface,
              border = BorderStroke(1.2.dp, if (selected) cs.primary else cs.outline),
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { selectedSubTab = tab }
                  .testTag("vault_subtab_${tab.name.lowercase()}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector =
                    if (tab == VaultSubTab.STASH) Icons.Rounded.SportsEsports else Icons.Rounded.Palette,
                  contentDescription = null,
                  tint = if (selected) cs.primary else cs.onSurfaceVariant,
                  modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = tab.label,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) cs.primary else cs.onSurface,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
              }
            }
          }
        }

        SweetAwningStrip()
      }
    }

    if (selectedSubTab == VaultSubTab.THEMES_SETTINGS) {
      // 1. Google Play Store & Google Pay Direct Link Settings Card
      item(key = "settings_google_play_link") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = cs.surface,
          border = BorderStroke(1.dp, cs.outline),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Payments,
                contentDescription = null,
                tint = cs.primary,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Google Play Store & Google Pay Link",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (personalization.googlePlayLinked) {
                      "Connected directly to Google Play Store (${personalization.googlePlayAccountLabel.ifBlank { "Linked" }})"
                    } else {
                      "Link Google Play Store directly to view your Google Pay purchase history & sync played genres."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  onLinkGooglePlayStoreDirect("https://play.google.com/store/account/orderhistory")
                },
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                modifier = Modifier.weight(1f).testTag("settings_link_google_play_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Link,
                  contentDescription = null,
                  tint = cs.onPrimary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (personalization.googlePlayLinked) "Open Play & Pay" else "Link Google Play",
                  color = cs.onPrimary,
                  fontWeight = FontWeight.Bold,
                )
              }
              OutlinedButton(
                onClick = onImportPlayTakeout,
                modifier = Modifier.testTag("settings_import_play_pay_button"),
              ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Import JSON")
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = false,
                onClick = { onOpenGooglePlayUrl("https://play.google.com/store/account/orderhistory") },
                label = { Text("Order History / Google Pay", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp)) },
              )
              FilterChip(
                selected = false,
                onClick = { onOpenGooglePlayUrl("https://play.google.com/store/paymentmethods") },
                label = { Text("Payment Methods", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp)) },
              )
              FilterChip(
                selected = false,
                onClick = { onOpenGooglePlayUrl("https://play.google.com/apps") },
                label = { Text("Play Library", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp)) },
              )
              if (personalization.googlePlayLinked) {
                TextButton(onClick = onUnlinkGooglePlayStore) {
                  Text("Disconnect", color = cs.secondary)
                }
              }
            }

            val syncText =
              personalization.importedPlaySummary.ifBlank {
                personalization.googlePayLastSyncLabel.ifBlank { playImportFeedback.orEmpty() }
              }
            if (syncText.isNotBlank()) {
              Text(
                text = syncText,
                style = MaterialTheme.typography.labelMedium,
                color = cs.primary,
              )
            }
          }
        }
      }

      // 2. Catalog & Optional Sprites Preferences Card
      item(key = "settings_sprites_and_catalog") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = cs.surface,
          border = BorderStroke(1.dp, cs.outline),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.Tune, contentDescription = null, tint = cs.primary)
              Text(
                text = "Display & Catalog Settings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = "Cute Edge Pixel Sprites (Optional)",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Show animated non-AI pixel buddies playing & having tea time along the screen edges.",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
              }
              Switch(
                checked = personalization.enablePixelSprites,
                onCheckedChange = onTogglePixelSprites,
                modifier = Modifier.testTag("settings_toggle_pixel_sprites"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = "Include Online Android Games",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Add online-required titles alongside local offline games.",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
              }
              Switch(
                checked = personalization.includeOnlineGames,
                onCheckedChange = onToggleOnlineGames,
                modifier = Modifier.testTag("settings_toggle_online_games"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = "Include Cloud Streaming Games",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Include GeForce NOW & browser cloud titles.",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
              }
              Switch(
                checked = personalization.includeCloudGames,
                onCheckedChange = onToggleCloudGames,
                modifier = Modifier.testTag("settings_toggle_cloud_games"),
              )
            }
          }
        }
      }

      // 3. Theme Gallery with Live Animated Non-AI Pixel Sprite Previews & Creator Credits
      item(key = "settings_themes_gallery_header") {
        val plainCount = remember { AppThemeMode.entries.count { it.isPlainEyeEase } }
        val playfulCount = remember { AppThemeMode.entries.count { !it.isPlainEyeEase } }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Themes & Active Pixel Sprites (${AppThemeMode.entries.size})",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Choose low-glare Plain Eye-Ease themes for reading comfort or playful palettes. Every animated pixel sprite duo is hand-coded (Non-AI, Free / CC0) with its creator credited beside each theme.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ThemeGalleryFilter.entries.forEach { filter ->
              val count =
                when (filter) {
                  ThemeGalleryFilter.ALL -> AppThemeMode.entries.size
                  ThemeGalleryFilter.PLAIN_EYE_EASE -> plainCount
                  ThemeGalleryFilter.PLAYFUL -> playfulCount
                }
              FilterChip(
                selected = themeGalleryFilter == filter,
                onClick = { themeGalleryFilter = filter },
                modifier = Modifier.testTag("settings_theme_filter_${filter.name.lowercase()}"),
                label = { Text("${filter.label} ($count)", style = MaterialTheme.typography.labelMedium) },
              )
            }
          }
        }
      }

      items(filteredThemes, key = { "theme_preview_${it.name}" }) { mode ->
        val selected = personalization.themeMode == mode
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = if (selected) cs.primaryContainer else cs.surface,
          border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) cs.primary else cs.outline),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .clickable { onSelectTheme(mode) }
              .testTag("settings_theme_preview_${mode.name.lowercase()}"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ThemePixelPreviewStage(
              themeMode = mode,
              showSprites = personalization.enablePixelSprites,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = mode.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                  )
                  if (mode.isPlainEyeEase) {
                    Surface(
                      shape = RoundedCornerShape(7.dp),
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "Creator: ${mode.spriteCreatorName} • ${mode.spriteLicense}",
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.primary,
                )
              }

              if (selected) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = cs.primary,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = "Active theme",
                      tint = cs.onPrimary,
                      modifier = Modifier.size(14.dp),
                    )
                    Text(
                      text = "Active",
                      style = MaterialTheme.typography.labelSmall,
                      color = cs.onPrimary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
        }
      }
    } else {
      // MY GAMES STASH VIEW
      item(key = "vault_download_folder_card") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = cs.surface,
          border = BorderStroke(1.dp, cs.outline),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = cs.secondary,
              )
              Column {
                Text(
                  text = "Download Destination",
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.onSurfaceVariant,
                )
                Text(
                  text = downloadDestination.displayLabel,
                  style = MaterialTheme.typography.titleSmall,
                )
              }
            }
            Row {
              TextButton(
                onClick = { DownloadFolderManager.openDownloadFolder(context, downloadDestination) },
                modifier = Modifier.testTag("vault_open_folder_button"),
              ) {
                Text("Open", color = cs.secondary)
              }
              if (downloadDestination.treeUriString != null) {
                TextButton(onClick = onResetDownloadFolder) {
                  Text("Default", color = cs.onSurfaceVariant)
                }
              }
              TextButton(
                onClick = onChooseDownloadFolder,
                modifier = Modifier.testTag("vault_choose_folder_button"),
              ) {
                Text("Change", color = cs.primary)
              }
            }
          }
        }
      }

      item(key = "vault_add_custom_game_bar") {
        OutlinedButton(
          onClick = onOpenAddCustomGame,
          border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth().testTag("vault_add_custom_game_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add Custom Android Game / Creator Link", color = cs.primary, fontWeight = FontWeight.SemiBold)
        }
      }

      if (inVaultGames.isEmpty() && wishlistedGames.isEmpty()) {
        item(key = "vault_empty") {
          Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            shape = RoundedCornerShape(20.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outline),
          ) {
            Column(
              modifier = Modifier.padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(44.dp),
              )
              Text(
                text = "Your SweetBytes stash is empty",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text =
                  "Bookmark games or add Bluetooth controller & indie titles to your SweetBytes stash, or open Themes & Settings above to preview animated pixel sprite themes and link Google Play.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = onExploreStore,
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                modifier = Modifier.testTag("vault_explore_store_button"),
              ) {
                Text("Browse SweetBytes", color = cs.onPrimary)
              }
            }
          }
        }
      } else {
        if (inVaultGames.isNotEmpty()) {
          item(key = "section_owned") {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "In Your Stash (${inVaultGames.size})",
                style = MaterialTheme.typography.titleMedium,
              )
            }
          }

          items(inVaultGames, key = { "vault_${it.id}" }) { game ->
            val state = userStates[game.id] ?: GameUserState()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              GameStoreCard(
                game = game,
                userState = state,
                deviceProfile = deviceProfile,
                onClick = { onOpenGame(game.id) },
                onToggleWishlist = { onToggleWishlist(game.id) },
              )
              if (game.id in customGameIds) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                ) {
                  TextButton(
                    onClick = { onDeleteCustomGame(game.id) },
                    modifier = Modifier.testTag("delete_custom_game_${game.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = null,
                      tint = cs.secondary,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove Custom Entry", color = cs.secondary)
                  }
                }
              }
            }
          }
        }

        if (wishlistedGames.isNotEmpty()) {
          item(key = "section_wishlist") {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = cs.secondary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Bookmarked (${wishlistedGames.size})",
                style = MaterialTheme.typography.titleMedium,
              )
            }
          }

          items(wishlistedGames, key = { "wish_${it.id}" }) { game ->
            val state = userStates[game.id] ?: GameUserState()
            GameStoreCard(
              game = game,
              userState = state,
              deviceProfile = deviceProfile,
              onClick = { onOpenGame(game.id) },
              onToggleWishlist = { onToggleWishlist(game.id) },
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

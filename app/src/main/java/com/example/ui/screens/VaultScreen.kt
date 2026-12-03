package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GameUserState
import com.example.download.DownloadDestination
import com.example.hardware.DeviceHardwareProfile
import com.example.model.LocalGame
import com.example.ui.components.SweetAwningStrip

@Composable
fun VaultScreen(
  allGames: List<LocalGame>,
  userStates: Map<String, GameUserState>,
  deviceProfile: DeviceHardwareProfile?,
  downloadDestination: DownloadDestination,
  onChooseDownloadFolder: () -> Unit,
  onResetDownloadFolder: () -> Unit,
  onOpenGame: (String) -> Unit,
  onToggleWishlist: (String) -> Unit,
  onExploreStore: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  var vaultOfflineOnly by remember { mutableStateOf(false) }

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
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "My SweetBytes Stash",
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = "${inVaultGames.size} saved • $formattedTotalStorage",
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
            )
          }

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
        SweetAwningStrip()
      }
    }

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
                "Bookmark games or add Bluetooth controller & indie titles to your SweetBytes stash to track storage and download destinations.",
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
          GameStoreCard(
            game = game,
            userState = state,
            deviceProfile = deviceProfile,
            onClick = { onOpenGame(game.id) },
            onToggleWishlist = { onToggleWishlist(game.id) },
          )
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

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PersonalizationSettings
import com.example.hardware.CheckStatus
import com.example.hardware.DeviceHardwareChecker
import com.example.hardware.DeviceHardwareProfile
import com.example.model.ControllerSupport
import com.example.model.LocalGame
import com.example.ui.components.SweetAwningStrip
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusWarn
import com.example.util.AndroidSystemLinks

@Composable
fun SpecsLabScreen(
  allGames: List<LocalGame>,
  deviceProfile: DeviceHardwareProfile?,
  personalization: PersonalizationSettings,
  onOpenPersonalization: () -> Unit,
  onRefreshHardware: () -> Unit,
  onOpenGame: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val context = LocalContext.current
  val btIndieGames =
    remember(allGames) {
      allGames.filter {
        it.controllerSupport == ControllerSupport.FULL_BLUETOOTH && it.isIndie
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "specs_header") {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Device Specs Lab",
          style = MaterialTheme.typography.headlineMedium,
        )
        Text(
          text = "Check live hardware, Bluetooth pads & SweetBytes readiness.",
          style = MaterialTheme.typography.bodyMedium,
          color = cs.onSurfaceVariant,
        )
        SweetAwningStrip(modifier = Modifier.padding(top = 2.dp))
      }
    }

    item(key = "personalization_card") {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = cs.primary)
            Column {
              Text(
                text = "Recommendation Sources",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text =
                  "Phone Specs: ${if (personalization.usePhoneSpecsForRecs) "ON" else "OFF"} • Google Play Data: ${if (personalization.includeGooglePlayData) "ON" else "OFF"}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
              )
            }
          }
          OutlinedButton(onClick = onOpenPersonalization) {
            Text("Manage", color = cs.primary)
          }
        }
      }
    }

    if (deviceProfile != null) {
      item(key = "device_profile_card") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = cs.surface,
          border = BorderStroke(1.dp, cs.outline),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = deviceProfile.deviceModel,
                  style = MaterialTheme.typography.titleLarge,
                )
                Text(
                  text = "${deviceProfile.androidVersionLabel} • ${deviceProfile.primaryAbi}",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
              }
              Button(
                onClick = onRefreshHardware,
                colors = ButtonDefaults.buttonColors(containerColor = cs.surfaceVariant),
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)),
                modifier = Modifier.testTag("rescan_hardware_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = "Re-scan device and controllers",
                  tint = cs.primary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan", color = cs.primary)
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HardwareMetricTile(
                icon = Icons.Rounded.Memory,
                label = "Total RAM",
                value = deviceProfile.formattedRam,
                accent = cs.primary,
                modifier = Modifier.weight(1f),
              )
              HardwareMetricTile(
                icon = Icons.Rounded.SdStorage,
                label = "Free Space",
                value = deviceProfile.formattedAvailableStorage,
                accent = cs.secondary,
                modifier = Modifier.weight(1f),
              )
              HardwareMetricTile(
                icon = Icons.Rounded.Smartphone,
                label = "API Level",
                value = "API ${deviceProfile.androidSdkInt}",
                accent = cs.tertiary,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      item(key = "connected_controllers_card") {
        val pads = deviceProfile.connectedControllers
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = if (pads.isNotEmpty()) cs.primaryContainer.copy(alpha = 0.55f) else cs.surface,
          border =
            BorderStroke(
              1.dp,
              if (pads.isNotEmpty()) cs.primary.copy(alpha = 0.6f) else cs.outline,
            ),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector =
                  if (pads.isNotEmpty()) Icons.Rounded.BluetoothConnected
                  else Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = if (pads.isNotEmpty()) cs.primary else cs.secondary,
              )
              Text(
                text =
                  if (pads.isNotEmpty()) "${pads.size} Gamepad Detected"
                  else "No Bluetooth / HID Gamepad Paired",
                style = MaterialTheme.typography.titleMedium,
              )
            }

            if (pads.isEmpty()) {
              Text(
                text =
                  "Pair an Xbox, DualSense, 8BitDo, or Switch Pro controller in Android Bluetooth Settings, then tap Scan to verify live HID detection.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
              )
            } else {
              pads.forEach { pad ->
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(16.dp),
                  )
                    Text(
                      text = pad.name,
                      style = MaterialTheme.typography.labelLarge,
                      color = cs.primary,
                    )
                  }
                }
              }
            OutlinedButton(
              onClick = { AndroidSystemLinks.openBluetoothSettings(context) },
              border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth().testTag("open_bluetooth_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.BluetoothConnected,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Open Android Bluetooth Settings", color = cs.primary)
            }
          }
        }
      }
    }

    item(key = "compatibility_list_header") {
      Text(
        text = "Priority BT Controller + Indie Readiness",
        style = MaterialTheme.typography.titleLarge,
      )
    }

    items(btIndieGames, key = { it.id }) { game ->
      val result =
        remember(game.id, deviceProfile) {
          deviceProfile?.let {
            DeviceHardwareChecker.evaluateCompatibility(
              specs = game.specs,
              controllerSupport = game.controllerSupport,
              profile = it,
            )
          }
        }
      val badgeColor =
        when (result?.overallStatus) {
          CheckStatus.PASS -> StatusPass
          CheckStatus.WARN -> StatusWarn
          CheckStatus.FAIL -> StatusFail
          null -> cs.onSurfaceVariant
        }

      Surface(
        onClick = { onOpenGame(game.id) },
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
        modifier = Modifier.fillMaxWidth().testTag("specs_lab_game_${game.id}"),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
              text = game.title,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text =
                "${game.specs.minRamGb} GB RAM • ${game.specs.formattedEstimatedStorage} • ${game.screenOrientation.shortLabel}",
              style = MaterialTheme.typography.labelMedium,
              color = cs.onSurfaceVariant,
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = cs.surfaceVariant,
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)),
          ) {
            Text(
              text =
                when (result?.overallStatus) {
                  CheckStatus.PASS -> "Ready"
                  CheckStatus.WARN -> "Check"
                  CheckStatus.FAIL -> "Low Spec"
                  null -> game.formattedPrice
                },
              style = MaterialTheme.typography.labelSmall,
              color = badgeColor,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun HardwareMetricTile(
  icon: ImageVector,
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = cs.surfaceContainerLowest,
    border = BorderStroke(1.dp, cs.outline),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        color = cs.onSurface,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurfaceVariant,
      )
    }
  }
}

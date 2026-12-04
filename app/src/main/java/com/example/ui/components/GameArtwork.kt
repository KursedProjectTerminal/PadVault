package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.ControllerSupport
import com.example.model.GameGenre
import com.example.model.GameStyle
import com.example.model.LocalGame
import com.example.model.ScreenOrientationMode

/**
 * Renders ONLY real images fetched directly from the creator/app/game page.
 * Never renders generated artwork or procedural cover graphics.
 */
@Composable
fun GameCoverArt(
  game: LocalGame,
  modifier: Modifier = Modifier,
) {
  val bg = MaterialTheme.colorScheme.surfaceVariant
  val scrim = MaterialTheme.colorScheme.background
  val imageUrl = game.remoteImageUrl
  Box(modifier = modifier.background(bg)) {
    if (!imageUrl.isNullOrBlank()) {
      AsyncImage(
        model = imageUrl,
        contentDescription = "${game.title} creator image",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  scrim.copy(alpha = 0.34f),
                  Color.Transparent,
                  scrim.copy(alpha = 0.92f),
                )
            )
          )
    )
  }
}

@Composable
fun DirectApkBadge(
  label: String = "Direct APK",
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = cs.primaryContainer.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Android,
        contentDescription = null,
        tint = cs.primary,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = cs.primary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun GameplayVideoBadge(
  clipCount: Int = 1,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = cs.tertiaryContainer.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, cs.tertiary.copy(alpha = 0.6f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.PlayCircle,
        contentDescription = null,
        tint = cs.tertiary,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = if (clipCount > 1) "$clipCount Videos" else "Gameplay Video",
        style = MaterialTheme.typography.labelSmall,
        color = cs.tertiary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun PriorityPill(
  game: LocalGame,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val (container, border, content, icon) =
    when {
      game.isCloudGame ->
        Quad(cs.tertiaryContainer, cs.tertiary.copy(alpha = 0.55f), cs.tertiary, Icons.Rounded.CloudQueue)
      game.controllerSupport == ControllerSupport.FULL_BLUETOOTH && game.isIndie ->
        Quad(cs.primaryContainer, cs.primary.copy(alpha = 0.55f), cs.primary, Icons.Rounded.SportsEsports)
      game.controllerSupport == ControllerSupport.FULL_BLUETOOTH ->
        Quad(cs.tertiaryContainer, cs.tertiary.copy(alpha = 0.55f), cs.tertiary, Icons.Rounded.SportsEsports)
      game.isIndie ->
        Quad(cs.secondaryContainer, cs.secondary.copy(alpha = 0.55f), cs.secondary, null)
      else ->
        Quad(cs.surfaceVariant, cs.outline, cs.onSurfaceVariant, null)
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = container.copy(alpha = 0.94f),
    border = BorderStroke(1.dp, border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = content,
          modifier = Modifier.size(13.dp),
        )
      }
      Text(
        text = game.priorityBadgeLabel,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun OfflineTag(
  isOfflinePlayable: Boolean,
  isCloudGame: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val bg =
    when {
      isCloudGame -> cs.tertiaryContainer.copy(alpha = 0.92f)
      isOfflinePlayable -> cs.secondaryContainer.copy(alpha = 0.92f)
      else -> cs.surfaceVariant.copy(alpha = 0.92f)
    }
  val border =
    when {
      isCloudGame -> cs.tertiary.copy(alpha = 0.55f)
      isOfflinePlayable -> cs.secondary.copy(alpha = 0.5f)
      else -> cs.outline
    }
  val fg =
    when {
      isCloudGame -> cs.tertiary
      isOfflinePlayable -> cs.secondary
      else -> cs.onSurfaceVariant
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = bg,
    border = BorderStroke(1.dp, border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isCloudGame) {
        Icon(
          imageVector = Icons.Rounded.CloudQueue,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
      } else if (isOfflinePlayable) {
        Icon(
          imageVector = Icons.Rounded.WifiOff,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
      } else {
        Icon(
          imageVector = Icons.Rounded.Wifi,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
      }
      Text(
        text =
          when {
            isCloudGame -> "Cloud Stream"
            isOfflinePlayable -> "100% Offline"
            else -> "Online Game"
          },
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun GenrePill(
  genre: GameGenre,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = cs.secondaryContainer.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Category,
        contentDescription = null,
        tint = cs.secondary,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = genre.label,
        style = MaterialTheme.typography.labelSmall,
        color = cs.secondary,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun StylePill(
  style: GameStyle,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = cs.tertiaryContainer.copy(alpha = 0.84f),
    border = BorderStroke(1.dp, cs.tertiary.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Style,
        contentDescription = null,
        tint = cs.tertiary,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = style.label,
        style = MaterialTheme.typography.labelSmall,
        color = cs.tertiary,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun PaymentMethodPill(
  paymentSummary: String,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = cs.primaryContainer.copy(alpha = 0.78f),
    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Payments,
        contentDescription = null,
        tint = cs.primary,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = "Pay: $paymentSummary",
        style = MaterialTheme.typography.labelSmall,
        color = cs.primary,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun RegionPill(
  regionCode: String,
  isRegionLocked: Boolean,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val fg = if (isRegionLocked) cs.secondary else cs.onSurfaceVariant
  val border = if (isRegionLocked) cs.secondary.copy(alpha = 0.55f) else cs.outline
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = cs.surfaceVariant.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = if (isRegionLocked) Icons.Rounded.Lock else Icons.Rounded.Public,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = if (isRegionLocked) "$regionCode Locked" else regionCode,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun OrientationPill(
  orientation: ScreenOrientationMode,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = cs.surfaceVariant,
    border = BorderStroke(1.dp, cs.outline),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.ScreenRotation,
        contentDescription = null,
        tint = cs.tertiary,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = orientation.shortLabel,
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurface,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun SpecBadgeChip(
  label: String,
  icon: ImageVector? = null,
  accent: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(7.dp),
    color = cs.surfaceContainerLowest.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, cs.outline),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(12.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurface,
        maxLines = 1,
      )
    }
  }
}

private data class Quad<A, B, C, D>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
)

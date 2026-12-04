package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.GameUserState
import com.example.hardware.CheckStatus
import com.example.hardware.DeviceHardwareChecker
import com.example.hardware.DeviceHardwareProfile
import com.example.model.LocalGame
import com.example.ui.LiveDiscoveryState
import com.example.ui.components.GameCoverArt
import com.example.ui.components.GenrePill
import com.example.ui.components.OfflineTag
import com.example.ui.components.OrientationPill
import com.example.ui.components.PaymentMethodPill
import com.example.ui.components.PriorityPill
import com.example.ui.components.RegionPill
import com.example.ui.components.SpecBadgeChip
import com.example.ui.components.StylePill
import com.example.ui.components.SweetAwningStrip
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusWarn
import com.example.util.AndroidSystemLinks

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RandomGameScreen(
  game: LocalGame?,
  eligibleCount: Int,
  randomRespectsFilters: Boolean,
  isPullRefreshing: Boolean,
  userState: GameUserState,
  deviceProfile: DeviceHardwareProfile?,
  liveDiscoveryState: LiveDiscoveryState,
  onPullRefreshRandom: () -> Unit,
  onRerollRandom: () -> Unit,
  onToggleRandomRespectsFilters: (Boolean) -> Unit,
  onOpenGame: (String) -> Unit,
  onToggleWishlist: (String) -> Unit,
  onSyncLiveGames: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val context = LocalContext.current

  PullToRefreshBox(
    isRefreshing = isPullRefreshing,
    onRefresh = onPullRefreshRandom,
    modifier = modifier.fillMaxSize().testTag("random_pull_to_refresh"),
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "random_header") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = "Sweet Spin",
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onBackground,
              )
              Text(
                text = "Small-dev treats first • Pull down to spin again",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
              )
            }

            Button(
              onClick = onRerollRandom,
              enabled = eligibleCount > 0,
              colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
              modifier = Modifier.testTag("reroll_random_game_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = null,
                tint = cs.onPrimary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Spin", color = cs.onPrimary, fontWeight = FontWeight.Bold)
            }
          }

          SweetAwningStrip(modifier = Modifier.padding(vertical = 2.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = randomRespectsFilters,
              onClick = { onToggleRandomRespectsFilters(!randomRespectsFilters) },
              modifier = Modifier.testTag("random_match_filters_chip"),
              label = {
                Text(
                  if (randomRespectsFilters) "Using Store Filters ($eligibleCount)"
                  else "All Android Games ($eligibleCount)",
                  style = MaterialTheme.typography.labelMedium,
                )
              },
            )
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = cs.secondaryContainer,
              border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.45f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AutoAwesome,
                  contentDescription = null,
                  tint = cs.secondary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "Small-Dev Treat",
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.secondary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }

      if (game == null) {
        item(key = "random_empty") {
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
              if (liveDiscoveryState is LiveDiscoveryState.Loading) {
                CircularProgressIndicator(color = cs.primary)
                Text(
                  text = "Scanning Android Indie & Creator Hubs…",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Finding small-dev Android games to roll from.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = cs.onSurfaceVariant,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.SportsEsports,
                  contentDescription = null,
                  tint = cs.secondary,
                  modifier = Modifier.size(44.dp),
                )
                Text(
                  text =
                    if (randomRespectsFilters) "No games match your active Store filters"
                    else "No Android games discovered yet",
                  style = MaterialTheme.typography.titleMedium,
                )
                if (randomRespectsFilters) {
                  OutlinedButton(onClick = { onToggleRandomRespectsFilters(false) }) {
                    Text("Roll From All Android Games")
                  }
                } else {
                  Button(onClick = onSyncLiveGames) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan Web Sources")
                  }
                }
              }
            }
          }
        }
      } else {
        item(key = "random_card_${game.id}") {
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
            shape = RoundedCornerShape(22.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth().testTag("random_spotlight_card_${game.id}"),
          ) {
            Column {
              if (game.hasPictures) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(210.dp)
                      .clickable { onOpenGame(game.id) },
                ) {
                  GameCoverArt(game = game, modifier = Modifier.fillMaxSize())
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                  ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      PriorityPill(game = game)
                      if (game.isSmallDev) {
                        Surface(
                          shape = RoundedCornerShape(8.dp),
                          color = cs.secondaryContainer.copy(alpha = 0.94f),
                          border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.55f)),
                        ) {
                          Text(
                            text = "Small Dev",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.secondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                          )
                        }
                      }
                    }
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

                  Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                  ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                      Text(
                        text = game.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${game.developer} • ${game.primarySource.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                      )
                    }
                    IconButton(onClick = { onToggleWishlist(game.id) }) {
                      Icon(
                        imageVector =
                          if (userState.isWishlisted) Icons.Rounded.Bookmark
                          else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Bookmark game",
                        tint = if (userState.isWishlisted) cs.secondary else cs.onSurface,
                      )
                    }
                  }
                }

                if (game.creatorImageUrls.size > 1) {
                  LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    items(game.creatorImageUrls.drop(1)) { imgUrl ->
                      AsyncImage(
                        model = imgUrl,
                        contentDescription = "${game.title} creator screenshot",
                        contentScale = ContentScale.Crop,
                        modifier =
                          Modifier.size(width = 140.dp, height = 84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceVariant),
                      )
                    }
                  }
                }
              } else {
                Column(
                  modifier =
                    Modifier.fillMaxWidth()
                      .background(cs.surfaceVariant)
                      .padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      PriorityPill(game = game)
                      if (game.isSmallDev) {
                        Surface(
                          shape = RoundedCornerShape(8.dp),
                          color = cs.secondaryContainer,
                          border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.55f)),
                        ) {
                          Text(
                            text = "Small Dev",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.secondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                          )
                        }
                      }
                    }
                    IconButton(onClick = { onToggleWishlist(game.id) }) {
                      Icon(
                        imageVector =
                          if (userState.isWishlisted) Icons.Rounded.Bookmark
                          else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Bookmark game",
                        tint = if (userState.isWishlisted) cs.secondary else cs.onSurfaceVariant,
                      )
                    }
                  }
                  Text(
                    text = game.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onSurface,
                  )
                  Text(
                    text = "${game.developer} • ${game.primarySource.label} • ${game.formattedPrice}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                  )
                }
              }

              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  GenrePill(genre = game.genre)
                  game.effectiveStyles.take(3).forEach { style ->
                    StylePill(style = style)
                  }
                  PaymentMethodPill(paymentSummary = game.paymentSummary)
                  OrientationPill(orientation = game.screenOrientation)
                  RegionPill(regionCode = game.regionCode, isRegionLocked = game.isRegionLocked)
                  OfflineTag(
                    isOfflinePlayable = game.isOfflinePlayable,
                    isCloudGame = game.isCloudGame,
                  )
                  SpecBadgeChip(
                    label = game.supportedPlatforms.joinToString(" + "),
                    icon = Icons.Rounded.PhoneAndroid,
                    accent = cs.primary,
                  )
                  SpecBadgeChip(label = game.dimension.label, accent = cs.tertiary)
                  if (game.isSpecIntense) {
                    SpecBadgeChip(label = "Spec-Intense", accent = cs.secondary)
                  }
                }

                Text(
                  text = game.description.ifBlank { game.shortTagline },
                  style = MaterialTheme.typography.bodyMedium,
                  color = cs.onSurfaceVariant,
                  maxLines = 5,
                  overflow = TextOverflow.Ellipsis,
                )

                // Hardware Specs Row
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  SpecBadgeChip(
                    label = "${game.specs.minRamGb} GB min / ${game.specs.recRamGb} GB rec RAM",
                    icon = Icons.Rounded.Memory,
                    accent = cs.primary,
                  )
                  SpecBadgeChip(
                    label = game.specs.formattedEstimatedStorage,
                    icon = Icons.Rounded.SdStorage,
                    accent = cs.secondary,
                  )
                  SpecBadgeChip(
                    label = game.specs.minAndroidLabel,
                    icon = Icons.Rounded.Smartphone,
                    accent = cs.tertiary,
                  )
                  SpecBadgeChip(
                    label = String.format(java.util.Locale.US, "%.1f ★ (%d)", game.rating, game.reviewCount),
                    icon = Icons.Rounded.Star,
                    accent = cs.secondary,
                  )
                }

                if (compatibility != null) {
                  val (dotColor, statusText) =
                    when (compatibility.overallStatus) {
                      CheckStatus.PASS -> StatusPass to "Compatible with ${deviceProfile?.deviceModel}"
                      CheckStatus.WARN -> StatusWarn to "Playable on ${deviceProfile?.deviceModel} (check RAM/controller)"
                      CheckStatus.FAIL -> StatusFail to "Spec-heavy for ${deviceProfile?.deviceModel}"
                    }
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                    Text(
                      text = statusText,
                      style = MaterialTheme.typography.labelMedium,
                      color = dotColor,
                    )
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = { onOpenGame(game.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                    modifier = Modifier.weight(1f).testTag("open_random_game_details_button"),
                  ) {
                    Text("View Details & Reviews", color = cs.onPrimary, fontWeight = FontWeight.Bold)
                  }
                  OutlinedButton(
                    onClick = {
                      AndroidSystemLinks.openStorefrontUrl(context, game.creatorUrl, game.primarySource)
                    },
                    modifier = Modifier.testTag("random_open_source_button"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                      contentDescription = "Open creator page",
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Source")
                  }
                  IconButton(
                    onClick = { AndroidSystemLinks.shareGameDetails(context, game) },
                    modifier = Modifier.testTag("random_share_game_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Share,
                      contentDescription = "Share ${game.title}",
                      tint = cs.primary,
                    )
                  }
                }
              }
            }
          }
        }
      }

      item(key = "random_footer_spacer") {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

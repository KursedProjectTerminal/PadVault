package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.core.content.ContextCompat
import com.example.audio.VoiceRecorderState
import com.example.data.GameUserState
import com.example.download.DownloadDestination
import com.example.download.DownloadFolderManager
import com.example.download.DownloadProgressState
import com.example.hardware.CheckStatus
import com.example.hardware.DeviceHardwareChecker
import com.example.hardware.DeviceHardwareProfile
import com.example.model.GameGenre
import com.example.model.GameLanguage
import com.example.model.GameReview
import com.example.model.GameStyle
import com.example.model.LocalGame
import com.example.model.ReviewSource
import com.example.model.SourcePlatform
import com.example.network.DiscoveryInference
import com.example.ui.components.DirectApkBadge
import com.example.ui.components.GameCoverArt
import com.example.ui.components.GameplayVideoSection
import com.example.ui.components.GenrePill
import com.example.ui.components.OfflineTag
import com.example.ui.components.OrientationPill
import com.example.ui.components.PaymentMethodPill
import com.example.ui.components.PriorityPill
import com.example.ui.components.RegionPill
import com.example.ui.components.SpecBadgeChip
import com.example.ui.components.StylePill
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusWarn
import com.example.util.AndroidSystemLinks
import kotlinx.coroutines.delay

enum class ReviewTabFilter(val label: String) {
  ALL("All"),
  CREATOR("Creator Hub"),
  GOOGLE_PLAY("Google Play"),
  VOICE_USER("Recorded / Yours"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameDetailScreen(
  game: LocalGame,
  userState: GameUserState,
  userReviews: List<GameReview>,
  deviceProfile: DeviceHardwareProfile?,
  downloadDestination: DownloadDestination,
  downloadProgress: DownloadProgressState,
  voiceRecorderState: VoiceRecorderState,
  onBack: () -> Unit,
  onToggleWishlist: () -> Unit,
  onAddToVault: () -> Unit,
  onRemoveFromVault: () -> Unit,
  onSaveControllerNote: (String) -> Unit,
  onChooseDownloadFolder: () -> Unit,
  onDownloadToFolder: () -> Unit,
  onSubmitTextReview: (String, Int, String) -> Unit,
  onStartVoiceRecording: () -> Boolean,
  onStopAndSaveVoiceReview: (String, Int, String) -> Unit,
  onCancelVoiceRecording: () -> Unit,
  onToggleReviewPlayback: (String, String) -> Unit,
  onDeleteUserReview: (String, String?) -> Unit,
  isCustomGame: Boolean = false,
  isLoadingGameplayVideo: Boolean = false,
  onDeleteCustomGame: () -> Unit = {},
  onFilterByGenre: (GameGenre) -> Unit = {},
  onFilterByStyle: (GameStyle) -> Unit = {},
  onFilterBySource: (SourcePlatform) -> Unit = {},
  onFilterByLanguage: (GameLanguage) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  val cs = MaterialTheme.colorScheme
  val context = LocalContext.current
  var noteText by remember(game.id, userState.controllerNote) {
    mutableStateOf(userState.controllerNote)
  }
  var noteSavedFeedback by remember(game.id) { mutableStateOf(false) }

  var reviewAuthor by remember { mutableStateOf("Local Player") }
  var reviewRating by remember { mutableIntStateOf(5) }
  var reviewComment by remember(game.id) { mutableStateOf("") }
  var selectedReviewTab by remember(game.id) { mutableStateOf(ReviewTabFilter.ALL) }
  var micDeniedNotice by remember { mutableStateOf(false) }
  var recordingSeconds by remember { mutableIntStateOf(0) }
  var showAllLanguages by remember(game.id) { mutableStateOf(false) }

  val isRecordingThisGame =
    voiceRecorderState.isRecording && voiceRecorderState.recordingGameId == game.id

  LaunchedEffect(isRecordingThisGame) {
    if (isRecordingThisGame) {
      recordingSeconds = 0
      while (true) {
        delay(1000L)
        recordingSeconds += 1
      }
    } else {
      recordingSeconds = 0
    }
  }

  val micPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        micDeniedNotice = false
        onStartVoiceRecording()
      } else {
        micDeniedNotice = true
      }
    }

  val allReviews =
    remember(game.aggregatedReviews, userReviews) {
      userReviews + game.aggregatedReviews
    }

  val visibleReviews =
    remember(allReviews, selectedReviewTab) {
      when (selectedReviewTab) {
        ReviewTabFilter.ALL -> allReviews
        ReviewTabFilter.CREATOR -> allReviews.filter { it.source == ReviewSource.CREATOR_HUB }
        ReviewTabFilter.GOOGLE_PLAY -> allReviews.filter { it.source == ReviewSource.GOOGLE_PLAY }
        ReviewTabFilter.VOICE_USER ->
          allReviews.filter {
            it.source == ReviewSource.USER_VOICE || it.source == ReviewSource.USER_TEXT
          }
      }
    }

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

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item(key = "detail_hero") {
      if (game.hasPictures) {
        Box(modifier = Modifier.fillMaxWidth().height(248.dp)) {
          GameCoverArt(game = game, modifier = Modifier.fillMaxSize())

          DetailTopBarOverlay(
            isWishlisted = userState.isWishlisted,
            onBack = onBack,
            onShare = { AndroidSystemLinks.shareGameDetails(context, game) },
            onToggleWishlist = onToggleWishlist,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
          )

          Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              PriorityPill(game = game)
              if (game.hasDirectApk) {
                DirectApkBadge()
              }
              OrientationPill(orientation = game.screenOrientation)
              RegionPill(regionCode = game.regionCode, isRegionLocked = game.isRegionLocked)
              OfflineTag(isOfflinePlayable = game.isOfflinePlayable, isCloudGame = game.isCloudGame)
            }
            Text(
              text = game.title,
              style = MaterialTheme.typography.headlineMedium,
              color = cs.onBackground,
            )
            Text(
              text = "${game.developer} • ${game.genre.label} • ${game.dimension.label} • ${game.originCountry}",
              style = MaterialTheme.typography.bodyMedium,
              color = cs.onSurfaceVariant,
            )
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
              .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          DetailTopBarOverlay(
            isWishlisted = userState.isWishlisted,
            onBack = onBack,
            onShare = { AndroidSystemLinks.shareGameDetails(context, game) },
            onToggleWishlist = onToggleWishlist,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            PriorityPill(game = game)
            if (game.hasDirectApk) {
              DirectApkBadge()
            }
            OrientationPill(orientation = game.screenOrientation)
            RegionPill(regionCode = game.regionCode, isRegionLocked = game.isRegionLocked)
            OfflineTag(isOfflinePlayable = game.isOfflinePlayable, isCloudGame = game.isCloudGame)
          }
          Text(
            text = game.title,
            style = MaterialTheme.typography.headlineMedium,
            color = cs.onSurface,
          )
          Text(
            text =
              if (game.hasDirectApk) {
                "${game.developer} • ${game.downloadFileName} • ${game.dimension.label} • ${game.originCountry}"
              } else {
                "${game.developer} • Verified Listing • ${game.dimension.label} • ${game.originCountry}"
              },
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
          )
        }
      }
    }

    if (game.creatorImageUrls.size > 1) {
      item(key = "creator_gallery") {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Creator Pictures (${game.primarySource.label})",
            style = MaterialTheme.typography.titleSmall,
            color = cs.onSurfaceVariant,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(game.creatorImageUrls) { imgUrl ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceVariant,
                border = BorderStroke(1.dp, cs.outline),
                modifier = Modifier.width(240.dp).height(136.dp),
              ) {
                AsyncImage(
                  model = imgUrl,
                  contentDescription = "${game.title} creator screenshot",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        }
      }
    }

    // Gameplay & Trailer Videos (In-App Player + Official Clips + YouTube Gameplay Fallback)
    item(key = "gameplay_videos") {
      GameplayVideoSection(
        game = game,
        isLoadingVideos = isLoadingGameplayVideo,
        onOpenExternalVideo = { videoUrl -> AndroidSystemLinks.openVideoUrl(context, videoUrl) },
        onSearchGameplayVideos = {
          AndroidSystemLinks.openVideoUrl(
            context,
            DiscoveryInference.buildGameplayVideoSearchUrl(game.title, game.developer),
          )
        },
        modifier = Modifier.padding(horizontal = 16.dp),
      )
    }

    // Price + Tags + Creator Payment + Region + Vault Action Bar
    item(key = "action_bar") {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = game.formattedPrice,
                style = MaterialTheme.typography.headlineSmall,
                color = if (game.priceCents == 0) cs.primary else cs.onSurface,
                fontWeight = FontWeight.Bold,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Star,
                  contentDescription = null,
                  tint = cs.secondary,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text =
                    String.format(
                      java.util.Locale.US,
                      "%.1f (%d reviews)",
                      game.rating,
                      game.reviewCount,
                    ),
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
              }
            }

            if (userState.isInVault) {
              OutlinedButton(
                onClick = onRemoveFromVault,
                border = BorderStroke(1.dp, cs.primary),
                modifier = Modifier.testTag("vault_action_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = cs.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("In My Stash", color = cs.primary)
              }
            } else {
              Button(
                onClick = onAddToVault,
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                modifier = Modifier.testTag("vault_action_button"),
              ) {
                Text(
                  text = if (game.priceCents == 0) "Get Local Free" else "Add to Stash",
                  color = cs.onPrimary,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            GenrePill(
              genre = game.genre,
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .clickable { onFilterByGenre(game.genre) }
                  .testTag("detail_genre_pill"),
            )
            game.effectiveStyles.forEach { style ->
              StylePill(
                style = style,
                modifier =
                  Modifier.clip(RoundedCornerShape(10.dp))
                    .clickable { onFilterByStyle(style) }
                    .testTag("detail_style_pill_${style.name.lowercase()}"),
              )
            }
            SpecBadgeChip(
              label = game.primarySource.label,
              accent = cs.primary,
              modifier =
                Modifier.clip(RoundedCornerShape(7.dp))
                  .clickable { onFilterBySource(game.primarySource) }
                  .testTag("detail_source_pill"),
            )
            SpecBadgeChip(label = game.dimension.label, accent = cs.tertiary)
            SpecBadgeChip(
              label = game.screenOrientation.label,
              icon = Icons.Rounded.ScreenRotation,
              accent = cs.tertiary,
            )
            SpecBadgeChip(
              label =
                if (showAllLanguages) "Hide Languages (${game.effectiveLanguages.size})"
                else {
                  game.effectiveLanguages.take(4).joinToString(", ") { it.code } +
                    if (game.effectiveLanguages.size > 4) " +${game.effectiveLanguages.size - 4}" else ""
                },
              icon = Icons.Rounded.Language,
              accent = cs.primary,
              modifier =
                Modifier.clip(RoundedCornerShape(7.dp))
                  .clickable { showAllLanguages = !showAllLanguages }
                  .testTag("detail_languages_toggle"),
            )
            SpecBadgeChip(label = game.contentRating.label, accent = cs.onSurfaceVariant)
            if (game.isPixelArt && com.example.model.GameStyle.PIXEL_ART !in game.effectiveStyles) {
              SpecBadgeChip(label = "Pixel Art", accent = cs.secondary)
            }
            SpecBadgeChip(
              label = if (game.hasGacha) "Gacha" else "No Gacha",
              accent = if (game.hasGacha) cs.secondary else cs.primary,
            )
            SpecBadgeChip(
              label = if (game.hasInAppPurchases) "Has IAP" else "No IAP",
              accent = cs.onSurfaceVariant,
            )
            SpecBadgeChip(
              label = if (game.hasAds) "Has Ads" else "Ad-Free",
              accent = if (game.hasAds) cs.secondary else cs.primary,
            )
          }

          if (showAllLanguages) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Supported Languages (${game.effectiveLanguages.size}) • Tap any language to filter Store",
                style = MaterialTheme.typography.labelSmall,
                color = cs.primary,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("detail_all_languages_flow"),
              ) {
                game.effectiveLanguages.forEach { lang ->
                  SpecBadgeChip(
                    label = "${lang.code} • ${lang.label}",
                    accent = cs.primary,
                    modifier =
                      Modifier.clip(RoundedCornerShape(7.dp))
                        .clickable { onFilterByLanguage(lang) }
                        .testTag("detail_language_pill_${lang.code.lowercase()}"),
                  )
                }
              }
            }
          }

          HorizontalDivider(color = cs.outline)

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Payments,
              contentDescription = null,
              tint = cs.primary,
              modifier = Modifier.size(18.dp),
            )
            Column {
              Text(
                text = "Creator's Choice Payment: ${game.paymentMethod.detailLabel}",
                style = MaterialTheme.typography.titleSmall,
                color = cs.primary,
              )
              Text(
                text =
                  "Source: ${game.primarySource.label}" +
                    (if (game.isOnGooglePlay && game.primarySource != com.example.model.SourcePlatform.GOOGLE_PLAY) {
                      " + Google Play"
                    } else if (!game.isOnGooglePlay) {
                      " • Not on Google Play"
                    } else {
                      ""
                    }) +
                    " • ${game.paymentSummary}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Public,
              contentDescription = null,
              tint = if (game.isRegionLocked) cs.secondary else cs.tertiary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "${game.originCountry} — ${game.regionNote}",
              style = MaterialTheme.typography.bodySmall,
              color = if (game.isRegionLocked) cs.secondary else cs.onSurface,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                AndroidSystemLinks.openStorefrontUrl(
                  context = context,
                  url = game.creatorUrl,
                  sourcePlatform = game.primarySource,
                )
              },
              border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)),
              modifier = Modifier.weight(1f).testTag("open_creator_link_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(game.primarySource.label, color = cs.primary)
            }

            if (game.playStoreUrl != null) {
              OutlinedButton(
                onClick = {
                  AndroidSystemLinks.openGooglePlayDirectUrl(context, game.playStoreUrl)
                },
                border = BorderStroke(1.dp, cs.tertiary.copy(alpha = 0.6f)),
                modifier = Modifier.weight(1f).testTag("open_play_store_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                  contentDescription = null,
                  tint = cs.tertiary,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Google Play", color = cs.tertiary)
              }
            }
          }

          if (isCustomGame) {
            OutlinedButton(
              onClick = onDeleteCustomGame,
              border = BorderStroke(1.dp, StatusFail.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth().testTag("detail_delete_custom_game_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = StatusFail,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Remove Custom Entry from SweetBytes", color = StatusFail)
            }
          }
        }
      }
    }

    // Download Folder & Estimated Storage Card
    item(key = "download_destination") {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = "Download Destination & Storage",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text =
                  "Estimated total: ${game.specs.formattedEstimatedStorage} (Base ${game.specs.formattedStorage} + saves)",
                style = MaterialTheme.typography.bodySmall,
                color = cs.secondary,
              )
            }
            PaymentMethodPill(paymentSummary = game.specs.formattedEstimatedStorage)
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = cs.surfaceVariant,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Rounded.FolderOpen,
                  contentDescription = null,
                  tint = cs.secondary,
                  modifier = Modifier.size(18.dp),
                )
                Column {
                  Text(
                    text = "Save Downloads To",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                  )
                  Text(
                    text = downloadDestination.displayLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                  )
                }
              }

              TextButton(
                onClick = onChooseDownloadFolder,
                modifier = Modifier.testTag("detail_choose_folder_button"),
              ) {
                Text("Change", color = cs.primary)
              }
            }
          }

          val isDownloadingThis =
            downloadProgress is DownloadProgressState.Downloading &&
              downloadProgress.gameId == game.id

          Button(
            onClick = onDownloadToFolder,
            enabled = !isDownloadingThis,
            colors = ButtonDefaults.buttonColors(containerColor = cs.secondary),
            modifier = Modifier.fillMaxWidth().testTag("detail_download_to_folder_button"),
          ) {
            if (isDownloadingThis) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = cs.onSecondary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Saving…", color = cs.onSecondary, fontWeight = FontWeight.Bold)
            } else {
              Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = cs.onSecondary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (game.downloadAssetUrl != null) "Download Release to Chosen Folder"
                  else "Save Local Package Spec to Folder",
                color = cs.onSecondary,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          when (downloadProgress) {
            is DownloadProgressState.Completed ->
              if (downloadProgress.gameId == game.id) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "Saved to ${downloadProgress.savedLocation}",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                  )
                  TextButton(
                    onClick = {
                      DownloadFolderManager.openSavedFileOrFolder(
                        context = context,
                        savedUriString = downloadProgress.savedUriString,
                        destination = downloadDestination,
                      )
                    },
                    modifier = Modifier.testTag("detail_open_saved_button"),
                  ) {
                    Text("Open Saved", color = cs.secondary)
                  }
                }
              }
            is DownloadProgressState.Failed ->
              if (downloadProgress.gameId == game.id) {
                Text(
                  text = downloadProgress.error,
                  style = MaterialTheme.typography.labelMedium,
                  color = StatusFail,
                )
              }
            else -> Unit
          }
        }
      }
    }

    // Description
    item(key = "description") {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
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
              imageVector = Icons.Rounded.Verified,
              contentDescription = null,
              tint = cs.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = game.networkNote,
              style = MaterialTheme.typography.labelLarge,
              color = cs.primary,
            )
          }
          Text(
            text = game.description,
            style = MaterialTheme.typography.bodyLarge,
            color = cs.onSurface,
          )
        }
      }
    }

    // Live Device Compatibility Check
    if (compatibility != null) {
      item(key = "compatibility_check") {
        val statusColor =
          when (compatibility.overallStatus) {
            CheckStatus.PASS -> StatusPass
            CheckStatus.WARN -> StatusWarn
            CheckStatus.FAIL -> StatusFail
          }
        val statusIcon =
          when (compatibility.overallStatus) {
            CheckStatus.PASS -> Icons.Rounded.CheckCircle
            CheckStatus.WARN -> Icons.Rounded.WarningAmber
            CheckStatus.FAIL -> Icons.Rounded.ErrorOutline
          }

        Surface(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          shape = RoundedCornerShape(18.dp),
          color = cs.surface,
          border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = statusIcon,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = "Your Device Compatibility",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = compatibility.summary,
                  style = MaterialTheme.typography.bodySmall,
                  color = statusColor,
                )
              }
            }

            HorizontalDivider(color = cs.outline)

            compatibility.lines.forEach { line ->
              val lineColor =
                when (line.status) {
                  CheckStatus.PASS -> StatusPass
                  CheckStatus.WARN -> StatusWarn
                  CheckStatus.FAIL -> StatusFail
                }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                  Text(
                    text = line.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                  )
                  Text(
                    text = "Need: ${line.required}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                  )
                }
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = cs.surfaceVariant,
                  border = BorderStroke(1.dp, lineColor.copy(alpha = 0.5f)),
                ) {
                  Text(
                    text = line.deviceValue,
                    style = MaterialTheme.typography.labelSmall,
                    color = lineColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    // Hardware Specs
    item(key = "hardware_specs") {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Hardware & System Specs Needed",
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurface,
          )

          SpecDetailRow(
            icon = Icons.Rounded.Memory,
            accent = cs.primary,
            label = "Memory (RAM)",
            value = "${game.specs.minRamGb} GB minimum • ${game.specs.recRamGb} GB recommended",
          )
          SpecDetailRow(
            icon = Icons.Rounded.SdStorage,
            accent = cs.secondary,
            label = "Estimated Storage Required",
            value =
              "${game.specs.formattedEstimatedStorage} (Base ${game.specs.formattedStorage} • ${game.specs.architecture})",
          )
          SpecDetailRow(
            icon = Icons.Rounded.DeveloperBoard,
            accent = cs.tertiary,
            label = "Minimum Processor (SoC)",
            value = game.specs.minSocTier,
          )
          SpecDetailRow(
            icon = Icons.Rounded.Speed,
            accent = cs.primary,
            label = "Graphics & Framerate",
            value = "${game.specs.graphicsApi} • ${game.specs.targetFps}",
          )
          SpecDetailRow(
            icon = Icons.Rounded.Smartphone,
            accent = cs.tertiary,
            label = "Minimum Android OS",
            value = "${game.specs.minAndroidLabel} (API ${game.specs.minAndroidSdk}+)",
          )
        }
      }
    }

    // Controller Specs
    item(key = "controller_specs") {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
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
            Icon(
              imageVector = Icons.Rounded.SportsEsports,
              contentDescription = null,
              tint = cs.primary,
            )
            Column {
              Text(
                text = "Controller Support",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = game.controllerSupport.label,
                style = MaterialTheme.typography.bodySmall,
                color = cs.primary,
              )
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            game.specs.controllerFeatures.forEach { feature ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = cs.primaryContainer,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f)),
              ) {
                Text(
                  text = feature,
                  style = MaterialTheme.typography.labelMedium,
                  color = cs.primary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            game.specs.testedControllers.forEach { pad ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = cs.surfaceVariant,
                border = BorderStroke(1.dp, cs.outline),
              ) {
                Text(
                  text = pad,
                  style = MaterialTheme.typography.labelMedium,
                  color = cs.onSurface,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }
    }

    // Reviews Section
    item(key = "reviews_section") {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Reviews (${game.primarySource.label}, Google Play & Recorded)",
            style = MaterialTheme.typography.titleMedium,
          )

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ReviewTabFilter.entries.forEach { tab ->
              val selected = selectedReviewTab == tab
              FilterChip(
                selected = selected,
                onClick = { selectedReviewTab = tab },
                modifier = Modifier.testTag("review_filter_${tab.name.lowercase()}"),
                label = { Text(tab.label, style = MaterialTheme.typography.bodySmall) },
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceVariant,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Leave or Record a Review",
                style = MaterialTheme.typography.titleSmall,
              )

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "Rating:",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
                for (star in 1..5) {
                  Icon(
                    imageVector =
                      if (star <= reviewRating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "Rate $star stars",
                    tint = cs.secondary,
                    modifier =
                      Modifier.size(28.dp)
                        .clickable { reviewRating = star }
                        .testTag("review_star_$star"),
                  )
                }
              }

              OutlinedTextField(
                value = reviewComment,
                onValueChange = { reviewComment = it },
                modifier = Modifier.fillMaxWidth().testTag("review_comment_input"),
                placeholder = {
                  Text("Write your review or add an optional caption for a voice review…")
                },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cs.surfaceContainerLowest,
                    unfocusedContainerColor = cs.surfaceContainerLowest,
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline,
                  ),
              )

              if (micDeniedNotice) {
                Text(
                  text =
                    "Microphone permission denied — enable microphone access in settings to record voice reviews, or post a text review below.",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.secondary,
                )
              }

              if (voiceRecorderState.errorMessage != null) {
                Text(
                  text = voiceRecorderState.errorMessage,
                  style = MaterialTheme.typography.bodySmall,
                  color = StatusFail,
                )
              }

              if (isRecordingThisGame) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = cs.secondaryContainer,
                  border = BorderStroke(1.dp, cs.secondary),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = cs.secondary,
                      )
                      Text(
                        text = "Recording voice review… ${recordingSeconds}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.secondary,
                      )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      TextButton(onClick = onCancelVoiceRecording) {
                        Text("Cancel", color = cs.onSurfaceVariant)
                      }
                      Button(
                        onClick = {
                          onStopAndSaveVoiceReview(reviewAuthor, reviewRating, reviewComment)
                          reviewComment = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = cs.secondary),
                        modifier = Modifier.testTag("stop_save_voice_review_button"),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Stop,
                          contentDescription = null,
                          tint = cs.onSecondary,
                          modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", color = cs.onSecondary)
                      }
                    }
                  }
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = {
                      val granted =
                        ContextCompat.checkSelfPermission(
                          context,
                          Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                      if (granted) {
                        micDeniedNotice = false
                        onStartVoiceRecording()
                      } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                      }
                    },
                    border = BorderStroke(1.dp, cs.secondary),
                    modifier = Modifier.weight(1f).testTag("record_voice_review_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Mic,
                      contentDescription = null,
                      tint = cs.secondary,
                      modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Record Voice", color = cs.secondary)
                  }

                  Button(
                    onClick = {
                      onSubmitTextReview(reviewAuthor, reviewRating, reviewComment)
                      reviewComment = ""
                    },
                    enabled = reviewComment.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                    modifier = Modifier.weight(1f).testTag("post_text_review_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Send,
                      contentDescription = null,
                      tint = cs.onPrimary,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Post Text", color = cs.onPrimary, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }

          if (visibleReviews.isEmpty()) {
            Text(
              text = "No reviews in this tab yet. Be the first to post or record one!",
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
            )
          } else {
            visibleReviews.forEach { review ->
              ReviewItemCard(
                review = review,
                isPlaying = voiceRecorderState.activePlaybackReviewId == review.id,
                onTogglePlayback = {
                  review.audioFilePath?.let { path -> onToggleReviewPlayback(review.id, path) }
                },
                onDelete = {
                  onDeleteUserReview(review.id, review.audioFilePath)
                },
              )
            }
          }
        }
      }
    }

    // Local Controller Mapping Note
    item(key = "controller_note") {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Local Controller Profile Note",
            style = MaterialTheme.typography.titleMedium,
          )
          OutlinedTextField(
            value = noteText,
            onValueChange = {
              noteText = it
              noteSavedFeedback = false
            },
            modifier = Modifier.fillMaxWidth().testTag("controller_note_input"),
            placeholder = {
              Text("e.g., 8BitDo Pro 2 in X-Input mode • LB/RB swapped")
            },
            minLines = 2,
            maxLines = 3,
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = cs.surfaceVariant,
                unfocusedContainerColor = cs.surfaceVariant,
                focusedBorderColor = cs.primary,
                unfocusedBorderColor = cs.outline,
              ),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (noteSavedFeedback) "Saved locally to SweetBytes" else "",
              style = MaterialTheme.typography.labelMedium,
              color = cs.primary,
            )
            Button(
              onClick = {
                onSaveControllerNote(noteText)
                noteSavedFeedback = true
              },
              colors = ButtonDefaults.buttonColors(containerColor = cs.surfaceVariant),
              border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)),
              modifier = Modifier.testTag("save_note_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Save,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save Note", color = cs.primary)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DetailTopBarOverlay(
  isWishlisted: Boolean,
  onBack: () -> Unit,
  onShare: () -> Unit,
  onToggleWishlist: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = CircleShape,
      color = cs.surface.copy(alpha = 0.85f),
      border = BorderStroke(1.dp, cs.outline),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("detail_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back to store",
          tint = cs.onSurface,
        )
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Surface(
        shape = CircleShape,
        color = cs.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, cs.outline),
      ) {
        IconButton(
          onClick = onShare,
          modifier = Modifier.testTag("detail_share_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = "Share game and specs",
            tint = cs.onSurface,
          )
        }
      }

      Surface(
        shape = CircleShape,
        color = cs.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, cs.outline),
      ) {
        IconButton(
          onClick = onToggleWishlist,
          modifier = Modifier.testTag("detail_wishlist_button"),
        ) {
          Icon(
            imageVector =
              if (isWishlisted) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            contentDescription = if (isWishlisted) "Remove bookmark" else "Bookmark game",
            tint = if (isWishlisted) cs.secondary else cs.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun ReviewItemCard(
  review: GameReview,
  isPlaying: Boolean,
  onTogglePlayback: () -> Unit,
  onDelete: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val sourceColor =
    when (review.source) {
      ReviewSource.CREATOR_HUB -> cs.primary
      ReviewSource.GOOGLE_PLAY -> cs.tertiary
      ReviewSource.USER_VOICE -> cs.secondary
      ReviewSource.USER_TEXT -> cs.primary
    }
  val isUserOwned =
    review.source == ReviewSource.USER_VOICE || review.source == ReviewSource.USER_TEXT

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = cs.surfaceContainerLowest,
    border = BorderStroke(1.dp, cs.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = review.author,
            style = MaterialTheme.typography.titleSmall,
            color = cs.onSurface,
          )
          Text(
            text = review.sourceDetail,
            style = MaterialTheme.typography.labelSmall,
            color = sourceColor,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = cs.secondary,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "${review.rating}/5",
            style = MaterialTheme.typography.labelMedium,
            color = cs.onSurface,
          )
          if (isUserOwned) {
            IconButton(
              onClick = onDelete,
              modifier = Modifier.size(32.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete review",
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      Text(
        text = review.comment,
        style = MaterialTheme.typography.bodyMedium,
        color = cs.onSurfaceVariant,
      )

      if (review.audioFilePath != null) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = cs.secondaryContainer.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.55f)),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onTogglePlayback)
              .testTag("play_voice_review_${review.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause voice review" else "Play voice review",
                tint = cs.secondary,
              )
              Text(
                text = if (isPlaying) "Playing voice review…" else "Play Voice Review",
                style = MaterialTheme.typography.labelLarge,
                color = cs.secondary,
              )
            }
            Text(
              text = "${review.audioDurationSec}s",
              style = MaterialTheme.typography.labelMedium,
              color = cs.secondary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SpecDetailRow(
  icon: ImageVector,
  accent: Color,
  label: String,
  value: String,
) {
  val cs = MaterialTheme.colorScheme
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier.size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(cs.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(19.dp),
      )
    }
    Column {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = cs.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        color = cs.onSurface,
      )
    }
  }
}

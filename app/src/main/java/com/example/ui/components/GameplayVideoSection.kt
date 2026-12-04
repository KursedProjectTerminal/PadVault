package com.example.ui.components

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.model.LocalGame
import com.example.network.DiscoveryInference

/**
 * In-app Gameplay & Trailer Video section for GameDetailScreen.
 * Supports:
 * - Direct .mp4 / .webm / .m3u8 streams via Android VideoView + MediaController
 * - Official YouTube / Vimeo trailers via sandboxed privacy-enhanced embed WebView
 * - One-tap external YouTube / player launch and Android gameplay search fallback
 */
@Composable
fun GameplayVideoSection(
  game: LocalGame,
  isLoadingVideos: Boolean,
  onOpenExternalVideo: (String) -> Unit,
  onSearchGameplayVideos: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val videos = game.gameplayVideoUrls
  var selectedIndex by remember(game.id, videos.size) { mutableIntStateOf(0) }
  var isPlayingInline by remember(game.id, selectedIndex) { mutableStateOf(false) }
  var playbackError by remember(game.id, selectedIndex) { mutableStateOf<String?>(null) }

  val safeIndex = selectedIndex.coerceIn(0, (videos.size - 1).coerceAtLeast(0))
  val activeVideoUrl = videos.getOrNull(safeIndex)

  Surface(
    modifier = modifier.fillMaxWidth().testTag("gameplay_video_section"),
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.OndemandVideo,
            contentDescription = null,
            tint = cs.primary,
          )
          Column {
            Text(
              text = "Gameplay & Trailer Videos",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                when {
                  videos.isNotEmpty() ->
                    "${videos.size} official ${if (videos.size == 1) "video" else "videos"} found • Tap to watch in-app"
                  isLoadingVideos -> "Checking official creator / store page for gameplay clips…"
                  else -> "Watch real Android gameplay footage & trailers"
                },
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
            )
          }
        }
        if (isLoadingVideos) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = cs.primary,
          )
        }
      }

      if (activeVideoUrl != null) {
        if (videos.size > 1) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            videos.forEachIndexed { idx, url ->
              val label =
                when {
                  DiscoveryInference.extractYouTubeVideoId(url) != null ->
                    if (idx == 0) "Trailer ${idx + 1} (YouTube)" else "Clip ${idx + 1} (YouTube)"
                  DiscoveryInference.extractVimeoVideoId(url) != null -> "Clip ${idx + 1} (Vimeo)"
                  else -> "Gameplay ${idx + 1} (Direct)"
                }
              FilterChip(
                selected = idx == safeIndex,
                onClick = {
                  selectedIndex = idx
                  isPlayingInline = false
                  playbackError = null
                },
                modifier = Modifier.testTag("gameplay_video_clip_$idx"),
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        val ytId = DiscoveryInference.extractYouTubeVideoId(activeVideoUrl)
        val vimeoId = DiscoveryInference.extractVimeoVideoId(activeVideoUrl)
        val isDirect = DiscoveryInference.isDirectPlayableVideoUrl(activeVideoUrl)
        val thumbUrl =
          ytId?.let { DiscoveryInference.youTubeThumbnailUrl(it) }
            ?: game.gameplayVideoThumbnailUrl
            ?: game.remoteImageUrl

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .aspectRatio(16f / 9f)
              .clip(RoundedCornerShape(14.dp))
              .background(cs.surfaceVariant),
        ) {
          if (isPlayingInline && playbackError == null) {
            when {
              isDirect ->
                DirectNativeVideoPlayer(
                  videoUrl = activeVideoUrl,
                  onPlaybackError = { playbackError = it },
                  modifier = Modifier.fillMaxSize(),
                )
              ytId != null ->
                EmbeddedVideoWebPlayer(
                  embedUrl = DiscoveryInference.youTubeEmbedUrl(ytId),
                  allowedHost = "youtube-nocookie.com",
                  modifier = Modifier.fillMaxSize(),
                )
              vimeoId != null ->
                EmbeddedVideoWebPlayer(
                  embedUrl = DiscoveryInference.vimeoEmbedUrl(vimeoId),
                  allowedHost = "player.vimeo.com",
                  modifier = Modifier.fillMaxSize(),
                )
              else -> {
                LaunchedEffectFallback(onFallback = { onOpenExternalVideo(activeVideoUrl) })
              }
            }
          } else {
            // Thumbnail Preview Card with Play Overlay
            if (!thumbUrl.isNullOrBlank()) {
              AsyncImage(
                model = thumbUrl,
                contentDescription = "${game.title} gameplay video thumbnail",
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
                          Color.Black.copy(alpha = 0.20f),
                          Color.Black.copy(alpha = 0.45f),
                          Color.Black.copy(alpha = 0.72f),
                        )
                    )
                  )
                  .clickable {
                    playbackError = null
                    isPlayingInline = true
                  }
                  .testTag("play_gameplay_video_button"),
            ) {
              Surface(
                shape = CircleShape,
                color = cs.primary.copy(alpha = 0.94f),
                shadowElevation = 4.dp,
                modifier = Modifier.size(60.dp).align(Alignment.Center),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play gameplay video",
                    tint = cs.onPrimary,
                    modifier = Modifier.size(34.dp),
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text =
                      when {
                        ytId != null -> "Play Official YouTube Trailer"
                        vimeoId != null -> "Play Official Vimeo Clip"
                        else -> "Play Direct Gameplay Video"
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }

        if (playbackError != null) {
          Text(
            text = "Inline playback unavailable ($playbackError). Tap Open Video to watch in your video app.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.error,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (isPlayingInline) {
            OutlinedButton(
              onClick = { isPlayingInline = false },
              modifier = Modifier.testTag("close_inline_video_button"),
            ) {
              Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Stop")
            }
          }
          Button(
            onClick = { onOpenExternalVideo(activeVideoUrl) },
            colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
            modifier = Modifier.weight(1f).testTag("open_external_video_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = null,
              tint = cs.onPrimary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (ytId != null) "Open in YouTube" else "Open Video",
              color = cs.onPrimary,
              fontWeight = FontWeight.SemiBold,
            )
          }
          OutlinedButton(
            onClick = onSearchGameplayVideos,
            modifier = Modifier.testTag("more_gameplay_videos_button"),
          ) {
            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("More Clips")
          }
        }
      } else {
        // No embedded trailer found on the listing yet — offer one-tap real Android gameplay video search
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cs.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, cs.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text =
                if (isLoadingVideos) {
                  "Scanning ${game.primarySource.label} for official trailer embeds…"
                } else {
                  "No trailer was embedded directly on this listing. Watch real Android gameplay footage for ${game.title} on YouTube."
                },
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
            )
            Button(
              onClick = onSearchGameplayVideos,
              colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
              modifier = Modifier.fillMaxWidth().testTag("search_gameplay_videos_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.PlayCircle,
                contentDescription = null,
                tint = cs.onPrimary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Watch Android Gameplay Videos",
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

@Composable
private fun DirectNativeVideoPlayer(
  videoUrl: String,
  onPlaybackError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isBuffering by remember(videoUrl) { mutableStateOf(true) }
  var videoViewRef by remember(videoUrl) { mutableStateOf<VideoView?>(null) }

  DisposableEffect(videoUrl) {
    onDispose {
      runCatching { videoViewRef?.stopPlayback() }
      videoViewRef = null
    }
  }

  Box(modifier = modifier.background(Color.Black)) {
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { ctx ->
        VideoView(ctx).apply {
          val controller = MediaController(ctx)
          controller.setAnchorView(this)
          setMediaController(controller)
          setVideoURI(Uri.parse(videoUrl))
          setOnPreparedListener { mp ->
            isBuffering = false
            mp.isLooping = false
            start()
          }
          setOnErrorListener { _, what, extra ->
            isBuffering = false
            onPlaybackError("code $what/$extra")
            true
          }
          videoViewRef = this
        }
      },
    )

    if (isBuffering) {
      CircularProgressIndicator(
        color = Color.White,
        modifier = Modifier.size(32.dp).align(Alignment.Center),
      )
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedVideoWebPlayer(
  embedUrl: String,
  allowedHost: String,
  modifier: Modifier = Modifier,
) {
  var webViewRef by remember(embedUrl) { mutableStateOf<WebView?>(null) }

  DisposableEffect(embedUrl) {
    onDispose {
      runCatching {
        webViewRef?.onPause()
        webViewRef?.loadUrl("about:blank")
        webViewRef?.destroy()
      }
      webViewRef = null
    }
  }

  AndroidView(
    modifier = modifier.background(Color.Black),
    factory = { ctx ->
      WebView(ctx).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        webChromeClient = WebChromeClient()
        webViewClient =
          object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean {
              val host = request?.url?.host?.lowercase().orEmpty()
              val allowed =
                host.endsWith(allowedHost) ||
                  host.endsWith("youtube.com") ||
                  host.endsWith("googlevideo.com") ||
                  host.endsWith("vimeo.com")
              return !allowed
            }
          }
        loadUrl(embedUrl)
        webViewRef = this
      }
    },
  )
}

@Composable
private fun LaunchedEffectFallback(onFallback: () -> Unit) {
  androidx.compose.runtime.LaunchedEffect(Unit) { onFallback() }
}

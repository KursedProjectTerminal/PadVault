package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.model.LocalGame
import com.example.model.SourcePlatform

/**
 * Zero-permission Android system & storefront deep-link utilities.
 * Uses explicit package intents with clean browser fallbacks (no QUERY_ALL_PACKAGES needed).
 */
object AndroidSystemLinks {

  fun openStorefrontUrl(
    context: Context,
    url: String,
    sourcePlatform: SourcePlatform? = null,
  ) {
    val uri = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return
    val preferredPackages =
      when (sourcePlatform) {
        SourcePlatform.GOOGLE_PLAY -> listOf("com.android.vending")
        SourcePlatform.EPIC_GAMES -> listOf("com.epicgames.portal")
        SourcePlatform.TAPTAP -> listOf("com.taptap.global", "com.taptap")
        SourcePlatform.QOOAPP -> listOf("com.qooapp.qoohelper")
        SourcePlatform.FDROID -> listOf("org.fdroid.fdroid")
        else ->
          when {
            url.contains("play.google.com", ignoreCase = true) -> listOf("com.android.vending")
            url.contains("epicgames.com", ignoreCase = true) -> listOf("com.epicgames.portal")
            url.contains("taptap.io", ignoreCase = true) || url.contains("taptap.cn", ignoreCase = true) ->
              listOf("com.taptap.global", "com.taptap")
            else -> emptyList()
          }
      }

    for (pkg in preferredPackages) {
      val opened =
        runCatching {
          context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).apply {
              setPackage(pkg)
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          )
          true
        }.getOrDefault(false)
      if (opened) return
    }

    runCatching {
      context.startActivity(
        Intent(Intent.ACTION_VIEW, uri).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      )
    }
  }

  fun openGooglePlayDirectUrl(context: Context, url: String) {
    openStorefrontUrl(context, url, SourcePlatform.GOOGLE_PLAY)
  }

  fun openVideoUrl(context: Context, url: String) {
    val cleanUrl = url.trim()
    val uri = runCatching { Uri.parse(cleanUrl) }.getOrNull() ?: return
    val isYouTube =
      cleanUrl.contains("youtube.com", ignoreCase = true) ||
        cleanUrl.contains("youtu.be", ignoreCase = true)
    if (isYouTube) {
      val openedYt =
        runCatching {
          context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).apply {
              setPackage("com.google.android.youtube")
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          )
          true
        }.getOrDefault(false)
      if (openedYt) return
    }
    runCatching {
      context.startActivity(
        Intent(Intent.ACTION_VIEW, uri).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      )
    }
  }

  fun openBluetoothSettings(context: Context) {
    val openedBt =
      runCatching {
        context.startActivity(
          Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        )
        true
      }.getOrDefault(false)

    if (!openedBt) {
      runCatching {
        context.startActivity(
          Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        )
      }
    }
  }

  fun buildShareText(game: LocalGame): String =
    buildString {
      append("${game.title} by ${game.developer}\n")
      append("${game.genre.label} • ${game.controllerSupport.label} • ${game.formattedPrice}\n")
      append(
        "Specs: ${game.specs.minRamGb} GB RAM min • ${game.specs.formattedEstimatedStorage} • ${game.specs.minAndroidLabel}\n"
      )
      append(
        if (game.isOfflinePlayable) "Offline Playable Android Release\n"
        else if (game.isCloudGame) "Cloud Streaming Android Release\n"
        else "Online Android Release\n"
      )
      append("Source (${game.primarySource.label}): ${game.creatorUrl}")
      if (!game.playStoreUrl.isNullOrBlank() && game.playStoreUrl != game.creatorUrl) {
        append("\nGoogle Play: ${game.playStoreUrl}")
      }
    }

  fun shareGameDetails(context: Context, game: LocalGame) {
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${game.title} on SweetBytes")
        putExtra(Intent.EXTRA_TEXT, buildShareText(game))
      }
    runCatching {
      context.startActivity(
        Intent.createChooser(shareIntent, "Share ${game.title}").apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      )
    }
  }
}

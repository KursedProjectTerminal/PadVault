package com.example.download

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LocalGame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

private val Context.downloadDataStore by preferencesDataStore(name = "padvault_downloads")

data class DownloadDestination(
  val treeUriString: String? = null,
  val displayLabel: String = "App Downloads (Default)",
)

data class SavedDownloadResult(
  val savedLocation: String,
  val savedUriString: String? = null,
)

sealed interface DownloadProgressState {
  data object Idle : DownloadProgressState
  data class Downloading(val gameId: String, val message: String) : DownloadProgressState
  data class Completed(
    val gameId: String,
    val savedLocation: String,
    val savedUriString: String? = null,
  ) : DownloadProgressState
  data class Failed(val gameId: String, val error: String) : DownloadProgressState
}

object DownloadFolderManager {
  private val KEY_TREE_URI = stringPreferencesKey("download_tree_uri")
  private val KEY_DISPLAY_LABEL = stringPreferencesKey("download_display_label")

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .build()

  fun observeDestination(context: Context): Flow<DownloadDestination> =
    context.downloadDataStore.data.map { prefs ->
      DownloadDestination(
        treeUriString = prefs[KEY_TREE_URI],
        displayLabel = prefs[KEY_DISPLAY_LABEL] ?: "App Downloads (Default)",
      )
    }

  suspend fun saveSelectedFolder(context: Context, treeUri: Uri) {
    try {
      val flags =
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
      context.contentResolver.takePersistableUriPermission(treeUri, flags)
    } catch (_: SecurityException) {
      // Some providers return temporary grants; still store label/URI cleanly
    }

    val friendly = extractFriendlyFolderName(treeUri)
    context.downloadDataStore.edit { prefs ->
      prefs[KEY_TREE_URI] = treeUri.toString()
      prefs[KEY_DISPLAY_LABEL] = friendly
    }
  }

  suspend fun resetToDefaultFolder(context: Context) {
    context.downloadDataStore.edit { prefs ->
      prefs.remove(KEY_TREE_URI)
      prefs.remove(KEY_DISPLAY_LABEL)
    }
  }

  suspend fun downloadToDestination(
    context: Context,
    game: LocalGame,
    destination: DownloadDestination,
  ): Result<SavedDownloadResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val assetUrl = game.downloadAssetUrl
        val fileName =
          if (assetUrl != null) game.downloadFileName else "${game.id}_package_manifest.json"
        val mimeType =
          when {
            fileName.endsWith(".apk", ignoreCase = true) ->
              "application/vnd.android.package-archive"
            fileName.endsWith(".zip", ignoreCase = true) -> "application/zip"
            else -> "application/json"
          }

        val bytesProvider: (java.io.OutputStream) -> Unit = { outputStream ->
          if (assetUrl != null) {
            val request =
              Request.Builder().url(assetUrl).header("User-Agent", "SweetBytes-Android").build()
            client.newCall(request).execute().use { response ->
              if (!response.isSuccessful) {
                throw IllegalStateException("Server returned HTTP ${response.code}")
              }
              val bodyStream =
                response.body?.byteStream()
                  ?: throw IllegalStateException("Empty release asset response")
              bodyStream.copyTo(outputStream)
            }
          } else {
            val manifestJson =
              """
              {
                "title": "${game.title.replace("\"", "'")}",
                "developer": "${game.developer.replace("\"", "'")}",
                "source": "${game.primarySource.label}",
                "paymentMethod": "${game.paymentSummary.replace("\"", "'")}",
                "creatorUrl": "${game.creatorUrl}",
                "estimatedStorageMb": ${game.specs.estimatedTotalStorageMb},
                "minRamGb": ${game.specs.minRamGb},
                "controllerSupport": "${game.controllerSupport.label}",
                "region": "${game.originCountry} (${game.regionCode})"
              }
              """.trimIndent()
            outputStream.write(manifestJson.toByteArray(Charsets.UTF_8))
          }
        }

        val treeUriString = destination.treeUriString
        if (treeUriString != null) {
          val treeUri = Uri.parse(treeUriString)
          val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
          val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
          val createdUri =
            DocumentsContract.createDocument(
              context.contentResolver,
              parentDocUri,
              mimeType,
              fileName,
            ) ?: throw IllegalStateException("Could not create file in selected folder")

          context.contentResolver.openOutputStream(createdUri)?.use { out ->
            bytesProvider(out)
          } ?: throw IllegalStateException("Cannot write to selected folder")

          SavedDownloadResult(
            savedLocation = "${destination.displayLabel}/$fileName",
            savedUriString = createdUri.toString(),
          )
        } else {
          val baseDir =
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
          val targetDir = File(baseDir, "SweetBytes").apply { mkdirs() }
          val outFile = File(targetDir, fileName)
          outFile.outputStream().use { out -> bytesProvider(out) }
          SavedDownloadResult(
            savedLocation = "App Downloads/SweetBytes/$fileName",
            savedUriString = null,
          )
        }
      }
    }

  fun openDownloadFolder(context: Context, destination: DownloadDestination) {
    val treeUriString = destination.treeUriString
    if (treeUriString != null) {
      val treeUri = Uri.parse(treeUriString)
      val docUri =
        runCatching {
          DocumentsContract.buildDocumentUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri),
          )
        }.getOrDefault(treeUri)
      val opened =
        runCatching {
          context.startActivity(
            Intent(Intent.ACTION_VIEW, docUri).apply {
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          )
          true
        }.getOrDefault(false)
      if (opened) return
    }

    runCatching {
      context.startActivity(
        Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      )
    }
  }

  fun openSavedFileOrFolder(
    context: Context,
    savedUriString: String?,
    destination: DownloadDestination,
  ) {
    if (!savedUriString.isNullOrBlank()) {
      val opened =
        runCatching {
          context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(savedUriString)).apply {
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          )
          true
        }.getOrDefault(false)
      if (opened) return
    }
    openDownloadFolder(context, destination)
  }

  private fun extractFriendlyFolderName(uri: Uri): String {
    val rawDocId =
      try {
        DocumentsContract.getTreeDocumentId(uri)
      } catch (_: Exception) {
        uri.lastPathSegment ?: "Custom Folder"
      }
    val cleaned = rawDocId.substringAfter(':', rawDocId)
    return cleaned.ifBlank { "Selected Folder" }
  }
}

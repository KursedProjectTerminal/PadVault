package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class VoiceRecorderState(
  val isRecording: Boolean = false,
  val recordingGameId: String? = null,
  val activePlaybackReviewId: String? = null,
  val errorMessage: String? = null,
)

class VoiceReviewManager(private val context: Context) {

  private var recorder: MediaRecorder? = null
  private var currentOutputFile: File? = null
  private var recordingStartMillis: Long = 0L

  private var player: MediaPlayer? = null

  private val _state = MutableStateFlow(VoiceRecorderState())
  val state: StateFlow<VoiceRecorderState> = _state.asStateFlow()

  fun startRecording(gameId: String): Boolean {
    stopPlayback()
    stopRecordingInternal(deleteFile = true)

    return try {
      val dir = File(context.filesDir, "voice_reviews").apply { mkdirs() }
      val file = File(dir, "review_${gameId}_${System.currentTimeMillis()}.m4a")
      val newRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          MediaRecorder(context)
        } else {
          @Suppress("DEPRECATION")
          MediaRecorder()
        }

      newRecorder.apply {
        setAudioSource(MediaRecorder.AudioSource.MIC)
        setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        setAudioEncodingBitRate(96000)
        setAudioSamplingRate(44100)
        setOutputFile(file.absolutePath)
        prepare()
        start()
      }

      recorder = newRecorder
      currentOutputFile = file
      recordingStartMillis = System.currentTimeMillis()
      _state.value =
        _state.value.copy(
          isRecording = true,
          recordingGameId = gameId,
          errorMessage = null,
        )
      true
    } catch (e: Exception) {
      _state.value =
        _state.value.copy(
          isRecording = false,
          recordingGameId = null,
          errorMessage = "Microphone unavailable: ${e.localizedMessage ?: "error"}",
        )
      false
    }
  }

  fun stopRecordingAndGetResult(): Pair<File, Int>? {
    val file = currentOutputFile
    val durationSec =
      ((System.currentTimeMillis() - recordingStartMillis) / 1000L).toInt().coerceAtLeast(1)

    return try {
      recorder?.apply {
        stop()
        release()
      }
      recorder = null
      currentOutputFile = null
      _state.value = _state.value.copy(isRecording = false, recordingGameId = null)
      if (file != null && file.exists() && file.length() > 0L) {
        file to durationSec
      } else {
        null
      }
    } catch (e: Exception) {
      stopRecordingInternal(deleteFile = true)
      _state.value =
        _state.value.copy(
          isRecording = false,
          recordingGameId = null,
          errorMessage = "Recording too short or failed to save",
        )
      null
    }
  }

  fun cancelRecording() {
    stopRecordingInternal(deleteFile = true)
    _state.value = _state.value.copy(isRecording = false, recordingGameId = null)
  }

  fun togglePlayback(reviewId: String, filePath: String) {
    if (_state.value.activePlaybackReviewId == reviewId) {
      stopPlayback()
      return
    }
    stopPlayback()
    val file = File(filePath)
    if (!file.exists()) {
      _state.value = _state.value.copy(errorMessage = "Audio file missing on device")
      return
    }

    try {
      val mediaPlayer =
        MediaPlayer().apply {
          setDataSource(file.absolutePath)
          prepare()
          setOnCompletionListener {
            _state.value = _state.value.copy(activePlaybackReviewId = null)
            release()
            if (player === this) player = null
          }
          start()
        }
      player = mediaPlayer
      _state.value =
        _state.value.copy(activePlaybackReviewId = reviewId, errorMessage = null)
    } catch (e: Exception) {
      _state.value =
        _state.value.copy(
          activePlaybackReviewId = null,
          errorMessage = "Could not play audio review",
        )
    }
  }

  fun stopPlayback() {
    try {
      player?.apply {
        if (isPlaying) stop()
        release()
      }
    } catch (_: Exception) {}
    player = null
    if (_state.value.activePlaybackReviewId != null) {
      _state.value = _state.value.copy(activePlaybackReviewId = null)
    }
  }

  private fun stopRecordingInternal(deleteFile: Boolean) {
    try {
      recorder?.release()
    } catch (_: Exception) {}
    recorder = null
    if (deleteFile) {
      currentOutputFile?.delete()
    }
    currentOutputFile = null
  }

  fun release() {
    stopRecordingInternal(deleteFile = true)
    stopPlayback()
  }
}

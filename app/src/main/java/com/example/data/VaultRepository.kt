package com.example.data

import com.example.data.local.CachedGameEntity
import com.example.data.local.UserReviewEntity
import com.example.data.local.VaultDao
import com.example.data.local.VaultEntryEntity
import com.example.model.GameReview
import com.example.model.LocalGame
import com.example.model.ReviewSource
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

data class GameUserState(
  val isWishlisted: Boolean = false,
  val isInVault: Boolean = false,
  val controllerNote: String = "",
)

object GameSerialization {
  private val moshi: Moshi by lazy {
    Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  }

  private val gameAdapter by lazy {
    moshi.adapter(LocalGame::class.java)
  }

  fun toJson(game: LocalGame): String = gameAdapter.toJson(game)

  fun fromJson(json: String): LocalGame? =
    runCatching { gameAdapter.fromJson(json) }.getOrNull()?.takeIf { it.hasAndroidVersion }
}

class VaultRepository(private val vaultDao: VaultDao) {

  val userStates: Flow<Map<String, GameUserState>> =
    vaultDao.observeAll().map { entries ->
      entries.associate { entry ->
        entry.gameId to
          GameUserState(
            isWishlisted = entry.isWishlisted,
            isInVault = entry.isInVault,
            controllerNote = entry.controllerNote,
          )
      }
    }

  val userReviewsByGame: Flow<Map<String, List<GameReview>>> =
    vaultDao.observeAllReviews().map { rows ->
      rows
        .map { row ->
          GameReview(
            id = row.id,
            gameId = row.gameId,
            author = row.author,
            source =
              if (row.audioFilePath != null) ReviewSource.USER_VOICE
              else ReviewSource.USER_TEXT,
            sourceDetail =
              if (row.audioFilePath != null) "Recorded Voice Review" else "Local User Review",
            rating = row.rating,
            comment = row.comment,
            audioFilePath = row.audioFilePath,
            audioDurationSec = row.audioDurationSec,
            createdAtMillis = row.createdAtMillis,
          )
        }
        .groupBy { it.gameId }
    }

  val customGameIds: Flow<Set<String>> =
    vaultDao.observeCachedGames().map { rows ->
      rows.filter { it.isUserCustom }.map { it.gameId }.toSet()
    }

  suspend fun loadCachedGames(): List<LocalGame> =
    vaultDao.getCachedGamesOnce().mapNotNull { row ->
      GameSerialization.fromJson(row.payloadJson)
    }

  suspend fun cacheGames(games: List<LocalGame>, isUserCustom: Boolean = false) {
    if (games.isEmpty()) return
    val now = System.currentTimeMillis()
    val entities =
      games
        .filter { it.hasAndroidVersion }
        .map { game ->
          CachedGameEntity(
            gameId = game.id,
            payloadJson = GameSerialization.toJson(game),
            isUserCustom = isUserCustom,
            updatedAt = now,
          )
        }
    if (entities.isNotEmpty()) {
      vaultDao.upsertCachedGames(entities)
    }
  }

  suspend fun saveCustomGameToStash(game: LocalGame) {
    cacheGames(listOf(game), isUserCustom = true)
    addToVault(game.id)
  }

  suspend fun deleteCustomGame(gameId: String) {
    vaultDao.deleteCachedGame(gameId)
    removeFromVault(gameId)
  }

  suspend fun toggleWishlist(gameId: String, gameSnapshot: LocalGame? = null) {
    if (gameSnapshot != null) {
      cacheGames(listOf(gameSnapshot))
    }
    val existing = vaultDao.getById(gameId)
    val updated =
      if (existing == null) {
        VaultEntryEntity(gameId = gameId, isWishlisted = true)
      } else {
        existing.copy(
          isWishlisted = !existing.isWishlisted,
          updatedAt = System.currentTimeMillis(),
        )
      }
    vaultDao.upsert(updated)
  }

  suspend fun addToVault(gameId: String, gameSnapshot: LocalGame? = null) {
    if (gameSnapshot != null) {
      cacheGames(listOf(gameSnapshot))
    }
    val existing = vaultDao.getById(gameId)
    val updated =
      if (existing == null) {
        VaultEntryEntity(gameId = gameId, isInVault = true)
      } else {
        existing.copy(
          isInVault = true,
          updatedAt = System.currentTimeMillis(),
        )
      }
    vaultDao.upsert(updated)
  }

  suspend fun removeFromVault(gameId: String) {
    val existing = vaultDao.getById(gameId) ?: return
    vaultDao.upsert(
      existing.copy(
        isInVault = false,
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun saveControllerNote(gameId: String, note: String) {
    val existing = vaultDao.getById(gameId)
    val updated =
      if (existing == null) {
        VaultEntryEntity(gameId = gameId, controllerNote = note.trim())
      } else {
        existing.copy(
          controllerNote = note.trim(),
          updatedAt = System.currentTimeMillis(),
        )
      }
    vaultDao.upsert(updated)
  }

  suspend fun addUserReview(
    gameId: String,
    author: String,
    rating: Int,
    comment: String,
    audioFilePath: String? = null,
    audioDurationSec: Int = 0,
  ) {
    val id = "usr_rev_${System.currentTimeMillis()}"
    vaultDao.insertReview(
      UserReviewEntity(
        id = id,
        gameId = gameId,
        author = author.ifBlank { "You" },
        rating = rating.coerceIn(1, 5),
        comment = comment.trim(),
        audioFilePath = audioFilePath,
        audioDurationSec = audioDurationSec,
      )
    )
  }

  suspend fun deleteUserReview(reviewId: String, audioFilePath: String?) {
    vaultDao.deleteReviewById(reviewId)
    if (!audioFilePath.isNullOrBlank()) {
      runCatching { File(audioFilePath).delete() }
    }
  }
}


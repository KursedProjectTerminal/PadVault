package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
  @Query("SELECT * FROM vault_entries ORDER BY updatedAt DESC")
  fun observeAll(): Flow<List<VaultEntryEntity>>

  @Query("SELECT * FROM vault_entries WHERE gameId = :gameId LIMIT 1")
  suspend fun getById(gameId: String): VaultEntryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entry: VaultEntryEntity)

  @Query("SELECT * FROM user_reviews ORDER BY createdAtMillis DESC")
  fun observeAllReviews(): Flow<List<UserReviewEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReview(review: UserReviewEntity)

  @Query("DELETE FROM user_reviews WHERE id = :reviewId")
  suspend fun deleteReviewById(reviewId: String)

  @Query("SELECT * FROM cached_games ORDER BY isUserCustom DESC, updatedAt DESC")
  fun observeCachedGames(): Flow<List<CachedGameEntity>>

  @Query("SELECT * FROM cached_games ORDER BY isUserCustom DESC, updatedAt DESC")
  suspend fun getCachedGamesOnce(): List<CachedGameEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCachedGames(games: List<CachedGameEntity>)

  @Query("DELETE FROM cached_games WHERE gameId = :gameId")
  suspend fun deleteCachedGame(gameId: String)
}


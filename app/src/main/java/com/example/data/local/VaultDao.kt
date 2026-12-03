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
}

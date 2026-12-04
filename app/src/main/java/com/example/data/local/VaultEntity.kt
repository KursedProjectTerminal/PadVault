package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
  @PrimaryKey val gameId: String,
  val isWishlisted: Boolean = false,
  val isInVault: Boolean = false,
  val controllerNote: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_reviews")
data class UserReviewEntity(
  @PrimaryKey val id: String,
  val gameId: String,
  val author: String,
  val rating: Int,
  val comment: String,
  val audioFilePath: String? = null,
  val audioDurationSec: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_games")
data class CachedGameEntity(
  @PrimaryKey val gameId: String,
  val payloadJson: String,
  val isUserCustom: Boolean = false,
  val updatedAt: Long = System.currentTimeMillis(),
)


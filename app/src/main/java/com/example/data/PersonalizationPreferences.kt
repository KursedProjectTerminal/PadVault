package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import com.example.model.GameGenre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.prefsDataStore by preferencesDataStore(name = "padvault_personalization")

data class PersonalizationSettings(
  val themeMode: AppThemeMode = AppThemeMode.DARK,
  val enablePixelSprites: Boolean = true,
  val usePhoneSpecsForRecs: Boolean = true,
  val includeGooglePlayData: Boolean = false,
  val googlePlayLinked: Boolean = false,
  val googlePlayAccountLabel: String = "",
  val googlePayLastSyncLabel: String = "",
  val includeCloudGames: Boolean = false,
  val includeOnlineGames: Boolean = false,
  val preferredPlayGenres: Set<GameGenre> = emptySet(),
  val importedPlaySummary: String = "",
)

object PersonalizationPreferences {
  private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
  private val KEY_ENABLE_PIXEL_SPRITES = booleanPreferencesKey("enable_pixel_sprites")
  private val KEY_USE_PHONE_SPECS = booleanPreferencesKey("use_phone_specs")
  private val KEY_INCLUDE_PLAY_DATA = booleanPreferencesKey("include_google_play_data")
  private val KEY_GOOGLE_PLAY_LINKED = booleanPreferencesKey("google_play_linked")
  private val KEY_GOOGLE_PLAY_ACCOUNT = stringPreferencesKey("google_play_account_label")
  private val KEY_GOOGLE_PAY_SYNC_LABEL = stringPreferencesKey("google_pay_last_sync_label")
  private val KEY_INCLUDE_CLOUD_GAMES = booleanPreferencesKey("include_cloud_games")
  private val KEY_INCLUDE_ONLINE_GAMES = booleanPreferencesKey("include_online_games")
  private val KEY_PLAY_GENRES = stringSetPreferencesKey("preferred_play_genres")
  private val KEY_IMPORTED_PLAY_SUMMARY = stringPreferencesKey("imported_play_summary")

  fun observe(context: Context): Flow<PersonalizationSettings> =
    context.prefsDataStore.data.map { prefs ->
      val theme =
        prefs[KEY_THEME_MODE]?.let { name ->
          AppThemeMode.entries.firstOrNull { it.name == name }
        } ?: AppThemeMode.DARK

      val genres =
        prefs[KEY_PLAY_GENRES]
          ?.mapNotNull { gName -> GameGenre.entries.firstOrNull { it.name == gName } }
          ?.toSet() ?: emptySet()

      PersonalizationSettings(
        themeMode = theme,
        enablePixelSprites = prefs[KEY_ENABLE_PIXEL_SPRITES] ?: true,
        usePhoneSpecsForRecs = prefs[KEY_USE_PHONE_SPECS] ?: true,
        includeGooglePlayData = prefs[KEY_INCLUDE_PLAY_DATA] ?: false,
        googlePlayLinked = prefs[KEY_GOOGLE_PLAY_LINKED] ?: false,
        googlePlayAccountLabel = prefs[KEY_GOOGLE_PLAY_ACCOUNT] ?: "",
        googlePayLastSyncLabel = prefs[KEY_GOOGLE_PAY_SYNC_LABEL] ?: "",
        includeCloudGames = prefs[KEY_INCLUDE_CLOUD_GAMES] ?: false,
        includeOnlineGames = prefs[KEY_INCLUDE_ONLINE_GAMES] ?: false,
        preferredPlayGenres = genres,
        importedPlaySummary = prefs[KEY_IMPORTED_PLAY_SUMMARY] ?: "",
      )
    }

  suspend fun setThemeMode(context: Context, mode: AppThemeMode) {
    context.prefsDataStore.edit { it[KEY_THEME_MODE] = mode.name }
  }

  suspend fun setEnablePixelSprites(context: Context, enabled: Boolean) {
    context.prefsDataStore.edit { it[KEY_ENABLE_PIXEL_SPRITES] = enabled }
  }

  suspend fun setUsePhoneSpecs(context: Context, enabled: Boolean) {
    context.prefsDataStore.edit { it[KEY_USE_PHONE_SPECS] = enabled }
  }

  suspend fun setIncludeGooglePlayData(context: Context, enabled: Boolean) {
    context.prefsDataStore.edit { it[KEY_INCLUDE_PLAY_DATA] = enabled }
  }

  suspend fun linkGooglePlayStore(
    context: Context,
    accountLabel: String,
    syncDetail: String,
  ) {
    context.prefsDataStore.edit { prefs ->
      prefs[KEY_GOOGLE_PLAY_LINKED] = true
      prefs[KEY_INCLUDE_PLAY_DATA] = true
      prefs[KEY_GOOGLE_PLAY_ACCOUNT] = accountLabel.trim().ifBlank { "Google Play Store Linked" }
      prefs[KEY_GOOGLE_PAY_SYNC_LABEL] = syncDetail
    }
  }

  suspend fun unlinkGooglePlayStore(context: Context) {
    context.prefsDataStore.edit { prefs ->
      prefs[KEY_GOOGLE_PLAY_LINKED] = false
      prefs.remove(KEY_GOOGLE_PLAY_ACCOUNT)
      prefs.remove(KEY_GOOGLE_PAY_SYNC_LABEL)
    }
  }

  suspend fun setIncludeCloudGames(context: Context, enabled: Boolean) {
    context.prefsDataStore.edit { it[KEY_INCLUDE_CLOUD_GAMES] = enabled }
  }

  suspend fun setIncludeOnlineGames(context: Context, enabled: Boolean) {
    context.prefsDataStore.edit { it[KEY_INCLUDE_ONLINE_GAMES] = enabled }
  }

  suspend fun togglePlayGenre(context: Context, genre: GameGenre) {
    context.prefsDataStore.edit { prefs ->
      val current = prefs[KEY_PLAY_GENRES]?.toMutableSet() ?: mutableSetOf()
      if (!current.add(genre.name)) {
        current.remove(genre.name)
      }
      prefs[KEY_PLAY_GENRES] = current
    }
  }

  /**
   * Parses Google Play Store Takeout and Google Pay / Order History exports
   * (`Order History.json`, `Purchase History.json`, `Library.json`, or CSV).
   */
  fun parseGooglePlayAndPayExportText(text: String): Pair<Set<GameGenre>, String> {
    val lower = text.lowercase()
    val detectedGenres = mutableSetOf<GameGenre>()
    val genreKeywords =
      mapOf(
        GameGenre.METROIDVANIA to listOf("metroidvania", "hollow", "castlevania", "dead cells"),
        GameGenre.ROGUELIKE to listOf("roguelike", "roguelite", "dungeon", "hades", "spire"),
        GameGenre.RACING to listOf("racing", "rally", "drift", "asphalt", "kart"),
        GameGenre.RPG to listOf("rpg", "tactics", "turn-based", "fantasy", "chronicle"),
        GameGenre.ACTION to listOf("action", "combat", "arcade"),
        GameGenre.PLATFORMER to listOf("platformer", "jump", "celeste", "courier"),
        GameGenre.PUZZLE to listOf("puzzle", "logic", "sudoku", "origami", "chess"),
        GameGenre.STRATEGY to listOf("strategy", "tactical", "factory", "builder", "tower"),
        GameGenre.ADVENTURE to listOf("adventure", "story", "exploration", "quest"),
        GameGenre.SHOOTER to listOf("shooter", "fps", "bullet hell", "shmup"),
        GameGenre.SIMULATION to listOf("simulation", "tycoon", "farming", "stardew"),
        GameGenre.SURVIVAL to listOf("survival", "craft", "terraria", "minecraft"),
        GameGenre.FIGHTING to listOf("fighting", "brawler", "street fighter", "skullgirls"),
        GameGenre.RHYTHM to listOf("rhythm", "cytus", "arcaea", "music"),
        GameGenre.CARD_DECKBUILDER to listOf("deckbuilder", "card", "balatro", "slay the spire"),
      )

    genreKeywords.forEach { (genre, words) ->
      if (words.any { lower.contains(it) }) {
        detectedGenres.add(genre)
      }
    }

    val orderMatches =
      Regex(""""(?:orderId|totalPrice|paymentMethod|google pay|google play balance)"""" , RegexOption.IGNORE_CASE)
        .findAll(text)
        .count()
    val lineCount = text.lines().count { it.isNotBlank() }
    val payTag =
      if (orderMatches > 0 || lower.contains("orderhistory") || lower.contains("google pay")) {
        "Google Pay / Play Orders ($orderMatches entries)"
      } else {
        "Play Takeout ($lineCount lines)"
      }

    val summary =
      if (detectedGenres.isNotEmpty()) {
        "Synced $payTag • Matched: ${detectedGenres.joinToString { it.label }}"
      } else {
        "Synced $payTag • Google Play & Pay data active"
      }
    return detectedGenres to summary
  }

  suspend fun importGooglePlayTakeoutFile(
    context: Context,
    uri: Uri,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val text =
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
            reader.readText().take(250_000)
          } ?: throw IllegalStateException("Unable to read selected file")

        val (detectedGenres, summary) = parseGooglePlayAndPayExportText(text)

        context.prefsDataStore.edit { prefs ->
          prefs[KEY_INCLUDE_PLAY_DATA] = true
          prefs[KEY_GOOGLE_PLAY_LINKED] = true
          prefs[KEY_IMPORTED_PLAY_SUMMARY] = summary
          prefs[KEY_GOOGLE_PAY_SYNC_LABEL] = summary
          val merged = (prefs[KEY_PLAY_GENRES] ?: emptySet()) + detectedGenres.map { it.name }
          prefs[KEY_PLAY_GENRES] = merged
        }
        summary
      }
    }

  suspend fun clearImportedPlayData(context: Context) {
    context.prefsDataStore.edit { prefs ->
      prefs[KEY_INCLUDE_PLAY_DATA] = false
      prefs[KEY_GOOGLE_PLAY_LINKED] = false
      prefs.remove(KEY_PLAY_GENRES)
      prefs.remove(KEY_IMPORTED_PLAY_SUMMARY)
      prefs.remove(KEY_GOOGLE_PLAY_ACCOUNT)
      prefs.remove(KEY_GOOGLE_PAY_SYNC_LABEL)
    }
  }
}

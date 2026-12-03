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
  val usePhoneSpecsForRecs: Boolean = true,
  val includeGooglePlayData: Boolean = false,
  val includeCloudGames: Boolean = false,
  val preferredPlayGenres: Set<GameGenre> = emptySet(),
  val importedPlaySummary: String = "",
)

object PersonalizationPreferences {
  private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
  private val KEY_USE_PHONE_SPECS = booleanPreferencesKey("use_phone_specs")
  private val KEY_INCLUDE_PLAY_DATA = booleanPreferencesKey("include_google_play_data")
  private val KEY_INCLUDE_CLOUD_GAMES = booleanPreferencesKey("include_cloud_games")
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
        usePhoneSpecsForRecs = prefs[KEY_USE_PHONE_SPECS] ?: true,
        includeGooglePlayData = prefs[KEY_INCLUDE_PLAY_DATA] ?: false,
        includeCloudGames = prefs[KEY_INCLUDE_CLOUD_GAMES] ?: false,
        preferredPlayGenres = genres,
        importedPlaySummary = prefs[KEY_IMPORTED_PLAY_SUMMARY] ?: "",
      )
    }

  suspend fun setThemeMode(context: Context, mode: AppThemeMode) {
    context.prefsDataStore.edit { it[KEY_THEME_MODE] = mode.name }
  }

  suspend fun setUsePhoneSpecs(context: Context, enabled: Boolean) {
    context.prefsDataStore.edit { it[KEY_USE_PHONE_SPECS] = enabled }
  }

  suspend fun setIncludeGooglePlayData(context: Context, enabled: Boolean) {
    context.prefsDataStore.edit { it[KEY_INCLUDE_PLAY_DATA] = enabled }
  }

  suspend fun setIncludeCloudGames(context: Context, enabled: Boolean) {
    context.prefsDataStore.edit { it[KEY_INCLUDE_CLOUD_GAMES] = enabled }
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

        val lower = text.lowercase()
        val detectedGenres = mutableSetOf<GameGenre>()
        val genreKeywords =
          mapOf(
            GameGenre.METROIDVANIA to listOf("metroidvania", "hollow", "castlevania", "dead cells"),
            GameGenre.ROGUELIKE to listOf("roguelike", "roguelite", "dungeon", "hades", "spire"),
            GameGenre.RACING to listOf("racing", "rally", "drift", "asphalt", "kart"),
            GameGenre.RPG to listOf("rpg", "tactics", "turn-based", "fantasy", "chronicle"),
            GameGenre.ACTION to listOf("action", "brawler", "combat", "arcade", "shooter"),
            GameGenre.PLATFORMER to listOf("platformer", "jump", "celeste", "courier"),
            GameGenre.PUZZLE to listOf("puzzle", "logic", "sudoku", "origami", "chess"),
            GameGenre.STRATEGY to listOf("strategy", "tactical", "factory", "builder", "tower"),
          )

        genreKeywords.forEach { (genre, words) ->
          if (words.any { lower.contains(it) }) {
            detectedGenres.add(genre)
          }
        }

        val lineCount = text.lines().count { it.isNotBlank() }
        val summary =
          if (detectedGenres.isNotEmpty()) {
            "Imported Takeout ($lineCount lines) • Matched: ${detectedGenres.joinToString { it.label }}"
          } else {
            "Imported Google Play file ($lineCount lines) • Play history enabled"
          }

        context.prefsDataStore.edit { prefs ->
          prefs[KEY_INCLUDE_PLAY_DATA] = true
          prefs[KEY_IMPORTED_PLAY_SUMMARY] = summary
          val merged = (prefs[KEY_PLAY_GENRES] ?: emptySet()) + detectedGenres.map { it.name }
          prefs[KEY_PLAY_GENRES] = merged
        }
        summary
      }
    }

  suspend fun clearImportedPlayData(context: Context) {
    context.prefsDataStore.edit { prefs ->
      prefs[KEY_INCLUDE_PLAY_DATA] = false
      prefs.remove(KEY_PLAY_GENRES)
      prefs.remove(KEY_IMPORTED_PLAY_SUMMARY)
    }
  }
}

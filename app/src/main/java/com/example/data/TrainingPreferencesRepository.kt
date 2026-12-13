package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.atcDataStore by preferencesDataStore(name = "atc_pro_preferences")

class TrainingPreferencesRepository(private val context: Context) {

    private val languageKey = stringPreferencesKey("app_language")
    private val customTraineeNameKey = stringPreferencesKey("custom_trainee_name")

    private fun trainingSecondsKey(userId: String) = longPreferencesKey("training_seconds_$userId")
    private fun emergencyScoresKey(userId: String) = stringPreferencesKey("emergency_scores_$userId")
    private fun dailyActivityKey(userId: String) = stringPreferencesKey("daily_activity_$userId")

    val selectedLanguage: Flow<AppLanguage> = context.atcDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[languageKey])
    }

    val customTraineeName: Flow<String> = context.atcDataStore.data.map { prefs ->
        prefs[customTraineeNameKey].orEmpty()
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.atcDataStore.edit { prefs ->
            prefs[languageKey] = language.code
        }
    }

    suspend fun setCustomTraineeName(name: String) {
        val trimmed = name.trim().take(75)
        context.atcDataStore.edit { prefs ->
            prefs[customTraineeNameKey] = trimmed
        }
    }

    fun observeTrainingSeconds(userId: String): Flow<Long> = context.atcDataStore.data.map { prefs ->
        prefs[trainingSecondsKey(userId)] ?: 0L
    }

    suspend fun addTrainingSeconds(userId: String, deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        context.atcDataStore.edit { prefs ->
            val current = prefs[trainingSecondsKey(userId)] ?: 0L
            prefs[trainingSecondsKey(userId)] = current + deltaSeconds
        }
    }

    fun observeEmergencyScores(userId: String): Flow<List<Int>> = context.atcDataStore.data.map { prefs ->
        val raw = prefs[emergencyScoresKey(userId)].orEmpty()
        if (raw.isBlank()) emptyList()
        else raw.split(",").mapNotNull { it.trim().toIntOrNull() }
    }

    suspend fun recordEmergencyScore(userId: String, scorePercent: Int) {
        val clamped = scorePercent.coerceIn(0, 100)
        context.atcDataStore.edit { prefs ->
            val existing = prefs[emergencyScoresKey(userId)].orEmpty()
            val list = if (existing.isBlank()) mutableListOf() else existing.split(",").toMutableList()
            list.add(clamped.toString())
            // Keep most recent 100 attempts
            val trimmed = if (list.size > 100) list.takeLast(100) else list
            prefs[emergencyScoresKey(userId)] = trimmed.joinToString(",")
        }
    }

    fun observeDailyActivity(userId: String): Flow<Map<String, Int>> = context.atcDataStore.data.map { prefs ->
        decodeDailyMap(prefs[dailyActivityKey(userId)].orEmpty())
    }

    suspend fun recordDailyEngagement(userId: String, dateKey: String = todayDateKey()) {
        context.atcDataStore.edit { prefs ->
            val map = decodeDailyMap(prefs[dailyActivityKey(userId)].orEmpty()).toMutableMap()
            map[dateKey] = (map[dateKey] ?: 0) + 1
            // Keep most recent 365 days
            val trimmed = map.entries
                .sortedBy { it.key }
                .takeLast(365)
                .joinToString(",") { "${it.key}:${it.value}" }
            prefs[dailyActivityKey(userId)] = trimmed
        }
    }

    companion object {
        fun todayDateKey(): String {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            return fmt.format(java.util.Date())
        }

        fun decodeDailyMap(raw: String): Map<String, Int> {
            if (raw.isBlank()) return emptyMap()
            val out = mutableMapOf<String, Int>()
            raw.split(",").forEach { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val date = parts[0].trim()
                    val cnt = parts[1].trim().toIntOrNull()
                    if (date.length == 10 && cnt != null && cnt > 0) {
                        out[date] = cnt
                    }
                }
            }
            return out
        }
    }
}

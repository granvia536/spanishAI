package com.barcelonaspanish.tutor.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tutorDataStore: DataStore<Preferences> by preferencesDataStore(name = "tutor_settings")

data class UserPreferences(
    val backendBaseUrl: String = DEFAULT_BACKEND_URL,
    val bearerToken: String = "",
    val textScale: Float = 1.0f,
    val activeDayNumber: Int = 23,
    val draftDayNumber: Int = 0,
    val draftQuestionIndex: Int = 0,
    val draftAnswerText: String = ""
) {
    companion object {
        const val DEFAULT_BACKEND_URL = "http://10.0.2.2:3000/"
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val BEARER_TOKEN = stringPreferencesKey("bearer_token")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val ACTIVE_DAY_NUMBER = intPreferencesKey("active_day_number")
        val DRAFT_DAY_NUMBER = intPreferencesKey("draft_day_number")
        val DRAFT_QUESTION_INDEX = intPreferencesKey("draft_question_index")
        val DRAFT_ANSWER_TEXT = stringPreferencesKey("draft_answer_text")
    }

    val preferencesFlow: Flow<UserPreferences> = context.tutorDataStore.data.map { prefs ->
        UserPreferences(
            backendBaseUrl = prefs[Keys.BACKEND_URL] ?: UserPreferences.DEFAULT_BACKEND_URL,
            bearerToken = prefs[Keys.BEARER_TOKEN] ?: "",
            textScale = (prefs[Keys.TEXT_SCALE] ?: 1.0f).coerceIn(0.9f, 1.35f),
            activeDayNumber = (prefs[Keys.ACTIVE_DAY_NUMBER] ?: 23).coerceIn(1, 30),
            draftDayNumber = prefs[Keys.DRAFT_DAY_NUMBER] ?: 0,
            draftQuestionIndex = prefs[Keys.DRAFT_QUESTION_INDEX] ?: 0,
            draftAnswerText = prefs[Keys.DRAFT_ANSWER_TEXT] ?: ""
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun updateBackendConfig(baseUrl: String, bearerToken: String) {
        val normalized = normalizeUrl(baseUrl)
        context.tutorDataStore.edit { prefs ->
            prefs[Keys.BACKEND_URL] = normalized
            prefs[Keys.BEARER_TOKEN] = bearerToken.trim()
        }
    }

    suspend fun updateTextScale(scale: Float) {
        context.tutorDataStore.edit { prefs ->
            prefs[Keys.TEXT_SCALE] = scale.coerceIn(0.9f, 1.35f)
        }
    }

    suspend fun setActiveDayNumber(dayNumber: Int) {
        context.tutorDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_DAY_NUMBER] = dayNumber.coerceIn(1, 30)
        }
    }

    suspend fun saveDraftAnswer(dayNumber: Int, questionIndex: Int, answerText: String) {
        context.tutorDataStore.edit { prefs ->
            prefs[Keys.DRAFT_DAY_NUMBER] = dayNumber
            prefs[Keys.DRAFT_QUESTION_INDEX] = questionIndex
            prefs[Keys.DRAFT_ANSWER_TEXT] = answerText
        }
    }

    suspend fun clearDraftAnswer() {
        context.tutorDataStore.edit { prefs ->
            prefs[Keys.DRAFT_DAY_NUMBER] = 0
            prefs[Keys.DRAFT_QUESTION_INDEX] = 0
            prefs[Keys.DRAFT_ANSWER_TEXT] = ""
        }
    }

    companion object {
        fun normalizeUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return UserPreferences.DEFAULT_BACKEND_URL
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
    }
}

package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AssistantLanguage
import com.example.core.ExecutionMode
import com.example.core.OwnerVoiceSettings
import com.example.core.VerificationCaller
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.beautyDataStore by preferencesDataStore(name = "beauty_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val IS_ENROLLED = booleanPreferencesKey("is_enrolled")
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val EMBEDDING = stringPreferencesKey("voiceprint_embedding")
        val PHRASE_COUNT = intPreferencesKey("enrolled_phrase_count")
        val LAST_ENROLLED_AT = longPreferencesKey("last_enrolled_at")
        val SENSITIVITY = floatPreferencesKey("sensitivity_threshold")
        val PIN_ENABLED = booleanPreferencesKey("pin_fallback_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_fallback_enabled")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice_enabled")
        val EXECUTION_MODE = stringPreferencesKey("execution_mode")
        val LANGUAGE = stringPreferencesKey("assistant_language")
        val SIMULATED_CALLER = stringPreferencesKey("simulated_caller")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val SPEECH_VOLUME = floatPreferencesKey("speech_volume")
    }

    val settingsFlow: Flow<OwnerVoiceSettings> = context.beautyDataStore.data.map { prefs ->
        val rawEmb = prefs[Keys.EMBEDDING].orEmpty()
        val parsedEmb = if (rawEmb.isBlank()) {
            emptyList()
        } else {
            rawEmb.split(",").mapNotNull { it.toFloatOrNull() }
        }
        val mode = prefs[Keys.EXECUTION_MODE]?.let { name ->
            ExecutionMode.entries.find { it.name == name }
        } ?: ExecutionMode.CONFIRM_FIRST
        val lang = prefs[Keys.LANGUAGE]?.let { name ->
            AssistantLanguage.entries.find { it.name == name }
        } ?: AssistantLanguage.HINGLISH
        val caller = prefs[Keys.SIMULATED_CALLER]?.let { name ->
            VerificationCaller.entries.find { it.name == name }
        } ?: VerificationCaller.OWNER

        OwnerVoiceSettings(
            isEnrolled = prefs[Keys.IS_ENROLLED] ?: false,
            ownerName = prefs[Keys.OWNER_NAME] ?: "Owner",
            voiceprintEmbedding = parsedEmb,
            enrolledPhrasesCount = prefs[Keys.PHRASE_COUNT] ?: 0,
            lastEnrolledAt = prefs[Keys.LAST_ENROLLED_AT] ?: 0L,
            sensitivityThreshold = prefs[Keys.SENSITIVITY] ?: 0.72f,
            pinFallbackEnabled = prefs[Keys.PIN_ENABLED] ?: true,
            pinHash = prefs[Keys.PIN_HASH] ?: hashPin(DEFAULT_DEMO_PIN),
            biometricFallbackEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            continuousVoiceEnabled = prefs[Keys.CONTINUOUS_VOICE] ?: false,
            executionMode = mode,
            language = lang,
            simulatedCaller = caller,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.28f).coerceIn(0.85f, 1.75f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 1.12f).coerceIn(0.90f, 1.35f),
            speechVolume = (prefs[Keys.SPEECH_VOLUME] ?: 1.0f).coerceIn(0.40f, 1.0f)
        )
    }

    suspend fun saveEnrollment(ownerName: String, embedding: List<Float>, phraseCount: Int) {
        context.beautyDataStore.edit { prefs ->
            prefs[Keys.IS_ENROLLED] = true
            prefs[Keys.OWNER_NAME] = ownerName.trim().ifBlank { "Owner" }
            prefs[Keys.EMBEDDING] = embedding.joinToString(",")
            prefs[Keys.PHRASE_COUNT] = phraseCount
            prefs[Keys.LAST_ENROLLED_AT] = System.currentTimeMillis()
            if (prefs[Keys.PIN_HASH].isNullOrBlank()) {
                prefs[Keys.PIN_HASH] = hashPin(DEFAULT_DEMO_PIN)
            }
        }
    }

    suspend fun resetEnrollment() {
        context.beautyDataStore.edit { prefs ->
            prefs[Keys.IS_ENROLLED] = false
            prefs[Keys.EMBEDDING] = ""
            prefs[Keys.PHRASE_COUNT] = 0
        }
    }

    suspend fun setSensitivity(value: Float) {
        context.beautyDataStore.edit { prefs ->
            prefs[Keys.SENSITIVITY] = value.coerceIn(0.50f, 0.95f)
        }
    }

    suspend fun setPinFallbackEnabled(enabled: Boolean) {
        context.beautyDataStore.edit { prefs -> prefs[Keys.PIN_ENABLED] = enabled }
    }

    suspend fun updatePin(newPin: String) {
        context.beautyDataStore.edit { prefs -> prefs[Keys.PIN_HASH] = hashPin(newPin) }
    }

    suspend fun setBiometricFallbackEnabled(enabled: Boolean) {
        context.beautyDataStore.edit { prefs -> prefs[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setContinuousVoiceEnabled(enabled: Boolean) {
        context.beautyDataStore.edit { prefs -> prefs[Keys.CONTINUOUS_VOICE] = enabled }
    }

    suspend fun setExecutionMode(mode: ExecutionMode) {
        context.beautyDataStore.edit { prefs -> prefs[Keys.EXECUTION_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AssistantLanguage) {
        context.beautyDataStore.edit { prefs -> prefs[Keys.LANGUAGE] = language.name }
    }

    suspend fun setSimulatedCaller(caller: VerificationCaller) {
        context.beautyDataStore.edit { prefs -> prefs[Keys.SIMULATED_CALLER] = caller.name }
    }

    suspend fun setSpeechRate(value: Float) {
        context.beautyDataStore.edit { prefs ->
            prefs[Keys.SPEECH_RATE] = value.coerceIn(0.85f, 1.75f)
        }
    }

    suspend fun setSpeechPitch(value: Float) {
        context.beautyDataStore.edit { prefs ->
            prefs[Keys.SPEECH_PITCH] = value.coerceIn(0.90f, 1.35f)
        }
    }

    suspend fun setSpeechVolume(value: Float) {
        context.beautyDataStore.edit { prefs ->
            prefs[Keys.SPEECH_VOLUME] = value.coerceIn(0.40f, 1.0f)
        }
    }

    companion object {
        const val DEFAULT_DEMO_PIN = "2026"

        fun hashPin(pin: String): String {
            val md = MessageDigest.getInstance("SHA-256")
            val bytes = md.digest("beauty_voice_lock:$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}

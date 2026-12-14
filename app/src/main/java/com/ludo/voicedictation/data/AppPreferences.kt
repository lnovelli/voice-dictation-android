package com.ludo.voicedictation.data

import android.content.Context
import android.content.SharedPreferences
import com.ludo.voicedictation.asr.NemotronLanguages
import com.ludo.voicedictation.asr.TranscriptPolishingProvider
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

data class HistoryItem(
    val id: String,
    val timestamp: Long,
    val text: String,
    val audioFileName: String? = null
)

class AppPreferences(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Plaintext backup: callers must protect the returned JSON, which contains private settings. */
    fun exportSettingsJson(): String = SettingsBackup.export(prefs, appContext.getSharedPreferences(
        "live_transcript_position", Context.MODE_PRIVATE
    ))

    /** Validate the entire backup before writing; returns the preference commit result. */
    fun importSettingsJson(json: String): Boolean = SettingsBackup.restore(json, prefs, appContext.getSharedPreferences(
        "live_transcript_position", Context.MODE_PRIVATE
    ))

    companion object {
        private const val PREFS_NAME = "voice_dictation_prefs"
        private const val KEY_SELECTED_MODEL = "selected_model"
        private const val KEY_MLKIT_LOCALE = "mlkit_locale_tag"
        private const val KEY_NEMOTRON_LANGUAGE = "nemotron_language"
        private const val KEY_STREAMING_PREVIEW = "streaming_preview_enabled"
        private const val KEY_FLUID_STREAMING = "fluid_streaming_enabled"
        private const val KEY_FLUID_HIGH_PASS = "fluid_high_pass_enabled"
        private const val KEY_ASR_THREAD_COUNT = "asr_thread_count"
        private const val KEY_PREFERRED_MICROPHONE = "preferred_microphone_v1"
        private const val KEY_MICROPHONE_LOCKED = "microphone_locked"
        private const val KEY_HISTORY_LIMIT = "history_limit"
        private const val KEY_OVERLAY_OPACITY = "overlay_opacity"
        private const val KEY_OVERLAY_SCALE = "overlay_scale_percent"
        private const val KEY_AVOID_AUTOFILL_OVERLAY_COLLISIONS = "avoid_autofill_overlay_collisions"
        private const val KEY_ALWAYS_SHOW_OVERLAY = "always_show_overlay"
        private const val KEY_COPY_SUCCESSFUL_DICTATION = "copy_successful_dictation"
        private const val KEY_VOCABULARY_SPELLING = "vocabulary_spelling_enabled"
        private const val KEY_ACOUSTIC_VOCABULARY_ENABLED = "acoustic_vocabulary_enabled"
        private const val KEY_ACOUSTIC_MAX_ACTIVE_PATHS = "acoustic_max_active_paths"
        private const val KEY_ACOUSTIC_HOTWORDS_SCORE = "acoustic_hotwords_score"

        private const val KEY_OVERLAY_X = "overlay_x"
        private const val KEY_OVERLAY_Y = "overlay_y"
        private const val KEY_OVERLAY_X_PORTRAIT = "overlay_x_portrait"
        private const val KEY_OVERLAY_Y_PORTRAIT = "overlay_y_portrait"
        private const val KEY_OVERLAY_X_LANDSCAPE = "overlay_x_landscape"
        private const val KEY_OVERLAY_Y_LANDSCAPE = "overlay_y_landscape"
        private const val KEY_VOCABULARY = "vocabulary"
        private const val KEY_HISTORY = "history"
        private const val KEY_TRANSCRIPT_REMOVAL_ENABLED = "transcript_removal_enabled"
        private const val KEY_TRANSCRIPT_REMOVAL_WORDS = "transcript_removal_words"
        private const val KEY_STRING_REPLACEMENT_RULES = "string_replacement_rules"
        private const val KEY_STRING_REPLACEMENT_ENABLED = "string_replacement_enabled"
        private const val KEY_TRANSCRIPT_POLISHING_ENABLED = "transcript_polishing_enabled"
        private const val KEY_TRANSCRIPT_POLISHING_PROVIDER = "transcript_polishing_provider"
        private const val KEY_TRANSCRIPT_POLISHING_ENDPOINT = "transcript_polishing_endpoint"
        private const val KEY_TRANSCRIPT_POLISHING_MODEL = "transcript_polishing_model"
        private const val KEY_TRANSCRIPT_POLISHING_SYSTEM_PROMPT = "transcript_polishing_system_prompt"
        private const val KEY_STATIC_NUMERIC_CORRECTIONS = "static_numeric_corrections_enabled"
        private const val KEY_POLISHING_MINIMUM_WORDS = "polishing_minimum_words"
        private const val KEY_POLISHING_AUTO_NUMBER_SEQUENCES = "polishing_auto_number_sequences"
        private const val KEY_TRANSCRIPT_POLISHING_TEMPERATURE_TENTHS =
            "transcript_polishing_temperature_tenths"
        private const val MAX_TRANSCRIPT_POLISHING_SYSTEM_PROMPT_CHARACTERS = 12_000
        const val DEFAULT_TRANSCRIPT_POLISHING_ENDPOINT = "http://127.0.0.1:11434"
        const val DEFAULT_TRANSCRIPT_POLISHING_MODEL = "default"
        val DEFAULT_TRANSCRIPT_REMOVALS: List<String> = listOf(
            "um", "urm", "uh", "ugh", "er", "eh", "umm", "uhh", "err", "ahh",
            "ehh", "hmm", "hm", "mm", "mmm", "erm", "uhm"
        )

        const val MODEL_NEMOTRON_STREAMING = "nemotron_3_5_streaming"
        const val MODEL_NEMOTRON_STREAMING_560MS = "nemotron_3_5_streaming_560ms"
        const val MODEL_FLUID_SPEECH_PRO = "fluid_speech_pro"
        const val MODEL_FLUID_SPEECH_PRO_QNN = "fluid_speech_pro_qnn_sm8750"
        const val MODEL_FLUID_SPEECH_PRO_QNN_15S = "fluid_speech_pro_qnn_sm8750_15s"
        const val MODEL_FLUID_SPEECH_PRO_QNN_30S = "fluid_speech_pro_qnn_sm8750_30s"
        const val MODEL_MLKIT_ADVANCED = "mlkit_genai_advanced"
    }

    var transcriptPolishingEnabled: Boolean
        get() = prefs.getBoolean(KEY_TRANSCRIPT_POLISHING_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_TRANSCRIPT_POLISHING_ENABLED, value).apply()

    var transcriptPolishingProvider: TranscriptPolishingProvider
        get() = TranscriptPolishingProvider.fromPreference(
            prefs.getString(KEY_TRANSCRIPT_POLISHING_PROVIDER, null)
        )
        set(value) = prefs.edit()
            .putString(KEY_TRANSCRIPT_POLISHING_PROVIDER, value.preferenceValue)
            .apply()

    var staticNumericCorrectionsEnabled: Boolean
        get() = prefs.getBoolean(KEY_STATIC_NUMERIC_CORRECTIONS, false)
        set(value) = prefs.edit().putBoolean(KEY_STATIC_NUMERIC_CORRECTIONS, value).apply()

    var transcriptPolishingMinimumWords: Int
        get() = prefs.getInt(KEY_POLISHING_MINIMUM_WORDS, 10).coerceIn(0, 20)
        set(value) = prefs.edit().putInt(KEY_POLISHING_MINIMUM_WORDS, value.coerceIn(0, 20)).apply()

    var transcriptPolishingAutoNumberSequences: Boolean
        get() = prefs.getBoolean(KEY_POLISHING_AUTO_NUMBER_SEQUENCES, false)
        set(value) = prefs.edit().putBoolean(KEY_POLISHING_AUTO_NUMBER_SEQUENCES, value).apply()

    var transcriptPolishingTemperature: Float
        get() = prefs.getInt(KEY_TRANSCRIPT_POLISHING_TEMPERATURE_TENTHS, 0).coerceIn(0, 10) / 10f
        set(value) {
            val tenths = if (value.isFinite()) {
                (value.coerceIn(0.0f, 1.0f) * 10.0f).roundToInt()
            } else 0
            prefs.edit().putInt(KEY_TRANSCRIPT_POLISHING_TEMPERATURE_TENTHS, tenths).apply()
        }

    var transcriptPolishingEndpoint: String
        get() = prefs.getString(KEY_TRANSCRIPT_POLISHING_ENDPOINT, DEFAULT_TRANSCRIPT_POLISHING_ENDPOINT)
            ?.takeIf { it.length <= 2048 } ?: DEFAULT_TRANSCRIPT_POLISHING_ENDPOINT
        set(value) = prefs.edit().putString(KEY_TRANSCRIPT_POLISHING_ENDPOINT, value.take(2048)).apply()

    var transcriptPolishingModel: String
        get() = prefs.getString(KEY_TRANSCRIPT_POLISHING_MODEL, DEFAULT_TRANSCRIPT_POLISHING_MODEL)
            ?.takeIf { it.length in 1..128 } ?: DEFAULT_TRANSCRIPT_POLISHING_MODEL
        set(value) = prefs.edit().putString(KEY_TRANSCRIPT_POLISHING_MODEL, value.take(128)).apply()

    /** Null means use the built-in prompt; custom text is bounded and stored locally. */
    var customTranscriptPolishingSystemPrompt: String?
        get() = prefs.getString(KEY_TRANSCRIPT_POLISHING_SYSTEM_PROMPT, null)
            ?.takeIf { it.isNotBlank() && it.length <= MAX_TRANSCRIPT_POLISHING_SYSTEM_PROMPT_CHARACTERS }
        set(value) {
            val editor = prefs.edit()
            if (value == null) editor.remove(KEY_TRANSCRIPT_POLISHING_SYSTEM_PROMPT)
            else if (value.length <= MAX_TRANSCRIPT_POLISHING_SYSTEM_PROMPT_CHARACTERS) {
                editor.putString(KEY_TRANSCRIPT_POLISHING_SYSTEM_PROMPT, value)
            } else return
            editor.apply()
        }

    var serviceEnabled: Boolean
        get() = prefs.getBoolean("service_enabled", true)
        set(value) = prefs.edit().putBoolean("service_enabled", value).apply()

    var selectedModelId: String
        get() {
            val selected = prefs.getString(KEY_SELECTED_MODEL, MODEL_NEMOTRON_STREAMING) ?: MODEL_NEMOTRON_STREAMING
            // Migrate the retired 560 ms selection, including older imported backups.
            if (selected != MODEL_NEMOTRON_STREAMING &&
                selected != MODEL_MLKIT_ADVANCED && selected != MODEL_FLUID_SPEECH_PRO &&
                selected != MODEL_FLUID_SPEECH_PRO_QNN && selected != MODEL_FLUID_SPEECH_PRO_QNN_15S &&
                selected != MODEL_FLUID_SPEECH_PRO_QNN_30S) {
                prefs.edit().putString(KEY_SELECTED_MODEL, MODEL_NEMOTRON_STREAMING).apply()
                return MODEL_NEMOTRON_STREAMING
            }
            return selected
        }
        set(value) = prefs.edit().putString(KEY_SELECTED_MODEL, value).apply()

    /** Preview is opt-in and takes effect at the start of the next recording. */
    var streamingPreviewEnabled: Boolean
        get() = prefs.getBoolean(KEY_STREAMING_PREVIEW, false)
        set(value) = prefs.edit().putBoolean(KEY_STREAMING_PREVIEW, value).apply()

    /** Experimental Fluid streaming is opt-in and applies to subsequent sessions. */
    var fluidStreamingEnabled: Boolean
        get() = prefs.getBoolean(KEY_FLUID_STREAMING, false)
        set(value) = prefs.edit().putBoolean(KEY_FLUID_STREAMING, value).apply()

    /** Optional Fluid final-pass filter; snapshotted for each session. */
    var fluidHighPassEnabled: Boolean
        get() = prefs.getBoolean(KEY_FLUID_HIGH_PASS, false)
        set(value) = prefs.edit().putBoolean(KEY_FLUID_HIGH_PASS, value).apply()

    /** Explicit ML Kit locale; no automatic language detection is assumed. */
    var mlKitLocaleTag: String
        get() = prefs.getString(KEY_MLKIT_LOCALE, "en-US") ?: "en-US"
        set(value) = prefs.edit().putString(KEY_MLKIT_LOCALE, value).apply()

    /** Independent of ML Kit's explicit locale; snapshotted for each Nemotron stream. */
    var nemotronLanguage: String
        get() = prefs.getString(KEY_NEMOTRON_LANGUAGE, NemotronLanguages.AUTO)
            ?.takeIf(NemotronLanguages::isValid) ?: NemotronLanguages.AUTO
        set(value) {
            require(NemotronLanguages.isValid(value))
            prefs.edit().putString(KEY_NEMOTRON_LANGUAGE, value).apply()
        }

    /** Recognizer threads for subsequent recognition sessions. */
    var asrThreadCount: Int
        get() = prefs.getInt(KEY_ASR_THREAD_COUNT, 2).coerceIn(2, 4)
        set(value) = prefs.edit().putInt(KEY_ASR_THREAD_COUNT, value.coerceIn(2, 4)).apply()


    /** Null chooses Bluetooth LE first, then built-in. The key contains no raw address. */
    val preferredMicrophone: String?
        get() = prefs.getString(KEY_PREFERRED_MICROPHONE, null)

    fun persistPreferredMicrophone(value: String?): Boolean {
        val editor = prefs.edit()
        if (value == null) editor.remove(KEY_PREFERRED_MICROPHONE).putBoolean(KEY_MICROPHONE_LOCKED, false)
        else editor.putString(KEY_PREFERRED_MICROPHONE, value)
        return editor.commit()
    }


    var microphoneLocked: Boolean
        get() = prefs.getBoolean(KEY_MICROPHONE_LOCKED, false) && preferredMicrophone != null
        set(value) { prefs.edit().putBoolean(KEY_MICROPHONE_LOCKED, value && preferredMicrophone != null).apply() }

    var historyLimit: Int
        get() = prefs.getInt(KEY_HISTORY_LIMIT, 20)
        set(value) = prefs.edit().putInt(KEY_HISTORY_LIMIT, value).apply()

    var overlayOpacity: Int
        get() = prefs.getInt(KEY_OVERLAY_OPACITY, 80)
        set(value) = prefs.edit().putInt(KEY_OVERLAY_OPACITY, value).apply()

    var overlayScalePercent: Int
        get() = prefs.getInt(KEY_OVERLAY_SCALE, 100).coerceIn(50, 150)
        set(value) = prefs.edit().putInt(KEY_OVERLAY_SCALE, value.coerceIn(50, 150)).apply()

    /** Keep the accessibility overlay suppressed while autofill/other competing windows are active. */
    var avoidAutofillOverlayCollisions: Boolean
        get() = prefs.getBoolean(KEY_AVOID_AUTOFILL_OVERLAY_COLLISIONS, true)
        set(value) = prefs.edit().putBoolean(KEY_AVOID_AUTOFILL_OVERLAY_COLLISIONS, value).apply()

    /** Keep the button visible while unlocked, even when apps do not expose editable focus. */
    var alwaysShowOverlay: Boolean
        get() = prefs.getBoolean(KEY_ALWAYS_SHOW_OVERLAY, false)
        set(value) = prefs.edit().putBoolean(KEY_ALWAYS_SHOW_OVERLAY, value).apply()

    /** Copy local dictation even when the editor accepts direct insertion. */
    var copySuccessfulDictation: Boolean
        get() = prefs.getBoolean(KEY_COPY_SUCCESSFUL_DICTATION, false)
        set(value) = prefs.edit().putBoolean(KEY_COPY_SUCCESSFUL_DICTATION, value).apply()

    /** Read a complete orientation-specific pair, migrating a legacy position into the first mode opened. */
    fun savedOverlayPosition(isLandscape: Boolean): Pair<Int, Int>? {
        val (xKey, yKey) = if (isLandscape) {
            KEY_OVERLAY_X_LANDSCAPE to KEY_OVERLAY_Y_LANDSCAPE
        } else {
            KEY_OVERLAY_X_PORTRAIT to KEY_OVERLAY_Y_PORTRAIT
        }
        val hasX = prefs.contains(xKey)
        val hasY = prefs.contains(yKey)
        if (hasX && hasY) return prefs.getInt(xKey, -1) to prefs.getInt(yKey, -1)
        if (hasX || hasY) return null

        // Older builds stored a single shared position. Keep it for the mode active on
        // upgrade, then let the other orientation start at its independent default.
        val hasLegacyX = prefs.contains(KEY_OVERLAY_X)
        val hasLegacyY = prefs.contains(KEY_OVERLAY_Y)
        if (!hasLegacyX && !hasLegacyY) return null
        val editor = prefs.edit().remove(KEY_OVERLAY_X).remove(KEY_OVERLAY_Y)
        if (!hasLegacyX || !hasLegacyY) {
            editor.commit()
            return null
        }
        val x = prefs.getInt(KEY_OVERLAY_X, -1)
        val y = prefs.getInt(KEY_OVERLAY_Y, -1)
        if (!editor.putInt(xKey, x).putInt(yKey, y).commit()) return null
        return x to y
    }

    fun persistOverlayPosition(x: Int, y: Int, isLandscape: Boolean): Boolean {
        val (xKey, yKey) = if (isLandscape) {
            KEY_OVERLAY_X_LANDSCAPE to KEY_OVERLAY_Y_LANDSCAPE
        } else {
            KEY_OVERLAY_X_PORTRAIT to KEY_OVERLAY_Y_PORTRAIT
        }
        return prefs.edit().putInt(xKey, x).putInt(yKey, y).commit()
    }

    // Acoustic bias is experimental and stays opt-in; default settings preserve the unbiased decoder.
    var acousticVocabularyEnabled: Boolean
        get() = prefs.getBoolean(KEY_ACOUSTIC_VOCABULARY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ACOUSTIC_VOCABULARY_ENABLED, value).apply()

    var acousticMaxActivePaths: Int
        get() = prefs.getInt(KEY_ACOUSTIC_MAX_ACTIVE_PATHS, 4).coerceIn(2, 8)
        set(value) = prefs.edit().putInt(KEY_ACOUSTIC_MAX_ACTIVE_PATHS, value.coerceIn(2, 8)).apply()

    var acousticHotwordsScore: Float
        get() = prefs.getFloat(KEY_ACOUSTIC_HOTWORDS_SCORE, 1.0f)
            .let { if (it.isFinite()) it.coerceIn(1.0f, 5.0f) else 1.0f }
        set(value) = prefs.edit().putFloat(
            KEY_ACOUSTIC_HOTWORDS_SCORE,
            if (value.isFinite()) value.coerceIn(1.0f, 5.0f) else 1.0f
        ).apply()

    // Legacy hotwords_score remains stored but is intentionally never read by ASR.
    var vocabularySpellingEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOCABULARY_SPELLING, true)
        set(value) = prefs.edit().putBoolean(KEY_VOCABULARY_SPELLING, value).apply()

    var transcriptRemovalEnabled: Boolean
        get() = prefs.getBoolean(KEY_TRANSCRIPT_REMOVAL_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_TRANSCRIPT_REMOVAL_ENABLED, value).apply()

    // Missing key gets conservative defaults; an explicitly empty list stays empty.
    var transcriptRemovalWords: List<String>
        get() = (prefs.getString(KEY_TRANSCRIPT_REMOVAL_WORDS, null)
            ?: DEFAULT_TRANSCRIPT_REMOVALS.joinToString("\n")).lines().filter { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_TRANSCRIPT_REMOVAL_WORDS, value.joinToString("\n")).apply()

    /** Existing replacement rules continue to apply after upgrading unless explicitly disabled. */
    var stringReplacementEnabled: Boolean
        get() = prefs.getBoolean(KEY_STRING_REPLACEMENT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_STRING_REPLACEMENT_ENABLED, value).apply()

    fun getStringReplacementRules(): List<StringReplacementRule> {
        val serialized = prefs.getString(KEY_STRING_REPLACEMENT_RULES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(serialized)
            val rules = mutableListOf<StringReplacementRule>()
            for (index in 0 until array.length()) {
                val obj = array.optJSONObject(index) ?: continue
                val inputArray = obj.optJSONArray("inputs") ?: continue
                val inputs = (0 until inputArray.length()).mapNotNull { inputArray.opt(it) as? String }
                val output = obj.opt("output") as? String ?: continue
                rules.add(StringReplacementRule(inputs, output))
            }
            StringReplacementRules.normalize(rules)
        }.getOrDefault(emptyList())
    }

    fun setStringReplacementRules(rules: Collection<StringReplacementRule>) {
        val normalized = StringReplacementRules.normalize(rules)
        val array = JSONArray()
        normalized.forEach { rule ->
            val inputs = JSONArray().apply { rule.inputs.forEach(::put) }
            array.put(JSONObject().put("inputs", inputs).put("output", rule.output))
        }
        prefs.edit().putString(KEY_STRING_REPLACEMENT_RULES, array.toString()).apply()
    }

    fun getVocabulary(): Set<String> {
        return prefs.getStringSet(KEY_VOCABULARY, emptySet()) ?: emptySet()
    }

    fun addWord(word: String) {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return
        val current = getVocabulary().toMutableSet()
        current.add(trimmed)
        prefs.edit().putStringSet(KEY_VOCABULARY, current).apply()
    }

    fun removeWord(word: String) {
        val current = getVocabulary().toMutableSet()
        current.remove(word)
        prefs.edit().putStringSet(KEY_VOCABULARY, current).apply()
    }

    fun clearVocabulary() {
        prefs.edit().remove(KEY_VOCABULARY).apply()
    }

    fun getHistory(): List<HistoryItem> {
        val jsonStr = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        val list = mutableListOf<HistoryItem>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    HistoryItem(
                        id = obj.optString("id", System.currentTimeMillis().toString()),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        text = obj.optString("text", ""),
                        audioFileName = (obj.opt("audio_file") as? String)
                            ?.takeIf(HistoryAudioStore::isSafeFileName)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    /** Call only after the user has confirmed any resulting deletion. */
    fun applyHistoryLimit(limit: Int) {
        require(limit in 0..500 && limit % 20 == 0)
        val current = getHistory()
        val retained = current.take(limit)
        val removed = current.drop(limit)
        historyLimit = limit
        if (removed.isNotEmpty()) {
            saveHistory(retained)
            removed.forEach { HistoryAudioStore.delete(appContext, it.audioFileName) }
        }
    }

    fun addHistoryItem(text: String, audioFileName: String? = null) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val current = getHistory().toMutableList()
        val timestamp = System.currentTimeMillis()
        val newItem = HistoryItem(
            id = UUID.randomUUID().toString(),
            timestamp = timestamp,
            text = trimmed,
            audioFileName = audioFileName?.takeIf(HistoryAudioStore::isSafeFileName)
        )
        current.add(0, newItem)
        val evictedAudioFiles = mutableListOf<String?>()
        val limit = historyLimit
        while (current.size > limit) {
            evictedAudioFiles.add(current.removeAt(current.size - 1).audioFileName)
        }
        saveHistory(current)
        evictedAudioFiles.forEach { HistoryAudioStore.delete(appContext, it) }
    }

    /** Replaces only the transcript; preserves the history ID, timestamp and original recording. */
    fun updateHistoryTranscript(id: String, text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        val current = getHistory().toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index < 0) return false
        current[index] = current[index].copy(text = trimmed)
        saveHistory(current)
        return true
    }

    fun removeHistoryItem(id: String) {
        val current = getHistory().toMutableList()
        val removed = current.filter { it.id == id }
        if (removed.isEmpty()) return
        current.removeAll { it.id == id }
        saveHistory(current)
        removed.forEach { HistoryAudioStore.delete(appContext, it.audioFileName) }
    }

    fun clearHistory() {
        val audioFiles = getHistory().mapNotNull { it.audioFileName }
        prefs.edit().remove(KEY_HISTORY).apply()
        audioFiles.forEach { HistoryAudioStore.delete(appContext, it) }
    }

    /** Removes audio left behind by a process crash, while preserving all history-linked clips. */
    fun cleanupOrphanedHistoryAudio() {
        HistoryAudioStore.retain(appContext, getHistory().map { it.audioFileName })
    }

    private fun saveHistory(list: List<HistoryItem>) {
        val jsonArray = JSONArray()
        for (item in list) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("timestamp", item.timestamp)
            obj.put("text", item.text)
            item.audioFileName?.takeIf(HistoryAudioStore::isSafeFileName)?.let {
                obj.put("audio_file", it)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY, jsonArray.toString()).apply()
    }
}

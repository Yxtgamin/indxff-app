package com.indxff.admin.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.admin.data.AdminAuthRepository
import com.indxff.admin.data.AdminDailyAndConfigRepository
import com.indxff.core.model.AdMobSettingsConfig
import com.indxff.core.model.AdTiersConfig
import com.indxff.core.model.DailyProgress
import com.indxff.core.model.DailyQuizConfig
import com.indxff.core.model.QuizQuestionAdmin
import com.indxff.core.model.RemoteAppConfig
import com.indxff.core.model.RemoteConfigVersion
import com.indxff.core.util.ValidationUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray

data class AdminDailyConfigUiState(
    val adTiers: AdTiersConfig = AdTiersConfig(),
    val quizConfig: DailyQuizConfig = DailyQuizConfig(),
    val questions: List<QuizQuestionAdmin> = emptyList(),
    val dailyProgressMap: Map<String, List<DailyProgress>> = emptyMap(),
    val remoteConfig: RemoteAppConfig = RemoteAppConfig(),
    val adMobSettings: AdMobSettingsConfig = AdMobSettingsConfig(),
    val configHistory: List<RemoteConfigVersion> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class AdminDailyConfigViewModel : ViewModel() {
    private val repo = AdminDailyAndConfigRepository(AdminAuthRepository())

    private val _state = MutableStateFlow(AdminDailyConfigUiState())
    val state: StateFlow<AdminDailyConfigUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { repo.observeAdTiers().collectLatest { c -> _state.update { it.copy(adTiers = c) } } }
        viewModelScope.launch { repo.observeDailyQuizConfig().collectLatest { c -> _state.update { it.copy(quizConfig = c) } } }
        viewModelScope.launch { repo.observeQuizQuestions().collectLatest { q -> _state.update { it.copy(questions = q) } } }
        viewModelScope.launch { repo.observeAllDailyProgress().collectLatest { m -> _state.update { it.copy(dailyProgressMap = m) } } }
        viewModelScope.launch { repo.observeRemoteConfig().collectLatest { r -> _state.update { it.copy(remoteConfig = r) } } }
        viewModelScope.launch { repo.observeAdMobSettings().collectLatest { a -> _state.update { it.copy(adMobSettings = a) } } }
        viewModelScope.launch { repo.observeRemoteConfigHistory().collectLatest { h -> _state.update { it.copy(configHistory = h) } } }
    }

    fun saveAdTiers(cfg: AdTiersConfig) {
        viewModelScope.launch {
            repo.saveAdTiers(cfg)
            _state.update { it.copy(message = "Ad Tiers & Bonus settings saved.") }
        }
    }

    fun saveQuizConfig(cfg: DailyQuizConfig) {
        viewModelScope.launch {
            repo.saveDailyQuizConfig(cfg)
            _state.update { it.copy(message = "Daily Quiz config saved.") }
        }
    }

    fun addQuestion(text: String, type: String, options: List<String>, correctAnswers: List<String>, category: String, explanation: String) {
        if (text.isBlank() || correctAnswers.none { it.isNotBlank() }) {
            _state.update { it.copy(error = "Question text and answer are required.") }
            return
        }
        viewModelScope.launch {
            repo.saveQuizQuestion(text, type, options, correctAnswers, category, explanation)
            _state.update { it.copy(message = "Salted quiz question saved.") }
        }
    }

    fun importQuizJson(rawJson: String) {
        viewModelScope.launch {
            val res = runCatching {
                val arr = JSONArray(rawJson)
                var count = 0
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val opts = mutableListOf<String>()
                    obj.optJSONArray("options")?.let { oArr ->
                        for (j in 0 until oArr.length()) opts.add(oArr.getString(j))
                    }
                    val ans = obj.optString("answer").ifBlank { obj.optString("correct") }
                    if (obj.optString("text").isNotBlank() && ans.isNotBlank()) {
                        repo.saveQuizQuestion(
                            text = obj.getString("text"),
                            type = obj.optString("type", "MCQ"),
                            options = opts,
                            correctAnswers = listOf(ans),
                            category = obj.optString("category", "General"),
                            explanation = obj.optString("explanation", ""),
                        )
                        count++
                    }
                }
                count
            }
            _state.update {
                it.copy(
                    message = res.getOrNull()?.let { n -> "Imported $n quiz questions." },
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun toggleQuestionEnabled(id: String, enabled: Boolean) = viewModelScope.launch { repo.toggleQuizQuestionEnabled(id, enabled) }
    fun deleteQuestion(id: String) = viewModelScope.launch { repo.deleteQuizQuestion(id) }
    fun setUserDailyBlocked(uid: String, dateKey: String, blocked: Boolean) =
        viewModelScope.launch { repo.setUserDailyBlocked(uid, dateKey, blocked) }

    fun publishRemoteConfig(cfg: RemoteAppConfig, note: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            val res = repo.publishRemoteConfig(cfg, note)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull(),
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun publishAdMobSettings(appId: String, highUnitId: String, lowUnitId: String, note: String) {
        val validationError = ValidationUtils.validateAdMobSettings(appId, highUnitId, lowUnitId)
        if (validationError != null) {
            _state.update { it.copy(error = validationError, message = null) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            val settings = AdMobSettingsConfig(
                appId = appId.trim(),
                rewardedHighId = highUnitId.trim(),
                rewardedInterstitialLowId = lowUnitId.trim(),
            )
            val cleanNote = note.trim().ifBlank { "Updated AdMob Settings" }
            val res = repo.publishAdMobSettings(_state.value.remoteConfig, settings, cleanNote)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull(),
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun rollbackRemoteConfig(versionId: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            val res = repo.rollbackRemoteConfig(versionId)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull(),
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun clearNotices() = _state.update { it.copy(error = null, message = null) }
}

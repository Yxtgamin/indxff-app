package com.indxff.user.vm

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.core.data.AuthRepository
import com.indxff.core.model.AdMobRemoteUnits
import com.indxff.user.ads.AdMobManager
import com.indxff.user.data.DailyTasksRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DailyTasksViewModel : ViewModel() {
    private val authRepo = AuthRepository()
    private val repo = DailyTasksRepository()
    private val adMob = AdMobManager()

    private val _state = MutableStateFlow(DailyTasksUiState(dateKey = repo.todayIstDateKey()))
    val state: StateFlow<DailyTasksUiState> = _state.asStateFlow()

    private var userJobs: Job? = null
    private var appContext: Context? = null
    private var latestRemoteUnits: AdMobRemoteUnits = AdMobRemoteUnits()

    init {
        viewModelScope.launch {
            adMob.state.collectLatest { adState ->
                _state.update { it.copy(adAvailability = adState) }
            }
        }
        viewModelScope.launch {
            repo.observeRemoteAdUnits().collectLatest { units ->
                latestRemoteUnits = units
                adMob.updateRemoteAdUnits(appContext, units.rewardedHighId, units.rewardedInterstitialLowId)
            }
        }
        viewModelScope.launch {
            repo.observeAdTiersConfig().collectLatest { cfg ->
                _state.update { it.copy(adTiers = cfg) }
                refreshCooldowns()
            }
        }
        viewModelScope.launch {
            repo.observeDailyQuizConfig().collectLatest { cfg ->
                _state.update { it.copy(quizConfig = cfg) }
            }
        }
        viewModelScope.launch {
            authRepo.observeAuthUser().collectLatest { user ->
                userJobs?.cancel()
                if (user != null) {
                    val today = repo.todayIstDateKey()
                    _state.update { it.copy(dateKey = today) }
                    userJobs = viewModelScope.launch {
                        launch {
                            repo.observeDailyProgress(user.uid, today).collectLatest { p ->
                                _state.update { it.copy(progress = p, pendingSsvVerification = false) }
                                refreshCooldowns()
                            }
                        }
                        launch {
                            repo.observeAdRewards(user.uid, today).collectLatest { logs ->
                                _state.update { it.copy(adRewards = logs) }
                            }
                        }
                    }
                    loadDailyQuiz()
                }
            }
        }
        startCooldownTicker()
    }

    fun syncConsentAndInitAds(activity: Activity) {
        appContext = activity.applicationContext
        adMob.updateRemoteAdUnits(appContext, latestRemoteUnits.rewardedHighId, latestRemoteUnits.rewardedInterstitialLowId)
        adMob.syncConsentAndInitialize(activity)
    }

    fun openPrivacyOptions(activity: Activity) {
        adMob.showPrivacyOptionsForm(activity) { err ->
            if (!err.isNullOrBlank()) _state.update { it.copy(error = err) }
        }
    }

    fun loadDailyQuiz() {
        viewModelScope.launch {
            _state.update { it.copy(quizLoading = true, error = null) }
            val res = repo.fetchDailyQuiz()
            res.onSuccess { payload ->
                _state.update {
                    it.copy(
                        quizLoading = false,
                        questions = payload.questions,
                        questionIndex = payload.answeredCount.coerceIn(0, (payload.questions.size - 1).coerceAtLeast(0)),
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        quizLoading = false,
                        error = err.localizedMessage,
                    )
                }
            }
        }
    }

    fun submitQuizAnswer(questionId: String, answer: String) {
        if (answer.isBlank()) {
            _state.update { it.copy(error = "Select or enter an answer first.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, lastAnswerOutcome = null) }
            val res = repo.submitQuizAnswer(questionId, answer)
            res.onSuccess { out ->
                _state.update {
                    it.copy(
                        busy = false,
                        lastAnswerOutcome = out,
                        message = out.message.ifBlank { if (out.isCorrect) "Correct answer!" else "Incorrect answer." },
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, error = err.localizedMessage) }
            }
        }
    }

    fun advanceToNextQuestion() {
        _state.update { s ->
            val nextIdx = (s.questionIndex + 1).coerceAtMost((s.questions.size - 1).coerceAtLeast(0))
            s.copy(questionIndex = nextIdx, lastAnswerOutcome = null, message = null, error = null)
        }
    }

    fun watchAdTier(activity: Activity, tier: String) {
        val uid = authRepo.currentUser?.uid ?: return
        val s = _state.value
        if (!s.progress.quizDone) {
            _state.update { it.copy(error = "Complete today's Daily Quiz first to unlock ad rewards.") }
            return
        }
        if (s.progress.blocked) {
            _state.update { it.copy(error = "Daily ad rewards are restricted on this account.") }
            return
        }
        val cooldown = if (tier == "high") s.highCooldownSec else s.lowCooldownSec
        if (cooldown > 0) {
            _state.update { it.copy(error = "Please wait ${cooldown}s before watching another ad.") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            val nonceRes = repo.issueAdNonce(tier)
            val nonce = nonceRes.getOrNull()
            if (nonce == null) {
                _state.update { it.copy(busy = false, error = nonceRes.exceptionOrNull()?.localizedMessage) }
                return@launch
            }
            _state.update { it.copy(busy = false) }
            if (tier == "high") {
                adMob.showHighRewarded(
                    activity = activity,
                    uid = uid,
                    nonce = nonce,
                    onEarnedReward = {
                        _state.update {
                            it.copy(
                                pendingSsvVerification = true,
                                message = "Ad completed! Waiting for AdMob server-side verification...",
                            )
                        }
                    },
                    onDismissed = { adMob.preloadHighRewarded(activity.applicationContext) },
                    onFailed = { msg -> _state.update { it.copy(error = msg) } },
                )
            } else {
                adMob.showLowRewardedInterstitial(
                    activity = activity,
                    uid = uid,
                    nonce = nonce,
                    onEarnedReward = {
                        _state.update {
                            it.copy(
                                pendingSsvVerification = true,
                                message = "Ad completed! Waiting for AdMob server-side verification...",
                            )
                        }
                    },
                    onDismissed = { adMob.preloadLowRewardedInterstitial(activity.applicationContext) },
                    onFailed = { msg -> _state.update { it.copy(error = msg) } },
                )
            }
        }
    }

    fun claimBonusTask(taskId: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.claimBonusTask(taskId)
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

    private fun startCooldownTicker() {
        viewModelScope.launch {
            while (true) {
                refreshCooldowns()
                delay(1000L)
            }
        }
    }

    private fun refreshCooldowns() {
        val s = _state.value
        val lastAt = s.progress.lastAdAt
        if (lastAt <= 0L) {
            if (s.highCooldownSec != 0 || s.lowCooldownSec != 0) {
                _state.update { it.copy(highCooldownSec = 0, lowCooldownSec = 0) }
            }
            return
        }
        val elapsedSec = ((System.currentTimeMillis() - lastAt) / 1000L).toInt().coerceAtLeast(0)
        val highRem = (s.adTiers.high.cooldownSeconds - elapsedSec).coerceAtLeast(0)
        val lowRem = (s.adTiers.low.cooldownSeconds - elapsedSec).coerceAtLeast(0)
        if (highRem != s.highCooldownSec || lowRem != s.lowCooldownSec) {
            _state.update { it.copy(highCooldownSec = highRem, lowCooldownSec = lowRem) }
        }
    }
}

package com.indxff.user

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.indxff.core.BuildConfig as CoreBuildConfig
import com.indxff.core.data.Repos
import com.indxff.core.model.*
import com.indxff.core.util.Dates
import com.indxff.user.ads.AdManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DailyViewModel(app: Application) : AndroidViewModel(app) {
    private val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    private val date = Dates.todayIst()
    private val lazily = SharingStarted.WhileSubscribed(5000)

    val tiers = Repos.daily.tiers().stateIn(viewModelScope, lazily, AdTiersConfig())
    val quizCfg = Repos.daily.quizConfig().stateIn(viewModelScope, lazily, DailyQuizConfig())
    val state = Repos.daily.state(uid, date).stateIn(viewModelScope, lazily, DailyState())
    val history = Repos.daily.history(uid, date).stateIn(viewModelScope, lazily, emptyList())
    val blocked = Repos.daily.blocked(uid).stateIn(viewModelScope, lazily, false)

    val questions = MutableStateFlow<List<QuizQuestionPublic>>(emptyList())
    val loadingQuiz = MutableStateFlow(true)
    val quizError = MutableStateFlow<String?>(null)
    val lastAnswer = MutableStateFlow<AnswerResult?>(null)
    val submitting = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    val adBusy = MutableStateFlow(false)

    init { loadQuiz() }

    fun loadQuiz() {
        loadingQuiz.value = true; quizError.value = null
        viewModelScope.launch {
            Repos.daily.loadQuiz(uid).fold(
                { questions.value = it; loadingQuiz.value = false },
                { quizError.value = it.message ?: "Could not load the quiz."; loadingQuiz.value = false },
            )
        }
    }

    fun submit(qid: String, answer: String) {
        if (submitting.value) return
        submitting.value = true
        viewModelScope.launch {
            Repos.daily.submitAnswer(uid, qid, answer).fold(
                { lastAnswer.value = it },
                { message.value = it.message ?: "Could not check the answer." },
            )
            submitting.value = false
        }
    }

    fun clearAnswer() { lastAnswer.value = null }

    fun watch(activity: Activity, tierKey: String) {
        if (adBusy.value) return
        adBusy.value = true
        viewModelScope.launch {
            val nonce = if (CoreBuildConfig.USE_CLOUD_FUNCTIONS) runCatching { Repos.daily.createNonce(uid, tierKey) }.getOrNull() else "local"
            if (nonce == null) { message.value = "Could not prepare the ad. Please try again."; adBusy.value = false; return@launch }
            AdManager.show(
                activity, tierKey, uid, nonce,
                onEarned = {
                    if (CoreBuildConfig.USE_CLOUD_FUNCTIONS) {
                        message.value = "Verifying your reward... it will appear in a few seconds."
                    } else viewModelScope.launch {
                        Repos.daily.creditAdLocal(uid, tierKey, tiers.value).fold(
                            { message.value = "🎉 ₹${if (it % 1.0 == 0.0) it.toLong() else it} added to your Main Balance!" },
                            { message.value = it.message },
                        )
                    }
                },
                onClosed = { earned -> adBusy.value = false; if (!earned) message.value = "Watch the full video to earn the reward." },
                onError = { adBusy.value = false; message.value = it },
            )
        }
    }

    fun claimBonus(task: BonusTask) {
        viewModelScope.launch {
            Repos.daily.claimBonus(uid, task).fold(
                { message.value = "🎉 Bonus ₹${if (it % 1.0 == 0.0) it.toLong() else it} added!" },
                { message.value = it.message },
            )
        }
    }

    fun clearMessage() { message.value = null }
}

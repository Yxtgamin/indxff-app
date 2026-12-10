package com.indxff.user.vm

import com.indxff.core.model.AdRewardLogEntry
import com.indxff.core.model.AdTiersConfig
import com.indxff.core.model.DailyProgress
import com.indxff.core.model.DailyQuizConfig
import com.indxff.core.model.QuizQuestionPublic
import com.indxff.user.ads.AdMobAvailabilityState
import com.indxff.user.data.QuizAnswerOutcome

data class DailyTasksUiState(
    val dateKey: String = "",
    val adTiers: AdTiersConfig = AdTiersConfig(),
    val quizConfig: DailyQuizConfig = DailyQuizConfig(),
    val progress: DailyProgress = DailyProgress(),
    val adRewards: List<AdRewardLogEntry> = emptyList(),
    val questions: List<QuizQuestionPublic> = emptyList(),
    val questionIndex: Int = 0,
    val lastAnswerOutcome: QuizAnswerOutcome? = null,
    val quizLoading: Boolean = false,
    val adAvailability: AdMobAvailabilityState = AdMobAvailabilityState(),
    val highCooldownSec: Int = 0,
    val lowCooldownSec: Int = 0,
    val pendingSsvVerification: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
) {
    val currentQuestion: QuizQuestionPublic?
        get() = questions.getOrNull(questionIndex)
}

package com.indxff.user.ui.dailytasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.indxff.core.model.QuestionType
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.DailyTasksUiState

@Composable
fun DailyQuizSection(
    uiState: DailyTasksUiState,
    onSubmitAnswer: (questionId: String, answer: String) -> Unit,
    onNextQuestion: () -> Unit,
    onRetryLoadQuiz: () -> Unit,
) {
    if (uiState.progress.quizDone) {
        IndxffCard(accentBorder = true) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = IndxffColors.SuccessGreen)
                Column {
                    Text("Daily Quiz Completed", fontWeight = FontWeight.Bold, color = IndxffColors.SuccessGreen)
                    Text(
                        text = "Score: ${uiState.progress.correct}/${uiState.progress.answered}. Ad rewards unlocked for today!",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        return
    }

    if (uiState.quizLoading) {
        IndxffCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text("Loading today's Daily Quiz...")
            }
        }
        return
    }

    val question = uiState.currentQuestion
    if (question == null) {
        IndxffCard {
            Text("Daily Quiz Unavailable", fontWeight = FontWeight.Bold)
            Text(
                text = "Quiz questions load once Cloud Functions are connected on Firebase.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onRetryLoadQuiz) { Text("Reload Quiz") }
        }
        return
    }

    var selectedAnswer by rememberSaveable(question.id) { mutableStateOf("") }
    val outcome = uiState.lastAnswerOutcome

    IndxffCard(accentBorder = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Question ${uiState.questionIndex + 1} of ${uiState.questions.size}",
                style = MaterialTheme.typography.labelLarge,
                color = IndxffColors.ElectricBlue,
                fontWeight = FontWeight.Bold,
            )
            if (question.category.isNotBlank()) {
                Text(question.category, style = MaterialTheme.typography.labelSmall, color = IndxffColors.MetallicGold)
            }
        }

        Text(text = question.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

        if (question.type == QuestionType.MCQ && question.options.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                question.options.forEach { opt ->
                    val chosen = selectedAnswer == opt
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = outcome == null) { selectedAnswer = opt },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (chosen) IndxffColors.ElectricBlue else MaterialTheme.colorScheme.outline,
                        ),
                        color = if (chosen) IndxffColors.ElectricBlue.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = chosen,
                                enabled = outcome == null,
                                onClick = { selectedAnswer = opt },
                            )
                            Text(opt, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = selectedAnswer,
                onValueChange = { if (outcome == null) selectedAnswer = it },
                label = { Text(if (question.type == QuestionType.MATH_AUTO) "Enter Numeric Answer" else "Type Your Answer") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (question.type == QuestionType.MATH_AUTO) KeyboardType.Number else KeyboardType.Text,
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (outcome != null) {
            Text(
                text = if (outcome.isCorrect) "Correct! +${outcome.pointsAwarded.toLong()} pts" else "Not quite right.",
                color = if (outcome.isCorrect) IndxffColors.SuccessGreen else IndxffColors.DangerRed,
                fontWeight = FontWeight.Bold,
            )
            if (outcome.explanation.isNotBlank()) {
                Text(outcome.explanation, style = MaterialTheme.typography.bodySmall)
            }
            if (!outcome.quizDone && uiState.questionIndex < uiState.questions.lastIndex) {
                Button(onClick = onNextQuestion, modifier = Modifier.fillMaxWidth()) {
                    Text("Next Question")
                }
            }
        } else {
            IndxffGradientButton(
                text = if (uiState.busy) "Checking..." else "Submit Answer",
                enabled = !uiState.busy && selectedAnswer.isNotBlank(),
                onClick = { onSubmitAnswer(question.id, selectedAnswer) },
            )
        }
    }
}

package com.barcelonaspanish.tutor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.barcelonaspanish.tutor.data.local.LessonDayEntity
import com.barcelonaspanish.tutor.data.local.QuestionAttemptEntity
import com.barcelonaspanish.tutor.ui.theme.AlmondSurface
import com.barcelonaspanish.tutor.ui.theme.HairlineBorder
import com.barcelonaspanish.tutor.ui.theme.PaperWhite
import com.barcelonaspanish.tutor.ui.theme.RustError
import com.barcelonaspanish.tutor.ui.theme.RustErrorSoft
import com.barcelonaspanish.tutor.ui.theme.SageCorrect
import com.barcelonaspanish.tutor.ui.theme.SageCorrectSoft
import com.barcelonaspanish.tutor.ui.viewmodel.LessonUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyLessonScreen(
    day: LessonDayEntity?,
    attempts: List<QuestionAttemptEntity>,
    uiState: LessonUiState,
    onRetryLoad: () -> Unit,
    onAnswerChange: (String) -> Unit,
    onAppendAccent: (String) -> Unit,
    onSubmitAnswer: (QuestionAttemptEntity) -> Unit,
    onNextQuestion: (List<QuestionAttemptEntity>) -> Unit,
    onPauseAndExit: (Boolean) -> Unit,
    onLessonCompletedNavigate: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showGrammarNote by remember { mutableStateOf(true) }
    var showPauseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.completedDayReadyForResults) {
        val completedDay = uiState.completedDayReadyForResults
        if (completedDay != null) {
            onLessonCompletedNavigate(completedDay)
        }
    }

    val currentQuestion = attempts.firstOrNull { it.questionIndex == uiState.currentQuestionIndex }
    val accentChars = listOf("á", "é", "í", "ó", "ú", "ü", "ñ", "¿", "¡")

    if (showPauseDialog) {
        AlertDialog(
            onDismissRequest = { showPauseDialog = false },
            title = { Text("Pause today's lesson?") },
            text = {
                Text(
                    "Your answers so far are saved locally. You can resume Day ${uiState.dayNumber} later without losing progress."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPauseDialog = false
                        onPauseAndExit(false)
                    }
                ) {
                    Text("Save & Pause")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showPauseDialog = false }) {
                        Text("Continue")
                    }
                    if (uiState.dayNumber < 30) {
                        TextButton(
                            onClick = {
                                showPauseDialog = false
                                onPauseAndExit(true)
                            }
                        ) {
                            Text("Pause & Skip Day")
                        }
                    }
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DAY ${uiState.dayNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = day?.title ?: "Preparing lesson...",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                TextButton(onClick = { showPauseDialog = true }) {
                    Text("Pause")
                }
            }

            // Progress indicator (1 of 5)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Question ${uiState.currentQuestionIndex} of 5",
                        style = MaterialTheme.typography.labelLarge
                    )
                    val answeredCount = attempts.count { it.learnerAnswer != null }
                    Text(
                        text = "$answeredCount / 5 marked",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                LinearProgressIndicator(
                    progress = { (uiState.currentQuestionIndex / 5f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = AlmondSurface
                )
            }

            if (uiState.isLoadingLesson) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaperWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Preparing Day ${uiState.dayNumber}'s five questions...",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                return@Column
            }

            if (uiState.loadError != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RustErrorSoft,
                    border = BorderStroke(1.dp, RustError.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Could not load lesson",
                            style = MaterialTheme.typography.titleMedium,
                            color = RustError
                        )
                        Text(
                            text = uiState.loadError,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Button(
                            onClick = onRetryLoad,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Retry")
                        }
                    }
                }
                return@Column
            }

            // Short grammar explanation
            if (!day?.grammarExplanation.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlmondSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Today's grammar note",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(onClick = { showGrammarNote = !showGrammarNote }) {
                                Text(if (showGrammarNote) "Hide" else "Show")
                            }
                        }
                        if (showGrammarNote) {
                            Text(
                                text = day?.grammarExplanation.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }

            // Active single question
            if (currentQuestion != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaperWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Translate into natural Spanish (Spain):",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = currentQuestion.englishPrompt,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        if (currentQuestion.contextNote.isNotBlank()) {
                            Text(
                                text = "Context: ${currentQuestion.contextNote}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        HorizontalDivider(color = HairlineBorder)

                        // Quick Spanish accent bar (wraps cleanly, zero horizontal scrolling)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            accentChars.forEach { ch ->
                                OutlinedButton(
                                    onClick = { onAppendAccent(ch) },
                                    enabled = uiState.lastMarking == null && !uiState.isSubmitting,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text(
                                        text = ch,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = uiState.answerInput,
                            onValueChange = onAnswerChange,
                            enabled = uiState.lastMarking == null && !uiState.isSubmitting,
                            label = { Text("Your Spanish answer") },
                            placeholder = { Text("Write your translation here...") },
                            minLines = 3,
                            maxLines = 5,
                            textStyle = MaterialTheme.typography.bodyLarge,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PaperWhite,
                                unfocusedContainerColor = PaperWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (uiState.submitError != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RustErrorSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = uiState.submitError,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RustError
                                    )
                                }
                            }
                        }

                        if (uiState.lastMarking == null) {
                            Button(
                                onClick = { onSubmitAnswer(currentQuestion) },
                                enabled = !uiState.isSubmitting && uiState.answerInput.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (uiState.isSubmitting) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (uiState.submitError != null) "Retry marking" else "Submit answer",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Marking feedback panel (shown only after submission)
            val marking = uiState.lastMarking
            if (marking != null) {
                val isCorrect = marking.correct
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCorrect) SageCorrectSoft else RustErrorSoft,
                    border = BorderStroke(
                        1.dp,
                        (if (isCorrect) SageCorrect else RustError).copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isCorrect) "Correct (${marking.score}/1)" else "Needs correction (0/1)",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (isCorrect) SageCorrect else RustError
                            )
                            Text(
                                text = marking.grammarPoint,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        if (marking.correctedAnswer.isNotBlank() &&
                            !marking.correctedAnswer.equals(marking.learnerAnswer.trim(), ignoreCase = false)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Corrected Spanish:",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = marking.correctedAnswer,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = marking.explanation,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (marking.optionalNaturalAlternative.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Natural option in Spain:",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = marking.optionalNaturalAlternative,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = { onNextQuestion(attempts) },
                            enabled = !uiState.isFinalizing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            if (uiState.isFinalizing) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = if (uiState.currentQuestionIndex < 5) {
                                        "Next question (${uiState.currentQuestionIndex + 1} of 5)"
                                    } else {
                                        "Finish & view results"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

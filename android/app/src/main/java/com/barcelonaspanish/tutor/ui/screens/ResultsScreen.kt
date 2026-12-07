package com.barcelonaspanish.tutor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.barcelonaspanish.tutor.ui.theme.SageCorrect

@Composable
fun ResultsScreen(
    day: LessonDayEntity?,
    attempts: List<QuestionAttemptEntity>,
    onBackHome: () -> Unit,
    onOpenProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Day ${day?.dayNumber ?: ""} Results",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = day?.title.orEmpty(),
                style = MaterialTheme.typography.titleMedium
            )

            // Score summary
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PaperWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (day?.scoreVerified == true && day.score != null) {
                            "Score: ${day.score} / 5"
                        } else {
                            "Completed topic (prior score unverified)"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (!day?.overallFeedback.isNullOrBlank()) {
                        Text(
                            text = day?.overallFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    if (!day?.strengthsJoined.isNullOrBlank()) {
                        HorizontalDivider(color = HairlineBorder)
                        Text(
                            text = "Strengths",
                            style = MaterialTheme.typography.titleMedium
                        )
                        day?.strengthsJoined.orEmpty().lines().filter { it.isNotBlank() }.forEach { line ->
                            Text(text = "• $line", style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    if (!day?.mistakesSummaryJoined.isNullOrBlank()) {
                        HorizontalDivider(color = HairlineBorder)
                        Text(
                            text = "Mistakes to note",
                            style = MaterialTheme.typography.titleMedium
                        )
                        day?.mistakesSummaryJoined.orEmpty().lines().filter { it.isNotBlank() }.forEach { line ->
                            Text(text = "• $line", style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    if (!day?.topicsToPractiseJoined.isNullOrBlank()) {
                        HorizontalDivider(color = HairlineBorder)
                        Text(
                            text = "Topics to practise again",
                            style = MaterialTheme.typography.titleMedium
                        )
                        day?.topicsToPractiseJoined.orEmpty().lines().filter { it.isNotBlank() }.forEach { line ->
                            Text(text = "• $line", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            // Five individual answers
            if (attempts.isNotEmpty()) {
                Text(
                    text = "Question-by-question review",
                    style = MaterialTheme.typography.titleLarge
                )

                attempts.sortedBy { it.questionIndex }.forEach { item ->
                    val isRight = item.isCorrect == true
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AlmondSurface,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Question ${item.questionIndex}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = if (isRight) "1 / 1" else "0 / 1",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isRight) SageCorrect else RustError,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = item.englishPrompt,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                text = "Your answer: ${item.learnerAnswer.orEmpty()}",
                                style = MaterialTheme.typography.bodyLarge
                            )

                            if (!item.correctedAnswer.isNullOrBlank() &&
                                !item.correctedAnswer.equals(item.learnerAnswer?.trim(), ignoreCase = false)
                            ) {
                                Text(
                                    text = "Corrected: ${item.correctedAnswer}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SageCorrect
                                )
                            }

                            if (!item.explanation.isNullOrBlank()) {
                                Text(
                                    text = item.explanation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (!item.optionalNaturalAlternative.isNullOrBlank()) {
                                Text(
                                    text = "Natural Spain phrasing: ${item.optionalNaturalAlternative}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenProgress,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Progress")
                }
                Button(
                    onClick = onBackHome,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Home")
                }
            }
        }
    }
}

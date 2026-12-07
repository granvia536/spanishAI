package com.barcelonaspanish.tutor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.barcelonaspanish.tutor.data.CourseCurriculum
import com.barcelonaspanish.tutor.data.local.LessonStatus
import com.barcelonaspanish.tutor.ui.theme.AlmondSurface
import com.barcelonaspanish.tutor.ui.theme.HairlineBorder
import com.barcelonaspanish.tutor.ui.theme.PaperWhite
import com.barcelonaspanish.tutor.ui.viewmodel.ConnectionUiState
import com.barcelonaspanish.tutor.ui.viewmodel.TutorHomeSummary

@Composable
fun HomeScreen(
    summary: TutorHomeSummary,
    connectionState: ConnectionUiState,
    onStartLesson: (Int) -> Unit,
    onOpenProgress: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDayNumber = summary.preferences.activeDayNumber
    val activeDay = summary.activeDay
    val curriculumDay = CourseCurriculum.forDay(activeDayNumber)
    val isResuming = activeDay?.status == LessonStatus.IN_PROGRESS && activeDay.answeredCount in 1..4

    val completedCount = summary.completedCount
    val completionFraction = (completedCount / 30f).coerceIn(0f, 1f)
    val lastScored = summary.lastScoredDay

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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Castellano Diario",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Upper A2 → B1 · Everyday Spanish for Barcelona",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Today's lesson panel
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PaperWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "DAY $activeDayNumber OF 30",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = activeDay?.title ?: curriculumDay.title,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = activeDay?.objective ?: curriculumDay.objective,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "5 translation questions · ~5 minutes · marked by AI tutor",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { onStartLesson(activeDayNumber) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = if (isResuming) {
                                "Resume today's lesson (${activeDay?.answeredCount ?: 0}/5 done)"
                            } else {
                                "Start today's lesson"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (connectionState.errorMessage != null || connectionState.health?.aiConfigured == false) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = connectionState.errorMessage
                                    ?: "AI key not configured on backend",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text("Settings")
                            }
                        }
                    }
                }
            }

            // Progress summary
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AlmondSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Course progress",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "$completedCount / 30 days",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    LinearProgressIndicator(
                        progress = { completionFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = PaperWhite
                    )

                    HorizontalDivider(color = HairlineBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Last score",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = if (lastScored != null) {
                                    "Day ${lastScored.dayNumber}: ${lastScored.score}/5"
                                } else {
                                    "No verified score yet"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "Completion",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = "${(completionFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    val partialDay = summary.allDays.firstOrNull {
                        it.status == LessonStatus.PARTIAL_HISTORICAL
                    }
                    if (partialDay != null) {
                        Text(
                            text = "Note: Day ${partialDay.dayNumber} has ${partialDay.answeredCount} answered questions (3 uncompleted).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Focus areas adapted for today
            if (summary.weakAreas.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaperWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Areas being reinforced",
                            style = MaterialTheme.typography.titleMedium
                        )
                        summary.weakAreas.take(4).forEach { area ->
                            Text(
                                text = "• ${area.topic}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenProgress,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .height(46.dp)
                        ) {
                            Text("View full progress")
                        }
                    }
                }
            }
        }
    }
}

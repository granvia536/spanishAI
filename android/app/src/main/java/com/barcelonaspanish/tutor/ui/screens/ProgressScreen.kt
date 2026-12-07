package com.barcelonaspanish.tutor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.barcelonaspanish.tutor.data.local.LessonDayEntity
import com.barcelonaspanish.tutor.data.local.LessonStatus
import com.barcelonaspanish.tutor.ui.theme.AlmondSurface
import com.barcelonaspanish.tutor.ui.theme.AmberNotice
import com.barcelonaspanish.tutor.ui.theme.HairlineBorder
import com.barcelonaspanish.tutor.ui.theme.MutedInk
import com.barcelonaspanish.tutor.ui.theme.PaperWhite
import com.barcelonaspanish.tutor.ui.theme.RustError
import com.barcelonaspanish.tutor.ui.theme.SageCorrect
import com.barcelonaspanish.tutor.ui.viewmodel.TutorHomeSummary
import java.util.Locale

@Composable
fun ProgressScreen(
    summary: TutorHomeSummary,
    onOpenDayResults: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val avg = summary.averageVerifiedScore
    val avgDisplay = if (avg != null) String.format(Locale.US, "%.1f / 5", avg) else "—"

    val strongTopics = summary.allDays
        .filter { it.status == LessonStatus.COMPLETED && it.scoreVerified && (it.score ?: 0) >= 4 }
        .map { "Day ${it.dayNumber}: ${it.title} (${it.score}/5)" }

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
                text = "Learning Progress",
                style = MaterialTheme.typography.headlineMedium
            )

            // Key numbers
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PaperWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Completed", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "${summary.completedCount} / 30",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "Verified avg", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = avgDisplay,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(text = "Next up", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "Day ${summary.preferences.activeDayNumber}",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            }

            // Grammar strengths
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AlmondSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "Grammar strengths", style = MaterialTheme.typography.titleMedium)
                    if (strongTopics.isEmpty()) {
                        Text(
                            text = "Complete scored lessons to track strengths.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        strongTopics.forEach { item ->
                            Text(
                                text = "• $item",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }

            // Weak grammar areas
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PaperWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Weak grammar areas", style = MaterialTheme.typography.titleMedium)
                    if (summary.weakAreas.isEmpty()) {
                        Text(
                            text = "No recurring weak areas recorded.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        summary.weakAreas.forEach { area ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "• ${area.topic}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = area.note,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // History of previous mistakes
            if (summary.mistakeAttempts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaperWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "History of previous mistakes",
                            style = MaterialTheme.typography.titleMedium
                        )
                        summary.mistakeAttempts.take(10).forEachIndexed { idx, attempt ->
                            if (idx > 0) HorizontalDivider(color = HairlineBorder)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Day ${attempt.dayNumber} · ${attempt.grammarPoint}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "Your answer: ${attempt.learnerAnswer.orEmpty()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RustError
                                )
                                if (!attempt.correctedAnswer.isNullOrBlank()) {
                                    Text(
                                        text = "Correction: ${attempt.correctedAnswer}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = SageCorrect,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (!attempt.explanation.isNullOrBlank()) {
                                    Text(
                                        text = attempt.explanation,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Day-by-day 30-day schedule
            Text(
                text = "30-day course log",
                style = MaterialTheme.typography.titleLarge
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PaperWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    summary.allDays.forEachIndexed { index, day ->
                        if (index > 0) HorizontalDivider(color = HairlineBorder)
                        DayProgressRow(
                            day = day,
                            isCurrent = day.dayNumber == summary.preferences.activeDayNumber,
                            onClick = {
                                if (day.status != LessonStatus.NOT_STARTED) {
                                    onOpenDayResults(day.dayNumber)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayProgressRow(
    day: LessonDayEntity,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val statusText = when {
        day.status == LessonStatus.COMPLETED && day.scoreVerified && day.score != null ->
            "${day.score}/5"
        day.status == LessonStatus.COMPLETED ->
            "Done (unverified)"
        day.status == LessonStatus.PARTIAL_HISTORICAL ->
            "Partial (${day.answeredCount}/5)"
        day.status == LessonStatus.IN_PROGRESS ->
            "In progress (${day.answeredCount}/5)"
        isCurrent ->
            "Up next"
        else ->
            "Upcoming"
    }

    val statusColor = when {
        day.status == LessonStatus.COMPLETED && day.scoreVerified -> SageCorrect
        day.status == LessonStatus.COMPLETED -> MutedInk
        day.status == LessonStatus.PARTIAL_HISTORICAL || day.status == LessonStatus.IN_PROGRESS -> AmberNotice
        isCurrent -> MaterialTheme.colorScheme.primary
        else -> MutedInk
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = day.status != LessonStatus.NOT_STARTED, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = "Day ${day.dayNumber} · ${day.title}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = day.phase,
                style = MaterialTheme.typography.labelMedium
            )
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelLarge,
            color = statusColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

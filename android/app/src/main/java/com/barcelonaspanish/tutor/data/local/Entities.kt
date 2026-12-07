package com.barcelonaspanish.tutor.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object LessonStatus {
    const val NOT_STARTED = "NOT_STARTED"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val COMPLETED = "COMPLETED"
    const val PARTIAL_HISTORICAL = "PARTIAL_HISTORICAL"
}

@Entity(tableName = "lesson_days")
data class LessonDayEntity(
    @PrimaryKey val dayNumber: Int,
    val title: String,
    val phase: String,
    val objective: String,
    val grammarExplanation: String,
    val status: String,
    val score: Int?,
    val scoreVerified: Boolean,
    val answeredCount: Int,
    val strengthsJoined: String,
    val mistakesSummaryJoined: String,
    val topicsToPractiseJoined: String,
    val overallFeedback: String,
    val dateCompletedIso: String?
)

@Entity(
    tableName = "question_attempts",
    indices = [Index(value = ["dayNumber", "questionIndex"], unique = true)]
)
data class QuestionAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayNumber: Int,
    val questionIndex: Int,
    val englishPrompt: String,
    val grammarPoint: String,
    val contextNote: String,
    val learnerAnswer: String?,
    val correctedAnswer: String?,
    val explanation: String?,
    val optionalNaturalAlternative: String?,
    val isCorrect: Boolean?,
    val score: Int?,
    val errorCategory: String?,
    val answeredAtIso: String?
)

@Entity(tableName = "weak_areas")
data class WeakAreaEntity(
    @PrimaryKey val topic: String,
    val note: String,
    val occurrenceCount: Int,
    val isActive: Boolean,
    val lastSeenIso: String
)

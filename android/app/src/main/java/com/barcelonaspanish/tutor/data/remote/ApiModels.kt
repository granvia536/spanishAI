package com.barcelonaspanish.tutor.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HealthResponse(
    val ok: Boolean,
    val service: String = "",
    val aiConfigured: Boolean = false,
    val model: String = "",
    val authRequired: Boolean = false,
    val timestamp: String = ""
)

@Serializable
data class ApiErrorResponse(
    val error: String = "Request failed.",
    val code: String = "UNKNOWN_ERROR",
    val retryable: Boolean = true
)

@Serializable
data class GenerateLessonRequest(
    val dayNumber: Int,
    val completedHistorySummary: String,
    val weakAreas: List<String>,
    val recurringErrors: List<String>,
    val previousQuestionsAsked: List<String>
)

@Serializable
data class GeneratedQuestionDto(
    val index: Int,
    @SerialName("english_prompt") val englishPrompt: String,
    @SerialName("grammar_point") val grammarPoint: String,
    @SerialName("context_note") val contextNote: String
)

@Serializable
data class GeneratedLessonResponse(
    @SerialName("day_number") val dayNumber: Int,
    @SerialName("lesson_title") val lessonTitle: String,
    @SerialName("grammar_objective") val grammarObjective: String,
    @SerialName("grammar_explanation") val grammarExplanation: String,
    val questions: List<GeneratedQuestionDto>
)

@Serializable
data class MarkAnswerRequest(
    val dayNumber: Int,
    val lessonTitle: String,
    val lessonObjective: String,
    val grammarExplanation: String,
    val questionIndex: Int,
    val englishPrompt: String,
    val grammarPoint: String,
    val learnerAnswer: String,
    val learningHistorySummary: String,
    val weakAreas: List<String>,
    val recurringErrors: List<String>
)

@Serializable
data class MarkingResultResponse(
    val correct: Boolean,
    val score: Int,
    @SerialName("learner_answer") val learnerAnswer: String,
    @SerialName("corrected_answer") val correctedAnswer: String,
    val explanation: String,
    @SerialName("grammar_point") val grammarPoint: String,
    @SerialName("optional_natural_alternative") val optionalNaturalAlternative: String = "",
    @SerialName("next_question_allowed") val nextQuestionAllowed: Boolean = true,
    @SerialName("error_category") val errorCategory: String = "none"
)

@Serializable
data class SummaryAttemptDto(
    val questionIndex: Int,
    val englishPrompt: String,
    val learnerAnswer: String,
    val correctedAnswer: String,
    val correct: Boolean,
    val grammarPoint: String,
    val explanation: String
)

@Serializable
data class LessonSummaryRequest(
    val dayNumber: Int,
    val lessonTitle: String,
    val totalScore: Int,
    val attempts: List<SummaryAttemptDto>,
    val weakAreas: List<String>
)

@Serializable
data class LessonSummaryResponse(
    val strengths: List<String>,
    @SerialName("mistakes_summary") val mistakesSummary: List<String>,
    @SerialName("topics_to_practise") val topicsToPractise: List<String>,
    @SerialName("overall_feedback") val overallFeedback: String
)

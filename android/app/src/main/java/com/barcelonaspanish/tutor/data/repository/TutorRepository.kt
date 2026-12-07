package com.barcelonaspanish.tutor.data.repository

import com.barcelonaspanish.tutor.data.CourseCurriculum
import com.barcelonaspanish.tutor.data.local.LessonDayEntity
import com.barcelonaspanish.tutor.data.local.LessonStatus
import com.barcelonaspanish.tutor.data.local.QuestionAttemptEntity
import com.barcelonaspanish.tutor.data.local.SeedData
import com.barcelonaspanish.tutor.data.local.SettingsRepository
import com.barcelonaspanish.tutor.data.local.TutorDao
import com.barcelonaspanish.tutor.data.local.UserPreferences
import com.barcelonaspanish.tutor.data.local.WeakAreaEntity
import com.barcelonaspanish.tutor.data.remote.GenerateLessonRequest
import com.barcelonaspanish.tutor.data.remote.HealthResponse
import com.barcelonaspanish.tutor.data.remote.LessonSummaryRequest
import com.barcelonaspanish.tutor.data.remote.MarkAnswerRequest
import com.barcelonaspanish.tutor.data.remote.MarkingResultResponse
import com.barcelonaspanish.tutor.data.remote.SummaryAttemptDto
import com.barcelonaspanish.tutor.data.remote.TutorApiClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class ExportedHistoryPayload(
    val exportedAt: String,
    val activeDayNumber: Int,
    val lessonDays: List<ExportedDay>,
    val questionAttempts: List<ExportedAttempt>,
    val weakAreas: List<ExportedWeakArea>
)

@Serializable
data class ExportedDay(
    val dayNumber: Int,
    val title: String,
    val status: String,
    val score: Int?,
    val scoreVerified: Boolean,
    val answeredCount: Int,
    val dateCompleted: String?,
    val feedback: String
)

@Serializable
data class ExportedAttempt(
    val dayNumber: Int,
    val questionIndex: Int,
    val englishPrompt: String,
    val learnerAnswer: String?,
    val correctedAnswer: String?,
    val isCorrect: Boolean?,
    val grammarPoint: String,
    val explanation: String?
)

@Serializable
data class ExportedWeakArea(
    val topic: String,
    val note: String,
    val occurrenceCount: Int
)

class TutorRepository(
    private val dao: TutorDao,
    private val settings: SettingsRepository
) {
    private val seedMutex = Mutex()

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            if (dao.countLessonDays() == 0) {
                dao.upsertLessonDays(SeedData.buildInitialLessonDays())
                dao.upsertAttempts(SeedData.buildInitialAttempts())
                dao.upsertWeakAreas(SeedData.buildInitialWeakAreas())
            }
        }
    }

    val preferencesFlow: Flow<UserPreferences> = settings.preferencesFlow
    val allLessonDaysFlow: Flow<List<LessonDayEntity>> = dao.observeAllLessonDays()
    val activeWeakAreasFlow: Flow<List<WeakAreaEntity>> = dao.observeActiveWeakAreas()
    val mistakeAttemptsFlow: Flow<List<QuestionAttemptEntity>> = dao.observeMistakeAttempts()
    val allAnsweredAttemptsFlow: Flow<List<QuestionAttemptEntity>> = dao.observeAllAnsweredAttempts()

    fun observeLessonDay(dayNumber: Int): Flow<LessonDayEntity?> = dao.observeLessonDay(dayNumber)
    fun observeAttemptsForDay(dayNumber: Int): Flow<List<QuestionAttemptEntity>> = dao.observeAttemptsForDay(dayNumber)

    suspend fun checkHealth(
        customUrl: String? = null
    ): Result<HealthResponse> = runCatching {
        val url = customUrl ?: settings.getSnapshot().backendBaseUrl
        TutorApiClient.createService(url).getHealth()
    }.recoverCatching { throw TutorApiClient.mapException(it) }

    suspend fun startOrResumeLesson(dayNumber: Int): Result<LessonDayEntity> = runCatching {
        ensureSeeded()
        val existingDay = dao.getLessonDay(dayNumber)
        val existingAttempts = dao.getAttemptsForDay(dayNumber)

        // Resume existing 5-question lesson stored locally without losing progress
        if (existingDay != null &&
            existingAttempts.size == 5 &&
            existingDay.status != LessonStatus.NOT_STARTED
        ) {
            return@runCatching existingDay
        }

        val prefs = settings.getSnapshot()
        val allDays = dao.getAllLessonDays()
        val weakAreas = dao.getActiveWeakAreas()
        val mistakes = dao.getAllAnsweredAttempts().filter { it.isCorrect == false }
        val askedPrompts = dao.getAllAskedEnglishPrompts()

        val historySummary = buildHistorySummary(allDays, mistakes)
        val recurringErrors = mistakes.takeLast(12).map {
            "Day ${it.dayNumber}: '${it.learnerAnswer}' -> '${it.correctedAnswer}' (${it.grammarPoint})"
        }

        val api = TutorApiClient.createService(prefs.backendBaseUrl)
        val generated = api.generateLesson(
            authorization = TutorApiClient.formatAuthHeader(prefs.bearerToken),
            request = GenerateLessonRequest(
                dayNumber = dayNumber,
                completedHistorySummary = historySummary,
                weakAreas = weakAreas.map { "${it.topic}: ${it.note}" },
                recurringErrors = recurringErrors,
                previousQuestionsAsked = askedPrompts
            )
        )

        if (generated.questions.size != 5) {
            throw IllegalStateException("Lesson did not contain exactly 5 questions.")
        }

        val curriculum = CourseCurriculum.forDay(dayNumber)
        val updatedDay = (existingDay ?: LessonDayEntity(
            dayNumber = dayNumber,
            title = curriculum.title,
            phase = curriculum.phase,
            objective = curriculum.objective,
            grammarExplanation = "",
            status = LessonStatus.IN_PROGRESS,
            score = null,
            scoreVerified = false,
            answeredCount = 0,
            strengthsJoined = "",
            mistakesSummaryJoined = "",
            topicsToPractiseJoined = "",
            overallFeedback = "",
            dateCompletedIso = null
        )).copy(
            title = generated.lessonTitle,
            objective = generated.grammarObjective,
            grammarExplanation = generated.grammarExplanation,
            status = LessonStatus.IN_PROGRESS,
            answeredCount = 0,
            score = null,
            scoreVerified = false
        )

        val attemptEntities = generated.questions.sortedBy { it.index }.map { q ->
            QuestionAttemptEntity(
                dayNumber = dayNumber,
                questionIndex = q.index,
                englishPrompt = q.englishPrompt,
                grammarPoint = q.grammarPoint,
                contextNote = q.contextNote,
                learnerAnswer = null,
                correctedAnswer = null,
                explanation = null,
                optionalNaturalAlternative = null,
                isCorrect = null,
                score = null,
                errorCategory = null,
                answeredAtIso = null
            )
        }

        dao.deleteAttemptsForDay(dayNumber)
        dao.upsertLessonDay(updatedDay)
        dao.upsertAttempts(attemptEntities)
        settings.setActiveDayNumber(dayNumber)
        updatedDay
    }.recoverCatching { throw TutorApiClient.mapException(it) }

    suspend fun saveDraft(dayNumber: Int, questionIndex: Int, text: String) {
        settings.saveDraftAnswer(dayNumber, questionIndex, text)
    }

    suspend fun submitAnswer(
        dayNumber: Int,
        question: QuestionAttemptEntity,
        learnerAnswer: String
    ): Result<MarkingResultResponse> = runCatching {
        val trimmed = learnerAnswer.trim()
        require(trimmed.isNotEmpty()) { "Please enter your Spanish translation first." }

        // Preserve answer before network request in case of timeout/offline
        settings.saveDraftAnswer(dayNumber, question.questionIndex, trimmed)

        val prefs = settings.getSnapshot()
        val day = dao.getLessonDay(dayNumber) ?: error("Lesson day $dayNumber not found.")
        val allDays = dao.getAllLessonDays()
        val weakAreas = dao.getActiveWeakAreas()
        val mistakes = dao.getAllAnsweredAttempts().filter { it.isCorrect == false }

        val api = TutorApiClient.createService(prefs.backendBaseUrl)
        val marking = api.markAnswer(
            authorization = TutorApiClient.formatAuthHeader(prefs.bearerToken),
            request = MarkAnswerRequest(
                dayNumber = dayNumber,
                lessonTitle = day.title,
                lessonObjective = day.objective,
                grammarExplanation = day.grammarExplanation,
                questionIndex = question.questionIndex,
                englishPrompt = question.englishPrompt,
                grammarPoint = question.grammarPoint,
                learnerAnswer = trimmed,
                learningHistorySummary = buildHistorySummary(allDays, mistakes),
                weakAreas = weakAreas.map { it.topic },
                recurringErrors = mistakes.takeLast(10).map {
                    "${it.grammarPoint}: '${it.learnerAnswer}' -> '${it.correctedAnswer}'"
                }
            )
        )

        val nowIso = Instant.now().toString()
        val updatedAttempt = question.copy(
            learnerAnswer = marking.learnerAnswer,
            correctedAnswer = marking.correctedAnswer,
            explanation = marking.explanation,
            optionalNaturalAlternative = marking.optionalNaturalAlternative,
            isCorrect = marking.correct,
            score = marking.score,
            errorCategory = marking.errorCategory,
            answeredAtIso = nowIso
        )
        dao.upsertAttempt(updatedAttempt)

        val allAttemptsForDay = dao.getAttemptsForDay(dayNumber)
        val answeredCount = allAttemptsForDay.count { it.learnerAnswer != null }
        dao.upsertLessonDay(day.copy(answeredCount = answeredCount, status = LessonStatus.IN_PROGRESS))

        // Update weak areas if an error or phrasing issue occurred
        if (!marking.correct || marking.errorCategory == "minor_accent_spelling" || marking.errorCategory == "unnatural_phrasing") {
            val topicKey = marking.grammarPoint.ifBlank { question.grammarPoint }
            val existingWeak = dao.getWeakArea(topicKey)
            val noteText = if (marking.correctedAnswer.isNotBlank()) {
                "Recent example (Day $dayNumber): '${marking.learnerAnswer}' -> '${marking.correctedAnswer}'"
            } else {
                marking.explanation.take(140)
            }
            dao.upsertWeakArea(
                WeakAreaEntity(
                    topic = topicKey,
                    note = noteText,
                    occurrenceCount = (existingWeak?.occurrenceCount ?: 0) + 1,
                    isActive = true,
                    lastSeenIso = nowIso
                )
            )
        }

        if (marking.nextQuestionAllowed) {
            settings.clearDraftAnswer()
        }
        marking
    }.recoverCatching { throw TutorApiClient.mapException(it) }

    suspend fun finalizeCompletedLesson(dayNumber: Int): Result<LessonDayEntity> = runCatching {
        val day = dao.getLessonDay(dayNumber) ?: error("Lesson day $dayNumber not found.")
        val attempts = dao.getAttemptsForDay(dayNumber).sortedBy { it.questionIndex }
        require(attempts.size == 5 && attempts.all { it.learnerAnswer != null }) {
            "All 5 questions must be completed before finishing Day $dayNumber."
        }

        val totalScore = attempts.sumOf { it.score ?: 0 }.coerceIn(0, 5)
        val prefs = settings.getSnapshot()
        val weakAreas = dao.getActiveWeakAreas().map { it.topic }

        // Call AI summary endpoint; if network temporarily fails, still persist verified score locally
        val summaryResult = runCatching {
            val api = TutorApiClient.createService(prefs.backendBaseUrl)
            api.generateSummary(
                authorization = TutorApiClient.formatAuthHeader(prefs.bearerToken),
                request = LessonSummaryRequest(
                    dayNumber = dayNumber,
                    lessonTitle = day.title,
                    totalScore = totalScore,
                    attempts = attempts.map {
                        SummaryAttemptDto(
                            questionIndex = it.questionIndex,
                            englishPrompt = it.englishPrompt,
                            learnerAnswer = it.learnerAnswer.orEmpty(),
                            correctedAnswer = it.correctedAnswer.orEmpty(),
                            correct = it.isCorrect == true,
                            grammarPoint = it.grammarPoint,
                            explanation = it.explanation.orEmpty()
                        )
                    },
                    weakAreas = weakAreas
                )
            )
        }.getOrNull()

        val strengthsText = summaryResult?.strengths?.joinToString("\n")
            ?: attempts.filter { it.isCorrect == true }.joinToString("\n") { "Q${it.questionIndex}: ${it.grammarPoint}" }
                .ifBlank { "Completed all five translation exercises." }

        val mistakesText = summaryResult?.mistakesSummary?.joinToString("\n")
            ?: attempts.filter { it.isCorrect == false }.joinToString("\n") {
                "Q${it.questionIndex}: '${it.learnerAnswer}' -> '${it.correctedAnswer}'"
            }

        val practiseText = summaryResult?.topicsToPractise?.joinToString("\n")
            ?: attempts.filter { it.isCorrect == false }.map { it.grammarPoint }.distinct().joinToString("\n")

        val overallFeedback = summaryResult?.overallFeedback
            ?: "Completed Day $dayNumber with a score of $totalScore/5."

        val completedDay = day.copy(
            status = LessonStatus.COMPLETED,
            score = totalScore,
            scoreVerified = true,
            answeredCount = 5,
            strengthsJoined = strengthsText,
            mistakesSummaryJoined = mistakesText,
            topicsToPractiseJoined = practiseText,
            overallFeedback = overallFeedback,
            dateCompletedIso = Instant.now().toString()
        )
        dao.upsertLessonDay(completedDay)

        // Advance active day only now that all 5 questions are complete
        val nextDay = (dayNumber + 1).coerceAtMost(30)
        settings.setActiveDayNumber(nextDay)
        completedDay
    }

    suspend fun pauseLessonAndAdvanceIfRequested(dayNumber: Int, advanceToNextDay: Boolean) {
        if (advanceToNextDay) {
            settings.setActiveDayNumber((dayNumber + 1).coerceAtMost(30))
        }
    }

    suspend fun updateBackendSettings(baseUrl: String, bearerToken: String) {
        settings.updateBackendConfig(baseUrl, bearerToken)
    }

    suspend fun updateTextScale(scale: Float) {
        settings.updateTextScale(scale)
    }

    suspend fun exportHistoryJson(): String {
        ensureSeeded()
        val prefs = settings.getSnapshot()
        val days = dao.getAllLessonDays()
        val attempts = dao.getAllAnsweredAttempts()
        val weak = dao.getActiveWeakAreas()

        val payload = ExportedHistoryPayload(
            exportedAt = Instant.now().toString(),
            activeDayNumber = prefs.activeDayNumber,
            lessonDays = days.map {
                ExportedDay(
                    dayNumber = it.dayNumber,
                    title = it.title,
                    status = it.status,
                    score = it.score,
                    scoreVerified = it.scoreVerified,
                    answeredCount = it.answeredCount,
                    dateCompleted = it.dateCompletedIso,
                    feedback = it.overallFeedback
                )
            },
            questionAttempts = attempts.map {
                ExportedAttempt(
                    dayNumber = it.dayNumber,
                    questionIndex = it.questionIndex,
                    englishPrompt = it.englishPrompt,
                    learnerAnswer = it.learnerAnswer,
                    correctedAnswer = it.correctedAnswer,
                    isCorrect = it.isCorrect,
                    grammarPoint = it.grammarPoint,
                    explanation = it.explanation
                )
            },
            weakAreas = weak.map {
                ExportedWeakArea(
                    topic = it.topic,
                    note = it.note,
                    occurrenceCount = it.occurrenceCount
                )
            }
        )
        return TutorApiClient.json.encodeToString(ExportedHistoryPayload.serializer(), payload)
    }

    suspend fun resetCourseProgress(restoreBaselineDay23: Boolean) {
        dao.clearAttempts()
        dao.clearWeakAreas()
        dao.clearLessonDays()
        settings.clearDraftAnswer()

        if (restoreBaselineDay23) {
            dao.upsertLessonDays(SeedData.buildInitialLessonDays())
            dao.upsertAttempts(SeedData.buildInitialAttempts())
            dao.upsertWeakAreas(SeedData.buildInitialWeakAreas())
            settings.setActiveDayNumber(23)
        } else {
            val freshDays = CourseCurriculum.days.map { day ->
                LessonDayEntity(
                    dayNumber = day.dayNumber,
                    title = day.title,
                    phase = day.phase,
                    objective = day.objective,
                    grammarExplanation = "",
                    status = LessonStatus.NOT_STARTED,
                    score = null,
                    scoreVerified = false,
                    answeredCount = 0,
                    strengthsJoined = "",
                    mistakesSummaryJoined = "",
                    topicsToPractiseJoined = "",
                    overallFeedback = "",
                    dateCompletedIso = null
                )
            }
            dao.upsertLessonDays(freshDays)
            settings.setActiveDayNumber(1)
        }
    }

    private fun buildHistorySummary(
        days: List<LessonDayEntity>,
        mistakes: List<QuestionAttemptEntity>
    ): String {
        val completedLines = days
            .filter { it.status == LessonStatus.COMPLETED || it.status == LessonStatus.PARTIAL_HISTORICAL }
            .map { d ->
                when {
                    d.status == LessonStatus.PARTIAL_HISTORICAL ->
                        "Day ${d.dayNumber} (${d.title}): partial (${d.answeredCount}/5 answered)"
                    d.scoreVerified && d.score != null ->
                        "Day ${d.dayNumber} (${d.title}): ${d.score}/5"
                    else ->
                        "Day ${d.dayNumber} (${d.title}): completed (unverified score)"
                }
            }
        val recentMistakes = mistakes.takeLast(6).map {
            "Day ${it.dayNumber}: '${it.learnerAnswer}' -> '${it.correctedAnswer}' (${it.grammarPoint})"
        }
        return buildString {
            appendLine("Completed lessons:")
            completedLines.forEach { appendLine("- $it") }
            if (recentMistakes.isNotEmpty()) {
                appendLine("Recent mistakes:")
                recentMistakes.forEach { appendLine("- $it") }
            }
        }
    }
}

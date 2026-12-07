package com.barcelonaspanish.tutor.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.barcelonaspanish.tutor.data.local.LessonDayEntity
import com.barcelonaspanish.tutor.data.local.LessonStatus
import com.barcelonaspanish.tutor.data.local.QuestionAttemptEntity
import com.barcelonaspanish.tutor.data.local.UserPreferences
import com.barcelonaspanish.tutor.data.local.WeakAreaEntity
import com.barcelonaspanish.tutor.data.remote.HealthResponse
import com.barcelonaspanish.tutor.data.remote.MarkingResultResponse
import com.barcelonaspanish.tutor.data.repository.TutorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LessonUiState(
    val dayNumber: Int = 23,
    val isLoadingLesson: Boolean = false,
    val loadError: String? = null,
    val currentQuestionIndex: Int = 1,
    val answerInput: String = "",
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val lastMarking: MarkingResultResponse? = null,
    val isFinalizing: Boolean = false,
    val completedDayReadyForResults: Int? = null
)

data class ConnectionUiState(
    val isChecking: Boolean = false,
    val health: HealthResponse? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

data class TutorHomeSummary(
    val preferences: UserPreferences = UserPreferences(),
    val allDays: List<LessonDayEntity> = emptyList(),
    val weakAreas: List<WeakAreaEntity> = emptyList(),
    val mistakeAttempts: List<QuestionAttemptEntity> = emptyList()
) {
    val activeDay: LessonDayEntity?
        get() = allDays.firstOrNull { it.dayNumber == preferences.activeDayNumber }

    val completedCount: Int
        get() = allDays.count { it.status == LessonStatus.COMPLETED }

    val lastScoredDay: LessonDayEntity?
        get() = allDays.lastOrNull { it.status == LessonStatus.COMPLETED && it.scoreVerified && it.score != null }

    val averageVerifiedScore: Double?
        get() {
            val scored = allDays.mapNotNull { if (it.scoreVerified) it.score else null }
            return if (scored.isEmpty()) null else scored.average()
        }
}

class TutorViewModel(
    private val repository: TutorRepository
) : ViewModel() {

    val homeSummary: StateFlow<TutorHomeSummary> = combine(
        repository.preferencesFlow,
        repository.allLessonDaysFlow,
        repository.activeWeakAreasFlow,
        repository.mistakeAttemptsFlow
    ) { prefs, days, weak, mistakes ->
        TutorHomeSummary(
            preferences = prefs,
            allDays = days,
            weakAreas = weak,
            mistakeAttempts = mistakes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TutorHomeSummary()
    )

    private val _lessonUiState = MutableStateFlow(LessonUiState())
    val lessonUiState: StateFlow<LessonUiState> = _lessonUiState.asStateFlow()

    private val _connectionUiState = MutableStateFlow(ConnectionUiState())
    val connectionUiState: StateFlow<ConnectionUiState> = _connectionUiState.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            checkBackendConnection()
        }
    }

    fun observeDay(dayNumber: Int) = repository.observeLessonDay(dayNumber)
    fun observeAttempts(dayNumber: Int) = repository.observeAttemptsForDay(dayNumber)

    fun openLesson(dayNumber: Int) {
        viewModelScope.launch {
            _lessonUiState.update {
                it.copy(
                    dayNumber = dayNumber,
                    isLoadingLesson = true,
                    loadError = null,
                    submitError = null,
                    lastMarking = null,
                    completedDayReadyForResults = null
                )
            }

            val result = repository.startOrResumeLesson(dayNumber)
            if (result.isSuccess) {
                val prefs = homeSummary.value.preferences
                // Determine first unanswered question (1..5), or 5 if all answered
                repository.observeAttemptsForDay(dayNumber).collectOnce { attempts ->
                    val firstUnanswered = attempts.firstOrNull { it.learnerAnswer == null }?.questionIndex
                        ?: attempts.lastOrNull()?.questionIndex
                        ?: 1

                    val restoredDraft = if (
                        prefs.draftDayNumber == dayNumber &&
                        prefs.draftQuestionIndex == firstUnanswered &&
                        prefs.draftAnswerText.isNotBlank()
                    ) {
                        prefs.draftAnswerText
                    } else {
                        ""
                    }

                    val existingAttempt = attempts.firstOrNull { it.questionIndex == firstUnanswered }
                    val existingMarking = if (existingAttempt?.learnerAnswer != null) {
                        MarkingResultResponse(
                            correct = existingAttempt.isCorrect == true,
                            score = existingAttempt.score ?: 0,
                            learnerAnswer = existingAttempt.learnerAnswer,
                            correctedAnswer = existingAttempt.correctedAnswer.orEmpty(),
                            explanation = existingAttempt.explanation.orEmpty(),
                            grammarPoint = existingAttempt.grammarPoint,
                            optionalNaturalAlternative = existingAttempt.optionalNaturalAlternative.orEmpty(),
                            nextQuestionAllowed = true,
                            errorCategory = existingAttempt.errorCategory ?: "none"
                        )
                    } else null

                    _lessonUiState.update {
                        it.copy(
                            isLoadingLesson = false,
                            loadError = null,
                            currentQuestionIndex = firstUnanswered,
                            answerInput = if (existingAttempt?.learnerAnswer != null) {
                                existingAttempt.learnerAnswer
                            } else {
                                restoredDraft
                            },
                            lastMarking = existingMarking
                        )
                    }
                }
            } else {
                _lessonUiState.update {
                    it.copy(
                        isLoadingLesson = false,
                        loadError = result.exceptionOrNull()?.message ?: "Could not load lesson."
                    )
                }
            }
        }
    }

    fun updateAnswerInput(newText: String) {
        val current = _lessonUiState.value
        _lessonUiState.update { it.copy(answerInput = newText, submitError = null) }
        viewModelScope.launch {
            repository.saveDraft(current.dayNumber, current.currentQuestionIndex, newText)
        }
    }

    fun appendAccentChar(ch: String) {
        val updated = _lessonUiState.value.answerInput + ch
        updateAnswerInput(updated)
    }

    fun submitCurrentAnswer(question: QuestionAttemptEntity) {
        val state = _lessonUiState.value
        val text = state.answerInput.trim()
        if (text.isEmpty()) {
            _lessonUiState.update { it.copy(submitError = "Please write your Spanish translation first.") }
            return
        }

        viewModelScope.launch {
            _lessonUiState.update { it.copy(isSubmitting = true, submitError = null) }
            val result = repository.submitAnswer(state.dayNumber, question, text)
            if (result.isSuccess) {
                val marking = result.getOrThrow()
                _lessonUiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitError = null,
                        lastMarking = marking
                    )
                }
            } else {
                // Keep answerInput intact so learner can retry without retyping
                _lessonUiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitError = result.exceptionOrNull()?.message
                            ?: "Marking failed. Your answer is preserved — please tap Retry."
                    )
                }
            }
        }
    }

    fun advanceToNextQuestionOrFinish(attempts: List<QuestionAttemptEntity>) {
        val state = _lessonUiState.value
        val currentIdx = state.currentQuestionIndex
        if (currentIdx < 5) {
            val nextIdx = currentIdx + 1
            val nextAttempt = attempts.firstOrNull { it.questionIndex == nextIdx }
            val nextMarking = if (nextAttempt?.learnerAnswer != null) {
                MarkingResultResponse(
                    correct = nextAttempt.isCorrect == true,
                    score = nextAttempt.score ?: 0,
                    learnerAnswer = nextAttempt.learnerAnswer,
                    correctedAnswer = nextAttempt.correctedAnswer.orEmpty(),
                    explanation = nextAttempt.explanation.orEmpty(),
                    grammarPoint = nextAttempt.grammarPoint,
                    optionalNaturalAlternative = nextAttempt.optionalNaturalAlternative.orEmpty(),
                    nextQuestionAllowed = true,
                    errorCategory = nextAttempt.errorCategory ?: "none"
                )
            } else null

            _lessonUiState.update {
                it.copy(
                    currentQuestionIndex = nextIdx,
                    answerInput = nextAttempt?.learnerAnswer ?: "",
                    submitError = null,
                    lastMarking = nextMarking
                )
            }
        } else {
            viewModelScope.launch {
                _lessonUiState.update { it.copy(isFinalizing = true) }
                val done = repository.finalizeCompletedLesson(state.dayNumber)
                _lessonUiState.update {
                    it.copy(
                        isFinalizing = false,
                        completedDayReadyForResults = if (done.isSuccess) state.dayNumber else null,
                        submitError = done.exceptionOrNull()?.message
                    )
                }
            }
        }
    }

    fun clearCompletedNavigationFlag() {
        _lessonUiState.update { it.copy(completedDayReadyForResults = null) }
    }

    fun pauseLesson(dayNumber: Int, advanceToNextDay: Boolean) {
        viewModelScope.launch {
            repository.pauseLessonAndAdvanceIfRequested(dayNumber, advanceToNextDay)
        }
    }

    fun checkBackendConnection(customUrl: String? = null) {
        viewModelScope.launch {
            _connectionUiState.update { it.copy(isChecking = true, errorMessage = null, statusMessage = null) }
            val result = repository.checkHealth(customUrl)
            if (result.isSuccess) {
                val health = result.getOrThrow()
                _connectionUiState.update {
                    it.copy(
                        isChecking = false,
                        health = health,
                        errorMessage = null,
                        statusMessage = if (health.aiConfigured) {
                            "Connected · AI ready (${health.model})"
                        } else {
                            "Backend reachable, but OPENAI_API_KEY is not set on server."
                        }
                    )
                }
            } else {
                _connectionUiState.update {
                    it.copy(
                        isChecking = false,
                        health = null,
                        errorMessage = result.exceptionOrNull()?.message ?: "Backend unreachable."
                    )
                }
            }
        }
    }

    fun saveBackendSettings(url: String, bearerToken: String) {
        viewModelScope.launch {
            repository.updateBackendSettings(url, bearerToken)
            checkBackendConnection(url)
        }
    }

    fun updateTextScale(scale: Float) {
        viewModelScope.launch {
            repository.updateTextScale(scale)
        }
    }

    fun generateExportJson() {
        viewModelScope.launch {
            _exportedJson.value = repository.exportHistoryJson()
        }
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    fun resetProgress(restoreBaselineDay23: Boolean) {
        viewModelScope.launch {
            repository.resetCourseProgress(restoreBaselineDay23)
            _lessonUiState.value = LessonUiState(dayNumber = if (restoreBaselineDay23) 23 else 1)
        }
    }

    class Factory(private val repository: TutorRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TutorViewModel(repository) as T
        }
    }
}

private suspend fun <T> kotlinx.coroutines.flow.Flow<T>.collectOnce(block: suspend (T) -> Unit) {
    block(first())
}

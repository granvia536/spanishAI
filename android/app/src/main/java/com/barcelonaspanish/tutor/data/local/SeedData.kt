package com.barcelonaspanish.tutor.data.local

import com.barcelonaspanish.tutor.data.CourseCurriculum

object SeedData {
    fun buildInitialLessonDays(): List<LessonDayEntity> {
        return CourseCurriculum.days.map { day ->
            when {
                day.dayNumber in 1..18 -> LessonDayEntity(
                    dayNumber = day.dayNumber,
                    title = day.title,
                    phase = day.phase,
                    objective = day.objective,
                    grammarExplanation = "",
                    status = LessonStatus.COMPLETED,
                    score = null,
                    scoreVerified = false,
                    answeredCount = 5,
                    strengthsJoined = "Topic completed prior to app import.",
                    mistakesSummaryJoined = "",
                    topicsToPractiseJoined = "",
                    overallFeedback = "Completed topic (prior score not recorded).",
                    dateCompletedIso = "Prior to import"
                )
                day.dayNumber == 19 -> LessonDayEntity(
                    dayNumber = 19,
                    title = "Present Wishes with Ojalá",
                    phase = day.phase,
                    objective = "Ojalá + imperfect subjunctive for present wishes.",
                    grammarExplanation = "Use Ojalá + imperfect subjunctive (tuviera, pudiera, estuviera) to express wishes about the present.",
                    status = LessonStatus.COMPLETED,
                    score = 5,
                    scoreVerified = true,
                    answeredCount = 5,
                    strengthsJoined = "Accurate present wishes with Ojalá + imperfect subjunctive.",
                    mistakesSummaryJoined = "",
                    topicsToPractiseJoined = "Keep revising subjunctive forms in longer sentences.",
                    overallFeedback = "5/5 verified result on present wishes with Ojalá.",
                    dateCompletedIso = "Prior to import"
                )
                day.dayNumber == 20 -> LessonDayEntity(
                    dayNumber = 20,
                    title = "Past Regrets with Ojalá Hubiera",
                    phase = day.phase,
                    objective = "Ojalá + hubiera + past participle for past regrets.",
                    grammarExplanation = "Use Ojalá + hubiera + past participle (comprado, hecho, dicho) to express past regrets.",
                    status = LessonStatus.COMPLETED,
                    score = 5,
                    scoreVerified = true,
                    answeredCount = 5,
                    strengthsJoined = "Accurate past regrets with Ojalá hubiera + past participle.",
                    mistakesSummaryJoined = "",
                    topicsToPractiseJoined = "Watch irregular past participles (hecho, visto, puesto, vuelto).",
                    overallFeedback = "5/5 verified result on past regrets.",
                    dateCompletedIso = "Prior to import"
                )
                day.dayNumber == 21 -> LessonDayEntity(
                    dayNumber = 21,
                    title = "Combining Hypotheticals, Wishes & Regrets",
                    phase = day.phase,
                    objective = "Started combining hypothetical situations, present wishes and past regrets.",
                    grammarExplanation = "Combine Si tuviera..., compraría..., Ojalá tuviera..., and Ojalá hubiera + past participle.",
                    status = LessonStatus.PARTIAL_HISTORICAL,
                    score = null,
                    scoreVerified = false,
                    answeredCount = 2,
                    strengthsJoined = "First two answers submitted correctly.",
                    mistakesSummaryJoined = "Three questions were not completed.",
                    topicsToPractiseJoined = "Conditional and subjunctive combinations.",
                    overallFeedback = "Partial lesson: 2 correct answers submitted; 3 questions not completed.",
                    dateCompletedIso = null
                )
                day.dayNumber == 22 -> LessonDayEntity(
                    dayNumber = 22,
                    title = "Polite Requests in Everyday Spain",
                    phase = day.phase,
                    objective = "Polite requests using podrías, te importaría and me gustaría.",
                    grammarExplanation = "Use ¿Podrías...?, ¿Te importaría...? and Me gustaría... for polite everyday requests in Spain.",
                    status = LessonStatus.COMPLETED,
                    score = 4,
                    scoreVerified = true,
                    answeredCount = 5,
                    strengthsJoined = "Four fully correct polite requests using podrías, te importaría, and me gustaría.",
                    mistakesSummaryJoined = "One minor gender error: un mesa instead of una mesa.",
                    topicsToPractiseJoined = "Noun gender agreement (el/un vs la/una).",
                    overallFeedback = "4/5 verified result. Strong polite request structures with one gender error (una mesa).",
                    dateCompletedIso = "Prior to import"
                )
                else -> LessonDayEntity(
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
        }
    }

    fun buildInitialAttempts(): List<QuestionAttemptEntity> {
        return listOf(
            QuestionAttemptEntity(
                dayNumber = 21,
                questionIndex = 1,
                englishPrompt = "Imported Day 21 question 1 (hypothetical/wish)",
                grammarPoint = "Hypotheticals & wishes",
                contextNote = "Imported historical record",
                learnerAnswer = "(Verified correct prior to app import)",
                correctedAnswer = "(Verified correct prior to app import)",
                explanation = "First question of Day 21 answered correctly before import.",
                optionalNaturalAlternative = "",
                isCorrect = true,
                score = 1,
                errorCategory = "none",
                answeredAtIso = "Prior to import"
            ),
            QuestionAttemptEntity(
                dayNumber = 21,
                questionIndex = 2,
                englishPrompt = "Imported Day 21 question 2 (hypothetical/wish)",
                grammarPoint = "Hypotheticals & wishes",
                contextNote = "Imported historical record",
                learnerAnswer = "(Verified correct prior to app import)",
                correctedAnswer = "(Verified correct prior to app import)",
                explanation = "Second question of Day 21 answered correctly; remaining 3 questions not completed.",
                optionalNaturalAlternative = "",
                isCorrect = true,
                score = 1,
                errorCategory = "none",
                answeredAtIso = "Prior to import"
            ),
            QuestionAttemptEntity(
                dayNumber = 22,
                questionIndex = 5,
                englishPrompt = "Imported Day 22 polite request involving a table (mesa)",
                grammarPoint = "Polite requests & noun gender",
                contextNote = "Restaurant in Spain",
                learnerAnswer = "... un mesa ...",
                correctedAnswer = "... una mesa ...",
                explanation = "Mesa is feminine in Spanish, so use una mesa instead of un mesa.",
                optionalNaturalAlternative = "",
                isCorrect = false,
                score = 0,
                errorCategory = "grammar_error",
                answeredAtIso = "Prior to import"
            )
        )
    }

    fun buildInitialWeakAreas(): List<WeakAreaEntity> {
        val now = "Prior to import"
        return listOf(
            WeakAreaEntity(
                topic = "Choosing the correct past tense",
                note = "Distinguishing WAS HAPPENING, HAPPENED, and HAD ALREADY HAPPENED.",
                occurrenceCount = 2,
                isActive = true,
                lastSeenIso = now
            ),
            WeakAreaEntity(
                topic = "Irregular past participles",
                note = "Forms such as hecho, visto, dicho, puesto, escrito, vuelto.",
                occurrenceCount = 2,
                isActive = true,
                lastSeenIso = now
            ),
            WeakAreaEntity(
                topic = "Accents and spelling",
                note = "Written accents on past forms, conditional/future endings, and question words.",
                occurrenceCount = 2,
                isActive = true,
                lastSeenIso = now
            ),
            WeakAreaEntity(
                topic = "Natural Spanish phrasing",
                note = "Everyday Spain expressions and word order.",
                occurrenceCount = 1,
                isActive = true,
                lastSeenIso = now
            ),
            WeakAreaEntity(
                topic = "Conditional and subjunctive structures",
                note = "Combining Si tuviera..., compraría... and Ojalá structures.",
                occurrenceCount = 2,
                isActive = true,
                lastSeenIso = now
            ),
            WeakAreaEntity(
                topic = "Noun gender agreement",
                note = "Recorded on Day 22: un mesa instead of una mesa.",
                occurrenceCount = 1,
                isActive = true,
                lastSeenIso = now
            )
        )
    }
}

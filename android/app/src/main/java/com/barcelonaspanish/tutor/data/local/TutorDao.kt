package com.barcelonaspanish.tutor.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TutorDao {
    @Query("SELECT * FROM lesson_days ORDER BY dayNumber ASC")
    fun observeAllLessonDays(): Flow<List<LessonDayEntity>>

    @Query("SELECT * FROM lesson_days ORDER BY dayNumber ASC")
    suspend fun getAllLessonDays(): List<LessonDayEntity>

    @Query("SELECT * FROM lesson_days WHERE dayNumber = :dayNumber LIMIT 1")
    fun observeLessonDay(dayNumber: Int): Flow<LessonDayEntity?>

    @Query("SELECT * FROM lesson_days WHERE dayNumber = :dayNumber LIMIT 1")
    suspend fun getLessonDay(dayNumber: Int): LessonDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonDay(day: LessonDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonDays(days: List<LessonDayEntity>)

    @Query("SELECT * FROM question_attempts WHERE dayNumber = :dayNumber ORDER BY questionIndex ASC")
    fun observeAttemptsForDay(dayNumber: Int): Flow<List<QuestionAttemptEntity>>

    @Query("SELECT * FROM question_attempts WHERE dayNumber = :dayNumber ORDER BY questionIndex ASC")
    suspend fun getAttemptsForDay(dayNumber: Int): List<QuestionAttemptEntity>

    @Query("SELECT * FROM question_attempts WHERE learnerAnswer IS NOT NULL ORDER BY dayNumber DESC, questionIndex DESC")
    fun observeAllAnsweredAttempts(): Flow<List<QuestionAttemptEntity>>

    @Query("SELECT * FROM question_attempts WHERE learnerAnswer IS NOT NULL ORDER BY dayNumber ASC, questionIndex ASC")
    suspend fun getAllAnsweredAttempts(): List<QuestionAttemptEntity>

    @Query("SELECT * FROM question_attempts WHERE isCorrect = 0 ORDER BY dayNumber DESC, questionIndex DESC")
    fun observeMistakeAttempts(): Flow<List<QuestionAttemptEntity>>

    @Query("SELECT englishPrompt FROM question_attempts")
    suspend fun getAllAskedEnglishPrompts(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempt(attempt: QuestionAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempts(attempts: List<QuestionAttemptEntity>)

    @Query("DELETE FROM question_attempts WHERE dayNumber = :dayNumber")
    suspend fun deleteAttemptsForDay(dayNumber: Int)

    @Query("SELECT * FROM weak_areas WHERE isActive = 1 ORDER BY occurrenceCount DESC, topic ASC")
    fun observeActiveWeakAreas(): Flow<List<WeakAreaEntity>>

    @Query("SELECT * FROM weak_areas WHERE isActive = 1 ORDER BY occurrenceCount DESC, topic ASC")
    suspend fun getActiveWeakAreas(): List<WeakAreaEntity>

    @Query("SELECT * FROM weak_areas WHERE topic = :topic LIMIT 1")
    suspend fun getWeakArea(topic: String): WeakAreaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeakArea(weakArea: WeakAreaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeakAreas(weakAreas: List<WeakAreaEntity>)

    @Query("DELETE FROM lesson_days")
    suspend fun clearLessonDays()

    @Query("DELETE FROM question_attempts")
    suspend fun clearAttempts()

    @Query("DELETE FROM weak_areas")
    suspend fun clearWeakAreas()

    @Query("SELECT COUNT(*) FROM lesson_days")
    suspend fun countLessonDays(): Int
}

package com.barcelonaspanish.tutor

import com.barcelonaspanish.tutor.data.CourseCurriculum
import com.barcelonaspanish.tutor.data.local.LessonStatus
import com.barcelonaspanish.tutor.data.local.SeedData
import com.barcelonaspanish.tutor.data.local.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseRulesTest {

    @Test
    fun curriculumHasThirtyDays() {
        assertEquals(30, CourseCurriculum.days.size)
        assertEquals(1, CourseCurriculum.days.first().dayNumber)
        assertEquals(30, CourseCurriculum.days.last().dayNumber)
    }

    @Test
    fun importedProgressStartsAtDay23WithAccurateHistory() {
        val prefs = UserPreferences()
        assertEquals(23, prefs.activeDayNumber)

        val seededDays = SeedData.buildInitialLessonDays()
        assertEquals(30, seededDays.size)

        // Days 1..18 completed without invented scores
        for (dayNum in 1..18) {
            val day = seededDays.first { it.dayNumber == dayNum }
            assertEquals(LessonStatus.COMPLETED, day.status)
            assertFalse(day.scoreVerified)
            assertNull(day.score)
        }

        // Day 19 and Day 20 verified 5/5
        val day19 = seededDays.first { it.dayNumber == 19 }
        assertEquals(5, day19.score)
        assertTrue(day19.scoreVerified)

        val day20 = seededDays.first { it.dayNumber == 20 }
        assertEquals(5, day20.score)
        assertTrue(day20.scoreVerified)

        // Day 21 partial with 2 answered
        val day21 = seededDays.first { it.dayNumber == 21 }
        assertEquals(LessonStatus.PARTIAL_HISTORICAL, day21.status)
        assertEquals(2, day21.answeredCount)
        assertFalse(day21.scoreVerified)

        // Day 22 verified 4/5 with gender error
        val day22 = seededDays.first { it.dayNumber == 22 }
        assertEquals(LessonStatus.COMPLETED, day22.status)
        assertEquals(4, day22.score)
        assertTrue(day22.scoreVerified)

        // Day 23 not started yet
        val day23 = seededDays.first { it.dayNumber == 23 }
        assertEquals(LessonStatus.NOT_STARTED, day23.status)
    }
}

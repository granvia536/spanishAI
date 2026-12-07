package com.barcelonaspanish.tutor.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LessonDayEntity::class,
        QuestionAttemptEntity::class,
        WeakAreaEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TutorDatabase : RoomDatabase() {
    abstract fun tutorDao(): TutorDao

    companion object {
        @Volatile
        private var INSTANCE: TutorDatabase? = null

        fun getInstance(context: Context): TutorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TutorDatabase::class.java,
                    "castellano_diario.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

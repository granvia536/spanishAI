package com.barcelonaspanish.tutor

import android.app.Application
import com.barcelonaspanish.tutor.data.local.SettingsRepository
import com.barcelonaspanish.tutor.data.local.TutorDatabase
import com.barcelonaspanish.tutor.data.repository.TutorRepository

class TutorApplication : Application() {
    val database: TutorDatabase by lazy { TutorDatabase.getInstance(this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val repository: TutorRepository by lazy {
        TutorRepository(
            dao = database.tutorDao(),
            settings = settingsRepository
        )
    }
}

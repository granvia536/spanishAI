package com.barcelonaspanish.tutor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.barcelonaspanish.tutor.ui.navigation.TutorNavGraph
import com.barcelonaspanish.tutor.ui.theme.CastellanoDiarioTheme
import com.barcelonaspanish.tutor.ui.viewmodel.TutorViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TutorViewModel by viewModels {
        val app = application as TutorApplication
        TutorViewModel.Factory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val summary by viewModel.homeSummary.collectAsStateWithLifecycle()
            CastellanoDiarioTheme(textScale = summary.preferences.textScale) {
                TutorNavGraph(viewModel = viewModel)
            }
        }
    }
}

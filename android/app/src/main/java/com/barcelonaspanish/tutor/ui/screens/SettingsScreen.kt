package com.barcelonaspanish.tutor.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.barcelonaspanish.tutor.data.local.UserPreferences
import com.barcelonaspanish.tutor.ui.theme.AlmondSurface
import com.barcelonaspanish.tutor.ui.theme.HairlineBorder
import com.barcelonaspanish.tutor.ui.theme.PaperWhite
import com.barcelonaspanish.tutor.ui.theme.RustError
import com.barcelonaspanish.tutor.ui.theme.SageCorrect
import com.barcelonaspanish.tutor.ui.viewmodel.ConnectionUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    connectionState: ConnectionUiState,
    exportedJson: String?,
    onSaveBackend: (String, String) -> Unit,
    onTestConnection: (String) -> Unit,
    onUpdateTextScale: (Float) -> Unit,
    onRequestExportJson: () -> Unit,
    onClearExportedJson: () -> Unit,
    onResetProgress: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var backendUrlInput by remember(preferences.backendBaseUrl) {
        mutableStateOf(preferences.backendBaseUrl)
    }
    var bearerTokenInput by remember(preferences.bearerToken) {
        mutableStateOf(preferences.bearerToken)
    }
    var sliderScale by remember(preferences.textScale) {
        mutableFloatStateOf(preferences.textScale)
    }
    var showResetDialog by remember { mutableStateOf(false) }
    var exportFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(exportedJson) {
        if (exportedJson != null) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Spanish Learning History", exportedJson))
            exportFeedback = "Copied learning history JSON to clipboard."

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Castellano Diario Learning History")
                putExtra(Intent.EXTRA_TEXT, exportedJson)
            }
            val shareIntent = Intent.createChooser(sendIntent, "Export learning history")
            runCatching { context.startActivity(shareIntent) }
            onClearExportedJson()
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset course progress?") },
            text = {
                Text(
                    "Choose whether to restore your imported baseline (Days 1–22 completed, Day 23 next) or erase everything and restart from Day 1."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetProgress(true)
                    }
                ) {
                    Text("Restore Day 23 baseline")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showResetDialog = false }) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = {
                            showResetDialog = false
                            onResetProgress(false)
                        }
                    ) {
                        Text("Start at Day 1", color = RustError)
                    }
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium
            )

            // AI Connection Status
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PaperWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "AI connection status",
                        style = MaterialTheme.typography.titleMedium
                    )

                    val statusText = when {
                        connectionState.isChecking -> "Checking backend..."
                        connectionState.errorMessage != null -> connectionState.errorMessage
                        connectionState.statusMessage != null -> connectionState.statusMessage
                        else -> "Not checked yet"
                    }
                    val statusColor = when {
                        connectionState.isChecking -> MaterialTheme.colorScheme.onSurfaceVariant
                        connectionState.health?.aiConfigured == true -> SageCorrect
                        else -> RustError
                    }

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = statusColor
                    )

                    Text(
                        text = "The OpenAI API key is stored only on the backend server, never in this Android app.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    OutlinedButton(
                        onClick = { onTestConnection(backendUrlInput) },
                        enabled = !connectionState.isChecking,
                        modifier = Modifier.height(46.dp)
                    ) {
                        Text("Test AI connection")
                    }
                }
            }

            // Backend connection settings
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PaperWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Backend connection",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = backendUrlInput,
                        onValueChange = { backendUrlInput = it },
                        label = { Text("Backend URL") },
                        placeholder = { Text("https://your-backend-url/") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = bearerTokenInput,
                        onValueChange = { bearerTokenInput = it },
                        label = { Text("Optional backend access token") },
                        placeholder = { Text("Leave blank if not set") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onSaveBackend(backendUrlInput, bearerTokenInput) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save & check connection")
                    }
                }
            }

            // Text size setting
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AlmondSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Text size",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${(sliderScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = sliderScale,
                        onValueChange = { sliderScale = it },
                        onValueChangeFinished = { onUpdateTextScale(sliderScale) },
                        valueRange = 0.9f..1.3f,
                        steps = 3
                    )
                    Text(
                        text = "Sample text: ¿Podrías traerme un café con leche, por favor?",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            // Export & Reset
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PaperWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Learning data",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedButton(
                        onClick = onRequestExportJson,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Export learning history (JSON)")
                    }

                    if (exportFeedback != null) {
                        Text(
                            text = exportFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SageCorrect
                        )
                    }

                    HorizontalDivider(color = HairlineBorder)

                    Button(
                        onClick = { showResetDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RustError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset course progress")
                    }
                }
            }
        }
    }
}

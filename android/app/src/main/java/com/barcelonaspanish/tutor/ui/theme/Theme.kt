package com.barcelonaspanish.tutor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TutorLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaSoft,
    onPrimaryContainer = EspressoInk,
    secondary = SageCorrect,
    onSecondary = Color.White,
    secondaryContainer = SageCorrectSoft,
    onSecondaryContainer = EspressoInk,
    background = AlmondBackground,
    onBackground = EspressoInk,
    surface = PaperWhite,
    onSurface = EspressoInk,
    surfaceVariant = AlmondSurface,
    onSurfaceVariant = MutedInk,
    outline = HairlineBorder,
    error = RustError,
    onError = Color.White,
    errorContainer = RustErrorSoft,
    onErrorContainer = RustError
)

@Composable
fun CastellanoDiarioTheme(
    textScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TutorLightColorScheme,
        typography = scaledTypography(textScale),
        content = content
    )
}

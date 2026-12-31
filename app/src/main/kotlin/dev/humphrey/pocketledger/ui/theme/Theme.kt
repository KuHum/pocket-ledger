package dev.humphrey.pocketledger.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PocketLightScheme = lightColorScheme(
    primary = Orange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE8D6),
    onPrimaryContainer = Color(0xFF6B2E00),
    secondary = GreenAccent,
    onSecondary = Color.White,
    secondaryContainer = GreenTint,
    onSecondaryContainer = Navy,
    tertiary = PinkAccent,
    onTertiary = Color.White,
    tertiaryContainer = PinkTint,
    onTertiaryContainer = Navy,
    background = Color.White,
    onBackground = Navy,
    surface = Color.White,
    onSurface = Navy,
    surfaceVariant = Lavender,
    onSurfaceVariant = NavyMuted,
    outline = Color(0xFFD9D9E8),
    outlineVariant = Divider,
    error = PinkAccent,
    onError = Color.White,
    errorContainer = PinkTint,
    onErrorContainer = Navy,
)

@Composable
fun PocketLedgerTheme(
    // The reference design is a light-only app; keep it that way for fidelity.
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PocketLightScheme,
        typography = Typography,
        content = content,
    )
}

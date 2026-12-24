package app.aced.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The colours of docs/design.md. There is only a dark theme. */
private val colors = darkColorScheme(
    primary = Color(0xFF0C5E4C),
    onPrimary = Color(0xFFE8E9DC),
    background = Color(0xFF0A1411),
    onBackground = Color(0xFFD3D6C8),
    surface = Color(0xFF13231E),
    onSurface = Color(0xFFD3D6C8),
    onSurfaceVariant = Color(0xFF97A698),
    outlineVariant = Color(0xFF213B33),
    error = Color(0xFFE39A8E),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colors, content = content)
}

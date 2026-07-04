package xyz.n3rdl0rd.rydt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RydtBlue = Color(0xFF1B2A4A)
private val RydtGold = Color(0xFFFFD84A)

private val DarkColors = darkColorScheme(
    primary = RydtGold,
    secondary = RydtBlue,
)

private val LightColors = lightColorScheme(
    primary = RydtBlue,
    secondary = RydtGold,
)

@Composable
fun RydtTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}

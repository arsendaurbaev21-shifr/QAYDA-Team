package kz.sapar

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val QaydaLightColors = lightColorScheme(
    primary = Color(0xFF4657B8),
    onPrimary = Color.White,
    secondary = Color(0xFF287A72),
    background = Color(0xFFF6F7FB),
    surface = Color.White,
    surfaceContainerLow = Color(0xFFF0F2F9),
    onSurface = Color(0xFF20243A),
    onSurfaceVariant = Color(0xFF62677D)
)

private val QaydaDarkColors = darkColorScheme(
    primary = Color(0xFFB8C1FF),
    onPrimary = Color(0xFF17204E),
    secondary = Color(0xFF8DD8CA),
    background = Color(0xFF121521),
    surface = Color(0xFF1B2030),
    surfaceContainerLow = Color(0xFF22283A),
    onSurface = Color(0xFFE6E8F4),
    onSurfaceVariant = Color(0xFFB8BDCF)
)

@Composable
fun QaydaTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) QaydaDarkColors else QaydaLightColors,
        content = content)
}

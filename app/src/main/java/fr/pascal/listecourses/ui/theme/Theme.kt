package fr.pascal.listecourses.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Colors = lightColorScheme(
    primary = Color(0xFF2A4BC8),
    onPrimary = Color.White,
    secondary = Color(0xFFA4510B),
    surface = Color(0xFFFFFFFF),
    background = Color(0xFFF5F6F2),
    surfaceVariant = Color(0xFFF1F3EE),
    secondaryContainer = Color(0xFFE4E9FA),
)

@Composable
fun ListeCoursesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}

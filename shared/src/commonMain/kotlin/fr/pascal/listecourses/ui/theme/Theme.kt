package fr.pascal.listecourses.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Colors = lightColorScheme(
    primary = Color(0xFF2A4BC8),
    onPrimary = Color.White,
    secondary = Color(0xFFA4510B),
    surface = Color(0xFFFFFFFF),
    background = Color(0xFFEEF1F8),
    surfaceVariant = Color(0xFFF1F3EE),
    secondaryContainer = Color(0xFFE4E9FA),
)

/**
 * Une seule police (celle du téléphone), 2 graisses et 4 tailles :
 * Titre 20 · Texte 16 · Secondaire 13 · Petit 11.
 */
private val Base = Typography()
private fun TextStyle.at(size: Int, weight: FontWeight = FontWeight.Normal) =
    copy(fontSize = size.sp, lineHeight = (size + 6).sp, fontWeight = weight, letterSpacing = 0.sp)

private val Types = Typography(
    displayLarge = Base.displayLarge.at(20, FontWeight.SemiBold),
    displayMedium = Base.displayMedium.at(20, FontWeight.SemiBold),
    displaySmall = Base.displaySmall.at(20, FontWeight.SemiBold),
    headlineLarge = Base.headlineLarge.at(20, FontWeight.SemiBold),
    headlineMedium = Base.headlineMedium.at(20, FontWeight.SemiBold),
    headlineSmall = Base.headlineSmall.at(20, FontWeight.SemiBold),
    titleLarge = Base.titleLarge.at(20, FontWeight.SemiBold),
    titleMedium = Base.titleMedium.at(16, FontWeight.SemiBold),
    titleSmall = Base.titleSmall.at(13, FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.at(16),
    bodyMedium = Base.bodyMedium.at(16),
    bodySmall = Base.bodySmall.at(13),
    labelLarge = Base.labelLarge.at(16, FontWeight.SemiBold),
    labelMedium = Base.labelMedium.at(13, FontWeight.SemiBold),
    labelSmall = Base.labelSmall.at(11, FontWeight.SemiBold),
)

@Composable
fun ListeCoursesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Types, content = content)
}

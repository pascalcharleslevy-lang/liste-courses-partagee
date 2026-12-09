package fr.pascal.listecourses.ui

import androidx.compose.ui.text.PlatformTextStyle

actual val NoFontPadding: PlatformTextStyle? = PlatformTextStyle(includeFontPadding = false)

@androidx.compose.runtime.Composable
actual fun SystemBack(enabled: Boolean, onBack: () -> Unit) = androidx.activity.compose.BackHandler(enabled, onBack)

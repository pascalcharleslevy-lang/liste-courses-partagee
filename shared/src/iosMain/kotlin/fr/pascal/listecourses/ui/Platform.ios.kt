package fr.pascal.listecourses.ui

import androidx.compose.ui.text.PlatformTextStyle

actual val NoFontPadding: PlatformTextStyle? = null

@androidx.compose.runtime.Composable
actual fun SystemBack(enabled: Boolean, onBack: () -> Unit) {}

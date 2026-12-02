@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package fr.pascal.listecourses

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.window.ComposeUIViewController
import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.sync.SyncHub
import fr.pascal.listecourses.ui.App
import fr.pascal.listecourses.ui.IosPlatform
import fr.pascal.listecourses.ui.LocalPlatform
import fr.pascal.listecourses.ui.theme.ListeCoursesTheme
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController

/** Point d'entrée de l'appli iPhone (appelé par iosApp/iosApp/iOSApp.swift). */
fun MainViewController(): UIViewController {
    val dir = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String) + "/SyncList"
    NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
    val platform = IosPlatform()
    Repo.init(dir, platform.version)
    SyncHub.init()
    // capture d'écran automatique (GitHub) : un prénom de démonstration pour voir les listes d'exemple
    if (NSProcessInfo.processInfo.arguments.contains("-demo") && Repo.name.value.isBlank()) Repo.setName("Pascal")
    return ComposeUIViewController {
        CompositionLocalProvider(LocalPlatform provides platform) { ListeCoursesTheme { App() } }
    }
}

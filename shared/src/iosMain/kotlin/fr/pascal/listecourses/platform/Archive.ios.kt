@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package fr.pascal.listecourses.platform

import platform.Foundation.NSFileManager

// iPhone en pause : la sauvegarde n'y est pas encore faite.
actual fun writeEncryptedArchive(entries: List<ArchiveEntry>, password: String, out: PFile, onProgress: (Long, Long) -> Unit) {
    throw UnsupportedOperationException("Sauvegarde pas encore disponible sur iPhone")
}

actual fun readEncryptedArchive(file: PFile, password: String, dir: PFile) {
    throw UnsupportedOperationException("Sauvegarde pas encore disponible sur iPhone")
}

actual fun fileSize(f: PFile): Long = runCatching { f.readBytes().size.toLong() }.getOrDefault(0L)

actual fun isDirectory(f: PFile): Boolean = NSFileManager.defaultManager.contentsOfDirectoryAtPath(f.path, null) != null

actual fun protectSecret(s: String): String = "p:$s"

actual fun unprotectSecret(s: String): String? = if (s.startsWith("p:")) s.substring(2) else null

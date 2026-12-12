package fr.pascal.listecourses.platform

import java.io.File
import java.security.SecureRandom
import java.text.Normalizer

actual class PFile actual constructor(actual val path: String) {
    /** Le même fichier pour les API Android. */
    val file: File get() = File(path)
    actual val name: String get() = file.name
    actual fun exists(): Boolean = file.exists()
    actual fun readText(): String = file.readText()
    actual fun writeText(text: String) = file.writeText(text)
    actual fun readBytes(): ByteArray = file.readBytes()
    actual fun writeBytes(bytes: ByteArray) = file.writeBytes(bytes)
    actual fun delete(): Boolean = file.delete()
    actual fun mkdirs(): Boolean = file.mkdirs()
    actual fun listFiles(): List<PFile> = file.listFiles()?.map { PFile(it.path) } ?: emptyList()
}

actual fun decompose(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD)

private val rnd = SecureRandom()

actual fun secureRandomBytes(n: Int): ByteArray = ByteArray(n).also { rnd.nextBytes(it) }

actual inline fun <T> locked(lock: Any, block: () -> T): T = synchronized(lock, block)

actual typealias Synchronized = kotlin.jvm.Synchronized

actual val IoDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO

actual fun httpGet(url: String, userAgent: String): HttpReply = try {
    val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
    c.setRequestProperty("User-Agent", userAgent)
    c.setRequestProperty("Accept", "application/json")
    c.connectTimeout = 8000
    c.readTimeout = 10000
    try {
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        HttpReply(code, runCatching { stream?.bufferedReader()?.readText() }.getOrNull())
    } finally {
        c.disconnect()
    }
} catch (_: Exception) {
    HttpReply(-1, null)
}

actual fun httpGetText(url: String, userAgent: String): String? = runCatching {
    val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
    c.setRequestProperty("User-Agent", userAgent)
    c.connectTimeout = 6000
    c.readTimeout = 8000
    try {
        if (c.responseCode != 200) null else c.inputStream.bufferedReader().readText()
    } finally {
        c.disconnect()
    }
}.getOrNull()

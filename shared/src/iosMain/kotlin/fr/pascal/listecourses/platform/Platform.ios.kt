@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package fr.pascal.listecourses.platform

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.decomposedStringWithCanonicalMapping
import platform.Foundation.writeToFile
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import platform.posix.memcpy

actual class PFile actual constructor(actual val path: String) {
    actual val name: String get() = path.substringAfterLast('/')
    actual fun exists(): Boolean = NSFileManager.defaultManager.fileExistsAtPath(path)
    actual fun readText(): String = readBytes().decodeToString()
    actual fun writeText(text: String) = writeBytes(text.encodeToByteArray())
    actual fun readBytes(): ByteArray {
        val d = NSData.dataWithContentsOfFile(path) ?: throw IllegalStateException("Fichier introuvable : $path")
        val n = d.length.toInt()
        val out = ByteArray(n)
        if (n > 0) out.usePinned { memcpy(it.addressOf(0), d.bytes, d.length) }
        return out
    }
    actual fun writeBytes(bytes: ByteArray) {
        val d = if (bytes.isEmpty()) NSData() else bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.convert()) }
        if (!d.writeToFile(path, atomically = true)) throw IllegalStateException("Écriture impossible : $path")
    }
    actual fun delete(): Boolean = NSFileManager.defaultManager.removeItemAtPath(path, null)
    actual fun mkdirs(): Boolean = NSFileManager.defaultManager.createDirectoryAtPath(path, true, null, null)
    actual fun listFiles(): List<PFile> =
        NSFileManager.defaultManager.contentsOfDirectoryAtPath(path, null)?.mapNotNull { (it as? String)?.let { n -> PFile("$path/$n") } } ?: emptyList()
}

@Suppress("CAST_NEVER_SUCCEEDS")
actual fun decompose(s: String): String = (s as NSString).decomposedStringWithCanonicalMapping

actual fun secureRandomBytes(n: Int): ByteArray {
    val out = ByteArray(n)
    if (n > 0) out.usePinned { SecRandomCopyBytes(kSecRandomDefault, n.convert(), it.addressOf(0)) }
    return out
}

// Sur iPhone, le cœur commun est appelé depuis un seul fil d'exécution (celui de l'interface).
actual inline fun <T> locked(lock: Any, block: () -> T): T = block()

actual val IoDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default

actual fun httpGetText(url: String, userAgent: String): String? {
    val u = platform.Foundation.NSURL.URLWithString(url) ?: return null
    val req = platform.Foundation.NSMutableURLRequest(uRL = u, cachePolicy = platform.Foundation.NSURLRequestUseProtocolCachePolicy, timeoutInterval = 8.0)
    req.setValue(userAgent, forHTTPHeaderField = "User-Agent")
    val done = platform.darwin.dispatch_semaphore_create(0)
    var result: String? = null
    val task = platform.Foundation.NSURLSession.sharedSession.dataTaskWithRequest(
        req,
        completionHandler = { data: platform.Foundation.NSData?, response: platform.Foundation.NSURLResponse?, error: platform.Foundation.NSError? ->
            val code = (response as? platform.Foundation.NSHTTPURLResponse)?.statusCode?.toInt() ?: 0
            if (error == null && code == 200 && data != null) {
                result = platform.Foundation.NSString.create(data = data, encoding = platform.Foundation.NSUTF8StringEncoding)?.toString()
            }
            platform.darwin.dispatch_semaphore_signal(done)
        },
    )
    task.resume()
    platform.darwin.dispatch_semaphore_wait(done, platform.darwin.dispatch_time(platform.darwin.DISPATCH_TIME_NOW, 10_000_000_000L))
    return result
}

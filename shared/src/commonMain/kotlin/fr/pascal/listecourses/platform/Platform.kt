package fr.pascal.listecourses.platform

import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.todayIn
import kotlin.uuid.Uuid

/*
 * Ce qui dépend du système (Android ou iPhone) pour le cœur commun de l'appli.
 * Chaque système fournit sa version (dossiers androidMain et iosMain).
 */

/** Fichier local de l'appli (dans son dossier privé). */
expect class PFile(path: String) {
    val path: String
    val name: String
    fun exists(): Boolean
    fun readText(): String
    fun writeText(text: String)
    fun readBytes(): ByteArray
    fun writeBytes(bytes: ByteArray)
    fun delete(): Boolean
    fun mkdirs(): Boolean
    fun listFiles(): List<PFile>
}

fun PFile.child(name: String) = PFile("$path/$name")

/** Décompose les lettres accentuées (forme NFD) : « é » devient « e » + accent. */
expect fun decompose(s: String): String

/** Octets aléatoires sûrs (clés). */
expect fun secureRandomBytes(n: Int): ByteArray

/** Exécute [block] en empêchant deux fils d'exécution d'y entrer en même temps. */
expect inline fun <T> locked(lock: Any, block: () -> T): T

fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

/** Aujourd'hui (date locale du téléphone) à minuit UTC, en ms : format des dates d'objectif des To do lists. */
fun todayUtcMs(): Long = Clock.System.todayIn(TimeZone.currentSystemDefault()).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

/** Identifiant aléatoire au format UUID (ex. 3f2a…-…). */
fun randomUuid(): String = Uuid.random().toString()

/** Sans accents ni signes diacritiques. */
fun stripAccents(s: String): String = decompose(s).filter {
    it.category != CharCategory.NON_SPACING_MARK && it.category != CharCategory.ENCLOSING_MARK && it.category != CharCategory.COMBINING_SPACING_MARK
}

private const val URI_SAFE = "_-!.~'()*"

/** Comme Uri.encode d'Android. */
fun uriEncode(s: String): String {
    val b = StringBuilder()
    for (byte in s.encodeToByteArray()) {
        val c = (byte.toInt() and 0xFF)
        val ch = c.toChar()
        if (c < 0x80 && (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch in URI_SAFE)) b.append(ch)
        else { b.append('%'); b.append("0123456789ABCDEF"[c shr 4]); b.append("0123456789ABCDEF"[c and 15]) }
    }
    return b.toString()
}

/** Comme Uri.decode d'Android. */
fun uriDecode(s: String): String {
    val out = ArrayList<Byte>()
    val b = StringBuilder()
    fun flush() { if (out.isNotEmpty()) { b.append(out.toByteArray().decodeToString()); out.clear() } }
    var i = 0
    while (i < s.length) {
        val c = s[i]
        if (c == '%' && i + 3 <= s.length) {
            val h = s.substring(i + 1, i + 3).toIntOrNull(16)
            if (h != null) { out.add(h.toByte()); i += 3; continue }
        }
        flush()
        b.append(c)
        i++
    }
    flush()
    return b.toString()
}

/** Formate un nombre avec au plus [decimals] chiffres après la virgule (virgule française), sans zéros inutiles. */
fun decimalFr(x: Double, decimals: Int = 3): String {
    var f = 1L
    repeat(decimals) { f *= 10 }
    val neg = x < 0
    val r = kotlin.math.floor(kotlin.math.abs(x) * f + 0.5).toLong()
    val ip = r / f
    val frac = (r % f).toString().padStart(decimals, '0').trimEnd('0')
    val s = if (frac.isEmpty()) ip.toString() else "$ip,$frac"
    return if (neg && r != 0L) "-$s" else s
}

/** Méthode réservée à un fil d'exécution à la fois (Android) ; sans effet sur iPhone. */
@OptIn(ExperimentalMultiplatform::class)
@OptionalExpectation
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER)
expect annotation class Synchronized()

/** Fil d'exécution pour les tâches longues (fichiers, réseau). */
expect val IoDispatcher: kotlinx.coroutines.CoroutineDispatcher

/** Lecture d'une page web (texte) ; null si erreur ou réponse autre que 200. Bloquant : à appeler sur [IoDispatcher]. */
expect fun httpGetText(url: String, userAgent: String): String?

/** Réponse HTTP : [code] = statut (200, 404, 429…), -1 si pas de réseau ou délai dépassé ; [body] même en cas d'erreur. */
class HttpReply(val code: Int, val body: String?)

/** Lecture d'une page web avec son statut, pour dire la vraie raison d'un échec. Bloquant : à appeler sur [IoDispatcher]. */
expect fun httpGet(url: String, userAgent: String): HttpReply

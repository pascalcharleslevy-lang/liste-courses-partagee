package fr.pascal.listecourses.platform

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/*
 * Format du fichier de sauvegarde (.lup) :
 *   « LISTUP-SAUVEGARDE-1\n », sel (16 octets), nombre d'itérations PBKDF2 (entier),
 *   puis des morceaux chiffrés : [dernier ? 1 : 0] [taille] [nonce 12 octets] [texte chiffré AES-256-GCM].
 * Chaque morceau contient au plus 1 Mo, avec son numéro et l'indication « dernier » vérifiés (rien ne peut être
 * coupé, retiré ou déplacé sans que la lecture échoue). Le contenu déchiffré est compressé (deflate) et se lit
 * comme une suite d'entrées : [longueur du chemin][chemin][taille][octets], terminée par une longueur 0.
 */
private val MAGIC = "LISTUP-SAUVEGARDE-1\n".encodeToByteArray()
private const val ITERATIONS = 120_000
private const val CHUNK = 1 shl 20

private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKey {
    val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val k = f.generateSecret(PBEKeySpec(password.toCharArray(), salt, iterations, 256)).encoded
    return SecretKeySpec(k, "AES")
}

private fun aad(index: Long, last: Boolean) = ByteBuffer.allocate(9).putLong(index).put(if (last) 1 else 0).array()

/** Chiffre ce qu'on y écrit, par morceaux de 1 Mo. */
private class SealOut(private val out: OutputStream, private val key: SecretKey) : OutputStream() {
    private val buf = ByteArray(CHUNK)
    private var n = 0
    private var index = 0L
    private var closed = false

    override fun write(b: Int) {
        if (n == CHUNK) emit(false)
        buf[n++] = b.toByte()
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        var o = off
        var l = len
        while (l > 0) {
            if (n == CHUNK) emit(false)
            val k = minOf(l, CHUNK - n)
            System.arraycopy(b, o, buf, n, k)
            n += k; o += k; l -= k
        }
    }

    private fun emit(last: Boolean) {
        val nonce = secureRandomBytes(12)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
        c.updateAAD(aad(index, last))
        val ct = c.doFinal(buf, 0, n)
        val d = DataOutputStream(out)
        d.writeByte(if (last) 1 else 0)
        d.writeInt(ct.size)
        d.write(nonce)
        d.write(ct)
        d.flush()
        index++
        n = 0
    }

    override fun close() {
        if (closed) return
        closed = true
        emit(true)
        out.close()
    }
}

/** Déchiffre les morceaux un à un. */
private class OpenIn(private val inp: DataInputStream, private val key: SecretKey) : InputStream() {
    private var buf = ByteArray(0)
    private var pos = 0
    private var index = 0L
    private var ended = false

    private fun next(): Boolean {
        if (ended) return false
        val flag = inp.readUnsignedByte()
        val len = inp.readInt()
        if (flag > 1 || len < 16 || len > CHUNK + 16) throw if (index == 0L) IOException("Ce fichier n’est pas une sauvegarde ListUp") else IOException("Sauvegarde abîmée")
        val nonce = ByteArray(12).also { inp.readFully(it) }
        val ct = ByteArray(len).also { inp.readFully(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, nonce))
        c.updateAAD(aad(index, flag == 1))
        buf = try { c.doFinal(ct) } catch (e: AEADBadTagException) {
            if (index == 0L) throw WrongPassword() else throw IOException("Sauvegarde abîmée")
        }
        pos = 0
        index++
        if (flag == 1) ended = true
        return true
    }

    override fun read(): Int {
        while (pos >= buf.size) if (!next()) return -1
        return buf[pos++].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        while (pos >= buf.size) if (!next()) return -1
        val k = minOf(len, buf.size - pos)
        System.arraycopy(buf, pos, b, off, k)
        pos += k
        return k
    }
}

actual fun writeEncryptedArchive(entries: List<ArchiveEntry>, password: String, out: PFile, onProgress: (Long, Long) -> Unit) {
    val tmp = File(out.path + ".tmp")
    val salt = secureRandomBytes(16)
    val key = deriveKey(password, salt, ITERATIONS)
    val total = entries.sumOf { it.size }
    var done = 0L
    val def = Deflater(Deflater.BEST_SPEED)
    try {
        val bos = BufferedOutputStream(FileOutputStream(tmp), 1 shl 16)
        val head = DataOutputStream(bos)
        head.write(MAGIC)
        head.write(salt)
        head.writeInt(ITERATIONS)
        head.flush()
        val z = DataOutputStream(DeflaterOutputStream(SealOut(bos, key), def, 1 shl 16))
        z.use {
            for (e in entries) {
                val bytes = runCatching { e.read() }.getOrNull()
                if (bytes != null) {
                    val p = e.path.encodeToByteArray()
                    z.writeShort(p.size)
                    z.write(p)
                    z.writeLong(bytes.size.toLong())
                    z.write(bytes)
                }
                done += e.size
                onProgress(done, total)
            }
            z.writeShort(0)
        }
        File(out.path).delete()
        if (!tmp.renameTo(File(out.path))) throw IOException("Écriture impossible")
    } catch (e: Throwable) {
        tmp.delete()
        throw e
    } finally {
        def.end()
    }
}

actual fun readEncryptedArchive(file: PFile, password: String, dir: PFile) {
    val root = File(dir.path).apply { mkdirs() }.canonicalFile
    DataInputStream(BufferedInputStream(FileInputStream(file.path), 1 shl 16)).use { d ->
        val m = ByteArray(MAGIC.size)
        val ok = runCatching { d.readFully(m) }.isSuccess && m.contentEquals(MAGIC)
        if (!ok) throw IOException("Ce fichier n’est pas une sauvegarde ListUp")
        val salt = ByteArray(16).also { d.readFully(it) }
        val iterations = d.readInt()
        if (iterations !in 1..10_000_000) throw IOException("Sauvegarde abîmée")
        val key = deriveKey(password, salt, iterations)
        val inf = java.util.zip.Inflater()
        try {
        val z = DataInputStream(InflaterInputStream(OpenIn(d, key), inf, 1 shl 16))
        val buf = ByteArray(1 shl 16)
        while (true) {
            val pl = z.readUnsignedShort()
            if (pl == 0) break
            val rel = ByteArray(pl).also { z.readFully(it) }.decodeToString()
            var size = z.readLong()
            if (size < 0) throw IOException("Sauvegarde abîmée")
            val f = File(root, rel).canonicalFile
            if (!f.path.startsWith(root.path + File.separator)) throw IOException("Sauvegarde abîmée")
            f.parentFile?.mkdirs()
            FileOutputStream(f).use { o ->
                while (size > 0) {
                    val k = z.read(buf, 0, minOf(buf.size.toLong(), size).toInt())
                    if (k < 0) throw IOException("Sauvegarde abîmée")
                    o.write(buf, 0, k)
                    size -= k
                }
            }
        }
        } finally {
            inf.end()
        }
    }
}

actual fun fileSize(f: PFile): Long = File(f.path).length()

actual fun isDirectory(f: PFile): Boolean = File(f.path).isDirectory

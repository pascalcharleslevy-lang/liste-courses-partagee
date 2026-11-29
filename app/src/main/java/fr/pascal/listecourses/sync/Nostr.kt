package fr.pascal.listecourses.sync

import android.util.Base64
import java.math.BigInteger
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Petits outils pour le rendez-vous par relais Nostr publics et gratuits :
 * signature Schnorr (BIP-340, obligatoire pour publier un événement Nostr)
 * et chiffrement AES-GCM avec la clé de la liste (les relais ne voient rien du contenu).
 */
object Nostr {
    private val P = BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F", 16)
    private val N = BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141", 16)
    private val G = Pt(
        BigInteger("79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798", 16),
        BigInteger("483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8", 16),
    )
    private val rnd = SecureRandom()

    private data class Pt(val x: BigInteger, val y: BigInteger)

    private fun add(a: Pt?, b: Pt?): Pt? {
        if (a == null) return b
        if (b == null) return a
        if (a.x == b.x && a.y != b.y) return null
        val l = if (a == b) {
            BigInteger.valueOf(3).multiply(a.x.pow(2)).multiply(BigInteger.valueOf(2).multiply(a.y).modInverse(P)).mod(P)
        } else {
            b.y.subtract(a.y).multiply(b.x.subtract(a.x).modInverse(P)).mod(P)
        }
        val x = l.pow(2).subtract(a.x).subtract(b.x).mod(P)
        return Pt(x, l.multiply(a.x.subtract(x)).subtract(a.y).mod(P))
    }

    private fun mul(p: Pt, k: BigInteger): Pt {
        var r: Pt? = null
        var q: Pt? = p
        for (i in 0 until k.bitLength()) {
            if (k.testBit(i)) r = add(r, q)
            q = add(q, q)
        }
        return r!!
    }

    private fun b32(x: BigInteger): ByteArray {
        val b = x.toByteArray()
        return when {
            b.size == 32 -> b
            b.size > 32 -> b.copyOfRange(b.size - 32, b.size)
            else -> ByteArray(32 - b.size) + b
        }
    }

    fun sha256(vararg parts: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        parts.forEach { md.update(it) }
        return md.digest()
    }

    private fun tagged(tag: String, vararg parts: ByteArray): ByteArray {
        val t = sha256(tag.toByteArray())
        return sha256(t, t, *parts)
    }

    fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun unhex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    fun newPrivateKey(): String {
        while (true) {
            val b = ByteArray(32).also { rnd.nextBytes(it) }
            val d = BigInteger(1, b)
            if (d.signum() > 0 && d < N) return hex(b)
        }
    }

    fun publicKey(privHex: String): String = hex(b32(mul(G, BigInteger(1, unhex(privHex))).x))

    fun sign(privHex: String, msg: ByteArray): String {
        var d = BigInteger(1, unhex(privHex))
        val pp = mul(G, d)
        if (pp.y.testBit(0)) d = N.subtract(d)
        val aux = ByteArray(32).also { rnd.nextBytes(it) }
        val t = b32(d).zip(tagged("BIP0340/aux", aux)) { a, b -> (a.toInt() xor b.toInt()).toByte() }.toByteArray()
        val k0 = BigInteger(1, tagged("BIP0340/nonce", t, b32(pp.x), msg)).mod(N)
        val r = mul(G, k0)
        val k = if (r.y.testBit(0)) N.subtract(k0) else k0
        val e = BigInteger(1, tagged("BIP0340/challenge", b32(r.x), b32(pp.x), msg)).mod(N)
        return hex(b32(r.x) + b32(k.add(e.multiply(d)).mod(N)))
    }

    // ---------- chiffrement avec la clé de la liste ----------

    private fun aes(listKey: String) = SecretKeySpec(sha256(("lcp-key:" + listKey).toByteArray()), "AES")

    private const val B64 = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING

    fun encrypt(listKey: String, plain: String): String {
        val iv = ByteArray(12).also { rnd.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, aes(listKey), GCMParameterSpec(128, iv))
        return Base64.encodeToString(iv + c.doFinal(plain.toByteArray(Charsets.UTF_8)), B64)
    }

    fun decrypt(listKey: String, enc: String): String? = runCatching {
        val all = Base64.decode(enc, B64)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, aes(listKey), GCMParameterSpec(128, all.copyOfRange(0, 12)))
        String(c.doFinal(all.copyOfRange(12, all.size)), Charsets.UTF_8)
    }.getOrNull()

    /** Sujet public d'une liste sur les relais (ne révèle ni l'id ni la clé). */
    fun topic(listId: String, listKey: String) = hex(sha256(("lcp-topic:$listId:$listKey").toByteArray())).take(32)
}

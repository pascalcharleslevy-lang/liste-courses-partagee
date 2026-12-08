package fr.pascal.listecourses.platform

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/*
 * Mot de passe de sauvegarde gardé sur le téléphone, chiffré par une clé du coffre d'Android
 * (Android Keystore : la clé ne sort jamais du téléphone).
 */
private const val ALIAS = "listup-sauvegarde"

private fun vaultKey(): SecretKey {
    val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
    val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    g.init(
        KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build(),
    )
    return g.generateKey()
}

actual fun protectSecret(s: String): String = runCatching {
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.ENCRYPT_MODE, vaultKey())
    "k:" + Base64.getEncoder().encodeToString(c.iv + c.doFinal(s.encodeToByteArray()))
}.getOrElse {
    // coffre indisponible (rare) : gardé dans le dossier privé de l'appli
    "p:" + Base64.getEncoder().encodeToString(s.encodeToByteArray())
}

actual fun unprotectSecret(s: String): String? = runCatching {
    when {
        s.startsWith("k:") -> {
            val b = Base64.getDecoder().decode(s.substring(2))
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, vaultKey(), GCMParameterSpec(128, b, 0, 12))
            c.doFinal(b, 12, b.size - 12).decodeToString()
        }
        s.startsWith("p:") -> Base64.getDecoder().decode(s.substring(2)).decodeToString()
        else -> null
    }
}.getOrNull()

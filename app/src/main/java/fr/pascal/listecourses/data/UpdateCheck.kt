package fr.pascal.listecourses.data

import fr.pascal.listecourses.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Mise à jour sans store : l'appli regarde la dernière version publiée sur GitHub (Releases)
 * et propose de télécharger le nouvel APK, qui s'installe par-dessus (même clé de signature).
 */
object UpdateCheck {
    const val APK_NAME = "un-caddie-pour-deux.apk"
    val downloadUrl = "https://github.com/${BuildConfig.REPO}/releases/latest/download/$APK_NAME"

    /** Numéro de la version plus récente disponible, ou null. */
    val newVersion = MutableStateFlow<String?>(null)

    suspend fun check() = withContext(Dispatchers.IO) {
        if (BuildConfig.DEBUG) return@withContext // version de test : signée autrement, pas de mise à jour automatique
        runCatching {
            val c = URL("https://api.github.com/repos/${BuildConfig.REPO}/releases/latest").openConnection() as HttpURLConnection
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "UnCaddiePourDeux")
            c.connectTimeout = 6000
            c.readTimeout = 8000
            try {
                if (c.responseCode == 200) {
                    val tag = JSONObject(c.inputStream.bufferedReader().readText()).optString("tag_name").removePrefix("v")
                    if (newer(tag, BuildConfig.VERSION_NAME)) newVersion.value = tag
                }
            } finally {
                c.disconnect()
            }
        }
    }

    fun newer(a: String, b: String): Boolean {
        val x = a.split('.', '-').mapNotNull { it.toIntOrNull() }
        val y = b.split('.', '-').mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = (x.getOrNull(i) ?: 0) - (y.getOrNull(i) ?: 0)
            if (d != 0) return d > 0
        }
        return false
    }
}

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
    /** Page de la dernière version (repli si l'APK n'est pas trouvé dans la réponse). */
    var downloadUrl = "https://github.com/${BuildConfig.REPO}/releases/latest"
        private set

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
                    val j = JSONObject(c.inputStream.bufferedReader().readText())
                    val tag = j.optString("tag_name").removePrefix("v")
                    // L'APK porte le numéro de version : un-caddie-pour-deux-X.Y.Z.apk
                    val assets = j.optJSONArray("assets")
                    val urls = (0 until (assets?.length() ?: 0)).mapNotNull { assets!!.optJSONObject(it)?.optString("browser_download_url") }
                        .filter { it.endsWith(".apk") }
                    (urls.firstOrNull { it.contains("-$tag.apk") } ?: urls.firstOrNull())?.let { downloadUrl = it }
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

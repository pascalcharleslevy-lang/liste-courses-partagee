package fr.pascal.listecourses.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import fr.pascal.listecourses.BuildConfig
import kotlinx.coroutines.launch
import java.io.File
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

    // ---------- Installation directe depuis l'appli : 1 appui + la confirmation d'Android ----------

    /** Avancement du téléchargement (0..1), ou null quand rien n'est en cours. */
    val progress = MutableStateFlow<Float?>(null)
    /** On attend que l'utilisateur autorise l'appli à installer (première fois seulement). */
    private var waitingPermission = false

    fun install(ctx: Context, scope: kotlinx.coroutines.CoroutineScope) {
        if (progress.value != null) return
        val app = ctx.applicationContext
        if (Build.VERSION.SDK_INT >= 26 && !app.packageManager.canRequestPackageInstalls()) {
            waitingPermission = true
            runCatching {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}")))
            }.onFailure { openInBrowser(ctx) }
            return
        }
        progress.value = 0f
        scope.launch(Dispatchers.IO) {
            val ok = runCatching { installNow(app) }.onFailure { android.util.Log.w("UpdateCheck", "install", it) }.isSuccess
            progress.value = null
            if (!ok) withContext(Dispatchers.Main) { openInBrowser(ctx) }
        }
    }

    /** Au retour du réglage « installer des applis » : on continue tout seul. */
    fun resume(ctx: Context, scope: kotlinx.coroutines.CoroutineScope) {
        if (!waitingPermission) return
        waitingPermission = false
        if (Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()) install(ctx, scope)
    }

    private fun openInBrowser(ctx: Context) {
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private fun installNow(ctx: Context) {
        val file = File(ctx.cacheDir, "mise-a-jour.apk")
        val c = URL(downloadUrl).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "UnCaddiePourDeux")
        c.instanceFollowRedirects = true
        c.connectTimeout = 10_000; c.readTimeout = 20_000
        try {
            if (c.responseCode != 200) error("HTTP ${c.responseCode}")
            val total = c.contentLengthLong.takeIf { it > 0 } ?: -1L
            c.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024); var done = 0L
                    while (true) {
                        val n = input.read(buf); if (n < 0) break
                        out.write(buf, 0, n); done += n
                        if (total > 0) progress.value = (done.toFloat() / total).coerceIn(0f, 1f)
                    }
                }
            }
        } finally { c.disconnect() }
        val pi = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(ctx.packageName)
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = pi.createSession(params)
        pi.openSession(id).use { session ->
            session.openWrite("apk", 0, file.length()).use { out -> file.inputStream().use { it.copyTo(out) }; session.fsync(out) }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val status = PendingIntent.getBroadcast(ctx, 7, Intent(ctx, UpdateReceiver::class.java).setAction(UpdateReceiver.ACTION), flags)
            session.commit(status.intentSender)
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

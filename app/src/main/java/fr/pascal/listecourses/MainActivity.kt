package fr.pascal.listecourses

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.data.init
import fr.pascal.listecourses.sync.Sync
import fr.pascal.listecourses.ui.App
import fr.pascal.listecourses.ui.AndroidPlatform
import fr.pascal.listecourses.ui.LocalPlatform
import androidx.compose.runtime.CompositionLocalProvider
import fr.pascal.listecourses.ui.Incoming
import fr.pascal.listecourses.ui.theme.ListeCoursesTheme

class MainActivity : ComponentActivity() {

    private val askPermissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        startSyncIfAllowed()
        askBatteryOnce()
    }

    private fun neededPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= 33 -> arrayOf(
            Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.NEARBY_WIFI_DEVICES,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )
        Build.VERSION.SDK_INT >= 31 -> arrayOf(
            Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.ACCESS_FINE_LOCATION,
        )
        else -> arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private fun missing() = neededPermissions().filter {
        ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
    }

    private fun startSyncIfAllowed() {
        if (Repo.name.value.isNotBlank() && missing().isEmpty()) Sync.startNearby(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(this)
        fr.pascal.listecourses.data.Backup.restartApp = { RestartActivity.restart(this) }
        fr.pascal.listecourses.data.Backup.startAuto()
        enableEdgeToEdge()
        handle(intent)
        val platform = AndroidPlatform(this)
        setContent { CompositionLocalProvider(LocalPlatform provides platform) { ListeCoursesTheme { App() } } }
        // au tout premier lancement, la synchro démarre dès que le prénom est saisi
        lifecycleScope.launch { Repo.name.collect { if (it.isNotBlank()) ensureSync() } }
    }

    private var asked = false

    private fun ensureSync() {
        Sync.startInternet(this)
        fr.pascal.listecourses.sync.SyncService.start(this)
        val m = missing()
        if (m.isEmpty()) { Sync.startNearby(this); askBatteryOnce() }
        else if (!asked) { asked = true; askPermissions.launch(m.toTypedArray()) }
    }

    /** Une seule fois : autoriser l'appli à ignorer l'optimisation de la batterie, pour rester connectée en veille. */
    private fun askBatteryOnce() {
        val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
        if (pm.isIgnoringBatteryOptimizations(packageName)) return
        val prefs = getSharedPreferences("reglages", MODE_PRIVATE)
        if (prefs.getBoolean("batterie_demandee", false)) return
        prefs.edit().putBoolean("batterie_demandee", true).apply()
        runCatching {
            @Suppress("BatteryLife")
            startActivity(Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:$packageName")))
        }
    }

    private var lastClip: String? = null

    /** Secours : une invitation copiée (page web « Copier l'invitation ») est proposée à l'ouverture. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val desc = cm.primaryClipDescription ?: return
        if (!desc.hasMimeType("text/*")) return
        val t = runCatching { cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() }.getOrNull() ?: return
        if (t == lastClip) return
        lastClip = t
        if (t.contains("carte#")) {
            val cs = fr.pascal.listecourses.data.Cards.parseLink(t) ?: return
            if (!fr.pascal.listecourses.data.Cards.allKnown(cs) && Incoming.text.value == null) Incoming.offer.value = t
            return
        }
        val id = Regex("rejoindre#([A-Za-z0-9-]+)\\.[A-Za-z0-9]+").find(t)?.groupValues?.get(1) ?: return
        if (Repo.lists.value.none { it.id == id } && Incoming.text.value == null) Incoming.offer.value = t
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        // nouvelle version : vérifiée à chaque retour dans l'appli (et l'installation reprend si on revient des réglages)
        lifecycleScope.launch { fr.pascal.listecourses.data.UpdateCheck.check() }
        fr.pascal.listecourses.data.UpdateCheck.resume(this, lifecycleScope)
        if (Repo.name.value.isNotBlank()) ensureSync()
    }

    /** Invitation reçue : « Partager » depuis WhatsApp (texte) ou lien ouvert. */
    private fun handle(intent: Intent?) {
        intent ?: return
        val extra = intent.getStringExtra("i")
        val card = intent.getStringExtra("c")
        val text = if (card != null) "carte#$card" else if (extra != null) "rejoindre#$extra" else when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_VIEW -> intent.dataString
            else -> null
        }
        if (text != null && (text.contains("rejoindre#") || text.contains("carte#"))) Incoming.text.value = text
    }
}

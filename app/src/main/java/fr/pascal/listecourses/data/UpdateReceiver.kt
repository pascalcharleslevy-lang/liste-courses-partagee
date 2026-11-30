package fr.pascal.listecourses.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import fr.pascal.listecourses.sync.SyncService

/** Suit l'installation d'une mise à jour, et relance la synchro juste après. */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            ACTION -> if (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999) == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                // la fenêtre « Mettre à jour ? » d'Android
                val confirm = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
                confirm?.let { runCatching { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            }
            Intent.ACTION_MY_PACKAGE_REPLACED -> SyncService.start(ctx)
        }
    }

    companion object { const val ACTION = "fr.pascal.listecourses.INSTALL_STATUS" }
}

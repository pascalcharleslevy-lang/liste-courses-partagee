package fr.pascal.listecourses.sync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.data.init

/**
 * Garde la synchro active quand l'appli n'est plus à l'écran (téléphone en veille compris).
 * Android exige une notification pour ce type de service : elle est mise au plus discret
 * (canal « minimal », sans son), et n'apparaît pas du tout si l'appli n'a pas le droit de notifier (Android 13+).
 */
class SyncService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ok = runCatching {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            else startForeground(1, notification())
        }
        if (ok.isFailure) { Log.w("SyncService", "start", ok.exceptionOrNull()); stopSelf(); return START_NOT_STICKY }
        Repo.init(this)
        if (Repo.name.value.isNotBlank()) Sync.startInternet(this)
        // sauvegarde automatique (au plus une fois par semaine) tant que la synchro tourne
        fr.pascal.listecourses.data.Backup.startAuto()
        return START_STICKY
    }

    private fun notification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Synchro", NotificationManager.IMPORTANCE_MIN).apply {
                setShowBadge(false); setSound(null, null); enableVibration(false)
            })
        }
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else @Suppress("DEPRECATION") Notification.Builder(this)
        return b.setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle("Synchro des listes")
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "synchro"

        fun start(ctx: Context) {
            runCatching {
                val i = Intent(ctx, SyncService::class.java)
                if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
            }.onFailure { Log.w("SyncService", "start", it) }
        }
    }
}

package fr.pascal.listecourses.sync

import android.content.Context

/** Point d'entrée de la synchro : à proximité (Nearby) et par Internet (WebRTC + relais Nostr). */
object Sync {
    private var hubReady = false

    /** Synchro par Internet : ne demande aucune autorisation particulière. */
    fun startInternet(ctx: Context) {
        if (!hubReady) { SyncHub.init(); hubReady = true }
        fr.pascal.listecourses.data.PcLink.onListsChanged = { listsChanged() }
        RemoteSync.start(ctx)
        Blossom.start()
    }

    /** Synchro à proximité : demande Bluetooth / appareils à proximité / position. */
    fun startNearby(ctx: Context) {
        if (!hubReady) { SyncHub.init(); hubReady = true }
        NearbySync.start(ctx)
    }

    /** Une liste a été créée ou rejointe. */
    fun listsChanged() {
        SyncHub.sayHello()
        RemoteSync.refresh()
    }
}

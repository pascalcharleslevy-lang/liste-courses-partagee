package fr.pascal.listecourses.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import fr.pascal.listecourses.data.Repo

/**
 * Canal « à proximité » : Bluetooth / Wi-Fi direct avec Google Nearby Connections (gratuit, sans serveur).
 * Fonctionne en magasin même sans réseau mobile. Le protocole est dans [SyncHub].
 */
object NearbySync {
    private const val TAG = "NearbySync"
    private const val SERVICE_ID = "fr.pascal.listecourses"

    private lateinit var client: ConnectionsClient
    private var started = false
    private val pending = HashMap<String, Pair<String, String>>()

    fun start(ctx: Context) {
        if (started) return
        started = true
        client = Nearby.getConnectionsClient(ctx.applicationContext)
        val me = "${Repo.deviceId}|${Repo.name.value}"
        client.startAdvertising(me, SERVICE_ID, lifecycle, AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
            .addOnFailureListener { Log.w(TAG, "advertising", it) }
        client.startDiscovery(SERVICE_ID, discovery, DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
            .addOnFailureListener { Log.w(TAG, "discovery", it) }
    }

    private val discovery = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            if (info.serviceId != SERVICE_ID) return
            val theirDev = info.endpointName.substringBefore('|')
            if (Repo.deviceId < theirDev) return // un seul des deux demande la connexion
            client.requestConnection("${Repo.deviceId}|${Repo.name.value}", endpointId, lifecycle)
                .addOnFailureListener { Log.w(TAG, "requestConnection", it) }
        }

        override fun onEndpointLost(endpointId: String) {}
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            pending[endpointId] = info.endpointName.substringBefore('|') to info.endpointName.substringAfter('|')
            client.acceptConnection(endpointId, payloads)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            val (dev, name) = pending.remove(endpointId) ?: return
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                SyncHub.onConnected("near:$endpointId", dev, name, "à proximité") { text -> send(endpointId, text) }
            }
        }

        override fun onDisconnected(endpointId: String) {
            SyncHub.onDisconnected("near:$endpointId")
        }
    }

    private val payloads = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val bytes = payload.asBytes() ?: return
            SyncHub.onMessage("near:$endpointId", String(bytes, Charsets.UTF_8))
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }

    private fun send(endpointId: String, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.size > ConnectionsClient.MAX_BYTES_DATA_SIZE) {
            Log.w(TAG, "message trop gros (${bytes.size} octets)")
            return
        }
        client.sendPayload(endpointId, Payload.fromBytes(bytes))
    }
}

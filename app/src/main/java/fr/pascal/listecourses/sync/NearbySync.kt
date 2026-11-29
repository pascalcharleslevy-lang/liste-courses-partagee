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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Synchronisation directe entre téléphones proches (Bluetooth, Wi-Fi direct), sans serveur,
 * avec Google Nearby Connections (gratuit). Chaque téléphone s'annonce et cherche les autres
 * en même temps ; dès que deux téléphones se trouvent, ils se connectent, échangent la liste
 * des listes qu'ils ont en commun, puis leurs journaux complets. Ensuite chaque mouvement
 * part immédiatement vers les téléphones connectés.
 */
object NearbySync {
    private const val TAG = "NearbySync"
    private const val SERVICE_ID = "fr.pascal.listecourses"
    private const val CHUNK = 60

    private lateinit var client: ConnectionsClient
    private var started = false

    /** endpointId -> identifiant du téléphone d'en face */
    private val peers = HashMap<String, String>()
    private val _peerNames = MutableStateFlow<List<String>>(emptyList())
    val peerNames: StateFlow<List<String>> = _peerNames
    private val names = HashMap<String, String>()

    private val _status = MutableStateFlow("Synchro arrêtée")
    val status: StateFlow<String> = _status

    fun start(ctx: Context) {
        if (started) return
        started = true
        client = Nearby.getConnectionsClient(ctx.applicationContext)
        Repo.onLocalOp = { listId, op -> broadcast(JSONObject().put("t", "op").put("l", listId).put("op", op)) }
        val me = "${Repo.deviceId}|${Repo.name.value}"
        client.startAdvertising(me, SERVICE_ID, lifecycle, AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
            .addOnFailureListener { Log.w(TAG, "advertising", it); _status.value = "Synchro : erreur d’annonce (${it.message})" }
        client.startDiscovery(SERVICE_ID, discovery, DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
            .addOnSuccessListener { _status.value = "Recherche des téléphones proches…" }
            .addOnFailureListener { Log.w(TAG, "discovery", it); _status.value = "Synchro : erreur de recherche (${it.message})" }
    }

    fun stop() {
        if (!started) return
        started = false
        client.stopAllEndpoints()
        client.stopAdvertising()
        client.stopDiscovery()
        peers.clear()
        refresh()
        _status.value = "Synchro arrêtée"
    }

    private fun refresh() {
        _peerNames.value = peers.values.map { names[it] ?: "?" }
    }

    private val discovery = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            if (info.serviceId != SERVICE_ID || endpointId in peers) return
            val theirDev = info.endpointName.substringBefore('|')
            // un seul des deux demande la connexion, pour éviter les doublons
            if (Repo.deviceId < theirDev) return
            client.requestConnection("${Repo.deviceId}|${Repo.name.value}", endpointId, lifecycle)
                .addOnFailureListener { Log.w(TAG, "requestConnection", it) }
        }

        override fun onEndpointLost(endpointId: String) {}
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            val dev = info.endpointName.substringBefore('|')
            names[dev] = info.endpointName.substringAfter('|')
            peers[endpointId] = dev
            // Prototype : on accepte tout téléphone qui a l'appli ; seules les listes en commun sont échangées.
            client.acceptConnection(endpointId, payloads)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                refresh()
                _status.value = "Connecté"
                send(endpointId, hello(reply = false))
            } else {
                peers.remove(endpointId)
                refresh()
            }
        }

        override fun onDisconnected(endpointId: String) {
            peers.remove(endpointId)
            commonLists.remove(endpointId)
            refresh()
            if (peers.isEmpty()) _status.value = "Recherche des téléphones proches…"
        }
    }

    private val payloads = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val bytes = payload.asBytes() ?: return
            val msg = runCatching { JSONObject(String(bytes, Charsets.UTF_8)) }.getOrNull() ?: return
            handle(endpointId, msg)
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }

    private fun handle(endpointId: String, msg: JSONObject) {
        val theirDev = peers[endpointId] ?: return
        when (msg.optString("t")) {
            "hello" -> {
                val theirs = msg.optJSONArray("lists") ?: JSONArray()
                val common = (0 until theirs.length()).map { theirs.getString(it) }.filter { Repo.doc(it) != null }
                commonLists[endpointId] = common.toMutableSet()
                if (!msg.optBoolean("reply")) send(endpointId, hello(reply = true))
                for (listId in common) {
                    val doc = Repo.doc(listId) ?: continue
                    // jamais envoyer une liste à quelqu'un qui en a été retiré
                    if (doc.state().members.any { it.dev == theirDev && !it.active }) continue
                    val ops = synchronized(Repo) { doc.ops.toList() }
                    val parts = ops.chunked(CHUNK).ifEmpty { listOf(emptyList()) }
                    // on envoie tout en un seul « lot » logique : la fusion a besoin du journal complet
                    val all = JSONArray(ops.map { it.getString("id") })
                    parts.forEachIndexed { idx, part ->
                        send(endpointId, JSONObject().put("t", "ops").put("l", listId).put("part", idx).put("of", parts.size)
                            .put("ops", JSONArray(part)).put("ids", if (idx == parts.size - 1) all else JSONArray()))
                    }
                }
            }
            "ops" -> {
                val listId = msg.optString("l")
                val buf = pending.getOrPut(endpointId + listId) { mutableListOf() }
                val arr = msg.optJSONArray("ops") ?: JSONArray()
                for (i in 0 until arr.length()) buf.add(arr.getJSONObject(i))
                if (msg.optInt("part") == msg.optInt("of") - 1) {
                    pending.remove(endpointId + listId)
                    Repo.receiveFull(listId, buf)
                }
            }
            "op" -> {
                val listId = msg.optString("l")
                val doc = Repo.doc(listId) ?: return
                if (doc.state().members.any { it.dev == theirDev && !it.active }) return
                msg.optJSONObject("op")?.let { Repo.receiveOne(listId, it) }
            }
        }
    }

    private val pending = HashMap<String, MutableList<JSONObject>>()
    /** endpointId -> listes que les deux téléphones ont en commun */
    private val commonLists = HashMap<String, MutableSet<String>>()

    private fun hello(reply: Boolean) = JSONObject().put("t", "hello").put("reply", reply).put("lists", JSONArray(Repo.listIds()))

    /** À appeler quand on crée ou rejoint une liste pendant qu'on est déjà connecté. */
    fun sayHello() {
        if (!started) return
        peers.keys.toList().forEach { send(it, hello(reply = false)) }
    }

    private fun send(endpointId: String, msg: JSONObject) {
        if (!started) return
        val bytes = msg.toString().toByteArray(Charsets.UTF_8)
        if (bytes.size > ConnectionsClient.MAX_BYTES_DATA_SIZE) {
            Log.w(TAG, "message trop gros (${bytes.size} octets), ignoré")
            return
        }
        client.sendPayload(endpointId, Payload.fromBytes(bytes))
    }

    private fun broadcast(msg: JSONObject) {
        val listId = msg.optString("l")
        val doc = Repo.doc(listId) ?: return
        val removed = doc.state().members.filter { !it.active }.map { it.dev }.toSet()
        peers.filter { it.value !in removed && commonLists[it.key]?.contains(listId) == true }.keys.forEach { send(it, msg) }
    }
}

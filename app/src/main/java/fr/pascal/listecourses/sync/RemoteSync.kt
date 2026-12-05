package fr.pascal.listecourses.sync

import android.content.Context
import android.util.Log
import fr.pascal.listecourses.data.PcLink
import fr.pascal.listecourses.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit

/**
 * Canal « par Internet », sans serveur à nous :
 *  - rendez-vous : des relais Nostr publics et gratuits transmettent de courts messages chiffrés
 *    avec la clé de la liste (présence, offre et réponse WebRTC) ; ils ne voient rien du contenu ;
 *  - connexion : WebRTC direct de téléphone à téléphone (serveur STUN public pour trouver son adresse) ;
 *  - secours : si la connexion directe échoue (réseaux mobiles qui la bloquent), les messages de synchro
 *    passent eux-mêmes par les relais Nostr, chiffrés avec la clé de la liste (sans les photos de tickets).
 */
object RemoteSync {
    private const val TAG = "RemoteSync"
    private const val KIND = 25050 // événement éphémère : les relais le transmettent sans le garder
    private val RELAYS = listOf("wss://relay.damus.io", "wss://nos.lol", "wss://relay.primal.net")
    private val STUN = listOf("stun:stun.l.google.com:19302", "stun:stun1.l.google.com:19302")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val http = OkHttpClient.Builder().pingInterval(30, TimeUnit.SECONDS).build()
    private val sockets = HashMap<String, WebSocket>()
    private val seen = LinkedHashSet<String>()
    private var started = false
    private lateinit var factory: PeerConnectionFactory
    private lateinit var priv: String
    private lateinit var pub: String

    private class Conn(val dev: String, val name: String, val pc: PeerConnection, val started: Long) {
        var dc: DataChannel? = null
        var open = false
    }

    private val conns = HashMap<String, Conn>()

    /** Secours par les relais : un participant joignable seulement par là. */
    private class Relayed(val dev: String, val name: String, var listId: String, var last: Long) {
        var outSeq = 0
        var inSeq = 0
        var gapSince = 0L
        val ready = HashMap<Int, String>()
        val parts = HashMap<String, Array<String?>>()
    }

    private val relayed = HashMap<String, Relayed>()
    private val lastList = HashMap<String, String>() // dev -> une liste commune (pour chiffrer)
    /** Messages à publier : (liste ou canal personnel d'un PC, clé, contenu). */
    private val outbox = kotlinx.coroutines.channels.Channel<Triple<String, String, JSONObject>>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    private const val PIECE = 16_000

    fun start(ctx: Context) {
        if (started) return
        started = true
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(ctx.applicationContext).createInitializationOptions())
        factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
        priv = Repo.nostrKey()
        pub = Nostr.publicKey(priv)
        RELAYS.forEach { connectRelay(it) }
        // PC reliés : leur canal personnel passe par les mêmes relais
        PcLink.send = { ch, key, payload -> outbox.trySend(Triple(ch, key, JSONObject(payload.toString()))) }
        // envois espacés pour ne pas être limité par les relais
        scope.launch { for ((l, k, p) in outbox) { runCatching { publishWith(l, k, p) }; delay(150) } }
        scope.launch {
            while (isActive) {
                runCatching { tick() }.onFailure { Log.w(TAG, "tick", it) }
                delay(20_000)
            }
        }
    }

    /** À appeler quand on crée ou rejoint une liste : s'abonner tout de suite à son sujet. */
    fun refresh() {
        if (!started) return
        scope.launch { subscribeAll(); announce() }
    }

    // ---------------------------------------------------------------- relais Nostr

    private fun connectRelay(url: String) {
        val ws = http.newWebSocket(Request.Builder().url(url).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                synchronized(sockets) { sockets[url] = webSocket }
                subscribe(webSocket)
                scope.launch { announce() }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching { onRelayMessage(text) }.onFailure { Log.w(TAG, "relay msg", it) }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = retry()
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = retry()

            private fun retry() {
                synchronized(sockets) { sockets.remove(url) }
                scope.launch { delay(15_000); if (started) connectRelay(url) }
            }
        })
        Log.d(TAG, "relay $url ${ws.hashCode()}")
    }

    private fun topics(): Map<String, String> = Repo.listIds().mapNotNull { id ->
        Repo.doc(id)?.let { Nostr.topic(id, it.key) to id }
    }.toMap()

    /** Sujets des canaux personnels des PC reliés : sujet -> (pid, clé). */
    private fun selfTopics(): Map<String, Pair<String, String>> = PcLink.channels().associate { (ch, key) ->
        Nostr.topic(ch, key) to (ch.removePrefix("self:") to key)
    }

    private fun subscribe(ws: WebSocket) {
        val t = topics().keys + selfTopics().keys
        if (t.isEmpty()) return
        val filter = JSONObject().put("kinds", JSONArray(listOf(KIND))).put("#t", JSONArray(t.toList()))
            .put("since", System.currentTimeMillis() / 1000 - 60)
        ws.send(JSONArray().put("REQ").put("lcp").put(filter).toString())
    }

    private fun subscribeAll() {
        synchronized(sockets) { sockets.values.toList() }.forEach { subscribe(it) }
    }

    private fun publish(listId: String, payload: JSONObject) {
        val doc = Repo.doc(listId) ?: return
        publishWith(listId, doc.key, payload)
    }

    private fun publishWith(id: String, key: String, payload: JSONObject) {
        val topic = Nostr.topic(id, key)
        val content = Nostr.encrypt(key, payload.toString())
        val created = System.currentTimeMillis() / 1000
        // sérialisation exacte NIP-01 (aucun caractère à échapper : hex et base64url uniquement)
        val ser = "[0,\"$pub\",$created,$KIND,[[\"t\",\"$topic\"]],\"$content\"]"
        val id = Nostr.sha256(ser.toByteArray())
        val ev = JSONObject()
            .put("id", Nostr.hex(id)).put("pubkey", pub).put("created_at", created).put("kind", KIND)
            .put("tags", JSONArray().put(JSONArray().put("t").put(topic)))
            .put("content", content).put("sig", Nostr.sign(priv, id))
        val msg = JSONArray().put("EVENT").put(ev).toString()
        synchronized(sockets) { sockets.values.toList() }.forEach { it.send(msg) }
    }

    private fun onRelayMessage(text: String) {
        val arr = JSONArray(text)
        if (arr.optString(0) != "EVENT") return
        val ev = arr.optJSONObject(2) ?: return
        val evId = ev.optString("id")
        synchronized(seen) {
            if (!seen.add(evId)) return
            if (seen.size > 500) seen.remove(seen.first())
        }
        if (ev.optString("pubkey") == pub) return
        val tags = ev.optJSONArray("tags") ?: return
        var topic = ""
        for (i in 0 until tags.length()) {
            val t = tags.optJSONArray(i) ?: continue
            if (t.optString(0) == "t") topic = t.optString(1)
        }
        selfTopics()[topic]?.let { (pid, key) ->
            val plain = Nostr.decrypt(key, ev.optString("content")) ?: return
            runCatching { PcLink.onMessage(pid, fr.pascal.listecourses.json.JSONObject(plain)) }.onFailure { Log.w(TAG, "pc", it) }
            return
        }
        val listId = topics()[topic] ?: return
        val doc = Repo.doc(listId) ?: return
        val plain = Nostr.decrypt(doc.key, ev.optString("content")) ?: return
        val m = JSONObject(plain)
        val from = m.optString("dev")
        if (from == Repo.deviceId) return
        // PC relié à un participant (ListUp dans le navigateur) : « of » = le téléphone de cette personne
        if (m.optString("of").isNotEmpty()) SyncHub.notePc(from, m.optString("of"), m.optString("ver"))
        if (doc.state().members.any { it.dev == from && !it.active }) return
        synchronized(relayed) {
            lastList[from] = listId
            relayed[from]?.last = System.currentTimeMillis()
        }
        when (m.optString("k")) {
            "m" -> if (m.optString("to") == Repo.deviceId) onRelayed(listId, from, m)
            "p" -> onPresence(listId, from, m.optString("name"))
            "o" -> if (m.optString("to") == Repo.deviceId) onOffer(listId, from, m.optString("name"), m.optString("sdp"))
            "a" -> if (m.optString("to") == Repo.deviceId) onAnswer(from, m.optString("sdp"))
        }
    }

    // ---------------------------------------------------------------- secours par les relais

    private fun startRelayed(dev: String, name: String) {
        val r = synchronized(relayed) {
            if (relayed.containsKey(dev)) return
            val l = lastList[dev] ?: return
            Relayed(dev, name, l, System.currentTimeMillis()).also { relayed[dev] = it }
        }
        Log.d(TAG, "secours par relais avec $dev")
        SyncHub.onConnected("nostr:$dev", dev, name, "par Internet") { text -> sendRelayed(r, text) }
    }

    private fun sendRelayed(r: Relayed, text: String) {
        val t = runCatching { JSONObject(text).optString("t") }.getOrDefault("")
        if (t == "file" || t == "getfile") return // photos trop lourdes pour les relais
        val key = Repo.doc(r.listId)?.key ?: return
        val seq = synchronized(relayed) { r.outSeq++ }
        val n = java.util.UUID.randomUUID().toString().take(8)
        val pieces = text.chunked(PIECE).ifEmpty { listOf("") }
        pieces.forEachIndexed { i, d ->
            outbox.trySend(Triple(r.listId, key, JSONObject().put("k", "m").put("dev", Repo.deviceId).put("name", Repo.name.value)
                .put("to", r.dev).put("s", seq).put("n", n).put("i", i).put("c", pieces.size).put("d", d)))
        }
    }

    private fun onRelayed(listId: String, from: String, m: JSONObject) {
        if (synchronized(relayed) { !relayed.containsKey(from) }) {
            lastList[from] = listId
            startRelayed(from, m.optString("name"))
        }
        val deliver = mutableListOf<String>()
        synchronized(relayed) {
            val r = relayed[from] ?: return
            val c = m.optInt("c"); val i = m.optInt("i"); val n = m.optString("n")
            if (c !in 1..200 || i !in 0 until c) return
            val buf = r.parts.getOrPut(n) { arrayOfNulls(c) }
            buf[i] = m.optString("d")
            if (buf.any { it == null }) return
            r.parts.remove(n)
            val seq = m.optInt("s")
            if (seq == 0 && r.inSeq > 0) { r.inSeq = 0; r.ready.clear() } // l'autre a redémarré
            if (seq < r.inSeq) return
            r.ready[seq] = buf.joinToString("")
            // remettre les messages dans l'ordre d'envoi
            while (r.ready.containsKey(r.inSeq)) { deliver.add(r.ready.remove(r.inSeq)!!); r.inSeq++ }
            r.gapSince = if (r.ready.isEmpty()) 0L else (r.gapSince.takeIf { it > 0 } ?: System.currentTimeMillis())
        }
        deliver.forEach { SyncHub.onMessage("nostr:$from", it) }
    }

    /** Messages perdus en route : on n'attend pas plus de 10 s ; relais muet depuis 75 s : on se considère déconnecté. */
    private fun checkRelayed() {
        val now = System.currentTimeMillis()
        val deliver = mutableListOf<Pair<String, String>>()
        val gone = mutableListOf<String>()
        synchronized(relayed) {
            for (r in relayed.values) {
                if (now - r.last > 75_000) { gone.add(r.dev); continue }
                if (r.gapSince > 0 && now - r.gapSince > 10_000 && r.ready.isNotEmpty()) {
                    r.inSeq = r.ready.keys.min()
                    while (r.ready.containsKey(r.inSeq)) { deliver.add(r.dev to r.ready.remove(r.inSeq)!!); r.inSeq++ }
                    r.gapSince = if (r.ready.isEmpty()) 0L else now
                }
            }
            gone.forEach { relayed.remove(it) }
        }
        deliver.forEach { (d, t) -> SyncHub.onMessage("nostr:$d", t) }
        gone.forEach { SyncHub.onDisconnected("nostr:$it") }
    }

    // ---------------------------------------------------------------- présence

    private fun announce() {
        Repo.listIds().forEach { id ->
            publish(id, JSONObject().put("k", "p").put("dev", Repo.deviceId).put("name", Repo.name.value))
        }
    }

    private fun tick() {
        // connexions bloquées : on abandonne pour réessayer
        val now = System.currentTimeMillis()
        synchronized(conns) {
            conns.values.filter { !it.open && now - it.started > 30_000 }.forEach { closeConn(it.dev) }
        }
        checkRelayed()
        subscribeAll()
        announce()
    }

    private fun onPresence(listId: String, dev: String, name: String) {
        if (SyncHub.isConnected(dev)) return // déjà relié (à proximité ou par Internet)
        synchronized(conns) { if (conns.containsKey(dev)) return }
        if (Repo.deviceId < dev) {
            // c'est l'autre qui appelle ; on se signale tout de suite pour accélérer
            publish(listId, JSONObject().put("k", "p").put("dev", Repo.deviceId).put("name", Repo.name.value))
            return
        }
        val c = newConn(dev, name) ?: return
        val dc = c.pc.createDataChannel("lcp", DataChannel.Init().apply { ordered = true })
        attach(c, dc)
        c.pc.createOffer(object : Sdp() {
            override fun onCreateSuccess(sdp: SessionDescription) {
                c.pc.setLocalDescription(Sdp(), sdp)
                sendWhenGathered(c) { local ->
                    publish(listId, JSONObject().put("k", "o").put("dev", Repo.deviceId).put("name", Repo.name.value)
                        .put("to", dev).put("sdp", local))
                }
            }
        }, MediaConstraints())
    }

    private fun onOffer(listId: String, dev: String, name: String, sdp: String) {
        if (SyncHub.isConnected(dev)) return
        closeConn(dev)
        val c = newConn(dev, name) ?: return
        c.pc.setRemoteDescription(object : Sdp() {
            override fun onSetSuccess() {
                c.pc.createAnswer(object : Sdp() {
                    override fun onCreateSuccess(sdp: SessionDescription) {
                        c.pc.setLocalDescription(Sdp(), sdp)
                        sendWhenGathered(c) { local ->
                            publish(listId, JSONObject().put("k", "a").put("dev", Repo.deviceId).put("name", Repo.name.value)
                                .put("to", dev).put("sdp", local))
                        }
                    }
                }, MediaConstraints())
            }
        }, SessionDescription(SessionDescription.Type.OFFER, sdp))
    }

    private fun onAnswer(dev: String, sdp: String) {
        val c = synchronized(conns) { conns[dev] } ?: return
        c.pc.setRemoteDescription(Sdp(), SessionDescription(SessionDescription.Type.ANSWER, sdp))
    }

    /** Sans « trickle ICE » : on attend d'avoir toutes ses adresses (max 5 s) puis on envoie la description complète. */
    private fun sendWhenGathered(c: Conn, send: (String) -> kotlin.Unit) {
        scope.launch {
            var waited = 0
            while (c.pc.iceGatheringState() != PeerConnection.IceGatheringState.COMPLETE && waited < 5000) {
                delay(200); waited += 200
            }
            c.pc.localDescription?.let { send(it.description) }
        }
    }

    // ---------------------------------------------------------------- WebRTC

    private fun newConn(dev: String, name: String): Conn? {
        val ice = STUN.map { PeerConnection.IceServer.builder(it).createIceServer() }
        val cfg = PeerConnection.RTCConfiguration(ice).apply { sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN }
        var conn: Conn? = null
        val pc = factory.createPeerConnection(cfg, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                if (state == PeerConnection.IceConnectionState.FAILED || state == PeerConnection.IceConnectionState.CLOSED) closeConn(dev)
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidate(candidate: IceCandidate?) {}
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {}
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(dc: DataChannel?) { val c = conn; if (dc != null && c != null) attach(c, dc) }
            override fun onRenegotiationNeeded() {}
        }) ?: return null
        val c = Conn(dev, name, pc, System.currentTimeMillis())
        conn = c
        synchronized(conns) { conns[dev] = c }
        return c
    }

    private fun attach(c: Conn, dc: DataChannel) {
        c.dc = dc
        val key = "rtc:${c.dev}"
        dc.registerObserver(object : DataChannel.Observer {
            override fun onBufferedAmountChange(previousAmount: Long) {}
            override fun onStateChange() {
                when (dc.state()) {
                    DataChannel.State.OPEN -> if (!c.open) {
                        c.open = true
                        SyncHub.onConnected(key, c.dev, c.name, "par Internet") { text ->
                            val bytes = text.toByteArray(Charsets.UTF_8)
                            dc.send(DataChannel.Buffer(ByteBuffer.wrap(bytes), false))
                        }
                    }
                    DataChannel.State.CLOSED -> closeConn(c.dev)
                    else -> {}
                }
            }
            override fun onMessage(buffer: DataChannel.Buffer) {
                val b = ByteArray(buffer.data.remaining())
                buffer.data.get(b)
                SyncHub.onMessage(key, String(b, Charsets.UTF_8))
            }
        })
    }

    private fun closeConn(dev: String) {
        val c = synchronized(conns) { conns.remove(dev) } ?: return
        if (c.open) SyncHub.onDisconnected("rtc:$dev")
        else if (!SyncHub.isConnected(dev)) startRelayed(dev, c.name) // connexion directe impossible : secours
        scope.launch { runCatching { c.dc?.close(); c.pc.close() } }
    }

    private open class Sdp : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) { Log.w(TAG, "sdp create: $error") }
        override fun onSetFailure(error: String?) { Log.w(TAG, "sdp set: $error") }
    }
}

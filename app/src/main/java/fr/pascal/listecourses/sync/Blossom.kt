package fr.pascal.listecourses.sync

import fr.pascal.listecourses.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Photos et documents par Internet, sans serveur à nous : chaque fichier est chiffré avec la clé de la liste
 * puis déposé sur des serveurs publics gratuits du réseau Nostr (protocole « Blossom »). Les serveurs ne voient
 * qu'un contenu illisible, repéré par son empreinte SHA-256. Les autres participants le téléchargent,
 * vérifient l'empreinte et le déchiffrent. Le téléphone garde toujours sa propre copie.
 */
object Blossom {
    val SERVERS = listOf("https://blossom.band", "https://blossom.primal.net", "https://blossom.nostr.build")
    private const val WANTED = 2 // copies déposées

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(90, TimeUnit.SECONDS).writeTimeout(90, TimeUnit.SECONDS).build()
    private val rnd = SecureRandom()
    private var started = false
    private val wake = Channel<Unit>(Channel.CONFLATED)
    /** Nombre d'échecs par fichier (on espace les nouvelles tentatives). */
    private val fails = HashMap<String, Int>()
    private val nextTry = HashMap<String, Long>()

    fun start() {
        if (started) return
        started = true
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        // 2.7.7 (batterie) : un passage quand une photo ou un document apparaît ou reçoit sa copie en ligne,
        // sinon un passage de secours toutes les 5 minutes (au lieu de toutes les 20 s)
        scope.launch {
            Repo.lists.map { ls -> ls.flatMap { l -> l.tickets.map { it.id + ":" + it.blob } }.toSet() }
                .distinctUntilChanged().collect { wake.trySend(Unit) }
        }
        scope.launch {
            delay(5_000)
            while (true) {
                runCatching { round() }
                withTimeoutOrNull(5 * 60_000L) { wake.receive() }
                delay(3_000) // regroupe les changements qui arrivent ensemble
                while (wake.tryReceive().isSuccess) Unit
            }
        }
    }

    private fun key(listKey: String) = SecretKeySpec(Nostr.sha256(("lcp-file:" + listKey).toByteArray()), "AES")

    private fun encrypt(listKey: String, plain: ByteArray): ByteArray {
        val iv = ByteArray(12).also { rnd.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key(listKey), GCMParameterSpec(128, iv))
        return iv + c.doFinal(plain)
    }

    private fun decrypt(listKey: String, enc: ByteArray): ByteArray? = runCatching {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(listKey), GCMParameterSpec(128, enc.copyOfRange(0, 12)))
        c.doFinal(enc.copyOfRange(12, enc.size))
    }.getOrNull()

    private fun due(id: String) = System.currentTimeMillis() >= (nextTry[id] ?: 0L)
    private fun failed(id: String) {
        val n = (fails[id] ?: 0) + 1
        fails[id] = n
        nextTry[id] = System.currentTimeMillis() + minOf(60L * 60_000, 30_000L shl minOf(n, 7))
    }

    /** Un passage : déposer mes fichiers pas encore déposés, récupérer ceux qui me manquent. */
    private fun round() {
        for (listId in Repo.listIds()) {
            val doc = Repo.doc(listId) ?: continue
            val st = doc.state()
            for (t in st.tickets) {
                if (!due(t.id)) continue
                val file = Repo.ticketFile(t.id)
                if (file != null && t.blob.isEmpty() && t.dev == Repo.deviceId) {
                    val (hash, ok) = upload(doc.key, file.readBytes())
                    if (ok.isNotEmpty()) Repo.blobUploaded(listId, t.id, hash, ok) else failed(t.id)
                } else if (file == null && t.blob.isNotEmpty()) {
                    val bytes = download(doc.key, t.blob, t.servers.ifEmpty { SERVERS })
                    if (bytes != null) Repo.saveTicketFile(t.id, bytes) else failed(t.id)
                }
            }
        }
    }

    /** Dépose le fichier chiffré ; renvoie son empreinte et les serveurs qui l'ont accepté. */
    private fun upload(listKey: String, plain: ByteArray): Pair<String, List<String>> {
        val enc = encrypt(listKey, plain)
        val hash = Nostr.hex(Nostr.sha256(enc))
        val ok = ArrayList<String>()
        for (s in SERVERS) {
            if (ok.size >= WANTED) break
            val r = runCatching {
                val req = Request.Builder().url("$s/upload")
                    .header("Authorization", "Nostr " + auth(hash))
                    .header("X-SHA-256", hash)
                    .put(enc.toRequestBody("application/octet-stream".toMediaType())).build()
                http.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (r) ok.add(s)
        }
        return hash to ok
    }

    private fun download(listKey: String, hash: String, servers: List<String>): ByteArray? {
        for (s in (servers + SERVERS).distinct()) {
            val enc = runCatching {
                http.newCall(Request.Builder().url("$s/$hash").build()).execute().use { if (it.isSuccessful) it.body?.bytes() else null }
            }.getOrNull() ?: continue
            if (Nostr.hex(Nostr.sha256(enc)) != hash) continue
            decrypt(listKey, enc)?.let { return it }
        }
        return null
    }

    /** Autorisation Blossom (BUD-01) : événement Nostr signé de type 24242, valable 10 minutes. */
    private fun auth(hash: String): String {
        val priv = Repo.nostrKey()
        val pub = Nostr.publicKey(priv)
        val now = System.currentTimeMillis() / 1000
        val tags = JSONArray()
            .put(JSONArray().put("t").put("upload"))
            .put(JSONArray().put("x").put(hash))
            .put(JSONArray().put("expiration").put((now + 600).toString()))
        val content = "Upload"
        val ser = "[0,\"$pub\",$now,24242,$tags,\"$content\"]"
        val id = Nostr.sha256(ser.toByteArray())
        val ev = org.json.JSONObject()
            .put("id", Nostr.hex(id)).put("pubkey", pub).put("created_at", now).put("kind", 24242)
            .put("tags", tags).put("content", content).put("sig", Nostr.sign(priv, id))
        return android.util.Base64.encodeToString(ev.toString().toByteArray(), android.util.Base64.NO_WRAP)
    }
}

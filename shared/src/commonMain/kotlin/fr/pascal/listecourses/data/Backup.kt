package fr.pascal.listecourses.data

import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.ArchiveEntry
import fr.pascal.listecourses.platform.IoDispatcher
import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.child
import fr.pascal.listecourses.platform.deleteTree
import fr.pascal.listecourses.platform.fileSize
import fr.pascal.listecourses.platform.isDirectory
import fr.pascal.listecourses.platform.nowMs
import fr.pascal.listecourses.platform.protectSecret
import fr.pascal.listecourses.platform.readEncryptedArchive
import fr.pascal.listecourses.platform.unprotectSecret
import fr.pascal.listecourses.platform.writeEncryptedArchive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * Sauvegarde complète de ListUp, gardée sur ce téléphone (dossier privé « sauvegardes » de l'appli) :
 * un fichier .lup chiffré par le mot de passe de l'utilisateur, qui contient tout le dossier de l'appli
 * (listes et leur historique, messages, photos et documents, organisation, magasins et logos,
 * cartes de fidélité, nom et identité du téléphone).
 * Manuelle, ou automatique au plus une fois par semaine quand l'appli tourne.
 * Gardées : les plus récentes tant que le total ne dépasse pas 100 Mo, et toujours la dernière.
 * Restauration = ajout de ce qui manque, jamais d'effacement (voir [open] et [apply]).
 */
object Backup {
    const val LIMIT = 100L * 1024 * 1024
    const val WEEK = 7L * 24 * 3600 * 1000
    private const val DIR = "sauvegardes"
    private const val TMP = "restauration"
    private const val SETTINGS = "sauvegarde.json"
    private const val DONE = "restauration-faite.txt"
    private const val INFO = "sauvegarde-info.json"

    /** Jamais dans la sauvegarde : les sauvegardes elles-mêmes, la restauration en cours, le mot de passe gardé. */
    private val SKIP = setOf(DIR, TMP, SETTINGS, DONE, "lists")

    /** Organisation et réglages repris tels quels sur un téléphone neuf. */
    private val ORG_FILES = listOf(
        "categories.json", "shop-order.json", "order.json", "listes.json", "seen.json",
        "organisations.json", "alertes.json", "pc.json", "connlog.json", "couleurs.json",
    )

    data class Saved(val file: PFile, val at: Long, val size: Long)

    private lateinit var base: PFile
    private lateinit var dir: PFile
    private lateinit var settingsFile: PFile
    private var secret = ""
    private var askAfter = 0L
    private val tz get() = TimeZone.currentSystemDefault()

    /** Sauvegardes gardées sur le téléphone, la plus récente en premier. */
    private val _saved = MutableStateFlow<List<Saved>>(emptyList())
    val saved: StateFlow<List<Saved>> = _saved

    private val _hasPassword = MutableStateFlow(false)
    val hasPassword: StateFlow<Boolean> = _hasPassword

    private val _weekly = MutableStateFlow(true)
    val weekly: StateFlow<Boolean> = _weekly

    /** La dernière sauvegarde automatique a échoué (⚠ dans À propos). */
    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed

    /** Avancement de la sauvegarde manuelle en cours (0 à 1), ou null. */
    private val _progress = MutableStateFlow<Float?>(null)
    val progress: StateFlow<Float?> = _progress

    /** Relance l'appli (après une restauration) : fourni par Android. */
    var restartApp: () -> Unit = {}

    private val mutex = Mutex()

    fun init(baseDir: String) {
        if (::base.isInitialized) return
        base = PFile(baseDir)
        dir = base.child(DIR).apply { mkdirs() }
        settingsFile = base.child(SETTINGS)
        runCatching {
            val o = JSONObject(settingsFile.readText())
            secret = o.optString("pw")
            _weekly.value = o.optBoolean("weekly", true)
            askAfter = o.optLong("ask")
            _failed.value = o.optBoolean("failed")
        }
        _hasPassword.value = secret.isNotEmpty()
        runCatching { deleteTree(base.child(TMP)) }
        dir.listFiles().filter { it.name.endsWith(".tmp") }.forEach { it.delete() }
        refresh()
        val done = base.child(DONE)
        if (done.exists()) {
            Repo.notice.value = runCatching { done.readText() }.getOrNull()
            done.delete()
        }
    }

    private fun saveSettings() = runCatching {
        settingsFile.writeText(
            JSONObject().put("pw", secret).put("weekly", _weekly.value).put("ask", askAfter).put("failed", _failed.value).toString(),
        )
    }

    // ---------- Mot de passe ----------

    private fun password(): String? = if (secret.isEmpty()) null else unprotectSecret(secret)

    fun checkPassword(p: String): Boolean = password() == p

    /** Nouveau mot de passe (aucune contrainte). Les sauvegardes déjà faites gardent l'ancien. */
    fun setPassword(p: String) {
        secret = protectSecret(p)
        _hasPassword.value = true
        saveSettings()
    }

    /** Fenêtre « Mot de passe de sauvegarde » au lancement : pas de mot de passe, et pas reportée par « Plus tard ». */
    fun shouldAsk(): Boolean = !_hasPassword.value && nowMs() >= askAfter

    fun askLater() {
        askAfter = nowMs() + WEEK
        saveSettings()
    }

    fun setWeekly(on: Boolean) {
        _weekly.value = on
        saveSettings()
    }

    /** Date de la prochaine sauvegarde automatique, ou null si elle n'aura pas lieu. */
    fun nextAuto(): Long? =
        if (!_weekly.value || !_hasPassword.value) null else (_saved.value.firstOrNull()?.at ?: 0L) + WEEK

    // ---------- Sauvegarder ----------

    private fun two(n: Int) = n.toString().padStart(2, '0')

    private fun fileName(at: Long): String {
        val t = Instant.fromEpochMilliseconds(at).toLocalDateTime(tz)
        return "listup-${t.year}-${two(t.monthNumber)}-${two(t.dayOfMonth)}-${two(t.hour)}h${two(t.minute)}"
    }

    private val NAME = Regex("listup-(\\d{4})-(\\d{2})-(\\d{2})-(\\d{2})h(\\d{2})(?:-\\d+)?\\.lup")

    private fun stamp(name: String): Long? = NAME.matchEntire(name)?.groupValues?.let { g ->
        runCatching { LocalDateTime(g[1].toInt(), g[2].toInt(), g[3].toInt(), g[4].toInt(), g[5].toInt()).toInstant(tz).toEpochMilliseconds() }.getOrNull()
    }

    private fun refresh() {
        _saved.value = dir.listFiles().filter { it.name.endsWith(".lup") }
            .mapNotNull { f -> stamp(f.name)?.let { Saved(f, it, fileSize(f)) } }
            .sortedWith(compareByDescending<Saved> { it.at }.thenByDescending { it.file.name })
    }

    /** Garde les plus récentes tant que le total tient dans 100 Mo ; la dernière est toujours gardée. */
    private fun prune() {
        refresh()
        var total = 0L
        _saved.value.forEachIndexed { i, s ->
            total += s.size
            if (i > 0 && total > LIMIT) s.file.delete()
        }
        refresh()
    }

    /** Tout le dossier de l'appli, les listes étant lues d'un coup en mémoire (jamais à moitié écrites). */
    private fun entries(at: Long): List<ArchiveEntry> {
        val out = ArrayList<ArchiveEntry>()
        val info = JSONObject().put("at", at).put("version", Repo.version).put("dev", Repo.deviceId).toString().encodeToByteArray()
        out += ArchiveEntry(INFO, info.size.toLong()) { info }
        for ((id, text) in Repo.snapshotLists()) {
            val b = text.encodeToByteArray()
            out += ArchiveEntry("lists/$id.json", b.size.toLong()) { b }
        }
        fun walk(d: PFile, rel: String) {
            for (f in d.listFiles().sortedBy { it.name }) {
                if (rel.isEmpty() && f.name in SKIP) continue
                val r = if (rel.isEmpty()) f.name else "$rel/${f.name}"
                if (isDirectory(f)) walk(f, r)
                else out += ArchiveEntry(r, fileSize(f)) { if (f.exists()) f.readBytes() else null }
            }
        }
        walk(base, "")
        return out
    }

    /** Fait une sauvegarde maintenant. null si pas de mot de passe ou en cas d'erreur. */
    suspend fun backupNow(auto: Boolean = false): Saved? = mutex.withLock {
        withContext(IoDispatcher) {
            val pw = password() ?: return@withContext null
            if (!auto) _progress.value = 0f
            try {
                val at = nowMs()
                var f = dir.child(fileName(at) + ".lup")
                var k = 2
                while (f.exists()) { f = dir.child(fileName(at) + "-$k.lup"); k++ }
                writeEncryptedArchive(entries(at), pw, f) { d, t -> if (!auto && t > 0) _progress.value = d.toFloat() / t }
                _failed.value = false
                saveSettings()
                prune()
                _saved.value.firstOrNull { it.file.path == f.path }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (auto) { _failed.value = true; saveSettings() }
                null
            } finally {
                _progress.value = null
            }
        }
    }

    private var autoStarted = false

    /** Sauvegarde automatique : vérifiée toutes les heures tant que l'appli (ou sa synchro) tourne. */
    fun startAuto() {
        if (autoStarted || !::base.isInitialized) return
        autoStarted = true
        CoroutineScope(SupervisorJob() + IoDispatcher).launch {
            delay(60_000)
            while (true) {
                runCatching { val n = nextAuto(); if (n != null && nowMs() >= n) backupNow(auto = true) }
                delay(3_600_000)
            }
        }
    }

    // ---------- Restaurer ----------

    /** Ce qu'une sauvegarde ajouterait à ce téléphone. */
    class Preview internal constructor(
        val at: Long,
        val newLists: List<String>,
        val items: Int,
        val files: Int,
        val cards: Int,
        internal val dir: PFile,
        internal val adopt: Boolean,
    ) {
        val empty get() = newLists.isEmpty() && items == 0 && files == 0 && cards == 0 && !adopt
    }

    /** Fichier copié dans le dossier de l'appli avant d'être ouvert (sauvegarde venue de Drive). */
    fun importFile(): PFile = base.child(TMP + "-import.lup")

    /** Ouvre la sauvegarde [file] avec [password] et compare avec le téléphone. Lance WrongPassword si le mot de passe est faux. */
    suspend fun open(file: PFile, password: String): Preview = withContext(IoDispatcher) {
        val t = base.child(TMP)
        deleteTree(t)
        t.mkdirs()
        try {
            readEncryptedArchive(file, password, t)
            preview(t)
        } catch (e: Throwable) {
            runCatching { deleteTree(t) }
            throw e
        }
    }

    private fun listDocs(t: PFile): List<ListDoc> = t.child("lists").listFiles().filter { it.name.endsWith(".json") }
        .mapNotNull { f -> runCatching { ListDoc.fromJson(JSONObject(f.readText())) }.getOrNull() }

    private fun cardIds(f: PFile): Set<String> = runCatching {
        val a = JSONArray(f.readText()); List(a.length()) { a.getJSONObject(it).getString("id") }.toSet()
    }.getOrDefault(emptySet())

    private fun missingFiles(src: PFile, dst: PFile): Int = src.listFiles().sumOf { f ->
        if (isDirectory(f)) missingFiles(f, dst.child(f.name)) else if (dst.child(f.name).exists()) 0 else 1
    }

    private fun preview(t: PFile): Preview {
        val info = runCatching { JSONObject(t.child(INFO).readText()) }.getOrDefault(JSONObject())
        val newLists = ArrayList<String>()
        var items = 0
        for (d in listDocs(t)) {
            val st = d.state()
            val local = Repo.doc(d.id)?.state()
            if (local == null) { newLists += st.name; items += st.items.size }
            else { val have = local.items.map { it.id }.toSet(); items += st.items.count { it.id !in have } }
        }
        val dev = runCatching { JSONObject(t.child("profile.json").readText()).optString("dev") }.getOrDefault("")
        return Preview(
            at = info.optLong("at"),
            newLists = newLists,
            items = items,
            files = missingFiles(t.child("tickets"), base.child("tickets")),
            cards = (cardIds(t.child("cards.json")) - cardIds(base.child("cards.json"))).size,
            dir = t,
            adopt = dev.isNotEmpty() && dev != Repo.deviceId && !Repo.isShared(),
        )
    }

    private fun copyMissing(src: PFile, dst: PFile) {
        if (!src.exists()) return
        dst.mkdirs()
        for (f in src.listFiles()) {
            val d = dst.child(f.name)
            if (isDirectory(f)) copyMissing(f, d) else if (!d.exists()) d.writeBytes(f.readBytes())
        }
    }

    /** Cartes : celles de la sauvegarde qui manquent sont ajoutées. */
    private fun mergeCards(src: PFile, dst: PFile) {
        val theirs = runCatching { JSONArray(src.readText()) }.getOrNull() ?: return
        val mine = runCatching { JSONArray(dst.readText()) }.getOrDefault(JSONArray())
        val have = List(mine.length()) { mine.getJSONObject(it).optString("id") }.toMutableSet()
        for (i in 0 until theirs.length()) {
            val c = theirs.getJSONObject(i)
            if (have.add(c.optString("id"))) mine.put(c)
        }
        dst.writeText(mine.toString())
    }

    /** Catégories : on garde l'organisation actuelle, on ajoute les catégories et produits inconnus. */
    private fun mergeCategories(src: PFile, dst: PFile) {
        val theirs = runCatching { JSONObject(src.readText()) }.getOrNull() ?: return
        if (!dst.exists()) { dst.writeBytes(src.readBytes()); return }
        val mine = runCatching { JSONObject(dst.readText()) }.getOrNull() ?: return
        val cats = mine.optJSONArray("cats") ?: JSONArray()
        val known = List(cats.length()) { cats.getString(it) }.toMutableSet()
        theirs.optJSONArray("cats")?.let { a -> for (i in 0 until a.length()) if (known.add(a.getString(i))) cats.put(a.getString(i)) }
        val prod = mine.optJSONObject("prod") ?: JSONObject()
        theirs.optJSONObject("prod")?.let { p -> p.keys().forEach { k -> if (!prod.has(k)) prod.put(k, p.get(k)) } }
        mine.put("cats", cats).put("prod", prod)
        dst.writeText(mine.toString())
    }

    /** Messages lus : union. */
    private fun mergeSeen(src: PFile, dst: PFile) {
        val theirs = runCatching { JSONObject(src.readText()) }.getOrNull() ?: return
        val mine = runCatching { JSONObject(dst.readText()) }.getOrDefault(JSONObject())
        theirs.keys().forEach { k ->
            val a = mine.optJSONArray(k) ?: JSONArray()
            val have = List(a.length()) { a.getString(it) }.toMutableSet()
            val b = theirs.optJSONArray(k) ?: return@forEach
            for (i in 0 until b.length()) if (have.add(b.getString(i))) a.put(b.getString(i))
            mine.put(k, a)
        }
        dst.writeText(mine.toString())
    }

    /**
     * Ajoute au téléphone ce qui manque : listes (union des journaux, rien n'est effacé ni remplacé),
     * photos et documents, logos, cartes. Sur un téléphone neuf (aucune liste partagée), il reprend aussi
     * l'identité de la sauvegarde (nom, appareil, PC relié) et son organisation.
     * L'appli doit ensuite être relancée ([restartApp]).
     */
    suspend fun apply(p: Preview) = withContext(IoDispatcher) {
        val t = p.dir
        if (p.adopt) runCatching {
            val prof = JSONObject(t.child("profile.json").readText())
            Repo.adoptIdentity(prof.optString("dev"), prof.optString("name"), prof.optString("nostr"))
        }
        listDocs(t).forEach { runCatching { Repo.restoreList(it) } }
        for (sub in listOf("tickets", "logos", "cards")) runCatching { copyMissing(t.child(sub), base.child(sub)) }
        runCatching { mergeCards(t.child("cards.json"), base.child("cards.json")) }
        if (p.adopt) {
            for (n in ORG_FILES) runCatching { t.child(n).takeIf { it.exists() }?.let { base.child(n).writeBytes(it.readBytes()) } }
        } else {
            runCatching { mergeCategories(t.child("categories.json"), base.child("categories.json")) }
            runCatching { mergeSeen(t.child("seen.json"), base.child("seen.json")) }
            runCatching { Colors.merge(JSONObject(t.child("couleurs.json").readText())) }
        }
        val n = p.newLists.size
        base.child(DONE).writeText(
            if (n > 0) "Restauration faite · $n liste${if (n > 1) "s" else ""} ajoutée${if (n > 1) "s" else ""}" else "Restauration faite",
        )
        runCatching { deleteTree(t) }
        runCatching { importFile().delete() }
    }

    /** Abandon de la restauration. */
    fun cancel(p: Preview?) {
        runCatching { p?.dir?.let { deleteTree(it) } }
        runCatching { importFile().delete() }
    }
}

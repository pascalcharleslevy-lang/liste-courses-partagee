package fr.pascal.listecourses.data

/**
 * Verrou d'une note par un code à 4 chiffres (2.7.4). Rangé avec les couleurs (clé « lock:liste ») : comme elles, il reste sur
 * ce téléphone et ses PC reliés, part dans la sauvegarde, et n'est jamais envoyé aux autres participants. Seule une empreinte
 * du code est gardée (même calcul sur le PC : docs/pc/ui.js lockHash).
 */
object NoteLock {
    fun key(listId: String) = "lock:$listId"

    /** Empreinte FNV-1a 32 bits de « listup-lock:liste:code », jamais 0. */
    fun hash(listId: String, code: String): Long {
        var h = 0x811C9DC5.toInt()
        for (ch in "listup-lock:$listId:$code") { h = h xor ch.code; h *= 0x01000193 }
        val v = (h.toLong() and 0x7FFFFFFF)
        return if (v == 0L) 1L else v
    }

    fun isLocked(listId: String, m: Map<String, Colors.Pick> = Colors.all.value) = Colors.of(key(listId), m) != null
    fun check(listId: String, code: String) = Colors.of(key(listId)) == hash(listId, code)
    fun lock(listId: String, code: String) = Colors.set(key(listId), hash(listId, code))
    fun unlock(listId: String) = Colors.set(key(listId), null)
}

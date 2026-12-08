package fr.pascal.listecourses.platform

/*
 * Sauvegarde : un seul fichier chiffré par le mot de passe de l'utilisateur.
 * Chaque système fournit l'écriture et la lecture (Android : AES-256-GCM, clé tirée du mot de passe par PBKDF2).
 */

/** Une entrée de l'archive : chemin relatif, taille (pour l'avancement) et lecture du contenu (null = ignorée). */
class ArchiveEntry(val path: String, val size: Long, val read: () -> ByteArray?)

/** Le mot de passe ne correspond pas à ce fichier. */
class WrongPassword : Exception("Mot de passe incorrect")

/** Écrit [entries] dans [out], chiffré par [password]. [onProgress] reçoit (octets traités, total). */
expect fun writeEncryptedArchive(entries: List<ArchiveEntry>, password: String, out: PFile, onProgress: (Long, Long) -> Unit)

/** Extrait l'archive [file] dans le dossier [dir]. Lance [WrongPassword] si le mot de passe est faux. */
expect fun readEncryptedArchive(file: PFile, password: String, dir: PFile)

/** Taille du fichier en octets (0 s'il manque). */
expect fun fileSize(f: PFile): Long

expect fun isDirectory(f: PFile): Boolean

/** Chiffre un petit secret avec une clé propre à ce téléphone (coffre du système). */
expect fun protectSecret(s: String): String

/** Inverse de [protectSecret] ; null si illisible. */
expect fun unprotectSecret(s: String): String?

/** Supprime un dossier et tout son contenu. */
fun deleteTree(f: PFile) {
    if (isDirectory(f)) f.listFiles().forEach { deleteTree(it) }
    if (f.exists()) f.delete()
}

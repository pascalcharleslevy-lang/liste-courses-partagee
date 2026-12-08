package fr.pascal.listecourses

import fr.pascal.listecourses.data.*
import fr.pascal.listecourses.json.*
import fr.pascal.listecourses.platform.*
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.*

class BackupTest {
    @Test fun archiveRoundTrip() {
        val d = File(System.getProperty("java.io.tmpdir"), "arc-" + System.nanoTime()).apply { mkdirs() }
        val big = ByteArray(3_500_000) { (it * 31 % 251).toByte() }
        val rnd = secureRandomBytes(2_100_000)
        val e = listOf(ArchiveEntry("a.json", 5) { "hello".encodeToByteArray() }, ArchiveEntry("x/big.bin", big.size.toLong()) { big },
            ArchiveEntry("x/rnd.bin", rnd.size.toLong()) { rnd }, ArchiveEntry("gone", 3) { null })
        val f = PFile(d.path + "/s.lup")
        var last = 0L
        writeEncryptedArchive(e, "mot de passe é", f) { a, _ -> last = a }
        assertEquals(e.sumOf { it.size }, last)
        val out = PFile(d.path + "/out")
        readEncryptedArchive(f, "mot de passe é", out)
        assertEquals("hello", File(out.path, "a.json").readText())
        assertContentEquals(big, File(out.path, "x/big.bin").readBytes())
        assertContentEquals(rnd, File(out.path, "x/rnd.bin").readBytes())
        assertFalse(File(out.path, "gone").exists())
        assertFailsWith<WrongPassword> { readEncryptedArchive(f, "faux", PFile(d.path + "/o2")) }
        // fichier coupé
        val b = File(f.path).readBytes()
        File(d, "cut.lup").writeBytes(b.copyOf(b.size - 100))
        assertFails { readEncryptedArchive(PFile(d.path + "/cut.lup"), "mot de passe é", PFile(d.path + "/o3")) }
        // dernier morceau retiré (coupure propre entre morceaux) : doit échouer aussi
        File(d, "junk.lup").writeBytes("bonjour".encodeToByteArray())
        assertFails { readEncryptedArchive(PFile(d.path + "/junk.lup"), "x", PFile(d.path + "/o4")) }
        
    }

    @Test fun backupAndRestore() = runBlocking {
        // téléphone A : une liste partagée? non, une liste avec 2 produits + une carte + une photo
        val a = File(System.getProperty("java.io.tmpdir"), "phoneA-" + System.nanoTime()).apply { mkdirs() }
        Repo.init(a.path, "2.5.5")
        Repo.setName("Pascal")
        val id = Repo.createList("Leclerc")
        Repo.addItem(id, "Lait", 1.0, QtyUnit.PIECE, "")
        Repo.addItem(id, "Pain", 1.0, QtyUnit.PIECE, "")
        Repo.addTicket(id, "camera", "image/jpeg", "t.jpg", ByteArray(1000) { 7 })
        File(a, "cards.json").writeText("""[{"id":"c1","store":"Leclerc","code":"123","format":"EAN_13","color":1}]""")
        assertTrue(Backup.saved.value.isEmpty())
        assertNull(Backup.backupNow())  // pas de mot de passe
        Backup.setPassword("secret")
        assertTrue(Backup.checkPassword("secret"))
        val s = Backup.backupNow()
        assertNotNull(s)
        assertEquals(1, Backup.saved.value.size)
        
        assertNotNull(Backup.nextAuto())
        // ouvrir : rien ne manque sur le même téléphone
        val p0 = Backup.open(s.file, "secret")
        assertEquals(0, p0.newLists.size); assertEquals(0, p0.items); assertEquals(0, p0.files); assertEquals(0, p0.cards)
        assertFalse(p0.adopt)
        Backup.cancel(p0)
        assertFailsWith<WrongPassword> { Backup.open(s.file, "nope") }
        // supprimer un produit puis restaurer : la suppression reste (union des ops), rien n'est effacé
        val lait = Repo.doc(id)!!.state().items.first { it.name == "Lait" }.id
        Repo.deleteItem(id, lait)
        Repo.addItem(id, "Beurre", 1.0, QtyUnit.PIECE, "")
        val p1 = Backup.open(s.file, "secret")
        Backup.apply(p1)
        val names = Repo.doc(id)!!.state().items.map { it.name }.toSet()
        assertTrue("Beurre" in names && "Pain" in names, names.toString())
        // la liste effacée localement revient
        Repo.deleteLocal(id)
        assertNull(Repo.doc(id))
        val p2 = Backup.open(s.file, "secret")
        assertEquals(listOf("Leclerc"), p2.newLists)
        Backup.apply(p2)
        assertNotNull(Repo.doc(id))
        assertTrue(File(a, "restauration-faite.txt").exists())
        // fichier copié tel quel ailleurs (nouveau téléphone) : contenu attendu
        val t = File(a, "check").apply { mkdirs() }
        readEncryptedArchive(s.file, "secret", PFile(t.path))
        
        assertTrue(File(t, "cards.json").exists() && File(t, "profile.json").exists() && File(t, "tickets").list()!!.size == 1)
        assertFalse(File(t, "sauvegarde.json").exists())
        assertFalse(File(t, "sauvegardes").exists())
    }
}

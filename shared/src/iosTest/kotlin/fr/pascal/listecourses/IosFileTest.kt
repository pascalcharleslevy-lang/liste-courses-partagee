package fr.pascal.listecourses

import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.child
import fr.pascal.listecourses.platform.secureRandomBytes
import fr.pascal.listecourses.platform.stripAccents
import platform.Foundation.NSTemporaryDirectory
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosFileTest {
    @Test
    fun fichiers() {
        val d = PFile(NSTemporaryDirectory().trimEnd('/') + "/synclist-test-" + secureRandomBytes(4).joinToString("") { (it.toInt() and 255).toString(16) })
        assertTrue(d.mkdirs())
        val f = d.child("a.json")
        assertFalse(f.exists())
        f.writeText("{\"é\":\"ü\"}")
        assertTrue(f.exists())
        assertEquals("{\"é\":\"ü\"}", f.readText())
        val b = ByteArray(300) { it.toByte() }
        d.child("bin").writeBytes(b)
        assertContentEquals(b, d.child("bin").readBytes())
        d.child("vide").writeBytes(ByteArray(0))
        assertEquals(0, d.child("vide").readBytes().size)
        assertEquals(setOf("a.json", "bin", "vide"), d.listFiles().map { it.name }.toSet())
        assertTrue(f.delete())
        assertFalse(f.exists())
        assertEquals("Creme brulee", stripAccents("Crème brûlée"))
        assertEquals(32, secureRandomBytes(32).size)
    }
}

package fr.pascal.listecourses

import fr.pascal.listecourses.data.Item
import fr.pascal.listecourses.data.OcrBox
import fr.pascal.listecourses.data.QtyUnit
import fr.pascal.listecourses.data.Receipt
import fr.pascal.listecourses.data.Status
import fr.pascal.listecourses.data.NoteLock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class ReceiptTest {
    private fun item(id: String, name: String) = Item(id, name, "", 1.0, QtyUnit.PIECE, Status.CART, "Pascal", 0L, 0L)

    @Test
    fun lignesRemisesEnOrdre() {
        // le nom et le prix lus séparément (deux colonnes), à la même hauteur
        val rows = Receipt.rows(listOf(
            OcrBox("1,05 €", 400, 102, 460, 120), OcrBox("LAIT DEMI ECR 1L", 10, 100, 200, 122),
            OcrBox("2,35", 402, 141, 460, 160), OcrBox("BAGUETTE TRADITION", 10, 140, 230, 161),
        ))
        assertEquals(listOf("LAIT DEMI ECR 1L  1,05 €", "BAGUETTE TRADITION  2,35"), rows)
    }

    @Test
    fun ticketLu() {
        val r = Receipt.parse(listOf(
            "E.LECLERC  SAINT-ETIENNE", "TEL 04 77 00 00 00", "11/12/26 18:42",
            "LAIT DEMI ECR 1L  1,05 A", "YAOURT NAT X8  2,10", "POMMES GOLDEN", "2 x 1,25  2,50",
            "BAGUETTE TRADITION  1,10 €", "REMISE FIDELITE  -0,50", "TOTAL  6,25", "CB  6,25", "ART. 4",
        ))
        assertEquals("11/12/2026", r.date)
        assertEquals(listOf("LAIT DEMI ECR 1L", "YAOURT NAT X8", "POMMES GOLDEN", "BAGUETTE TRADITION"), r.lines.map { it.name })
        assertEquals(2.50, r.lines[2].price)
        assertEquals(1.05, r.lines[0].price)
    }

    @Test
    fun quantiteSousArticle() {
        val r = Receipt.parse(listOf("POMMES GOLDEN  1,25", "2 x 1,25  2,50"))
        assertEquals(1, r.lines.size)
        assertEquals(2.50, r.lines[0].price)
    }

    @Test
    fun rapprochement() {
        val r = Receipt.Read(listOf(Receipt.Line("LAIT DEMI ECR 1L", 1.05, ""), Receipt.Line("BAGUETTE TRADITION", 1.1, ""), Receipt.Line("CAFE MOULU ARABICA", 3.5, "")), "11/12/2026")
        val p = Receipt.propose(r, listOf(item("a", "Lait"), item("b", "Baguette"), item("c", "Œufs")))
        assertEquals("a", p[0].itemId); assertTrue(p[0].sure)
        assertEquals("b", p[1].itemId)
        assertNull(p[2].itemId); assertEquals("Cafe moulu arabica", p[2].name); assertTrue(p[2].sure)
        assertEquals("Prix au 11/12/2026 : 3,50 €", Receipt.priceNote(3.5, "11/12/2026"))
        assertEquals("Prix au 11/12/2026 : 1,05 €", Receipt.priceNote(1.05, "11/12/2026"))
    }

    @Test
    fun verrouNote() {
        val h = NoteLock.hash("abc", "1234")
        assertEquals(h, NoteLock.hash("abc", "1234"))
        assertFalse(h == NoteLock.hash("abc", "1235"))
        assertTrue(h > 0)
        // même calcul que le PC (docs/pc/ui.js lockHash("abc", "1234"))
        assertEquals(253172720L, h)
    }
}

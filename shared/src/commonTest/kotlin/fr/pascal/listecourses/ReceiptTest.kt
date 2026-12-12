package fr.pascal.listecourses

import fr.pascal.listecourses.data.Categories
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
            "LAIT DEMI ECR 1L  1,05 À", "YAOURT NAT X8  2,10", "POMMES GOLDEN", "2 x 1,25  2,50",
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

    /** 2.7.5 : lignes du vrai ticket Leclerc de Pascal (« % » parasite, code TVA collé, « K » pour « x », arrêt au total). */
    @Test
    fun ticketLeclerc() {
        val r = Receipt.parse(listOf(
            ">> EPICERIE", "NUTELLA T.1000.,1KG  7.56% 2", "CHAMALLOWS ORIG.,HARIBO,300G  1.475", "EAU MINERALE.VITTEL,6X1.5L", "3 X 2.83€  8.49  2",
            "HEPAR PET,,6X75CL", "4 K 3,97€  15,88  2", "Total 53 articles  216.88", "Bon immediat  1.42", "EAU MINERALE.VITTEL. (Lot de 2)  1.42",
        ))
        assertEquals(
            listOf("NUTELLA T.1000.,1KG" to 7.56, "CHAMALLOWS ORIG.,HARIBO,300G" to 1.47, "EAU MINERALE.VITTEL,6X1.5L" to 8.49, "HEPAR PET,,6X75CL" to 15.88),
            r.lines.map { it.name to it.price },
        )
    }

    /** 2.7.6 : noms nettoyés, total et nombre d'articles, lignes écartées, nouveaux produits sûrs. */
    @Test
    fun nomsTotauxEcarts() {
        assertEquals("Alus ultra ailet long", Receipt.niceName("ALUS ULTRA AILET, LONG+ X26,1P"))
        assertEquals("Sac congelation curseur moy", Receipt.niceName("SAC CONGELATION,CURSEUR MOY,15P"))
        assertEquals("20 oeufs fr.sol djp odnv", Receipt.niceName("20 OEUFS FR.SOL,DJP ODNV,1.26KG"))
        assertEquals("Nutella", Receipt.niceName("NUTELLA T.1000.,1KG"))
        assertEquals("Jld pae doree mors droit", Receipt.niceName("JLD - PAE DOREE MORS DROIT"))
        val r = Receipt.parse(listOf("LAIT DEMI ECR 1L  1,05", "REMISE FIDELITE  -0,50", "CARTE CADEAU  10,00", "POMMES", "3 x 1,00  3,00", "Total 5 articles  13,55", "CB  13,55"))
        assertEquals(13.55, r.total); assertEquals(5, r.count)
        assertEquals(listOf(Triple("LAIT DEMI ECR 1L", 1.05, 1), Triple("POMMES", 3.0, 3)), r.lines.map { Triple(it.name, it.price, it.qty) })
        assertEquals(listOf(-0.5, 10.0), r.skipped.map { it.price })
        val p = Receipt.propose(
            Receipt.Read(listOf(Receipt.Line("SAC CONGELATION,CURSEUR MOY,15P", 1.49, ""), Receipt.Line("OVAL DEMAQ SENSIT", 4.22, "")), null),
            listOf(item("a", "Lait"), item("b", "Oval coton")),
        )
        assertNull(p[0].itemId); assertTrue(p[0].sure)
        assertEquals("b", p[1].itemId); assertFalse(p[1].sure)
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

    /** 2.7.8 : correspondances 2 colonnes, ordre par probabilité, magasin dans la ligne de prix, noms remplacés. */
    @Test
    fun correspondances() {
        val r = Receipt.Read(listOf(Receipt.Line("LAIT DEMI ECREME LACTEL 1L", 1.15, "L"), Receipt.Line("YAOURT NAT. 16X125G", 3.2, "Y"), Receipt.Line("CAFE MOULU ARABICA", 3.5, "C")), "11/12/2026", 7.85)
        val rows = Receipt.matchRows(r, listOf(item("a", "Lait demi-écrémé"), item("b", "Yaourts nature brassés"), item("c", "Jambon")))
        assertEquals(4, rows.size)
        val lait = rows[0]; assertEquals("a", lait.item); assertEquals(100, lait.pr); assertTrue(lait.on); assertEquals("Lait demi ecreme lactel", lait.name)
        val yaourt = rows[1]; assertEquals("b", yaourt.item); assertTrue(yaourt.pr in 33..79); assertFalse(yaourt.on)
        assertNull(rows[2].item); assertTrue(rows[2].on); assertTrue(rows[2].rightOnly)
        assertEquals("c", rows[3].item); assertTrue(rows[3].leftOnly)
        assertEquals(listOf("a", "b", "c", null), rows.sortedBy { Receipt.rank(it) }.map { it.item })
        assertEquals("Prix au 11/12/2026 chez E.Leclerc : 1,15 €", Receipt.priceNote(1.15, "11/12/2026", "E.Leclerc"))
        val m = Receipt.Match("t1", "11/12/2026", "Leclerc", 7.85, 3, rows.mapIndexed { i, x -> if (i == 0) x.copy(v = true, old = "Lait demi-écrémé", applied = "Lait demi écrémé Lactel", note = "n") else x }, listOf(Receipt.Line("REMISE", -0.5, "R")))
        val back = Receipt.matchOf("t1", fr.pascal.listecourses.json.JSONObject(Receipt.matchJson(m).toString()))
        assertEquals(m, back)
        // 2.7.11 : nom gardé à gauche (le mien) ou à droite (ticket, par défaut)
        val mine = rows[0].copy(keep = "L")
        assertEquals("Lait demi-écrémé", mine.kept); assertEquals("Lait demi ecreme lactel", rows[0].kept)
        val m2 = m.copy(rows = listOf(mine))
        assertEquals(m2, Receipt.matchOf("t1", fr.pascal.listecourses.json.JSONObject(Receipt.matchJson(m2).toString())))
        val (gone, now) = Receipt.replacedNames(listOf(back))
        assertTrue(Categories.normalize("Lait demi-écrémé") in gone); assertTrue(Categories.normalize("Lait demi écrémé Lactel") in now)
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

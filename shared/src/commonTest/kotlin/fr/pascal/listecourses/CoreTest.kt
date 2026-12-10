package fr.pascal.listecourses

import fr.pascal.listecourses.data.Categories
import fr.pascal.listecourses.data.ListDoc
import fr.pascal.listecourses.data.QtyUnit
import fr.pascal.listecourses.data.Status
import fr.pascal.listecourses.data.formatQty
import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.uriDecode
import fr.pascal.listecourses.platform.uriEncode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoreTest {
    @Test
    fun jsonCommeAndroid() {
        val o = JSONObject("""{"a":1,"b":1.5,"c":"x\/y é é","d":[1,"2",{"e":null}],"f":true,"g":"12","h":1.0, "big": 1764681234567}""")
        assertEquals("1", o.optString("a"))
        assertEquals(1L, o.optLong("b"))
        assertEquals(1.5, o.optDouble("b"))
        assertEquals("1.5", o.optString("b"))
        assertEquals("x/y é é", o.optString("c"))
        assertEquals(12L, o.optLong("g"))
        assertEquals(12, o.optInt("g"))
        assertEquals(true, o.optBoolean("f"))
        assertEquals(1764681234567L, o.optLong("big"))
        assertEquals("", o.optString("zz"))
        assertEquals("def", o.optString("zz", "def"))
        assertEquals(7L, o.optLong("zz", 7L))
        assertTrue(o.optDouble("zz").isNaN())
        assertNull(o.optJSONArray("a"))
        val d = o.getJSONArray("d")
        assertEquals(3, d.length())
        assertEquals("1", d.getString(0))
        assertTrue(d.getJSONObject(2).isNull("e"))
        assertEquals("null", d.getJSONObject(2).optString("e"))
        assertEquals(
            """{"a":1,"b":1.5,"c":"x\/y é é","d":[1,"2",{"e":null}],"f":true,"g":"12","h":1,"big":1764681234567}""",
            o.toString(),
        )
        val p = JSONObject().put("q", 2.0).put("u", 0.25).put("n", null).put("s", "a\"b\\c\nd\u0001").put("l", JSONArray(listOf("x", "y")))
        assertEquals("""{"q":2,"u":0.25,"s":"a\"b\\c\nd\u0001","l":["x","y"]}""", p.toString())
        assertEquals(p.toString(), JSONObject(p.toString()).toString())
        assertEquals(listOf("q", "u", "s", "l"), p.keys().asSequence().toList())
    }

    private fun op(id: String, c: Long, dev: String, t: String, i: String = "", fill: JSONObject.() -> Unit = {}) =
        JSONObject().put("id", id).put("c", c).put("dev", dev).put("who", dev.uppercase()).put("at", c * 1000).put("t", t)
            .apply { if (i.isNotEmpty()) put("i", i) }.apply(fill)

    @Test
    fun fusionEtEtat() {
        val a = ListDoc("L1", "k")
        a.add(op("o1", 1, "pa", "name") { put("name", "Courses") })
        a.add(op("o2", 2, "pa", "add", "x1") { put("name", "Lait"); put("qty", 2.0); put("unit", "l"); put("s", "todo") })
        a.add(op("o3", 3, "pa", "add", "x2") { put("name", "Pain"); put("qty", 1.0); put("unit", "piece") })
        val b = ListDoc.fromJson(JSONObject(a.toJson().toString()))
        // pendant une coupure : A supprime le pain, B le met au caddie
        a.add(op("o4", 4, "pa", "del", "x2"))
        b.add(op("o5", 4, "pb", "status", "x2") { put("s", "cart") })
        val (changed, conflicts) = a.mergeFull(b.ops, "pa")
        assertTrue(changed)
        assertEquals(1, conflicts.size)
        assertTrue(conflicts[0].restore)
        val st = a.state()
        assertEquals("Courses", st.name)
        assertEquals(listOf("Lait"), st.items.map { it.name })
        assertEquals(2.0, st.items[0].qty)
        assertEquals(QtyUnit.L, st.items[0].unit)
        assertEquals("pa", st.creator)
        a.add(op("o6", 5, "pa", "restore", "x2") { put("s", Status.CART.code) })
        assertEquals(Status.CART, a.state().item("x2")?.status)
        // l'union est idempotente : refusionner ne change rien
        assertFalse(a.mergeFull(b.ops, "pa").first)
        // même état des deux côtés après fusion
        b.mergeFull(a.ops, "pb")
        assertEquals(a.state().items, b.state().items)
    }

    @Test
    fun anciennesUnites() {
        val d = ListDoc("L", "k")
        d.add(op("o1", 1, "p", "add", "x") { put("name", "Farine"); put("qty", 500); put("unit", "g") })
        val x = d.state().items.single()
        assertEquals(QtyUnit.KG, x.unit)
        assertEquals(0.5, x.qty)
        assertEquals("0,5 kg", formatQty(x.qty, x.unit))
        assertEquals("2 pièces", formatQty(2.0, QtyUnit.PIECE))
        assertEquals("1 pièce", formatQty(1.0, QtyUnit.PIECE))
        assertEquals("1,25 L", formatQty(1.25, QtyUnit.L))
        assertEquals("0,333 kg", formatQty(1.0 / 3, QtyUnit.KG))
    }

    @Test
    fun textes() {
        assertEquals("creme brulee", Categories.normalize("  Crème Brûlée "))
        assertEquals("oeuf", Categories.normalize("Œuf"))
        assertEquals("Crèmerie", Categories.guess("Yaourt nature"))
        assertEquals("Frais", Categories.guess("Lait demi-écrémé"))
        assertEquals("Frais", Categories.guess("Œufs"))
        assertEquals("Crèmerie", Categories.guess("Beurre doux"))
        assertEquals("Crèmerie", Categories.guess("Yaourt au lait de brebis"))
        assertEquals("Frais", Categories.fromOpenFacts(listOf("en:dairies", "en:milks"), "Open Food Facts"))
        assertEquals("Crèmerie", Categories.fromOpenFacts(listOf("en:dairies", "en:yogurts"), "Open Food Facts"))
        assertEquals("Liste%20de%20f%C3%AAte%20%26%20co%20(n%C2%B01)", uriEncode("Liste de fête & co (n°1)"))
        assertEquals("Liste de fête & co (n°1)", uriDecode(uriEncode("Liste de fête & co (n°1)")))
        assertEquals("a+b", uriDecode("a+b"))
    }

    @Test
    fun noteEtDateDeCreation() {
        fun op(id: String, c: Long, dev: String, who: String, at: Long, t: String, f: JSONObject.() -> Unit = {}) =
            JSONObject().put("id", id).put("c", c).put("dev", dev).put("who", who).put("at", at).put("t", t).apply(f)
        val d = ListDoc("n", "k")
        d.add(op("1", 1, "A", "Marie", 1000L, "name") { put("name", "Codes") })
        d.add(op("2", 2, "A", "Marie", 1001L, "kind") { put("kind", "note") })
        d.add(op("3", 3, "A", "Marie", 1002L, "text") { put("text", "Digicode 4271B") })
        // reçue bien plus tard par un autre : la date de création reste celle de Marie
        d.add(op("4", 4, "B", "Pascal", 9000L, "name") { put("name", "Codes utiles") })
        val st = d.state()
        assertTrue(st.isNote)
        assertEquals("note", st.kindKey)
        assertEquals("Codes utiles", st.name)
        assertEquals("Digicode 4271B", st.text)
        assertEquals(1000L, st.createdAt)
        assertEquals("Marie", st.createdBy)
        assertEquals(mapOf("A" to 3L, "B" to 4L), st.noteEdits)
        // élément recopié d'une autre liste : sa date de création d'origine est gardée
        val s = ListDoc("s", "k")
        s.add(op("5", 1, "B", "Pascal", 5000L, "add") { put("i", "x"); put("name", "Lait"); put("born", 1234L) })
        s.add(op("6", 2, "B", "Pascal", 5000L, "add") { put("i", "y"); put("name", "Pain") })
        assertEquals(1234L, s.state().item("x")?.addedAt)
        assertEquals(5000L, s.state().item("y")?.addedAt)
    }
}

package fr.pascal.listecourses

import fr.pascal.listecourses.data.ProductLookup
import fr.pascal.listecourses.data.QtyUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class ProductLookupTest {
    @Test
    fun ficheOpenFoodFactsV3() {
        val body = """{"code":"3017620422003","product":{"product_type":"food","product_name_fr":"Nutella","brands":"Ferrero,Nutella",
            "quantity":"400 g","categories_tags":["en:spreads","en:sweet-spreads"]},"result":{"id":"product_found"},"status":"success"}"""
        val p = ProductLookup.parseOpenFacts("3017620422003", body)!!
        assertEquals("Nutella", p.name)
        assertEquals("Ferrero", p.brand)
        assertEquals(QtyUnit.KG, p.unit)
        assertEquals(0.4, p.qty, 1e-9)
        assertEquals("Open Food Facts", p.source)
    }

    @Test
    fun ficheSansNomFrancais() {
        // nom générique, puis marque seule ; fiche vide = null
        val g = ProductLookup.parseOpenFacts("1", """{"product":{"product_type":"product","generic_name":"Ampoule LED","brands":"Philips"}}""")!!
        assertEquals("Ampoule LED", g.name)
        assertEquals("Open Products Facts", g.source)
        val b = ProductLookup.parseOpenFacts("2", """{"product":{"product_type":"beauty","brands":"Nivea"}}""")!!
        assertEquals("Nivea", b.name)
        assertEquals("", b.brand)
        assertEquals("Open Beauty Facts", b.source)
        assertNull(ProductLookup.parseOpenFacts("3", """{"product":{"product_type":"product"}}"""))
        assertNull(ProductLookup.parseOpenFacts("4", "pas du json"))
    }

    @Test
    fun upcEDeplie() {
        assertEquals("012345000065", ProductLookup.upcEtoA("01234565"))
        assertTrue(ProductLookup.eanOk("3017620422003"))
        assertFalse(ProductLookup.eanOk("3017620422004"))
        assertEquals("3017620422003", ProductLookup.normalize(" 3017620422003 "))
    }
}

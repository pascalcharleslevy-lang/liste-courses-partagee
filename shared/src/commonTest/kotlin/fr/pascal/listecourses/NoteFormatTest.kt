package fr.pascal.listecourses

import fr.pascal.listecourses.ui.Md
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Mise en forme des notes (2.7.9) : mêmes cas que docs/pc/md.js. */
class NoteFormatTest {
    private fun e(t: String, s: Int, en: Int) = Md.Edit(t, s, en)

    @Test fun plainAndSpans() {
        val t = "Allumer la **8e bougie** à ==17 h 15==, *après* le __retour__ de ~~Léa~~. Voir [la recette](https://x.fr/a*b*c)."
        assertEquals("Allumer la 8e bougie à 17 h 15, après le retour de Léa. Voir la recette.", Md.plain(t))
        assertEquals(listOf("a:la recette", "b:8e bougie", "u:retour", "s:Léa", "h:17 h 15", "i:après"), Md.parse(t).spans.map { it.k + ":" + t.substring(it.s, it.e) })
        assertEquals("Titre\n• un\n☐ deux\n☑ trois\n12. douze", Md.plain("# Titre\n- un\n- [ ] deux\n- [x] trois\n12. douze"))
    }

    @Test fun inline() {
        assertEquals(e("le **mot** ici", 5, 8), Md.toggleInline("le mot ici", 3, 6, "b"))
        assertEquals(e("le mot ici", 3, 6), Md.toggleInline("le **mot** ici", 5, 8, "b"))
        assertEquals(e("le *mot* ici", 5, 5), Md.toggleInline("le mot ici", 4, 4, "i"))
        assertEquals(e("le mot ici", 4, 4), Md.toggleInline("le *mot* ici", 5, 5, "i"))
        assertEquals(e("a ____ b", 4, 4), Md.toggleInline("a  b", 2, 2, "u"))
        assertEquals(e("~~un~~\n~~deux~~", 2, 13), Md.toggleInline("un\ndeux", 0, 7, "s"))
        assertEquals(e("- **un**", 4, 6), Md.toggleInline("- un", 0, 4, "b"))
    }

    @Test fun lines() {
        assertEquals(e("- a\n- b", 2, 7), Md.toggleLine("a\nb", 0, 3, "ul"))
        assertEquals(e("a\nb", 0, 3), Md.toggleLine("- a\n- b", 2, 7, "ul"))
        assertEquals(e("- [ ] a\nb", 7, 7), Md.toggleLine("- a\nb", 3, 3, "c"))
        assertEquals(e("1. a\n2. b\n3. c", 3, 14), Md.toggleLine("a\nb\nc", 0, 5, "ol"))
        assertEquals(e("# Titre", 4, 4), Md.toggleLine("Titre", 2, 2, "h"))
    }

    @Test fun enterAndCheck() {
        assertEquals(e("- a\n- ", 6, 6), Md.enter("- a", 3, 3))
        assertEquals(e("3. a\n4. ", 8, 8), Md.enter("3. a", 4, 4))
        assertEquals(e("- [x] a\n- [ ] ", 14, 14), Md.enter("- [x] a", 7, 7))
        assertEquals(e("- a\n", 4, 4), Md.enter("- a\n- ", 6, 6))
        assertEquals(e("a\nbc", 2, 2), Md.enter("abc", 1, 1))
        assertEquals(e("x\n- [x] a", 8, 8), Md.tapCheck("x\n- [ ] a", 4))
        assertEquals(e("- [ ] a", 6, 6), Md.tapCheck("- [x] a", 2))
        assertNull(Md.tapCheck("- [x] a", 6))
    }

    @Test fun clearAndLink() {
        assertEquals(e("Gros et *fin*", 0, 2), Md.clear("# **Gros** et *fin*", 4, 6))
        assertEquals(e("voir [ici](https://a.fr)", 24, 24), Md.setLink("voir ici", 5, 8, "", "https://a.fr"))
        assertEquals(e("voir ici", 8, 8), Md.setLink("voir [ici](https://a.fr)", 6, 6, "", ""))
        assertEquals(setOf("b", "i"), Md.active("**a *b* c**", 5, 5))
    }
}

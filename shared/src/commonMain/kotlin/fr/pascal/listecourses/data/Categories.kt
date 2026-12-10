package fr.pascal.listecourses.data

import fr.pascal.listecourses.platform.stripAccents

/**
 * Classement des produits par catégorie, sans intelligence artificielle :
 * un dictionnaire de mots français, plus la catégorie fournie par Open Food Facts pour un produit scanné.
 * Ce que l'utilisateur corrige ou crée est retenu par [Repo] (fichier local, conservé aux mises à jour).
 */
object Categories {
    const val OTHER = "Autre"
    /** Rayon Frais (2.6.9) : seulement le lait et les œufs, juste avant Crèmerie. */
    const val FRESH = "Frais"

    /** Catégories de départ, dans l'ordre d'un magasin. */
    val DEFAULTS = listOf(
        "Fruits et légumes", "Boulangerie", "Boucherie", "Poissonnerie", FRESH, "Crèmerie", "Épicerie salée", "Épicerie sucrée",
        "Surgelés", "Boissons", "Hygiène", "Entretien", "Animaux", OTHER,
    )

    /** Choix proposés quand on crée une catégorie (en plus de la saisie libre). */
    val SUGGESTIONS = listOf(
        "Bio", "Traiteur", "Fromagerie", "Charcuterie", "Petit-déjeuner", "Apéritif", "Conserves", "Épices et condiments",
        "Produits du monde", "Bébé", "Cave", "Pharmacie", "Papeterie", "Maison", "Bricolage", "Jardin", "Cadeaux",
    )

    private val DICO: Map<String, List<String>> = mapOf(
        "Fruits et légumes" to listOf(
            "fruit", "legume", "pomme", "poire", "banane", "orange", "clementine", "mandarine", "citron", "pamplemousse", "kiwi",
            "raisin", "fraise", "framboise", "myrtille", "cerise", "abricot", "peche", "nectarine", "prune", "melon", "pasteque",
            "ananas", "mangue", "avocat", "tomate", "salade", "laitue", "mache", "roquette", "epinard", "carotte", "courgette",
            "aubergine", "poivron", "concombre", "radis", "oignon", "echalote", "ail", "poireau", "celeri", "chou", "brocoli",
            "haricot vert", "petit pois", "pomme de terre", "patate", "navet", "betterave", "potiron", "courge", "champignon",
            "persil", "basilic", "coriandre", "ciboulette", "menthe", "gingembre", "artichaut", "asperge", "endive", "fenouil",
        ),
        "Boulangerie" to listOf("pain", "baguette", "croissant", "brioche", "viennoiserie", "pain au chocolat", "chocolatine", "biscotte", "pain de mie", "tarte", "gateau", "galette des rois"),
        "Boucherie" to listOf(
            "viande", "boeuf", "veau", "porc", "agneau", "poulet", "dinde", "canard", "lapin", "steak", "entrecote", "rumsteck",
            "bavette", "faux-filet", "cote de boeuf", "roti", "escalope", "cuisse", "filet mignon", "saucisse", "merguez",
            "chipolata", "hache", "boulette", "blanquette", "pot-au-feu", "magret", "volaille",
        ),
        "Poissonnerie" to listOf("poisson", "saumon", "cabillaud", "colin", "merlu", "thon frais", "truite", "sole", "dorade", "bar", "crevette", "moule", "huitre", "coquille", "calamar", "surimi", "crabe", "langoustine"),
        FRESH to listOf("lait", "oeuf"),
        "Crèmerie" to listOf(
            "beurre", "creme", "yaourt", "yogourt", "fromage", "camembert", "comte", "emmental", "gruyere", "brie",
            "chevre", "mozzarella", "parmesan", "raclette", "roquefort", "feta", "ricotta", "mascarpone", "skyr",
            "fromage blanc", "petit suisse", "dessert lacte", "jambon", "lardon", "saucisson", "pate", "rillette", "chorizo",
        ),
        "Épicerie salée" to listOf(
            "pates", "spaghetti", "tagliatelle", "penne", "macaroni", "riz", "semoule", "quinoa", "lentille", "pois chiche",
            "farine", "huile", "vinaigre", "sel", "poivre", "moutarde", "mayonnaise", "ketchup", "sauce", "bouillon",
            "conserve", "thon", "sardine", "mais", "olive", "cornichon", "chips", "biscuit aperitif", "soupe", "epice", "herbes",
        ),
        "Épicerie sucrée" to listOf(
            "sucre", "cafe", "the", "infusion", "chocolat", "nutella", "pate a tartiner", "confiture", "miel", "cereale",
            "biscuit", "gateau sec", "compote", "bonbon", "levure", "cacao", "madeleine", "sirop d'erable",
        ),
        "Surgelés" to listOf("surgele", "glace", "sorbet", "frites", "pizza surgelee", "legumes surgeles", "poisson pane", "esquimau"),
        "Boissons" to listOf("eau", "jus", "jus d'orange", "jus de pomme", "jus de raisin", "jus de fruits", "eau gazeuse", "soda", "coca", "limonade", "sirop", "biere", "vin", "champagne", "cidre", "whisky", "rhum", "vodka", "pastis", "boisson"),
        "Hygiène" to listOf(
            "shampoing", "apres-shampoing", "gel douche", "savon", "dentifrice", "brosse a dents", "deodorant", "rasoir",
            "coton", "mouchoir", "papier toilette", "serviette hygienique", "tampon", "creme hydratante", "maquillage", "couche",
        ),
        "Entretien" to listOf(
            "lessive", "adoucissant", "liquide vaisselle", "pastille lave-vaisselle", "eponge", "javel", "nettoyant",
            "essuie-tout", "sac poubelle", "papier alu", "film alimentaire", "desodorisant", "ampoule", "pile",
        ),
        "Animaux" to listOf("croquette", "patee", "litiere", "chat", "chien", "friandise pour"),
    )

    fun normalize(s: String): String =
        stripAccents(s.lowercase().trim().replace("œ", "oe").replace("æ", "ae"))

    /** Catégorie devinée d'après le nom (le mot-clé le plus long trouvé l'emporte), ou null. */
    fun guess(name: String): String? {
        val n = " " + normalize(name).replace(Regex("[^a-z0-9' -]"), " ") + " "
        var best: String? = null
        var len = 0
        for ((cat, words) in DICO) for (w in words) {
            if (w.length > len && Regex("[ '-]" + Regex.escape(w) + "(s|x)?[ '-]").containsMatchIn(n)) { best = cat; len = w.length }
        }
        return best
    }

    /** Catégorie d'après les catégories Open Food Facts d'un produit scanné, ou null. */
    fun fromOpenFacts(tags: List<String>, source: String): String? {
        if (source.startsWith("Open Beauty")) return "Hygiène"
        if (source.startsWith("Open Pet")) return "Animaux"
        val t = tags.joinToString(" ")
        return when {
            "frozen" in t -> "Surgelés"
            "beverages" in t || "waters" in t || "wines" in t || "beers" in t || "juices" in t -> "Boissons"
            "fishes" in t || "seafood" in t -> "Poissonnerie"
            "meats" in t || "poultries" in t -> "Boucherie"
            tags.any { it.substringAfter(':') == "eggs" || it.substringAfter(':') == "milks" } -> FRESH
            "dairies" in t || "cheeses" in t || "yogurts" in t || "charcuteries" in t -> "Crèmerie"
            "breads" in t || "viennoiseries" in t -> "Boulangerie"
            "fruits" in t || "vegetables" in t -> "Fruits et légumes"
            "sweet" in t || "chocolates" in t || "breakfasts" in t || "biscuits" in t || "confectioneries" in t || "coffees" in t || "teas" in t -> "Épicerie sucrée"
            tags.isNotEmpty() -> "Épicerie salée"
            source.startsWith("Open Products") -> "Entretien"
            else -> null
        }
    }
}

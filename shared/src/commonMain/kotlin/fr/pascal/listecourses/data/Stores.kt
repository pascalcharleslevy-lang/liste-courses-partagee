package fr.pascal.listecourses.data

/**
 * Enseignes connues, proposées dès les premières lettres du champ « Magasin ».
 * Le logo n'est pas dans l'appli : il est récupéré une fois sur le site de l'enseigne ([domain]),
 * puis gardé sur le téléphone (voir ui/Cards.kt, StoreLogo). Sans logo : pastille aux initiales, couleur [color].
 */
data class Chain(val name: String, val domain: String, val color: Long, val kind: String)

object Stores {
    private const val HYPER = "Hypermarché"
    private const val SUPER = "Supermarché"
    private const val PROXI = "Proximité"
    private const val DISC = "Discount"
    private const val BIO = "Bio"
    private const val FROZ = "Surgelés"
    private const val DIY = "Bricolage"
    private const val GARD = "Jardin"
    private const val HOME = "Maison"
    private const val SPORT = "Sport"
    private const val TECH = "High-tech"
    private const val BEAUTY = "Beauté"
    private const val CLOTH = "Vêtements"
    private const val CULT = "Culture"
    private const val PETS = "Animaux"
    private const val DRINK = "Cave"
    private const val HEALTH = "Santé"
    private const val DEPT = "Grand magasin"
    private const val SHOES = "Chaussures"
    private const val TOYS = "Jouets"
    private const val FLOWER = "Fleuriste"
    private const val CINE = "Cinéma"
    private const val FUEL = "Station-service"
    private const val FAST = "Restauration rapide"
    private const val RESTO = "Restaurant"

    val ALL = listOf(
        Chain("E.Leclerc", "e.leclerc", 0xFF1F6FD1, HYPER),
        Chain("E.Leclerc Drive", "leclercdrive.fr", 0xFF1F6FD1, "Drive"),
        Chain("Carrefour", "carrefour.fr", 0xFF1D4FA3, HYPER),
        Chain("Carrefour Market", "carrefour.fr", 0xFF1D4FA3, SUPER),
        Chain("Carrefour City", "carrefour.fr", 0xFF1D4FA3, PROXI),
        Chain("Carrefour Express", "carrefour.fr", 0xFF1D4FA3, PROXI),
        Chain("Auchan", "auchan.fr", 0xFFD6001C, HYPER),
        Chain("Auchan Supermarché", "auchan.fr", 0xFFD6001C, SUPER),
        Chain("Intermarché", "intermarche.com", 0xFFE2001A, SUPER),
        Chain("Super U", "magasins-u.com", 0xFF0060A8, SUPER),
        Chain("Hyper U", "magasins-u.com", 0xFF0060A8, HYPER),
        Chain("U Express", "magasins-u.com", 0xFF0060A8, PROXI),
        Chain("Lidl", "lidl.fr", 0xFF0050AA, DISC),
        Chain("Aldi", "aldi.fr", 0xFF00005F, DISC),
        Chain("Netto", "netto.fr", 0xFFFFD500, DISC),
        Chain("Leader Price", "leaderprice.fr", 0xFFE30613, DISC),
        Chain("Casino", "supercasino.fr", 0xFF00873E, SUPER),
        Chain("Géant Casino", "geantcasino.fr", 0xFF00873E, HYPER),
        Chain("Monoprix", "monoprix.fr", 0xFFC0262D, PROXI),
        Chain("Franprix", "franprix.fr", 0xFFE5007D, PROXI),
        Chain("Cora", "cora.fr", 0xFFD2001E, HYPER),
        Chain("Match", "supermarchesmatch.fr", 0xFFE30613, SUPER),
        Chain("Spar", "spar.fr", 0xFF00843D, PROXI),
        Chain("Vival", "vival.fr", 0xFFE4002B, PROXI),
        Chain("Grand Frais", "grandfrais.com", 0xFF4A8E2B, "Frais"),
        Chain("Picard", "picard.fr", 0xFF1B3B8C, FROZ),
        Chain("Thiriet", "thiriet.com", 0xFF00539F, FROZ),
        Chain("Biocoop", "biocoop.fr", 0xFF7AB800, BIO),
        Chain("Naturalia", "naturalia.fr", 0xFF6E9E2F, BIO),
        Chain("La Vie Claire", "lavieclaire.com", 0xFF00965E, BIO),
        Chain("Bio c' Bon", "bio-c-bon.eu", 0xFF5AA02C, BIO),
        Chain("Metro", "metro.fr", 0xFF002D72, "Grossiste"),
        Chain("Costco", "costco.fr", 0xFFE31837, "Grossiste"),
        Chain("Action", "action.com", 0xFF0067B1, DISC),
        Chain("Gifi", "gifi.fr", 0xFFE6007E, HOME),
        Chain("La Foir'Fouille", "lafoirfouille.fr", 0xFFE30613, HOME),
        Chain("Ikea", "ikea.com", 0xFF0058A3, HOME),
        Chain("Maisons du Monde", "maisonsdumonde.com", 0xFF2B2B2B, HOME),
        Chain("Conforama", "conforama.fr", 0xFFE30613, HOME),
        Chain("But", "but.fr", 0xFFE30613, HOME),
        Chain("Leroy Merlin", "leroymerlin.fr", 0xFF78BE20, DIY),
        Chain("Castorama", "castorama.fr", 0xFF0078D7, DIY),
        Chain("Brico Dépôt", "bricodepot.fr", 0xFFE30613, DIY),
        Chain("Bricomarché", "bricomarche.com", 0xFFE30613, DIY),
        Chain("Mr.Bricolage", "mr-bricolage.fr", 0xFFE30613, DIY),
        Chain("Weldom", "weldom.fr", 0xFFE30613, DIY),
        Chain("Truffaut", "truffaut.com", 0xFF006B3F, GARD),
        Chain("Jardiland", "jardiland.com", 0xFF009A44, GARD),
        Chain("Botanic", "botanic.com", 0xFF5C8F2B, GARD),
        Chain("Gamm vert", "gammvert.fr", 0xFF64A70B, GARD),
        Chain("Decathlon", "decathlon.fr", 0xFF0082C3, SPORT),
        Chain("Intersport", "intersport.fr", 0xFF003DA5, SPORT),
        Chain("Go Sport", "go-sport.com", 0xFF00A0DF, SPORT),
        Chain("Fnac", "fnac.com", 0xFFE1A925, CULT),
        Chain("Cultura", "cultura.com", 0xFF8A1E83, CULT),
        Chain("Darty", "darty.com", 0xFFE30613, TECH),
        Chain("Boulanger", "boulanger.com", 0xFFE5007E, TECH),
        Chain("Sephora", "sephora.fr", 0xFF000000, BEAUTY),
        Chain("Nocibé", "nocibe.fr", 0xFF000000, BEAUTY),
        Chain("Marionnaud", "marionnaud.fr", 0xFF1E1E1E, BEAUTY),
        Chain("Yves Rocher", "yves-rocher.fr", 0xFF00704A, BEAUTY),
        Chain("Kiabi", "kiabi.com", 0xFF0072BB, CLOTH),
        Chain("Zara", "zara.com", 0xFF000000, CLOTH),
        Chain("H&M", "hm.com", 0xFFE50010, CLOTH),
        Chain("Uniqlo", "uniqlo.com", 0xFFFF0000, CLOTH),
        Chain("Celio", "celio.com", 0xFF000000, CLOTH),
        Chain("Maxi Zoo", "maxizoo.fr", 0xFF004B93, PETS),
        Chain("Animalis", "animalis.com", 0xFF00A19A, PETS),
        Chain("Nicolas", "nicolas.com", 0xFF7A0019, DRINK),
        Chain("V and B", "vandb.fr", 0xFF8C1C2B, DRINK),
        Chain("Cdiscount", "cdiscount.com", 0xFF003399, "En ligne"),
        Chain("Amazon", "amazon.fr", 0xFF232F3E, "En ligne"),
        // Alimentation
        Chain("Intermarché Express", "intermarche.com", 0xFFE2001A, PROXI),
        Chain("Intermarché Hyper", "intermarche.com", 0xFFE2001A, HYPER),
        Chain("Carrefour Contact", "carrefour.fr", 0xFF1D4FA3, PROXI),
        Chain("Utile", "magasins-u.com", 0xFF0060A8, PROXI),
        Chain("Colruyt", "colruyt.fr", 0xFFF15A22, SUPER),
        Chain("Proxi", "carrefour.fr", 0xFFE30613, PROXI),
        Chain("G20", "supermarchesg20.com", 0xFFE30613, PROXI),
        Chain("La Grande Épicerie de Paris", "lagrandeepicerie.com", 0xFF1E1E1E, "Épicerie fine"),
        Chain("Marie Blachère", "marieblachere.com", 0xFFC8102E, "Boulangerie"),
        Chain("Paul", "paul.fr", 0xFF1E1E1E, "Boulangerie"),
        Chain("Ange", "boulangerie-ange.fr", 0xFFE4007C, "Boulangerie"),
        Chain("Nature & Découvertes", "natureetdecouvertes.com", 0xFF00704A, CULT),
        // Grands magasins
        Chain("Galeries Lafayette", "galerieslafayette.com", 0xFF1E1E1E, DEPT),
        Chain("Printemps", "printemps.com", 0xFF1E1E1E, DEPT),
        Chain("BHV", "bhv.fr", 0xFFE30613, DEPT),
        Chain("Le Bon Marché", "lebonmarche.com", 0xFF1E1E1E, DEPT),
        // Vêtements et chaussures
        Chain("Primark", "primark.com", 0xFF00AEEF, CLOTH),
        Chain("Jules", "jules.com", 0xFF1E1E1E, CLOTH),
        Chain("Brice", "brice.fr", 0xFF1E1E1E, CLOTH),
        Chain("C&A", "c-and-a.com", 0xFFE30613, CLOTH),
        Chain("Mango", "mango.com", 0xFF1E1E1E, CLOTH),
        Chain("Bershka", "bershka.com", 0xFF1E1E1E, CLOTH),
        Chain("Pull&Bear", "pullandbear.com", 0xFF1E1E1E, CLOTH),
        Chain("Stradivarius", "stradivarius.com", 0xFF1E1E1E, CLOTH),
        Chain("Promod", "promod.fr", 0xFF1E1E1E, CLOTH),
        Chain("Pimkie", "pimkie.fr", 0xFF1E1E1E, CLOTH),
        Chain("Cache Cache", "cache-cache.fr", 0xFFE4007C, CLOTH),
        Chain("Bonobo", "bonoboplanet.com", 0xFF1E1E1E, CLOTH),
        Chain("Gémo", "gemo.fr", 0xFFE30613, CLOTH),
        Chain("La Halle", "lahalle.com", 0xFFE30613, CLOTH),
        Chain("Armand Thiery", "armandthiery.fr", 0xFF1E1E1E, CLOTH),
        Chain("Etam", "etam.com", 0xFF1E1E1E, CLOTH),
        Chain("Undiz", "undiz.com", 0xFFE4007C, CLOTH),
        Chain("Okaïdi", "okaidi.fr", 0xFFE30613, CLOTH),
        Chain("Jacadi", "jacadi.fr", 0xFF1B3B8C, CLOTH),
        Chain("Petit Bateau", "petit-bateau.fr", 0xFF1B3B8C, CLOTH),
        Chain("Du Pareil au Même", "dpam.com", 0xFFE30613, CLOTH),
        Chain("Vertbaudet", "vertbaudet.fr", 0xFF00965E, CLOTH),
        Chain("Gap", "gap.fr", 0xFF002D72, CLOTH),
        Chain("Lacoste", "lacoste.com", 0xFF00704A, CLOTH),
        Chain("Levi's", "levi.com", 0xFFC8102E, CLOTH),
        Chain("IKKS", "ikks.com", 0xFF1E1E1E, CLOTH),
        Chain("Sandro", "sandro-paris.com", 0xFF1E1E1E, CLOTH),
        Chain("Maje", "maje.com", 0xFF1E1E1E, CLOTH),
        Chain("The Kooples", "thekooples.com", 0xFF1E1E1E, CLOTH),
        Chain("Devred", "devred.com", 0xFF1B3B8C, CLOTH),
        Chain("Nike", "nike.com", 0xFF1E1E1E, SPORT),
        Chain("Adidas", "adidas.fr", 0xFF1E1E1E, SPORT),
        Chain("Courir", "courir.com", 0xFF1E1E1E, SHOES),
        Chain("Foot Locker", "footlocker.fr", 0xFF1E1E1E, SHOES),
        Chain("JD Sports", "jdsports.fr", 0xFF1E1E1E, SHOES),
        Chain("Chaussea", "chaussea.com", 0xFFE30613, SHOES),
        Chain("André", "andre.fr", 0xFF1E1E1E, SHOES),
        Chain("Éram", "eram.fr", 0xFFE30613, SHOES),
        // Beauté
        Chain("Bodyminute", "bodyminute.com", 0xFFE4007C, BEAUTY),
        Chain("L'Occitane", "loccitane.com", 0xFFFFC72C, BEAUTY),
        Chain("Lush", "lush.com", 0xFF1E1E1E, BEAUTY),
        Chain("Kiko", "kikocosmetics.com", 0xFF1E1E1E, BEAUTY),
        Chain("Rituals", "rituals.com", 0xFF1E1E1E, BEAUTY),
        // Jouets
        Chain("Lego", "lego.com", 0xFFE3000B, TOYS),
        Chain("JouéClub", "joueclub.fr", 0xFFE30613, TOYS),
        Chain("King Jouet", "king-jouet.com", 0xFFE30613, TOYS),
        Chain("Toys\"R\"Us", "toysrus.fr", 0xFF0057B8, TOYS),
        // High-tech et culture
        Chain("Apple", "apple.com", 0xFF1E1E1E, TECH),
        Chain("LDLC", "ldlc.com", 0xFF0067B1, TECH),
        Chain("Micromania", "micromania.fr", 0xFFE30613, TECH),
        Chain("Gibert Joseph", "gibert.com", 0xFFE30613, CULT),
        // Bricolage
        Chain("Lapeyre", "lapeyre.fr", 0xFFE30613, DIY),
        Chain("Point.P", "pointp.fr", 0xFFE30613, DIY),
        Chain("Brico Cash", "bricocash.fr", 0xFFE30613, DIY),
        Chain("BigMat", "bigmat.fr", 0xFFE30613, DIY),
        // Fleuristes
        Chain("Monceau Fleurs", "monceaufleurs.com", 0xFF1E1E1E, FLOWER),
        Chain("Interflora", "interflora.fr", 0xFFE30613, FLOWER),
        Chain("Aquarelle", "aquarelle.com", 0xFFE4007C, FLOWER),
        Chain("Au Nom de la Rose", "aunomdelarose.fr", 0xFFC8102E, FLOWER),
        Chain("Florajet", "florajet.com", 0xFFE4007C, FLOWER),
        Chain("Bergamotte", "bergamotte.fr", 0xFF00704A, FLOWER),
        // Cinémas
        Chain("UGC", "ugc.fr", 0xFF1E1E1E, CINE),
        Chain("Pathé", "pathe.fr", 0xFFFFC72C, CINE),
        Chain("CGR", "cgrcinemas.fr", 0xFFE30613, CINE),
        Chain("Kinepolis", "kinepolis.fr", 0xFF1B3B8C, CINE),
        Chain("MK2", "mk2.com", 0xFF1E1E1E, CINE),
        Chain("Mégarama", "megarama.fr", 0xFFE30613, CINE),
        // Stations-service
        Chain("TotalEnergies", "totalenergies.fr", 0xFFE30613, FUEL),
        Chain("Esso", "esso.fr", 0xFF1B3B8C, FUEL),
        Chain("BP", "bp.com", 0xFF00965E, FUEL),
        Chain("Shell", "shell.fr", 0xFFFFD500, FUEL),
        Chain("Avia", "avia-france.fr", 0xFFE30613, FUEL),
        Chain("Dyneff", "dyneff.fr", 0xFF1B3B8C, FUEL),
        // Fast-food
        Chain("McDonald's", "mcdonalds.fr", 0xFFDA291C, FAST),
        Chain("Burger King", "burgerking.fr", 0xFFD62300, FAST),
        Chain("KFC", "kfc.fr", 0xFFE4002B, FAST),
        Chain("Quick", "quick.fr", 0xFFE30613, FAST),
        Chain("Five Guys", "fiveguys.fr", 0xFFC8102E, FAST),
        Chain("O'Tacos", "o-tacos.com", 0xFF1E1E1E, FAST),
        Chain("Popeyes", "popeyesfrance.fr", 0xFFF26722, FAST),
        Chain("Subway", "subway.com", 0xFF008C15, FAST),
        Chain("Domino's", "dominos.fr", 0xFF006491, FAST),
        Chain("Pizza Hut", "pizzahut.fr", 0xFFE30613, FAST),
        Chain("Brioche Dorée", "briochedoree.fr", 0xFFE30613, FAST),
        Chain("Starbucks", "starbucks.fr", 0xFF00704A, FAST),
        Chain("Columbus Café", "columbuscafe.com", 0xFF1E1E1E, FAST),
        Chain("Pomme de Pain", "pommedepain.fr", 0xFFC8102E, FAST),
        Chain("Bagelstein", "bagelstein.com", 0xFF1E1E1E, FAST),
        Chain("Sushi Shop", "sushishop.fr", 0xFF1E1E1E, FAST),
        Chain("Planet Sushi", "planetsushi.fr", 0xFFE30613, FAST),
        Chain("Pret A Manger", "pret.fr", 0xFF862633, FAST),
        Chain("Cojean", "cojean.fr", 0xFF1E1E1E, FAST),
        // Restaurants
        Chain("Buffalo Grill", "buffalo-grill.fr", 0xFFE30613, RESTO),
        Chain("Hippopotamus", "hippopotamus.fr", 0xFF1E1E1E, RESTO),
        Chain("Courtepaille", "courtepaille.com", 0xFFC8102E, RESTO),
        Chain("La Boucherie", "la-boucherie.fr", 0xFFC8102E, RESTO),
        Chain("Del Arte", "delarte.fr", 0xFFC8102E, RESTO),
        Chain("Flunch", "flunch.fr", 0xFFE30613, RESTO),
        Chain("Au Bureau", "aubureau.fr", 0xFF1B3B8C, RESTO),
        Chain("Bistro Régent", "bistro-regent.fr", 0xFFC8102E, RESTO),
        Chain("Poivre Rouge", "poivrerouge.fr", 0xFFC8102E, RESTO),
        Chain("Les 3 Brasseurs", "3brasseurs.com", 0xFFC8102E, RESTO),
        Chain("Big Mamma", "bigmammagroup.com", 0xFF1E1E1E, RESTO),
        Chain("Le Relais de l'Entrecôte", "relaisdelentrecote.com", 0xFFC8102E, RESTO),
        Chain("Bouillon Chartier", "bouillon-chartier.com", 0xFFC8102E, RESTO),
        Chain("Pharmacie", "", 0xFF00A651, HEALTH),
        Chain("Boulangerie", "", 0xFFB07A3B, "Commerce"),
        Chain("Marché", "", 0xFF4A8E2B, "Commerce"),
    )

    /** Noms trop courts ou trop courants pour être reconnus sur une carte (« BP » = boîte postale, « Utile », « André », « Gap »). */
    private val NOT_ON_CARDS = setOf("BP", "Utile", "André", "Gap")

    private fun norm(s: String) = Categories.normalize(s).replace(Regex("[^a-z0-9 ]"), " ").trim()

    /** Enseigne correspondant exactement au nom tapé (majuscules, accents et ponctuation ignorés). */
    fun find(store: String): Chain? {
        if (store.isBlank()) return null
        val n = norm(store).replace(" ", "")
        return ALL.firstOrNull { norm(it.name).replace(" ", "") == n }
    }

    /**
     * Enseigne dont le nom apparaît dans un texte (lu sur l'image d'une carte), ou null.
     * Le nom le plus long l'emporte (« Carrefour Market » avant « Carrefour ») ; « E.Leclerc » se reconnaît aussi à « Leclerc ».
     * Les enseignes sans site (Pharmacie, Marché…) passent après les autres.
     */
    fun findIn(text: String): Chain? {
        val t = " " + norm(text).replace(Regex("\\s+"), " ") + " "
        val tc = t.replace(" ", "")
        fun names(c: Chain): List<String> {
            val n = norm(c.name).replace(Regex("\\s+"), " ")
            val w = n.split(" ")
            return listOfNotNull(n, w.dropWhile { it.length == 1 }.joinToString(" ").takeIf { it.length >= 4 && it != n })
        }
        return ALL.filter { it.name !in NOT_ON_CARDS }.mapNotNull { c ->
            val hit = names(c).filter { n -> t.contains(" $n ") || (n.length >= 6 && tc.contains(n.replace(" ", ""))) }.maxByOrNull { it.length }
            hit?.let { c to it.length + (if (c.domain.isNotEmpty()) 100 else 0) }
        }.maxByOrNull { it.second }?.first
    }

    /** Enseignes dont le nom (ou un de ses mots) commence par ce qui est tapé. */
    fun suggest(typed: String, max: Int = 5): List<Chain> {
        val q = norm(typed)
        if (q.isEmpty()) return emptyList()
        val qc = q.replace(" ", "")
        val starts = ALL.filter { norm(it.name).replace(" ", "").startsWith(qc) }
        val words = ALL.filter { c -> c !in starts && norm(c.name).split(" ").any { it.startsWith(q) } }
        return (starts + words).filter { norm(it.name).replace(" ", "") != qc }.take(max)
    }

    /** Initiales pour la pastille sans logo (ex. « E.L », « M »). */
    fun initials(store: String): String {
        val w = store.split(Regex("[\\s.'&-]+")).filter { it.isNotEmpty() }
        return when {
            w.isEmpty() -> "?"
            w.size == 1 -> w[0].take(1).uppercase()
            else -> (w[0].take(1) + "." + w[1].take(1)).uppercase()
        }
    }
}

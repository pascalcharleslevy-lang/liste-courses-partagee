package fr.pascal.listecourses.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import fr.pascal.listecourses.ui.screens.PlaceholderScreen

/**
 * Les sept onglets (voir README, section « Écrans »). Tant qu'aucune liste n'est choisie,
 * seul LISTS est actif ; dès qu'une liste est créée ou choisie, tous s'activent et on va sur FILL.
 * Contenu réel à partir de l'étape 2.
 */
object Routes {
    const val LISTS = "listes"
    const val FILL = "completer"
    const val SHARE = "partager"
    const val SHOP = "courses"
    const val POSTPONED = "reportes"
    const val CART = "caddie"
    const val TICKET = "ticket"

    /** Onglets accessibles sans liste choisie. */
    val withoutList = setOf(LISTS)
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.LISTS) {
        composable(Routes.LISTS) {
            PlaceholderScreen(
                title = "Choisir ou créer une liste",
                description = "Créer une liste, ouvrir une liste existante, la renommer, ou repartir d'une liste (tous les produits ou seulement les reportés).",
                actionLabel = "Ouvrir la liste",
                onAction = { nav.navigate(Routes.FILL) },
            )
        }
        composable(Routes.FILL) {
            PlaceholderScreen(
                title = "Compléter la liste",
                description = "Ajouter à la main ou par scan, modifier, supprimer.",
            )
        }
        composable(Routes.SHARE) {
            PlaceholderScreen(
                title = "Partager la liste",
                description = "Sans propriétaire : inviter par WhatsApp (entrée automatique par le lien), retirer, quitter. Cette liste uniquement.",
            )
        }
        composable(Routes.SHOP) {
            PlaceholderScreen(
                title = "On fait les courses",
                description = "Reporter à gauche, caddie à droite. Ajouter, modifier, supprimer un produit.",
            )
        }
        composable(Routes.POSTPONED) {
            PlaceholderScreen(title = "Produits reportés", description = "Pas trouvés ici, base de la prochaine liste.")
        }
        composable(Routes.CART) {
            PlaceholderScreen(title = "Dans le caddie", description = "Produits pris, par qui et quand.")
        }
        composable(Routes.TICKET) {
            PlaceholderScreen(
                title = "Ticket de caisse",
                description = "Appareil photo, photo existante, ou import d'une image ou d'un PDF. Partagé avec la liste.",
            )
        }
    }
}

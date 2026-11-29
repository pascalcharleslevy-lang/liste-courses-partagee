package fr.pascal.listecourses.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import fr.pascal.listecourses.ui.screens.PlaceholderScreen

/**
 * Les six écrans d'une séance de courses (voir README, section « Écrans »),
 * accessibles par une barre de navigation en bas. Contenu réel à partir de l'étape 2.
 */
object Routes {
    const val PREPARE = "preparer"
    const val SHARE = "partager"
    const val SHOP = "courses"
    const val CART = "caddie"
    const val POSTPONED = "reportes"
    const val RECEIPT = "ticket"
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.PREPARE) {
        composable(Routes.PREPARE) {
            PlaceholderScreen(
                title = "Préparer la liste",
                description = "Partir de la liste précédente, des produits manquants ou d'une liste vide. Renommer, ajouter à la main ou par scan.",
                actionLabel = "Liste prête : la partager",
                onAction = { nav.navigate(Routes.SHARE) },
            )
        }
        composable(Routes.SHARE) {
            PlaceholderScreen(
                title = "Partager la liste",
                description = "Participants et invitation par WhatsApp.",
                actionLabel = "Aller faire les courses",
                onAction = { nav.navigate(Routes.SHOP) },
            )
        }
        composable(Routes.SHOP) {
            PlaceholderScreen(
                title = "On fait les courses",
                description = "Reporter à gauche, caddie à droite. Ajouter, modifier, supprimer un produit.",
            )
        }
        composable(Routes.CART) {
            PlaceholderScreen(title = "Dans le caddie", description = "Produits pris, par qui et quand.")
        }
        composable(Routes.POSTPONED) {
            PlaceholderScreen(title = "Produits reportés", description = "Pas trouvés ici, base de la prochaine liste.")
        }
        composable(Routes.RECEIPT) {
            PlaceholderScreen(title = "Ticket de caisse", description = "Photo du ticket, usage à définir.")
        }
    }
}

package fr.pascal.listecourses.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import fr.pascal.listecourses.ui.screens.PlaceholderScreen

/** Routes des écrans décrits dans le README. Contenu réel à partir de l'étape 2. */
object Routes {
    const val WELCOME = "accueil"
    const val MY_LISTS = "mes-listes"
    const val LIST = "liste/{listId}"
    const val SHARE = "partager/{listId}"
    const val JOIN = "rejoindre"
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.WELCOME) {
        composable(Routes.WELCOME) {
            PlaceholderScreen(
                title = "Bienvenue",
                description = "Saisir son prénom pour que les autres voient qui a pris quoi.",
                actionLabel = "Continuer",
                onAction = { nav.navigate(Routes.MY_LISTS) },
            )
        }
        composable(Routes.MY_LISTS) {
            PlaceholderScreen(
                title = "Mes listes",
                description = "Les listes auxquelles je suis abonné, créer une liste, rejoindre avec un code.",
                actionLabel = "Ouvrir une liste (démo)",
                onAction = { nav.navigate("liste/demo") },
            )
        }
        composable(Routes.LIST) {
            PlaceholderScreen(
                title = "Liste de courses",
                description = "Articles à prendre en haut, cochés (« pris par … ») en bas, synchronisés en direct.",
            )
        }
        composable(Routes.SHARE) {
            PlaceholderScreen(title = "Partager", description = "Code d'invitation et lien à envoyer.")
        }
        composable(Routes.JOIN) {
            PlaceholderScreen(title = "Rejoindre une liste", description = "Saisir un code d'invitation.")
        }
    }
}

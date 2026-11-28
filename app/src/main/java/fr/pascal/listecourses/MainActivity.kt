package fr.pascal.listecourses

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import fr.pascal.listecourses.ui.AppNavigation
import fr.pascal.listecourses.ui.theme.ListeCoursesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ListeCoursesTheme {
                AppNavigation()
            }
        }
    }
}

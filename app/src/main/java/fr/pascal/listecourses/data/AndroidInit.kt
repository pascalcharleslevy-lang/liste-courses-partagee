package fr.pascal.listecourses.data

import android.content.Context
import fr.pascal.listecourses.BuildConfig

/** Démarrage du cœur commun sur Android : mêmes fichiers qu'avant, dans le dossier privé de l'appli. */
fun Repo.init(ctx: Context) = init(ctx.filesDir.path, BuildConfig.VERSION_NAME)

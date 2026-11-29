# Liste de courses partagée (Android)

Une appli Android pour faire les courses à plusieurs dans le même magasin.
Plusieurs personnes s'abonnent à une même liste. En magasin, chacun coche ce qu'il
met dans le caddie, et l'article passe immédiatement en « pris » chez tout le monde.
On peut donc se séparer dans les rayons sans prendre deux fois la même chose.

## Statut

**Étape 1 (cadrage) terminée.** Le projet compile en squelette avec des écrans
provisoires. La synchronisation réelle arrive à l'étape 2.

| Étape | Contenu | État |
|---|---|---|
| 1. Cadrage | Choix techniques, écrans, modèle de données, squelette | ✅ |
| 2. Prototype | Créer une liste, ajouter, cocher, voir le cochage en direct | à venir |
| 3. Partage | Code et lien d'invitation, s'abonner, « pris par … » | à venir |
| 4. Tests et APK | Tests en magasin, réseau faible, APK à installer | à venir |

## Choix techniques

| Sujet | Choix | Pourquoi |
|---|---|---|
| Langage | Kotlin | Langage officiel d'Android |
| Interface | Jetpack Compose + Material 3 | Interface moderne, peu de code |
| Synchro temps réel | Firebase Cloud Firestore | Les changements arrivent en direct chez chacun, et ça marche hors ligne (les cochages partent dès que le réseau revient) |
| Comptes | Firebase Auth anonyme + prénom | Pas de mot de passe à créer : on ouvre l'appli, on donne son prénom, c'est tout |
| Partage | Code d'invitation à 6 caractères (et lien) | Facile à dicter ou à envoyer par SMS / WhatsApp |
| Coût | Offre gratuite Firebase (Spark) | Largement suffisante pour une famille |

Android 8.0 minimum (`minSdk 26`), cible Android 15 (`targetSdk 35`).

## Écrans

1. **Bienvenue** : au premier lancement, on saisit son prénom (affiché aux autres dans « pris par … »).
2. **Mes listes** : les listes auxquelles je suis abonné. Boutons « Nouvelle liste » et « Rejoindre avec un code ».
3. **Liste de courses** (l'écran principal, en magasin) :
   - en haut, les articles **à prendre** ; un appui sur la case = « je l'ai mis dans le caddie » ;
   - l'article coché quitte la partie « à prendre » chez tout le monde en moins d'une seconde ;
   - en bas, une section repliable **Dans le caddie** avec « pris par Marie, 10 h 42 », et la possibilité de décocher en cas d'erreur ;
   - un champ en bas d'écran pour ajouter un article : nom, quantité, et unité au choix entre **pièces** (3 bouteilles d'eau), **grammes** ou **millilitres** (affichés en kg / L à partir de 1 000) ;
   - glisser pour supprimer un article.
4. **Partager la liste** : affiche le code d'invitation, bouton « Envoyer le lien », liste des abonnés.
5. **Rejoindre une liste** : saisir un code (ou ouvrir le lien reçu) pour s'abonner.

## Maquette

Maquette interactive de l'écran Liste : <https://claude.ai/artifact/XGC1yvbaSwb4vyJzaErZbV>

## Modèle de données (Firestore)

```
users/{uid}                     displayName
lists/{listId}                  name, ownerId, memberIds[], memberNames{uid: prénom}, inviteCode, createdAt
lists/{listId}/items/{itemId}   name, quantity (nombre), unit (PIECE | GRAM | MILLILITER), addedBy, createdAt,
                                checked, checkedBy, checkedByName, checkedAt
inviteCodes/{code}              listId, createdBy
```

Quand deux personnes cochent le même article presque en même temps, c'est la
première écriture qui compte (transaction Firestore) : l'article affiche le nom
de celle ou celui qui l'a pris en premier.

Les règles de sécurité (brouillon) sont dans [`firebase/firestore.rules`](firebase/firestore.rules) :
seuls les abonnés d'une liste peuvent la lire ou la modifier.

## Organisation du code

```
app/src/main/java/fr/pascal/listecourses/
  MainActivity.kt              point d'entrée
  data/Models.kt               classes du modèle de données
  data/ShoppingRepository.kt   contrat d'accès aux données (implémentation Firestore à l'étape 2)
  ui/AppNavigation.kt          navigation entre les 5 écrans
  ui/screens/                  écrans (provisoires pour l'instant)
  ui/theme/                    couleurs et thème
firebase/firestore.rules       règles de sécurité Firestore
```

## Ce que tu dois faire côté Firebase (avant l'étape 2)

Il faut un projet Firebase à ton nom, car c'est lui qui héberge la liste partagée.
Compte environ 10 minutes, avec ton compte Google :

1. Va sur <https://console.firebase.google.com> et clique **Créer un projet**
   (nom par exemple « liste-courses »). Tu peux désactiver Google Analytics.
2. Dans le projet, clique l'icône **Android** pour ajouter une appli, avec le nom de package
   **`fr.pascal.listecourses`**. Le surnom et le certificat SHA-1 sont facultatifs.
3. Télécharge le fichier **`google-services.json`** proposé et envoie-le moi
   (ou dépose-le dans le dossier `app/` du projet). Il ne sera pas publié sur GitHub.
4. Dans le menu **Build > Authentication**, clique « Commencer » puis active **Anonyme**.
5. Dans **Build > Firestore Database**, clique « Créer une base de données »,
   choisis l'emplacement **europe-west** et le **mode production**.

## Compiler

Avec Android Studio : ouvrir le dossier, laisser Gradle se synchroniser, puis lancer
sur un téléphone. En ligne de commande :

```bash
./gradlew assembleDebug
# APK : app/build/outputs/apk/debug/app-debug.apk
```

Sans `app/google-services.json`, le projet compile quand même (le plugin Firebase
n'est activé que si le fichier est présent), mais la synchro ne fonctionne pas encore.

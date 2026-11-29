# Liste de courses partagée (Android)

Une appli Android pour faire les courses à plusieurs dans le même magasin.
Plusieurs personnes s'abonnent à une même liste. En magasin, chacun coche ce qu'il
met dans le caddie, et l'article passe immédiatement en « pris » chez tout le monde.
On peut donc se séparer dans les rayons sans prendre deux fois la même chose.

## Statut

**Étape 1 (cadrage) en cours de validation.** Le projet compile en squelette avec des écrans
provisoires. Maquette interactive : <https://claude.ai/artifact/XGC1yvbaSwb4vyJzaErZbV>

| Étape | Contenu | État |
|---|---|---|
| 1. Cadrage | Choix techniques, écrans, modèle de données, squelette, maquette | ✅ |
| 2. Prototype | Liste partagée entre téléphones sans serveur : ajouter, mettre au caddie, reporter | à venir |
| 3. Partage et messagerie | Invitation WhatsApp, questions à tous, renommer, réutiliser une liste | à venir |
| 4. Scan code-barres | Scanner un produit pour remplir nom, photo et quantité | à venir |
| 5. Tests et APK | Tests en magasin, réseau faible, APK à installer | à venir |

## Principes

- **Pas de serveur central.** Chaque téléphone garde sa copie complète de la liste.
  La consolidation est faite par l'ensemble des participants : chaque mouvement d'article
  est envoyé aux autres, et chaque téléphone fusionne ce qu'il reçoit.
- **Mise à jour à chaque mouvement.** Ajouter, mettre au caddie, reporter, annuler, renommer :
  chaque action part immédiatement vers les autres participants.
- **Fonctionne hors ligne.** Sans réseau, on continue à cocher ; tout se fusionne dès que
  deux téléphones se reparlent, sans conflit ni perte.
- **Tout est gratuit.** Aucun composant payant, aucun abonnement (voir le tableau plus bas).

## Comment les téléphones se synchronisent

1. **Le moteur de fusion : un CRDT (Automerge).** Chaque liste est un document Automerge stocké
   sur chaque téléphone. Un CRDT est une structure de données conçue pour que plusieurs copies
   modifiées séparément se fusionnent toujours au même résultat, quel que soit l'ordre d'arrivée.
   Si deux personnes touchent le même article en même temps, tous les téléphones gardent le même
   choix ; l'historique montre qui a fait quoi.
2. **En magasin : téléphone à téléphone, sans internet.** Google Nearby Connections relie les
   téléphones proches par Bluetooth et Wi-Fi direct, même sans réseau mobile. Chaque téléphone
   relaie aussi ce qu'il reçoit aux autres (si Sophie est loin de Pascal mais près de Marie,
   ça passe par Marie).
3. **À distance (préparer la liste à la maison) : direct par internet (WebRTC).** Les téléphones
   ouvrent une connexion directe et chiffrée entre eux par internet, et s'envoient leurs mouvements.
   Pour se trouver, ils ont besoin d'un point de rendez-vous : ils s'échangent leurs coordonnées
   réseau (un petit message chiffré) via des relais publics gratuits du protocole **Nostr**,
   qui ne voient rien de la liste et ne servent qu'à la mise en relation. Ensuite, tout passe en direct.
   Pour connaître leur adresse publique, les téléphones interrogent un serveur **STUN** public gratuit
   (par exemple celui de Google). *(Choix de Pascal, 29/11/2026.)*

### Ce que « sans serveur » implique en pratique

- **Il faut quand même un point de rendez-vous** pour que deux téléphones éloignés se trouvent :
  c'est le rôle des relais Nostr (gratuits, plusieurs à la fois, ils ne voient que des messages chiffrés).
- **Le direct échoue sur certains réseaux** : derrière certaines box ou réseaux mobiles (NAT dit
  « symétrique »), deux téléphones ne peuvent pas se connecter en direct. La solution habituelle
  est un relais **TURN**, mais il n'en existe pas de vraiment gratuit et fiable. Dans ce cas,
  l'appli ne perd rien : les mouvements partent dès qu'un autre participant est joignable,
  ou dès que les téléphones sont proches (Bluetooth / Wi-Fi direct en magasin).
- **Les deux téléphones doivent être en ligne au même moment.** Il n'y a pas de boîte aux lettres :
  si Sophie ajoute du lait pendant que le téléphone de Pascal est éteint, Pascal le reçoit
  la prochaine fois que les deux appareils sont connectés en même temps.
- **Un téléphone éteint ne reçoit rien.** Il rattrape tout au prochain contact (relais ou proximité).
- **Si tous les participants perdent l'appli en même temps, la liste est perdue** : il n'y a pas
  de copie centrale. Un export de sauvegarde sera proposé.
- **Android limite le travail en arrière-plan** : la synchro est instantanée quand l'appli est ouverte,
  et plus espacée quand elle est fermée.

## Tout est gratuit

| Composant | Rôle | Coût |
|---|---|---|
| Kotlin, Jetpack Compose, Android Studio | Appli et outils | Gratuit, open source |
| Automerge | Fusion des listes (CRDT) | Gratuit, licence MIT |
| Google Nearby Connections | Téléphone à téléphone en magasin | Gratuit (services Google Play) |
| WebRTC (bibliothèque open source) | Connexion directe entre téléphones par internet | Gratuit, open source |
| Relais publics Nostr | Mise en relation des téléphones (rendez-vous) | Gratuits (et on peut héberger le sien) |
| Serveur STUN public (Google) | Trouver l'adresse internet du téléphone | Gratuit |
| Partage Android vers WhatsApp | Invitations | Gratuit |
| GitHub Pages | Petite page fixe qui ouvre l'appli depuis le lien d'invitation | Gratuit |
| Google ML Kit | Lecture du code-barres sur le téléphone | Gratuit |
| Open Food Facts et bases sœurs | Infos produits | Gratuites, licence ODbL |

Android 8.0 minimum (`minSdk 26`), cible Android 15 (`targetSdk 35`).

## Invitation par WhatsApp

Dans « Partager la liste », le bouton **Inviter par WhatsApp** ouvre WhatsApp avec un message prêt :

> Rejoins ma liste de courses « Courses du samedi » : https://pascalcharleslevy-lang.github.io/liste-courses-partagee/rejoindre#…

La partie après `#` contient l'identifiant de la liste et sa clé de chiffrement. Elle n'est jamais
envoyée à la page web : le téléphone la lit et ouvre directement l'appli (Android App Links).
Si l'appli n'est pas installée, la page propose de la télécharger. Pour retirer quelqu'un, on crée
une nouvelle clé et on réinvite les autres.

## Écrans

1. **Bienvenue** : au premier lancement, on saisit son prénom (affiché aux autres dans « pris par … »).
2. **Mes listes** : les listes auxquelles je participe. Pour chacune : **renommer**,
   **nouvelle liste à partir de celle-ci** (reprend les articles, tous remis « à prendre »,
   avec les mêmes participants ou non), supprimer de mon téléphone. Bouton « Nouvelle liste ».
3. **Liste de courses** (l'écran principal, en magasin) :
   - en haut, les articles **à prendre**. Pour éviter les fausses manipulations, les deux boutons sont
     aux deux extrémités de la ligne : **reporter** tout à gauche (« pas en rayon ici, on le prendra ailleurs »)
     et **caddie avec flèche** tout à droite (« je l'ai mis dans le caddie ») ; un bouton « question » à côté du nom ouvre la messagerie sur cet article ;
   - l'article quitte la partie « à prendre » chez tout le monde dès que le mouvement est reçu ;
   - une section **Dans le caddie** avec « pris par Sophie · 10:42 », et une section **Reporté** (« reporté par vous »),
     avec dans les deux la possibilité d'annuler en cas d'erreur ;
   - en fin de courses, « Terminer les courses » vide le caddie et remet les articles reportés dans « À prendre » ;
   - un champ en bas d'écran pour ajouter un article : nom, quantité, et unité au choix entre **pièces** (3 bouteilles d'eau), **grammes** ou **millilitres** (affichés en kg / L à partir de 1 000) ;
   - un indicateur de synchro : « 2 téléphones à proximité » ou « synchronisé à 10:42 ».
4. **Messagerie de la liste** : un fil unique, simple, partagé par tous les participants.
   - on pose une question à tout le monde, éventuellement sur un article (« Quelle marque de lait ? ») ;
   - questions rapides en un appui : **Quelle quantité ?**, **Quelle marque ?**, **Tu le trouves où ?** ;
   - tout le monde peut répondre ; la réponse s'affiche sous la question ;
   - une réponse sur la quantité ou la marque peut être appliquée à l'article en un appui.
5. **Partager la liste** : participants, bouton « Inviter par WhatsApp ».

## Scan du code-barres (étape 4)

Sur l'écran Liste, un bouton « Scanner » ouvre la caméra. Le code-barres (EAN-13, EAN-8, UPC)
est lu sur le téléphone avec **Google ML Kit**, sans réseau. L'appli interroge ensuite
les bases de produits **dans l'ordre ci-dessous** et s'arrête à la première qui connaît le produit.
Le formulaire d'ajout est prérempli (nom, marque, photo, quantité et unité), et on peut
tout corriger avant de valider.

| Priorité | Base | Pourquoi à cette place |
|---|---|---|
| 1 | **Cache de nos listes** (partagé entre participants, comme la liste) | Un produit déjà scanné par l'un de nous revient instantanément, même sans réseau, avec nos corrections |
| 2 | **Open Food Facts** | La plus complète pour l'alimentaire, très fournie en France : nom, marque, photo, quantité (`750 g`, `1 L`), Nutri-Score |
| 3 | **Open Beauty Facts** | Même fonctionnement, pour l'hygiène et les cosmétiques (gel douche, dentifrice) |
| 4 | **Open Pet Food Facts** | Même fonctionnement, pour la nourriture des animaux |
| 5 | **Open Products Facts** | Même fonctionnement, pour le reste (entretien, maison, piles) |
| 6 | **UPCitemdb** (offre gratuite, limitée à environ 100 recherches par jour) | Dernier recours, plutôt américaine, pour les produits absents des bases ouvertes |
| 7 | **Saisie manuelle** | Si rien n'est trouvé : on tape le nom, et le produit est enregistré dans notre cache (priorité 1) pour la prochaine fois |

Les bases 2 à 5 sont gratuites, sans clé, sous licence ouverte ODbL : il faut citer la source
dans l'appli (« Données : Open Food Facts ») et envoyer un `User-Agent` identifiant l'appli.
La quantité d'Open Food Facts (`product_quantity` + unité) se convertit directement
en pièces, grammes ou millilitres. L'ordre se règle dans un seul fichier, pour pouvoir
en ajouter ou en retirer une plus tard.

## Modèle de données (un document Automerge par liste)

```
liste
  id, name (renommable), createdAt, basedOn (id de la liste d'origine si réutilisée)
  members{ deviceId: { name, joinedAt } }
  items{ itemId: { name, brand, quantity (nombre), unit (PIECE | GRAM | MILLILITER),
                   status (TO_BUY | IN_CART | POSTPONED), statusBy, statusByName, statusAt,
                   addedBy, createdAt, barcode } }
  messages[ { id, authorId, authorName, at, text,
              kind (QUESTION | ANSWER), topic (QUANTITY | BRAND | WHERE | OTHER),
              itemId (facultatif), replyTo (id de la question, pour une réponse) } ]
  products{ barcode: { name, brand, imageUrl, quantity, unit, source } }   (cache du scan)
```

Chaque téléphone a un identifiant et une paire de clés créés au premier lancement.
La clé de la liste (partagée par l'invitation) chiffre les messages de mise en relation et authentifie les participants.

## Organisation du code

```
app/src/main/java/fr/pascal/listecourses/
  MainActivity.kt              point d'entrée
  data/Models.kt               classes du modèle de données
  data/ShoppingRepository.kt   contrat d'accès aux données (implémentation Automerge + synchro à l'étape 2)
  ui/AppNavigation.kt          navigation entre les 5 écrans
  ui/screens/                  écrans (provisoires pour l'instant)
  ui/theme/                    couleurs et thème
```

## Compiler

Avec Android Studio : ouvrir le dossier, laisser Gradle se synchroniser, puis lancer
sur un téléphone. En ligne de commande :

```bash
./gradlew assembleDebug
# APK : app/build/outputs/apk/debug/app-debug.apk
```

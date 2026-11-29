# Un caddie pour deux (Android)

<img src="docs/logo/logo.svg" width="96" alt="Logo : un caddie et deux mains">

Liste de courses partagée en temps réel, sans serveur.

Une appli Android pour faire les courses à plusieurs dans le même magasin.
Plusieurs personnes s'abonnent à une même liste. En magasin, chacun coche ce qu'il
met dans le caddie, et l'article passe immédiatement en « pris » chez tout le monde.
On peut donc se séparer dans les rayons sans prendre deux fois la même chose.

## Statut

**Étape 1 (cadrage) en cours de validation.** Le projet compile en squelette avec des écrans
provisoires. **Référence actuelle des écrans : le simulateur à deux téléphones** (sept onglets, partage sans
propriétaire, invitation WhatsApp, synchro, réseau coupé) : <https://claude.ai/artifact/H2an4N6DS4d8Ftiv2PguPs> (source dans [`docs/simulateur`](docs/simulateur)).
Première maquette, remplacée par le simulateur : <https://claude.ai/artifact/XGC1yvbaSwb4vyJzaErZbV> ([`docs/maquette`](docs/maquette)).

| Étape | Contenu | État |
|---|---|---|
| 1. Cadrage | Choix techniques, écrans, modèle de données, squelette, maquette | ✅ |
| 2. Prototype | Liste partagée entre téléphones sans serveur : ajouter, mettre au caddie, reporter | à venir |
| 3. Partage et messagerie | Invitation WhatsApp, questions à tous, renommer, réutiliser une liste, photo du ticket | à venir |
| 4. Scan code-barres | Scanner un produit pour remplir nom, photo et quantité | à venir |
| 5. Tests et APK | Tests en magasin, réseau faible, APK à installer | à venir |

## Principes

- **Pas de serveur central.** Chaque téléphone garde sa copie complète de la liste.
  La consolidation est faite par l'ensemble des participants : chaque mouvement d'article
  est envoyé aux autres, et chaque téléphone fusionne ce qu'il reçoit.
- **Mise à jour à chaque mouvement.** Ajouter, mettre au caddie, reporter, annuler, renommer :
  chaque action part immédiatement vers les autres participants.
- **Fonctionne hors ligne.** Sans réseau, on continue à cocher ; tout se fusionne dès que
  deux téléphones se reparlent, sans perte. Si plusieurs personnes ont changé **le même produit**
  pendant la coupure, le changement le plus récent est gardé et un **triangle d'alerte ⚠** s'affiche
  sur ce produit chez tous, avec un encadré qui explique qui a fait quoi ; « Compris » le fait disparaître.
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
Si l'appli n'est pas installée, la page propose de la télécharger. Ouvrir le lien fait **entrer directement**
dans la liste, sans validation : le lien contient la clé de la liste, c'est lui qui donne l'accès.
On n'envoie donc l'invitation qu'aux personnes voulues. Pour retirer quelqu'un, n'importe quel membre le passe
en « retiré » ; les autres téléphones changent alors la clé de la liste pour qu'il ne puisse plus suivre.

## Écrans (onglets)

L'appli a sept onglets en bas. Tant qu'aucune liste n'est créée ou choisie, seul l'onglet « Listes »
est actif ; les autres sont grisés. Dès qu'une liste est créée ou choisie, tous les onglets
s'activent et l'appli passe à « Compléter ». Tous les onglets travaillent sur la liste choisie.
La messagerie (« Questions à tous ») est accessible depuis tous les onglets par une bulle en haut à droite.
Au tout premier lancement, on saisit son prénom (affiché aux autres dans « pris par … »).

1. **Listes** : créer une liste vide, voir ses listes et en ouvrir une, **renommer** la liste choisie,
   ou **repartir d'une liste existante** (tous ses produits remis « à prendre », ou seulement
   ceux qui avaient été reportés) pour la modifier.
2. **Compléter** : **ajouter des produits à la main** (nom, quantité, unité pièces / g / ml)
   **ou par scan du code-barres** (voir plus bas) ; modifier ou supprimer un produit.
3. **Partager** : l'accès à **cette liste uniquement**. Il n'y a **pas de propriétaire** : chaque
   participant peut **inviter par WhatsApp**, **retirer l'accès** de quelqu'un, ou **quitter**
   la liste. La personne invitée entre automatiquement en touchant le lien, sans validation.
4. **Courses** : la liste brute des produits à prendre. Pour éviter les fausses manipulations, les deux
   boutons sont aux deux extrémités de la ligne : **reporter** tout à gauche (« pas en rayon ici »)
   et **caddie avec flèche** tout à droite (« je l'ai mis dans le caddie »). Un appui sur le nom permet
   de **modifier** le produit ou de le **supprimer** ; un bouton permet d'**ajouter** un produit.
   Chaque mouvement apparaît aussitôt chez les autres.
5. **Reportés** : la sous-liste des produits pas trouvés, avec « Remettre » ; ils servent de base à la
   prochaine liste.
6. **Caddie** : la sous-liste des produits pris, avec « pris par Sophie · 10:42 » et « Ressortir » en cas
   d'erreur. « Terminer les courses » vide le caddie et garde les reports pour la prochaine fois.
7. **Ticket** : le ticket de caisse de la liste, partagé avec tous. Trois façons de l'ajouter :
   **appareil photo**, **photo existante** (galerie), ou **import d'une image ou d'un PDF**
   (sélecteur de fichiers Android). Usage à décider plus tard (dépenses, vérification…).

### Questions à tous (messagerie)

- un fil unique, simple, partagé par tous les participants de la liste ;
- **question sur un produit** : chaque produit (Compléter, Courses, Reportés, Caddie) a un bouton **?**.
  Il ouvre la messagerie avec le début du message déjà écrit : « Pour [produit] en quantité [quantité] : ».
  La question est liée au produit (étiquette « À propos de … ») et le **?** du produit affiche
  le nombre de questions ;
- **question générale** : la bulle en haut de l'écran ouvre la même messagerie sans produit ;
- pas de messages prévus à l'avance : on écrit sa question librement ;
- tout le monde peut répondre ; la réponse s'affiche sous la question.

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
  members{ deviceId: { name, joinedAt, state (ACTIVE | REMOVED), stateBy, stateAt } }
            (pas de propriétaire : on entre par le lien d'invitation ; tout membre ACTIVE peut retirer)
  items{ itemId: { name, brand, quantity (nombre), unit (PIECE | GRAM | MILLILITER),
                   status (TO_BUY | IN_CART | POSTPONED), statusBy, statusByName, statusAt,
                   addedBy, createdAt, barcode } }
  messages[ { id, authorId, authorName, at, text,
              kind (QUESTION | ANSWER),
              itemId (facultatif), replyTo (id de la question, pour une réponse) } ]
  products{ barcode: { name, brand, imageUrl, quantity, unit, source } }   (cache du scan)
  receipts[ { id, addedBy, addedAt, source (CAMERA | GALLERY | FILE), mimeType (image/* | application/pdf), fileName, data } ]
                                                                            (tickets de caisse)
```

Chaque téléphone a un identifiant et une paire de clés créés au premier lancement.
La clé de la liste (partagée par l'invitation) chiffre les messages de mise en relation et authentifie les participants.

## Installer le prototype (étape 2)

Chaque envoi sur `main` compile l'APK sur GitHub (`.github/workflows/apk.yml`) et le publie dans la
version « prototype » (onglet Releases). Sur le téléphone : télécharger `un-caddie-pour-deux.apk`, l'ouvrir,
autoriser l'installation d'applis inconnues, puis accepter Bluetooth / appareils à proximité / position.
Les versions suivantes s'installent par-dessus (même clé de test, `app/debug.keystore`).

Ce que fait la version 0.3 : les 7 onglets ; la synchro **à proximité** (Bluetooth / Wi-Fi direct,
Nearby Connections) et **par Internet** (WebRTC direct, rendez-vous par relais Nostr publics, messages
chiffrés avec la clé de la liste) ; l'invitation WhatsApp (appui long sur le message, « Partager »,
choisir l'appli, ou « Coller une invitation ») ; le **scan du code-barres** (écran de scan Google Play
services, puis cache de la liste → Open Food Facts → Open Beauty Facts → Open Pet Food Facts →
Open Products Facts → UPCitemdb → saisie) ; l'onglet **Ticket** (appareil photo, galerie, image ou PDF,
fichier envoyé aux autres participants) ; les questions avec le bouton « ? » ; le triangle d'alerte.

Limites connues : l'appli doit être ouverte des deux côtés ; sans serveur relais TURN (payant),
certains réseaux mobiles bloquent la connexion directe à distance ; le moteur de fusion est un journal
d'opérations maison (même principe qu'Automerge, plus simple à faire tourner sur Android).

## Diffusion sans store (Android uniquement)

- **Page de téléchargement** : <https://pascalcharleslevy-lang.github.io/liste-courses-partagee/>
  (GitHub Pages, dossier `docs/`, dépôt public).
- **APK** : la dernière version est sur <https://github.com/pascalcharleslevy-lang/liste-courses-partagee/releases/latest>, fichier `un-caddie-pour-deux-X.Y.Z.apk` (numéro de version dans le nom).
- **Mises à jour** : l'appli interroge la dernière version publiée et affiche « Nouvelle version disponible ».
- **Invitation WhatsApp** : le lien ouvre `docs/rejoindre/`, qui ouvre l'appli (bouton « Ouvrir la liste dans l'appli »)
  ou propose de la télécharger. La clé de la liste reste dans la partie `#…` du lien : elle n'est jamais envoyée à GitHub.

### Publier une version

1. Une seule fois : dans GitHub, *Settings → Secrets and variables → Actions*, créer les secrets
   `KEYSTORE_B64` (contenu de `KEYSTORE_B64.txt`) et `KEYSTORE_PASSWORD` (contenu de `KEYSTORE_PASSWORD.txt`).
   Garder `release.jks` et son mot de passe en lieu sûr : sans eux, plus aucune mise à jour ne peut s'installer par-dessus.
2. Changer le numéro dans `version.txt` (par exemple `1.0.1`) et l'envoyer sur `main` :
   le workflow `.github/workflows/release.yml` compile l'APK signé et crée la version `v1.0.1`.
   (On peut aussi publier une version à la main dans *Releases → Draft a new release*.)



```
app/src/main/java/fr/pascal/listecourses/
  MainActivity.kt              point d'entrée, permissions, invitation reçue (Partager depuis WhatsApp)
  data/ListDoc.kt              journal d'opérations d'une liste, fusion, détection des conflits
  data/Repo.kt                 listes du téléphone (fichiers locaux), actions
  data/ProductLookup.kt        recherche d'un code-barres dans les bases ouvertes
  sync/SyncHub.kt              protocole commun (journaux, mouvements, fichiers des tickets)
  sync/NearbySync.kt           canal à proximité (Nearby Connections)
  sync/RemoteSync.kt           canal par Internet (WebRTC + relais Nostr)
  sync/Nostr.kt                signature Schnorr et chiffrement des messages de rendez-vous
  ui/App.kt                    les 7 onglets, messagerie, triangle d'alerte
  ui/theme/                    couleurs et thème
```

## Compiler

Avec Android Studio : ouvrir le dossier, laisser Gradle se synchroniser, puis lancer
sur un téléphone. En ligne de commande :

```bash
./gradlew assembleDebug
# APK : app/build/outputs/apk/debug/app-debug.apk
```

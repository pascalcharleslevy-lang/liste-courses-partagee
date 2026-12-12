package fr.pascal.listecourses.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.pascal.listecourses.resources.Res
import fr.pascal.listecourses.resources.wallpaper_listup
import fr.pascal.listecourses.resources.qr_telechargement
import fr.pascal.listecourses.data.Repo
import org.jetbrains.compose.resources.painterResource

/** Nouveautés de chaque version, la plus récente en premier. */
object Changelog {
    val notes: List<Pair<String, List<String>>> = listOf(
        "2.7.11" to listOf(
            "Mes cartes, PC et Messagerie sont des pages de l’écran principal : même haut « ListUp · nom de la page » et même barre de 4 icônes en bas. On passe de l’une à l’autre sans fenêtre ni flèche retour.",
            "Messagerie : les conversations de toutes les listes, non lues d’abord. La conversation s’ouvre dans la page (puce « Toutes les conversations » pour revenir).",
            "Le retour du téléphone ramène sur Listes, puis quitte l’appli. La carte montrée en caisse reste en plein écran.",
            "PC : Listes, Mes cartes et Messagerie en bas de la colonne de gauche ; Mes cartes et Messagerie s’affichent à droite.",
            "Mes cartes : loupe en haut (à côté de Partager). On cherche par magasin ou par numéro ; seules les cartes qui correspondent restent affichées, avec le passage trouvé surligné. Majuscules et accents ignorés. Aussi sur le PC.",
            "4 exemples 📘 en bleu, un de chaque type : note mode d’emploi de ListUp, To do « Préparer la soirée festive », Action liste « Projet logiciel avec IA », courses Carrefour pour la soirée. Ajoutés une fois aussi aux téléphones déjà installés.",
            "Ticket de caisse, écran Correspondances : une coche dans chaque case, à gauche pour garder mon nom, à droite pour garder le nom du ticket (l’une ou l’autre ; sans coche, ce n’est pas le même produit). Les noms restent modifiables pendant le choix. Le prix, le magasin et la date du ticket vont toujours dans la Description. PC pareil.",
            "Scan des codes-barres : une seule demande par scan à Open Food Facts (qui couvre aussi beauté, animaux et objets) au lieu de quatre, pour ne plus être bloqué par le serveur ; nouvel essai automatique s’il est saturé.",
            "Les produits connus sans nom français sont proposés (autre nom, sinon la marque) au lieu d’être ignorés ; UPCitemdb n’est interrogé que si Open Food Facts ne trouve rien.",
            "Chaque base dit la vraie raison : inconnu, fiche sans nom, serveur saturé, pas de réseau ; bouton Réessayer si les bases n’ont pas répondu.",
            "Caméra plus nette, lecture au centre de l’image, un code n’est gardé qu’après 2 lectures identiques ; les petits codes UPC-E sont reconnus. Sur PC, même recherche.",
            "Glisser : la ligne ne dépasse plus du tout le bord ; la première ne monte pas, la dernière ne descend pas.",
        ),
        "2.7.10" to listOf(
            "Notes : gras, italique, souligné, barré et surligné marchent comme dans Word. Sans sélection, le bouton s’applique à ce que vous tapez ensuite et un 2e appui l’arrête ; avec une sélection, il met ou retire la mise en forme.",
            "Cases à cocher comme dans Google Keep : une case cochée descend sous les autres, décochée elle remonte. Elles se cochent aussi directement sur l’aperçu de la page Notes.",
            "Effacer juste après une puce ou une case la retire proprement ; les listes numérotées se renumérotent seules ; le curseur saute les signes cachés.",
            "La barre de mise en forme se cache quand le clavier est fermé.",
            "Mes cartes : l’épingle est en haut à droite de la page de la carte.",
        ),
        "2.7.9" to listOf(
            "Notes : barre de mise en forme fine au-dessus du clavier (elle défile au doigt) : gras, italique, souligné, barré, liste à cocher, puces, numéros, titre, surligné, lien, effacer. Les cases se cochent d’un appui. Sur PC, la même barre en haut de la feuille, et Ctrl+B, Ctrl+I, Ctrl+U.",
            "La mise en forme voyage avec la note chez tous les participants (les versions plus anciennes voient de petits signes autour des mots).",
            "Écran Listes : les icônes Shopping, To do, Action et Notes sont posées sur la couleur de la ligne, sans carré bleu pâle (les logos de magasin gardent le leur).",
            "Bouton couleur : partout le même disque multicolore (fiches, menus « Couleur », cartes), dans le même cadre que les boutons photo et trombone.",
            "Glisser une liste : elle s’arrête au début et à la fin de sa section.",
            "Mes cartes : épingle dans la fiche d’une carte. Épingler la monte dans « Utilisées régulièrement », désépingler la descend ; elle remonte seule après 2 nouveaux passages en caisse.",
        ),
        "2.7.8" to listOf(
            "Ticket de caisse : nouvel écran Correspondances en 2 colonnes, à gauche le produit de ma liste, à droite l’article du ticket qui semble lui correspondre, du plus probable au moins probable (pourcentage sous la case). Les plus probables sont cochées : ✓ valide tout ce qui est coché.",
            "Tous les textes se corrigent ; une case vide se touche pour choisir un élément resté seul ; décocher une paire la sépare. À la validation, le nom du ticket (corrigé) remplace le mien et la Description reçoit « Prix au jj/mm/aaaa chez Magasin : x,xx € ».",
            "« Rééditer les correspondances » (onglet Joindre des documents) rouvre l’écran quand on veut, sans relire la photo : reste à valider en haut, validées en vert en bas (décocher = annuler). PC pareil.",
            "Saisie : un nom remplacé par celui du ticket n’est plus proposé ; on retrouve directement le nom bien formulé.",
        ),
        "2.7.7" to listOf(
            "Menu ⋯ à droite de toutes les lignes de séparation : catégories (Courses, Reportés, Pris), étiquettes et groupes de l’écran Listes, groupes de notes, titres de tri des To do et Action. Couleur et Supprimer.",
            "Supprimer une catégorie ou un groupe : au choix, seulement la catégorie (les produits passent dans « Autre ») ou le groupe (les listes restent, hors groupe), ou bien avec tout ce qui est en dessous. Toujours une confirmation.",
            "Écran Listes : l’étiquette Shopping, To do, Action ou Notes ne se supprime pas ; son menu ⋯ propose de supprimer toutes ses listes. Titres de tri des To do / Action : « Supprimer les tâches en dessous ».",
            "Écran Listes : plus d’onglets gris en bas ; à leur place Mes cartes, PC et Messagerie (qui étaient en haut). Le gros bouton dit ce qu’il crée : « + Shopping list », « + To do list », « + Action list » ou « + Note ».",
            "Notes verrouillées : œil pour afficher ou cacher le code pendant qu’on le tape.",
            "Fiches : la Description s’écrit directement dans son encart (la page plein écran reste pour les notes). Coche de validation en bleu, sans fond. Bouton couleur à côté du trombone.",
            "Batterie : photos et documents vérifiés quand ils changent (et toutes les 5 minutes au lieu de 20 secondes) ; les listes ne sont plus toutes recalculées à chaque changement.",
        ),
        "2.7.6" to listOf(
            "Tickets de caisse : noms des articles nettoyés (poids, contenances, codes retirés) ; un article qui n’est pas dans les produits pris est ajouté, coché d’office. « À vérifier » seulement quand la lecture est douteuse ou que l’article ressemble à moitié à un produit pris.",
            "« Ticket lu » : nombre et total des articles présentés, comparés au nombre d’articles et au TOTAL du ticket. En cas d’écart, section « Non pris en compte » : lignes avec prix écartées (bouton Ajouter) et montant non retrouvé.",
            "« Ticket lu » s’ouvre en vraie page : le bouton « Tout accepter » n’est plus caché par la barre du téléphone. Scanner une fiche : boutons du bas remontés aussi.",
            "Un article acheté en plusieurs exemplaires (« 4 × ») est ajouté avec sa quantité.",
        ),
        "2.7.5" to listOf(
            "Tickets de caisse : la photo d’un ticket est gardée en grand et dans le bon sens, pour pouvoir la lire (avant, elle était trop réduite et rien n’était reconnu). Lecture plus tolérante (prix collé au code TVA, « % » parasite, arrêt à la ligne TOTAL).",
            "« Reconnaître les produits » propose toujours de choisir la photo ou le document PDF à lire.",
            "Photos et documents : petite croix sur chacun pour le supprimer (après confirmation), chez tous les participants.",
            "Fenêtres : croix pour annuler en haut à gauche, coche verte pour valider en haut à droite ; plus de boutons Annuler / Enregistrer en bas.",
            "Palettes : « Pas de couleur » (rond barré) et Blanc sont deux ronds de la grille, comme les autres couleurs.",
            "Revenir sur l’écran Listes ferme la liste ouverte : la barre du bas redevient comme au démarrage.",
        ),
        "2.7.4" to listOf(
            "Notes : verrouillage par un code à 4 chiffres (menu ⋮ de la note › Verrouiller). Cadenas sur la note, texte caché, code demandé pour l’ouvrir ; alerte si on essaie de la partager.",
            "Shopping list : « Reconnaître les produits » dans Joindre des documents. La photo du ticket est lue sur le téléphone : les produits pris sont complétés (catégorie, « Prix au jj/mm/aaaa : 3,50 € » ajouté à leur Description), ceux qui manquent sont ajoutés. Lecture incertaine : confirmation ligne par ligne, ou « Tout accepter ».",
            "Catégories : menu ⋯ à droite du titre pour choisir la couleur (remplace l’appui long).",
            "Une catégorie vidée par un déplacement ou par la validation d’un produit disparaît ; un produit décoché de Pris ou remis depuis Reportés revient avec sa catégorie.",
            "Le haut des pages reste fixe (jusqu’au bouton « + Ajouter ») : seul le contenu défile.",
            "Écran Listes : bouton « + Groupe » retiré (un groupe se crée par le menu ⋮ d’une liste › Nouveau groupe…), boutons de type sur toute la largeur. Étiquette Notes présentée comme les listes, sa couleur ne colore plus les notes.",
        ),
        "2.7.3" to listOf(
            "« + Nouvelle catégorie » retiré : une catégorie se crée dans la fiche du produit (Catégorie › Nouvelle catégorie).",
            "Écran Listes : « Partager » dans le menu ⋮ de chaque liste.",
            "Partager une liste envoie aussi ses couleurs du moment (liste, produits, catégories) ; le nouveau participant les reçoit. Les changements de couleur suivants restent sur votre téléphone et votre PC.",
            "« Diffuser mon organisation de liste » envoie aussi les couleurs. À l’arrivée, cases à cocher : « Organisation » et/ou « Couleurs ».",
        ),
        "2.7.2" to listOf(
            "Notes : la couleur se choisit dans le menu ⋮ de la note (plus dans la note ouverte).",
            "Écran Listes : appui long sur Shopping, To do, Action ou Notes (PC : clic droit) = couleur de toutes les listes de la section.",
            "Palettes : « Aucune » (retour à l’affichage normal) et « Blanc » partout ; 24 couleurs, 48 pour les cartes de fidélité.",
            "Mes cartes : nom du magasin toujours écrit en petit en haut à gauche ; carte claire = texte foncé.",
            "Magasin d’une carte changé : la couleur suit la nouvelle enseigne, et une carte au style de son enseigne prend directement le nouveau logo (l’ancien logo trouvé sur Internet ne reste plus).",
            "Cartes partagées : leur aspect (couleur, style de l’enseigne) part avec elles. À la réception, deux sections à cocher (en entier ou carte par carte) : « Même numéro : aspect à reprendre » et « Cartes à ajouter ».",
        ),
        "2.7.1" to listOf(
            "Appli allégée : 39 Mo au lieu de 97 Mo, sans rien changer à ses fonctions.",
            "ListUp s’installe désormais seulement sur les téléphones 64 bits (presque tous ceux vendus depuis 2019).",
        ),
        "2.7.0" to listOf(
            "Couleur sur chaque élément : bouton en haut à gauche de la fiche (produit, tâche, action, note) ; « Couleur » dans le menu ⋮ des listes et des groupes ; appui long sur le titre d’une catégorie.",
            "Bord foncé + intérieur pâle ; un groupe ou une catégorie colorés colorent tous leurs éléments (la couleur propre d’un élément l’emporte). Couleurs gardées sur ce téléphone et vos PC, jamais envoyées aux autres.",
            "Palette de 24 couleurs, aussi pour les cartes de fidélité.",
        ),
        "2.6.10" to listOf(
            "Mes cartes : deux sections, « Utilisées régulièrement » (montrées en caisse 2 fois en 60 jours, la plus utilisée d’abord) puis « Autres » (A→Z), qui se replie. Comptage sur le téléphone et le PC relié seulement.",
            "Style « comme la vraie carte » : grand logo de l’enseigne au centre, sur sa couleur. Proposé avec un avant / après à l’enregistrement d’une carte ; seule l’adresse du site de l’enseigne part en ligne.",
            "Lien « Mettre à jour logos et couleurs » en bas de Mes cartes pour les cartes déjà enregistrées.",
        ),
        "2.6.9" to listOf(
            "Courses : nouveau rayon Frais (lait et œufs), juste avant Crèmerie.",
        ),
        "2.6.8" to listOf(
            "Notes : un titre trop long revient à la ligne dans la page d’écriture et reste visible en entier.",
            "Page Notes : une note non lue est en gras, une note lue en écriture normale (plus de point rouge).",
        ),
        "2.6.7" to listOf(
            "Écran Listes : le bouton Shopping, To do, Action ou Notes remonte jusqu’à l’étiquette de la section.",
            "Notes : « Marquer comme non lue » (ou « comme lue ») dans le menu ⋮ d’une note.",
            "Page Notes : tri Mon ordre / Non lues / Lues à côté de la recherche.",
            "Recherche : barre « 2 / 7 » avec ▲ ▼ pour passer d’une occurrence à l’autre, surlignée en orange ; la même barre dans la note ouverte.",
        ),
        "2.6.6" to listOf(
            "Écran Listes : les notes tiennent sur une seule ligne « Notes : N » (avec le nombre à lire) ; un appui ouvre la page Notes (recherche, titres ou cartes, groupes).",
            "Notes reste un type de liste : son bouton l’affiche en premier, et « + Nouvelle note » ouvre directement la page d’écriture.",
            "Page d’écriture d’une note : titre et texte modifiables directement, bouton Valider en haut à droite ; la croix annule. Partager une note : menu ⋮ de la note.",
        ),
        "2.6.5" to listOf(
            "Fiche Note : le champ Note prend toute la hauteur de l’écran et le bouton Valider reste au-dessus des boutons du téléphone.",
        ),
        "2.6.4" to listOf(
            "Nouveau type de liste : les Notes. Chaque note a un titre et un texte, et s’ouvre en fiche ; le texte s’agrandit sur tout l’écran comme la Description.",
            "Les notes sont rangées directement dans l’écran Listes (icône Notes à côté de Shopping, To do et Action), avec les groupes ; « + Nouvelle note » en crée une.",
            "Une note pas encore lue est en gras ; ouverte, elle passe en texte normal. Le nombre « à lire » est en haut de la section.",
            "Vue « titres seuls » (par défaut) ou en grandes cartes, et recherche d’un mot dans toutes les notes.",
            "Chaque note affiche sa date de création, celle de la personne qui l’a créée. Une liste refaite à partir d’une autre garde aussi la vraie date de création de ses éléments.",
            "Description : la double flèche pour l’agrandir est en bas à droite du champ (sur PC aussi).",
        ),
        "2.6.3" to listOf(
            "Description : un appui l’ouvre en grand, sur tout l’écran, pour écrire et relire un long texte ; la croix en haut à droite revient à la fiche (sur PC aussi).",
        ),
        "2.6.2" to listOf(
            "Listes To do et Action : le nombre « à faire » ou « faits » est tout en haut à droite (le chiffre au-dessus du mot), la messagerie juste à côté, à droite.",
            "Boutons de choix (tris, unités Pièces/Kg/L, personne, Aujourd’hui/Demain…) : ceux qui ne sont pas choisis ont un léger fond bleu, comme la liste sélectionnée.",
            "Plus de 120 nouvelles enseignes proposées pour le magasin d’une liste ou d’une carte : grands magasins (Galeries Lafayette, Printemps, BHV…), vêtements et chaussures, beauté (Bodyminute…), jouets (Lego…), fleuristes, cinémas (UGC, Pathé…), bricolage, stations-service, restauration rapide et restaurants.",
        ),
        "2.6.1" to listOf(
            "Même présentation sur tous les écrans : fond gris-bleu partout, boutons à contour bleu, bouton qui valide une fenêtre en dégradé bleu, gros boutons de même hauteur.",
            "Supprimer demande toujours une confirmation (produit, tâche, carte, catégorie, liste, groupe) ; dans une fiche, c’est la corbeille rouge en haut à droite, carte comprise.",
            "Fenêtres sans rien à enregistrer (Groupes, Catégorie, Messages sur PC) : elles se ferment par la croix en haut à droite.",
            "Cette page : le nom ListUp est collé au logo, la version juste sous « Télécharger ListUp », la Sauvegarde tout en bas.",
            "PC : fenêtres ListUp à la place des fenêtres grises du navigateur, tous les boutons carrés à la même taille, textes aux mêmes tailles que sur le téléphone.",
        ),
        "2.6.0" to listOf(
            "Mes cartes : bouton Partager en haut à droite. Cochez les cartes, puis envoyez-les par WhatsApp, mail… avec ou sans les codes de paiement.",
            "Une carte reçue s’ajoute à Mes cartes en touchant le lien du message (après confirmation).",
            "PC : mêmes fonctions et mêmes écrans que le téléphone (À propos, groupes de listes, magasin et logo, ⚠ des conflits, Diffuser mon organisation, journal des connexions, photos dans la fiche, suggestions, Repartir d’une liste, scan par la webcam).",
            "PC : Mes cartes, chiffrées entre le téléphone et ses PC reliés. Les groupes et l’ordre des listes sont les mêmes sur le téléphone et le PC.",
        ),
        "2.5.9" to listOf(
            "Importer une carte : l’image est enfin lue (code-barres, numéro, magasin). Avant, une erreur faisait abandonner la lecture à chaque fois.",
        ),
        "2.5.8" to listOf(
            "Mes cartes : « Importer une carte », juste sous « Scanner la carte ». Sur l’image, le téléphone reconnaît le code-barres, le numéro écrit et le magasin, et remplit la fiche à vérifier. Rien n’est envoyé en ligne.",
        ),
        "2.5.7" to listOf(
            "Mes cartes : « Importer une image » ajoute une carte depuis une photo ou une capture d’écran. Le code-barres ou QR code est lu sur le téléphone, numéro à vérifier ; si rien n’est lu, saisissez le numéro ou gardez l’image pour la caisse.",
        ),
        "2.5.6" to listOf(
            "Fiches Modifier : supprimer = la corbeille rouge, tout en haut à droite.",
            "Chaque date choisie s’efface avec la petite croix à côté, sans en mettre une autre (fiches, Reporter, PC).",
            "Action liste : date de demande et date d’objectif l’une sur l’autre, après la priorité. Une date de demande effacée laisse l’action sans date ; en tri Demande, elle va dans « Sans date de demande ».",
            "Shopping list : l’unité (Pièces, Kg, L) est sur la ligne de la quantité ; une catégorie vidée par un déplacement reste affichée, vide, avec sa corbeille.",
            "To do et Action : les tris tiennent sur 2 lignes, sans défiler.",
            "Sauvegarde : chaque sauvegarde gardée a son nuage pour l’exporter vers Drive ; « Nouveau téléphone : restaurer depuis Drive » en bas.",
            "Le bouton retour du téléphone fait comme la flèche retour de l’appli, partout.",
        ),
        "2.5.5" to listOf(
            "Sauvegarde complète : listes et historique, messages, photos et documents, organisation, magasins, cartes de fidélité. Touchez le logo, puis « Sauvegarde ».",
            "Un seul fichier, chiffré par votre mot de passe (demandé une fois, modifiable), gardé sur ce téléphone.",
            "Automatique au plus une fois par semaine quand l’appli tourne, ou « Sauvegarder maintenant ». Les plus récentes sont gardées dans 100 Mo, la dernière toujours.",
            "Nouveau téléphone : « Exporter vers Drive » sur l’ancien, « Importer de Drive » sur le nouveau. ListUp ne voit que ce fichier, pas votre Drive.",
            "Restaurer ajoute seulement ce qui manque : rien n’est effacé ni remplacé.",
            "Écran Listes : le numéro de version n’est plus sous « ListUp » ; il reste sur cette page.",
        ),
        "2.5.4" to listOf(
            "Tri par Échéance : la poignée ≡ est revenue ; on déplace un élément parmi ceux de la même date.",
            "Tri par date : après les 7 prochains jours, groupes « Dans 1 semaine », « Dans 2 semaines », « Dans 1 mois », « Dans 1 an »…, comptés à partir d’aujourd’hui.",
        ),
        "2.5.3" to listOf(
            "To do list et Action liste : champ « Demandeur » ; sur la ligne, étiquette Demandeur → Responsable, puis priorité et échéance.",
            "Action liste : « Date de demande », par défaut le jour de l’ajout, modifiable.",
            "Tris par Demandeur, Date de demande (Action liste), Responsable, Échéance et Priorité.",
            "Partager la liste : menu de partage du téléphone (mail, WhatsApp, SMS…) ; le message ne contient que le lien de la liste.",
            "Mes cartes : bouton « Partager » sur une carte ; le code de paiement n’est envoyé que si vous cochez la case.",
            "La messagerie n’apparaît que si la liste est partagée avec une autre personne.",
            "Cette page : touchez le QR code pour partager l’appli ; elle se ferme avec la petite croix en haut à droite.",
        ),
        "2.5.2" to listOf(
            "To do list et Action liste : le bouton reporter ouvre une fenêtre pour changer la date d’objectif et la priorité ; l’élément reste à faire.",
            "To do list et Action liste : plus d’onglet Reportés ; les éléments déjà reportés reviennent dans À faire.",
            "Ordre des onglets : la liste, puis Pris / Faits, puis Reportés.",
        ),
        "2.5.1" to listOf(
            "Écran Listes : le bouton « Mes cartes » passe en haut à droite, avant l’icône PC et la messagerie.",
            "Nouvelle liste : choisissez le type avec les boutons Shopping / To do / Action, puis « + Nouvelle liste » crée directement une liste de ce type.",
            "To do list : « Item » devient « À faire ».",
            "Action liste : « Item » devient « Action », nouveau champ « Demandeur » (affiché « demandé par … » sous l’action), et nouvelle icône : un A dans un cercle.",
            "Cette page se ferme aussi avec la croix en haut à droite.",
        ),
        "2.5.0" to listOf(
            "Magasin d’une Shopping list : à la création de la liste ou par le menu ⋮ « Magasin… », affiché en pastille sous le nom.",
            "Le champ Magasin propose les enseignes connues dès les premières lettres ; le logo de l’enseigne remplace le caddie de la liste.",
            "Portefeuille « Mes cartes » (bouton carte de l’écran Listes) : cartes de fidélité scannées, saisies ou en photo, avec un code de paiement facultatif.",
            "En caisse : l’icône carte en haut de Courses, Reportés et Pris ouvre la carte du magasin en plein écran, luminosité au maximum.",
            "Les cartes restent sur ce téléphone : rien n’est envoyé en ligne, ni aux participants, ni dans la sauvegarde Google.",
            "Nouveau type de liste « Action liste » : comme une To do list, mais le responsable de chaque action est un nom libre, même s’il n’a pas l’appli ; les noms déjà utilisés sont proposés.",
            "Écran Listes : le tri a 3 icônes (Shopping, To do, Action) ; le type touché passe en tête.",
            "Dates d’objectif : choix dans un calendrier par mois, avec Aujourd’hui, Demain et Aucune (téléphone et PC).",
        ),
        "2.4.1" to listOf(
            "Catégories : en glissant un produit par sa poignée ≡ au-delà du bord de sa catégorie, il passe dans la catégorie voisine.",
            "« + Nouvelle catégorie » : la catégorie apparaît tout de suite, même vide, pour y glisser des produits ; une catégorie créée et vide se supprime avec la corbeille.",
            "Sur PC : bouton « + Nouvelle catégorie », et « Nouvelle catégorie… » dans le choix de catégorie d’un produit.",
        ),
        "2.4.0" to listOf(
            "ListUp sur PC, dans le navigateur, sans rien installer : touchez l’icône PC en haut de l’écran Listes et suivez les 2 étapes.",
            "Le PC est relié à votre téléphone : c’est vous, avec votre nom et toutes vos listes, pas un participant de plus.",
            "Partager : chaque personne avec ses appareils (téléphone, PC), leur état et leur version.",
            "Gros boutons en dégradé bleu.",
        ),
        "2.3.4" to listOf(
            "Onglets Courses / À faire, Reportés et Pris / Faits : toutes les lignes ont la même hauteur, on en voit 6 à la fois.",
            "Boutons empilés à droite : reporter, messagerie, valider (messagerie et remettre dans Reportés et Pris / Faits).",
            "Un texte trop long défile au doigt dans sa ligne.",
            "Un nouvel élément est signalé par un point rouge au-dessus de sa poignée.",
        ),
        "2.3.3" to listOf(
            "Fenêtre Modifier : la personne choisie est remplie de sa couleur avec une coche, les autres en gris pâle.",
            "Les 3 boutons de tri prennent toute la ligne, en parts égales.",
            "Poignées à 3 traits.",
            "Espacements, icônes et tailles de texte harmonisés sur tous les écrans.",
            "Groupes de listes : menu ⋮ pour renommer ou supprimer un groupe (ses listes sont gardées), groupes vides supprimables depuis « + Groupe ».",
            "Les listes d’un groupe sont décalées vers la droite ; glissez-en une hors du groupe pour l’en sortir.",
        ),
        "2.3.2" to listOf(
            "Courses et À faire : chaque ligne se lit poignée, texte, messagerie, reporter, valider.",
            "Le « ? » est remplacé partout par l’icône de messagerie, celle d’en haut à droite.",
            "Tous les boutons des lignes ont la même taille.",
        ),
        "2.3.1" to listOf(
            "Les titres des produits et des tâches prennent à nouveau toute la largeur : l’étiquette « Nouveau » passe sur la ligne du dessous.",
        ),
        "2.3.0" to listOf(
            "L’application s’appelle maintenant ListUp.",
            "Touchez le logo de l’écran Listes pour voir la version et ses nouveautés. Touchez le gros logo pour revenir.",
            "Le QR code de cette page mène à la page de téléchargement : faites-le flasher par un proche pour qu’il installe ListUp.",
        ),
    )

    /** Nouveautés de [version], ou de la plus récente si elle n'est pas connue. */
    fun of(version: String): Pair<String, List<String>> =
        notes.firstOrNull { it.first == version } ?: notes.first()
}

/**
 * Page « À propos » : le fond d'écran ListUp (logo + nom, remonté de 15 %), un petit QR code
 * vers la page de téléchargement, la version, puis les nouveautés de cette version
 * (défilement au doigt seulement).
 * On la ferme avec la petite croix en haut à droite ; toucher le QR code partage l'appli.
 */
@Composable
fun AboutScreen(version: String, onClose: () -> Unit, onBackup: () -> Unit) {
    val platform = LocalPlatform.current
    val (v, lines) = Changelog.of(version)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF020B24))) {
        // image 1440 × 3200 calée sur la largeur, remontée de 15 % de sa hauteur (haut vide)
        val w = maxWidth
        val h = w * (3200f / 1440f)
        val up = h * 0.15f
        Image(
            painterResource(Res.drawable.wallpaper_listup), null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.offset(y = -up).width(w).height(h),
        )
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            // 2.6.1 : nom ListUp remonté dans l'image (collé au logo) ; QR 16 dp sous le nom
            Spacer(Modifier.height(h * 0.58875f - up))
            // QR code (le plus petit possible : version 4, 33 modules + 2 de marge) vers la page de téléchargement
            // toucher le QR code : partager l'appli (mail, WhatsApp, SMS…)
            Image(
                painterResource(Res.drawable.qr_telechargement), "QR code de téléchargement : toucher pour partager l’appli",
                modifier = Modifier.align(Alignment.CenterHorizontally).size(82.dp).clip(RoundedCornerShape(6.dp))
                    .clickable { platform.shareText("📲 ListUp, l’appli de listes partagées (Android) :\n" + Repo.DOWNLOAD_PAGE) },
            )
            Text(
                "Télécharger ListUp", color = Color(0xFFB9C6EE), fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center,
            )
            Text(
                version, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp), textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text("Nouveautés de la version $v", color = Color(0xFF9FB6FF), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                lines.forEach { l ->
                    Row(Modifier.padding(bottom = 8.dp)) {
                        Text("•  ", color = Color(0xFFE6ECFF), fontSize = 16.sp)
                        Text(l, color = Color(0xFFE6ECFF), fontSize = 16.sp, lineHeight = 22.sp)
                    }
                }
            }
            // Sauvegarde tout en bas, sous les nouveautés (2.6.1)
            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)) { BackupAboutRow(onBackup) }
        }
        // seule fermeture : petite croix grise discrète, en haut à droite
        Box(
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(4.dp).size(46.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Close, "Fermer", tint = Color(0xFF8A93A8), modifier = Modifier.size(RowIcon)) }
    }
}

# Connecteur MCP ListUp

Permet à Claude (claude.ai, appli mobile Claude, Claude Desktop, Claude Code) de lire et de modifier
les listes ListUp : voir les listes, ajouter / modifier / cocher / reporter / supprimer des produits et
des tâches, écrire dans la messagerie, créer et renommer des listes, préparer une invitation.

Pas de serveur central : le connecteur est un « PC relié » de plus (comme la version PC, `docs/pc/`).
Il agit sous l'identité du téléphone qui l'a relié et parle aux téléphones par les relais Nostr,
chiffré avec la clé de chaque liste. Il ne garde rien d'important : après un redémarrage, il redemande
les listes au téléphone (quelques secondes). Le téléphone doit être allumé avec ListUp (synchro en arrière-plan).

## Adresse et jeton
Tout est dérivé d'un jeton secret (24 à 128 caractères `A-Z a-z 0-9 _ -`) placé dans l'adresse :

    https://<hôte>/mcp/<jeton>

- dans Claude : Réglages › Connecteurs › Ajouter un connecteur personnalisé › coller cette adresse ;
- dans un navigateur de PC : la même adresse affiche le QR code à scanner avec le téléphone
  (ListUp › Listes › icône PC › Relier un PC). Une fois relié, la page affiche « Connecteur relié ».

Qui connaît l'adresse peut modifier les listes : la garder secrète. Pour couper l'accès : délier
« Claude Anthropic » sur le téléphone (Listes › icône PC), puis utiliser un autre jeton.

## Hébergement
- Hugging Face Space (Docker, gratuit) : copier `listup-mcp.mjs` et `Dockerfile`, avec un README
  contenant `sdk: docker` et `app_port: 7860`. Le Space s'endort après 48 h sans usage : le premier appel
  le réveille (environ une minute).
- En local (stdio) : `node listup-mcp.mjs --stdio --token <jeton>` (le texte du QR code s'affiche
  sur la sortie d'erreur).

Variables : `PORT` (7860), `LISTUP_DATA` (dossier où garder une copie des journaux), `LISTUP_TOKENS`
(jetons à relier dès le démarrage), `LISTUP_RELAYS`.

## Test sans téléphone
`node test/fake-phone.mjs <jeton> 3` simule un téléphone relié avec une liste « Courses test ».

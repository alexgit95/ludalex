## Why

En dehors des parties, l'écran de veille doit pouvoir diffuser des vidéos longues sans perdre leur progression lors des interruptions par les écrans existants ou une partie. L'administration doit permettre de composer et organiser ces diffusions, y compris à partir de fichiers trop volumineux pour Cloudflare.

## What Changes

- Ajouter une bibliothèque de vidéos locales et de liens YouTube, et des playlists multiples ordonnées, activables et réordonnables depuis l'administration.
- En veille, diffuser en plein écran les playlists actives dans leur ordre, avec son ; recadrer les vidéos locales si nécessaire et laisser le lecteur YouTube entier, avec bandes noires au besoin. Alterner dix minutes de lecture et une minute de veille existante, puis reprendre au même endroit.
- Proposer un téléversement en flux par commande `curl` vers une entrée HTTP locale dédiée, à l'aide d'un jeton temporaire à usage unique créé depuis l'administration ; conserver l'IP et le port utilisés pour la commande et permettre le téléchargement individuel des fichiers locaux.
- **BREAKING** : autoriser uniquement cet upload local par jeton sans JWT Cloudflare sur une entrée dédiée et isolée ; les autres accès de production restent inchangés. Adapter explicitement la politique de sécurité du projet et documenter la configuration réseau et la migration.
- **BREAKING** : exclure les vidéos et playlists de la sauvegarde et les supprimer lors d'une restauration réussie, après avertissement explicite ; elles ne sont pas restaurables depuis le ZIP.

## Capabilities

### New Capabilities

- `playlists-video-veille`: bibliothèque, playlists, lecture plein écran et téléversement local sécurisé par jeton.

### Modified Capabilities

- `diaporama-veille`: alterner la veille existante avec la lecture vidéo tout en préservant ses comportements hors vidéo.
- `acces-securise`: ajouter l'unique exception d'upload local, isolée de l'entrée publique et limitée par jeton.
- `sauvegarde-restauration`: exclure les playlists et vidéos et les supprimer lors d'une restauration réussie.

## Impact

- Administration, affichage HTMX/JavaScript, stockage persistant sur volume, base SQLite/PostgreSQL et documentation du modèle.
- Accès réseau local, émission et validation des jetons, protection CSRF des opérations d'administration et configuration Docker ; aucun changement Cloudflare n'est requis.
- Restauration, nettoyage des fichiers, tests, documentation fonctionnelle et d'exploitation, version majeure et journal des modifications.
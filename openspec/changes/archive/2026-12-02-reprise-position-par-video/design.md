## Context

Le réglage `VIDEO_REPRISE_SUIVANTE` (entier 0/1 stocké sous `affichage.video-reprise-suivante`) est exposé à l'écran via `EtatAffichage.repriseSuivante` (booléen) puis `data-reprise-suivante`. Dans `affichage-videos.js`, `reprendre(true)` appelle `suivant()` si `repriseSuivante` : `detruireLecteur()` détruit la position. `/affichage/video-suivante?apres=<entreeId>` est sans état et choisit l'entrée suivante de la playlist. La page des réglages (`reglages.html`) ne sait rendre que des cases à cocher et des champs numériques.

## Goals / Non-Goals

**Goals:**
- Ajouter le mode « tour de playlist » : la suivante démarre, et chaque vidéo reprend à sa position mémorisée quand le tour revient sur elle.
- Présenter les trois modes dans l'administration avec l'explication de chacun.
- Conserver le sens des valeurs 0 et 1 déjà enregistrées.

**Non-Goals:**
- Persister les positions (rechargement complet ou redémarrage : retour au début, comme aujourd'hui).
- Changer l'API serveur de choix de la vidéo suivante, le schéma de base ou la saisie des durées.
- Mémoriser la position lors d'un saut par la barre d'espace.

## Decisions

1. **Même clé, valeur 2.** `VIDEO_REPRISE_SUIVANTE` accepte 0 (reprendre), 1 (suivante), 2 (tour de playlist), défaut 0 ; aucune migration. Alternative écartée : nouvelle clé, qui aurait imposé une règle de priorité entre deux réglages.
2. **Réglage à choix dans le catalogue.** `ReglageCle` gagne la notion de choix (liste de libellés/explications par valeur) en plus du booléen et du nombre ; `reglages.html` rend un `<select>` et affiche l'explication de chacun des trois modes. Le contrôle des bornes (0 à 2) reste celui de `analyser`. Le libellé passe à « Au retour de la vidéo ».
3. **`EtatAffichage` transmet un mode** (`reprise` : `reprendre`, `suivante`, `tour`) à la place du booléen ; `etat.html` pose `data-reprise`. Le JS tolère l'absence de l'attribut (repli sur `reprendre`).
4. **Mémoire côté client uniquement.** Une `Map entreeId → secondes` dans le module JS, portée par la page : elle survit au remplacement HTMX du fragment mais pas au rechargement complet (conforme au spec). Clé = `entreeId`, donc une position distincte par playlist pour une même vidéo.
5. **Enregistrement et effacement.** En mode `tour`, la position est lue (`local.currentTime` ou `getCurrentTime()`) avant `detruireLecteur()` lors du passage à la suivante au retour (fin d'extrait, début/pause/fin de partie). Elle est effacée sur `ended` et sur erreur. Le saut par barre d'espace n'enregistre rien.
6. **Restauration.** Dans `suivant()`, si le mode vaut `tour` et que l'entrée choisie a une position, le fichier local fixe `currentTime` après `loadedmetadata` (avant `play`) et YouTube reçoit `playerVars.start` à la création du lecteur, pour éviter un rebuffering après coup. Une position proche de la durée (vidéo quasi terminée) est ignorée.
7. **Playlist d'une seule vidéo.** La même entrée revient et reprend à sa position, comme en mode « reprendre ».
8. **Modification à chaud.** Le mode est relu à chaque `appliquerDurees()` ; la mémoire est conservée en changeant de mode, mais n'est utilisée qu'en mode `tour`.

## Risks / Trade-offs

- [Positions obsolètes si les playlists sont modifiées] → une entrée supprimée n'est jamais redemandée par le serveur, sa position reste inerte jusqu'au rechargement.
- [Seek local sur un fichier mal indexé] → la restauration attend `loadedmetadata` ; en cas d'échec, le comportement de repli (début de vidéo ou vidéo suivante) existant s'applique.
- [Mémoire volatile] → assumé : un rechargement complet recommence au début de la première playlist active.
- [Réglage à choix : première occurrence dans le catalogue] → petit ajout générique à `ReglageCle` et au gabarit, couvert par les tests existants du contrôleur d'administration.

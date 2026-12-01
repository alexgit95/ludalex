## Context

- Le cycle vidéo en veille est piloté côté navigateur par `RotationVideo` (`rotation-video.js`) : 600 000 ms de vidéo puis 60 000 ms de veille, codés en dur. `affichage-videos.js` arme un `setTimeout` sur `cycle.reste(...)`.
- L'écran n'est chargé qu'une fois (`/affichage`) ; ensuite `#zone-affichage` est remplacé par HTMX toutes les 3 s, mais seulement si la `signature` d'état change (sinon 204). L'élément `#veille-rotation` n'existe qu'à l'état VEILLE.
- `ReglageCle` est un catalogue d'entiers bornés (clé, libellé, défaut, min, max) ; l'administration des réglages et la validation de la sauvegarde s'y adaptent automatiquement.
- Le classement des taux de victoire des joueurs vient de `StatistiquesGlobalesRepository.joueurs()` puis `StatistiquesGlobalesService.joueurs()`. En coopératif, `Participation.gagnant` vaut déjà vrai pour tous en cas de victoire et faux pour tous en cas de défaite.

## Goals / Non-Goals

**Goals:**
- Durées d'extrait et de veille réglables en minutes depuis l'administration, appliquées immédiatement sur un écran déjà ouvert.
- Deux classements par joueur (non coopératif, coopératif) avec le même seuil minimal de parties.

**Non-Goals:**
- Pas de granularité en secondes, pas de durée par playlist ou par vidéo.
- Pas de changement de schéma ni de modèle de victoire coopérative.
- Pas de classement coopératif par jeu.

## Decisions

**Réglages.** Deux entrées dans `ReglageCle` : `affichage.video-extrait-minutes` (défaut 10, 1 à 120) et `affichage.video-veille-minutes` (défaut 1, 1 à 60). Alternative écartée : propriétés `AffichageProperties`, car non modifiables depuis l'interface.

**Application immédiate.** `AffichageService` lit les deux valeurs via `ReglagesService` et les place dans `EtatAffichage` (champs `extraitMinutes`, `veilleMinutes`). La signature VEILLE les intègre (`VEILLE:<generation>:<extrait>:<veille>`) : un changement de réglage force le remplacement du fragment au prochain sondage (3 s maximum). `etat.html` expose les valeurs en `data-extrait-minutes` et `data-veille-minutes` sur `#veille-rotation`. Alternative écartée : rechargement de page, qui perdrait la position de lecture.

**Côté navigateur.** `RotationVideo` reçoit les durées en millisecondes (`configurer(extraitMs, veilleMs)`), qui remplace les constantes et est appelée à chaque remplacement du fragment. Le temps déjà consommé dans la phase courante est conservé :
- le nouveau reste est `nouvelleDuree - ecoule`, borné à 0 ; si l'écoulé dépasse la nouvelle durée, la bascule de phase est immédiate ;
- si la phase est en cours, le minuteur est réarmé avec le nouveau reste ;
- la durée écoulée est conservée dans le cycle (`ecoule`), et non déduite du reste.

La position de lecture et le curseur de playlist ne sont pas touchés.

**Classement.** `joueurs()` du dépôt ajoute `j.cooperatif` à la sélection et au `group by` (`p.jeu.cooperatif`) et `JoueurResultat` porte un booléen `cooperatif`. Le service agrège par joueur et par type, puis produit deux listes triées avec le même comparateur (taux, parties, nom) et le seuil `CLASSEMENT_PARTIES_MIN` appliqué à chaque liste. `InstantaneStatistiques.Joueurs` expose `classement` (non coopératif) et `classementCooperatif`. Les autres statistiques de `Joueurs` (parties par joueur, polyvalence) restent calculées sur l'ensemble. `blocs.html` affiche deux blocs avec un message vide dédié. Les joueurs anonymisés restent exclus.

## Risks / Trade-offs

- [Délai jusqu'à 3 s avant la prise en compte du réglage] → acceptable, c'est la cadence de sondage existante.
- [Un changement de réglage pendant une pause de veille ou une partie en cours] → l'état EN_COURS/VICTOIRE n'embarque pas les durées ; elles sont lues au retour en veille (la signature VEILLE change alors).
- [Réglage réduit sous le temps déjà écoulé] → bascule immédiate de phase, comportement attendu.
- [Un joueur avec peu de parties dans un type] → absent de ce classement seulement.

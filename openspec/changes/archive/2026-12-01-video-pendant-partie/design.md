## Context

L'écran `/affichage` est composé de `#zone-affichage` (fragment HTMX remplacé toutes les 3 s : veille, partie, pause, victoire) et de `#zone-videos` (hors du fragment, donc persistante). `RotationVideo` (JS) gère un cycle vidéo/veille ; `affichage-videos.js` ne s'active que si `#veille-rotation` existe (`enVeille()`) et suspend tout dès qu'une partie démarre. `affichage.js` fait tourner les vues de partie (`#rotation`) avec un `setInterval` de 10 s indépendant du cycle vidéo. `ReglageCle` ne porte que des entiers bornés (clé, libellé, défaut, min, max) ; `admin/reglages.html` les liste sous un seul titre sans explication.

Contraintes : application mono-utilisateur, Raspberry Pi, aucune chaîne de build front, aucun changement de schéma, pas de nouveau token (le QR est celui de la rotation).

## Goals / Non-Goals

**Goals:**
- Diffuser les vidéos pendant une partie avec, entre deux extraits, la rotation de partie existante sur N tours complets.
- Partager la mémoire de lecture entre veille et partie, avec des durées de phase propres à chaque contexte.
- Afficher un petit QR de fin de partie clignotant et de taille réglable pendant la phase vidéo.
- Réglage du son en partie ; pause et victoire restent prioritaires.
- Réglages dédiés, groupés et expliqués dans l'administration.

**Non-Goals:**
- Aucun changement de l'authentification, du token de fin de partie, du schéma de base, des pipelines ou de la veille elle-même.
- Pas de calcul automatique de la taille à partir de la diagonale de l'écran et de la distance.
- Pas de persistance de la position de lecture au-delà d'un rechargement.

## Decisions

1. **Cycle client unique, contexte par phase.** `RotationVideo` conserve un seul état (phase, position) mais reçoit les durées du contexte courant (`veille` ou `partie`) via `configurer`. La vidéo courante et sa position restent dans `affichage-videos.js`, partagées par construction. Alternative écartée : deux cycles séparés, qui compliquent la reprise sans bénéfice (une seule playlist active, un seul écran).

2. **`enVeille()` devient « en diffusion ».** Le contexte est déduit du DOM : `#veille-rotation` (veille) ou `#rotation` (partie en cours). `EN_PAUSE` et `VICTOIRE` restent des états de suspension avec fondu. Au passage `VEILLE` vers `EN_COURS` pendant la phase vidéo : fondu puis intermède de partie immédiat.

3. **Intermède mesuré en tours, piloté par la rotation.** Un tour est la séquence des vues non vides (confrontation, historique du jeu, historique global), à 10 s chacune. `affichage.js` expose un événement (ou un rappel) de fin de tour ; le cycle compte N tours puis relance la vidéo. La rotation redémarre à la confrontation à chaque intermède. Alternative écartée : durée en minutes, qui peut couper une vue.

4. **Images retirées de la rotation si vidéo lisible.** `AffichageService` n'a pas à connaître la lisibilité (état client). Le fragment `EN_COURS` conserve la section `image`, et le client la retire de `ordre` tant qu'au moins une vidéo est lisible, comme pour la veille sans images. Un retour d'erreur global (aucune vidéo lisible) rétablit les images.

5. **QR en surimpression : même élément, pas de second token.** L'élément `.qr-commun` du fragment `EN_COURS` passe en mode compact (classe CSS) pendant la phase vidéo et est placé au-dessus de `#zone-videos` (`position: fixed`, coin bas-droit, fond blanc avec marge). Hors phase vidéo il reprend son rendu actuel. Le fragment étant remplacé toutes les 3 s, la classe est réappliquée par `affichage-videos.js` après chaque `htmx:afterSettle`. Le QR masqué utilise `visibility: hidden` et `aria-hidden`.

6. **Taille et clignotement pilotés par `data-*` et variable CSS.** `EtatAffichage` expose pour `EN_COURS` : extrait de partie, nombre de tours, son, taille, durées visible et cachée. Le gabarit les place en `data-*` sur `#rotation` ; le JS fixe `--taille-qr` en `vmin` (côté du QR hors marge) et pilote le clignotement par un minuteur n'animant que `opacity`, instantané sous `prefers-reduced-motion`. Défaut 20 % ; repères : environ 22 % sur tablette 10 pouces (scan à 10 cm), environ 16 % sur TV 40 pouces (scan de 50 cm à 1 m).

7. **Son en partie.** Si le réglage est désactivé, les lecteurs sont lus muets (`muted`, volume YouTube 0) : pas de fondu, pas de bouton de démarrage avec son. La veille garde son comportement.

8. **Réglages : catalogue enrichi.** `ReglageCle` gagne un groupe, une description, une unité et un type (entier ou booléen, stocké 0/1 avec bornes 0..1). Les clés : `affichage.partie-video-extrait-minutes` (10, 1..120), `affichage.partie-intermede-tours` (2, 1..10), `affichage.partie-son-actif` (0, 0..1), `affichage.partie-qr-taille-pourcent` (20, 10..60), `affichage.partie-qr-visible-secondes` (5, 1..60), `affichage.partie-qr-cache-secondes` (15, 0..300). Le gabarit `admin/reglages.html` itère sur les groupes ; les 5 réglages existants reçoivent aussi une description exacte. Aucune clé existante ne change, donc aucune migration.

9. **Barre d'espace.** Même gestionnaire, étendu au contexte partie ; sans effet pendant l'intermède, la pause et la victoire.

## Risks / Trade-offs

- [Le fragment HTMX est remplacé pendant la phase vidéo] → le QR compact et son minuteur sont réinitialisés après chaque remplacement ; la signature `EN_COURS` ne change pas sans raison, donc peu de remplacements. Tests JS sur le maintien de l'état.
- [QR trop petit ou trop grand selon l'écran] → réglage admin, bornes 10..60 et test réel sur les deux écrans.
- [Son en partie gênant] → désactivé par défaut.
- [Nombre de vues variable, durée d'intermède variable] → assumé ; documenté dans l'explication du réglage.
- [Navigateur qui bloque le son] → l'action explicite de démarrage existante est conservée quand le son est activé.
- [Ajout du type booléen touche `ReglagesService`, l'administration et les tests] → changement localisé ; valeurs entières 0/1, donc aucun impact sur la sauvegarde ZIP ni sur le schéma.

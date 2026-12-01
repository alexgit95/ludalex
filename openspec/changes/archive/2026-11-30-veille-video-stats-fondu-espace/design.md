## Context

La veille est rendue par `AffichageService.etat()` (type `VEILLE`, fragment `#veille-rotation`). `affichage.js` fait tourner images, vue « global » et QR ; `affichage-videos.js` gère le cycle vidéo/veille (`RotationVideo`), superpose `#zone-videos`, suspend sur `htmx:beforeSwap` et reprend sur `htmx:afterSettle`. Le serveur ne connaît pas l'état des playlists ; `ReglageCle` ne porte que des entiers bornés.

## Goals / Non-Goals

**Goals:**
- Veille sans images, statistiques + QR permanent, quand des vidéos sont lisibles.
- Réglage reprendre / suivante, touche espace, fondu audio local et YouTube.

**Non-Goals:**
- Aucun changement de schéma de base, du cycle extrait/veille ni du téléversement.
- Pas de fondu sur iOS (volume en lecture seule) ni sur le flux publicitaire YouTube.

## Decisions

- **Indicateur serveur `videosActives`** dans `EtatAffichage` (playlist active contenant au moins une entrée, via `premiereActive`), exposé en `data-videos` de `#veille-rotation` et intégré à la signature : pas d'images au premier rendu, pas de clignotement. Alternative écartée : décision 100 % JS, qui afficherait brièvement les images.
- **Repli images côté client** : `affichage-videos.js` signale l'absence de vidéo lisible (liste vide ou toutes en erreur) par un attribut `data-repli-images` sur `#veille-rotation` ; `affichage.js` le lit à chaque tick pour réactiver les images. Il est réinitialisé au prochain succès de lecture ou au remplacement du fragment.
- **Réglages** : deux nouvelles clés dans `ReglageCle` : `affichage.video-reprise-suivante` (0..1, défaut 0, rendu en liste « Reprendre / Suivante ») et `affichage.video-fondu-secondes` (0..10, défaut 2). Transmis par `data-` comme les durées existantes et ajoutés à la signature pour application à chaud. Alternative écartée : nouveau type booléen dans `ReglageCle`, jugé disproportionné.
- **Reprise / suivante** : dans `reprendre()`, si le réglage vaut 1 et que la phase est `video`, détruire `actuelle` (en conservant `curseur` sur son entrée) et appeler `suivant()` au lieu de `jouer()`. S'applique après veille et après partie.
- **Touche espace** : `keydown` sur `document`, actif si `enVeille()`, phase `video`, `!recherche` ; `preventDefault()` et appel de `suivant()`. Le lecteur YouTube étant un iframe, le focus est ramené sur le document (`window.focus()`/`blur` de l'iframe) ; un clic dans l'iframe peut capter la touche : limite acceptée si le focus ne peut être récupéré.
- **Fondu** : module JS `fondu` pilotant `local.volume` ou `lecteurYoutube.setVolume()` par pas (~50 ms, `requestAnimationFrame` évité pour la sobriété sur Raspberry Pi). Ouverture sur `playing`/`playVideo`. Fermeture planifiée : fin d'extrait (minuterie à `reste - fondu`), fin de vidéo (`timeupdate`/`getCurrentTime` vs durée), début de partie (voir ci-dessous). Volume nominal rétabli au démarrage suivant. Détection d'un volume non modifiable : pas de fondu et lecture normale.
- **Début de partie** : dans `htmx:beforeSwap`, si une vidéo joue et que le fondu est actif, annuler l'échange (`shouldSwap = false`), lancer le fondu de fermeture, puis relancer la requête `/affichage/etat` avec la signature courante une fois le fondu terminé pour appliquer l'état de partie. Alternative écartée : attendre le prochain sondage (jusqu'à 3 s de latence supplémentaire).

## Risks / Trade-offs

- [Fondu de fermeture sur fin d'extrait] → décale la pause de quelques secondes ; le temps cumulé reste cohérent car la minuterie conserve l'échéance.
- [Entrée en veille sans images et sans historique] → écran sobre (titre + QR), assumé.
- [iframe YouTube capte l'espace] → `preventDefault` côté document, focus rendu ; limite documentée.
- [Latence de bascule au début de partie] → bornée par la durée du fondu (≤ 10 s, 2 s par défaut).
- [Réglage hors cycle de rendu] → modifications à chaud via signature, comme les durées d'extrait existantes.

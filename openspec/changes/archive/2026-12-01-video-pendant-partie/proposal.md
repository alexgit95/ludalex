## Why

Les playlists vidéo ne sont diffusées qu'en veille : dès qu'une partie démarre, la vidéo est suspendue. Sur l'écran d'affichage (tablette puis TV 40"), on veut la même ambiance vidéo pendant une partie, avec entre deux extraits les écrans de partie déjà configurés (confrontation, historique du jeu, historique global).

## What Changes

- Pendant une partie « en cours », l'écran alterne : extrait vidéo, puis intermède de N tours complets de la rotation de partie, puis extrait suivant.
- La mémoire de lecture (vidéo courante et position) est partagée entre la veille et la partie ; les durées de phase sont propres à chaque contexte.
- Au début d'une partie pendant une vidéo : fondu audio puis intermède immédiat, qui commence par la confrontation.
- Pause et victoire interrompent la vidéo (fondu) et restent prioritaires ; la reprise suit le réglage « reprendre / suivante » existant.
- Quand une playlist active contient une vidéo, la rotation de partie ne comporte plus les images du diaporama.
- Pendant la phase vidéo d'une partie, un petit QR de fin de partie est affiché en surimpression, de taille réglable, qui clignote (visible puis caché, durées réglables).
- Un réglage active ou non le son des vidéos pendant une partie (sinon lecture muette).
- La barre d'espace passe à la vidéo suivante aussi pendant la phase vidéo d'une partie.
- Nouveaux réglages d'administration dédiés à la partie : durée d'un extrait, intermède (en tours, 2 par défaut), son, taille du QR (en % de la petite dimension de l'écran), durée visible et durée cachée du QR.
- La page d'administration des réglages est renforcée : réglages regroupés par thème, avec pour chacun une explication exacte, son unité et ses bornes ; un réglage booléen est présenté en case à cocher.

## Capabilities

### New Capabilities
<!-- Aucune : on étend les capacités existantes. -->

### Modified Capabilities
- `playlists-video-veille`: diffusion vidéo aussi pendant une partie (cycle, mémoire partagée, son, QR en surimpression clignotant, espace, fondu, images retirées).
- `ecran-affichage`: rotation de partie sans images avec vidéos, synchronisée sur le cycle vidéo ; le QR de fin de partie reste accessible pendant la phase vidéo.
- `reglages-application`: nouveaux réglages de partie, réglage booléen, groupes, descriptions et unités affichés dans l'administration.

## Impact

- Front : `affichage-videos.js`, `rotation-video.js`, `affichage.js`, `affichage.css`, `templates/affichage/etat.html` (attributs `data-*` pour `EN_COURS`).
- Back : `ReglageCle` (groupe, description, unité, type), `ReglagesService`, `AffichageService`, `EtatAffichage`, `admin/reglages.html`, contrôleur des réglages.
- Tests : JUnit (`AffichageServiceTest`, tests des réglages, contrôleurs), tests JS de `rotation-video`.
- Documentation : `README.md`, `CHANGELOG.md`, version du `pom.xml`. Aucun changement de schéma de base ; aucune variable d'environnement ; pas de modification de l'authentification ni des pipelines.
- Non breaking : les réglages existants et leurs valeurs sont conservés.

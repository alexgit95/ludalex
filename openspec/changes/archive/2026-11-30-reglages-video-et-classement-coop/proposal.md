## Why

Les durées du cycle vidéo en veille (10 min d'extrait, 1 min de veille) sont codées en dur et ne peuvent pas être adaptées à l'usage. Par ailleurs, le classement par taux de victoire mélange jeux coopératifs et non coopératifs, alors que la notion de victoire n'y a pas le même sens.

## What Changes

- Deux nouveaux réglages d'administration, en minutes : durée d'un extrait vidéo (10 par défaut, 1 à 120) et durée de la veille entre deux extraits (1 par défaut, 1 à 60).
- Les valeurs sont transmises à l'écran d'affichage via son état interrogé régulièrement et appliquées immédiatement au cycle en cours, sans réinitialiser la lecture.
- Le classement par taux de victoire des joueurs est scindé en deux classements : jeux non coopératifs et jeux coopératifs, avec le même seuil minimal de parties appliqué à chacun.

## Capabilities

### New Capabilities

### Modified Capabilities
- `reglages-application`: ajout des réglages de durée d'extrait vidéo et de durée de veille.
- `playlists-video-veille`: durées du cycle extrait/veille configurables et appliquées immédiatement.
- `dashboard-statistiques`: classement des taux de victoire par joueur séparé entre jeux coopératifs et non coopératifs.

## Impact

- Code : `ReglageCle`, état/contrôleur d'affichage et `page.html`, `rotation-video.js`, `affichage-videos.js`, `StatistiquesGlobalesRepository.joueurs()`, `StatistiquesGlobalesService`, `InstantaneStatistiques.Joueurs`, `statistiques/blocs.html`, page d'administration des réglages.
- Pas de changement de schéma (table de réglages clé/valeur existante) ; la sauvegarde/restauration reprend les nouvelles clés via le catalogue.
- Tests, README, CHANGELOG et version du `pom.xml` à mettre à jour.

## ADDED Requirements

### Requirement: Fondu visuel des vidéos
Le système SHALL faire apparaître et disparaître l'image des lecteurs vidéo (fichiers locaux et YouTube) en fondu d'opacité, aux mêmes moments et sur la même durée que le fondu audio : ouverture de chaque vidéo, fin d'extrait, fin naturelle, début, pause et fin de partie. La durée SHALL être celle du réglage de fondu ; la valeur 0 SHALL désactiver le fondu visuel. Le fondu SHALL partir du fond de la zone vidéo sans laisser apparaître l'écran de veille ou de partie. Un blocage du démarrage avec son SHALL laisser le bouton de démarrage visible. Le saut manuel à la vidéo suivante SHALL rester une coupure franche en sortie, la vidéo suivante apparaissant en fondu. Le fondu visuel SHALL être désactivé si le navigateur demande la réduction des animations.

#### Scenario: Fondu d'ouverture
- **WHEN** une vidéo démarre et que la durée de fondu est de 2 secondes
- **THEN** l'image passe de transparente à opaque en 2 secondes, en même temps que le volume

#### Scenario: Fondu avant la fin d'un extrait
- **WHEN** la fin de l'extrait approche à moins de la durée du fondu
- **THEN** l'image devient progressivement transparente en même temps que le volume décroît

#### Scenario: Début de partie
- **WHEN** une partie démarre pendant la lecture d'une vidéo
- **THEN** l'image s'efface pendant la durée du fondu puis l'intermède de partie remplace la vidéo

#### Scenario: Fondu désactivé
- **WHEN** la durée du fondu vaut 0
- **THEN** l'image apparaît et disparaît immédiatement

#### Scenario: Lecture muette en partie
- **WHEN** le son est désactivé pendant une partie
- **THEN** aucun fondu visuel n'est appliqué

#### Scenario: Lecture bloquée
- **WHEN** le navigateur refuse le démarrage automatique avec son
- **THEN** le bouton de démarrage reste visible

#### Scenario: Saut manuel
- **WHEN** l'utilisateur appuie sur la barre d'espace pendant une vidéo
- **THEN** la vidéo quittée disparaît sans fondu et la suivante apparaît en fondu

#### Scenario: Réduction des animations
- **WHEN** le navigateur demande la réduction des animations
- **THEN** l'image n'est pas modifiée par le fondu

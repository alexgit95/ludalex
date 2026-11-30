## MODIFIED Requirements

### Requirement: Lecture des playlists en veille
En veille, les playlists actives SHALL être lues dans l'ordre choisi, chacune entièrement et dans l'ordre de ses vidéos, puis recommencer en boucle. Après la durée d'extrait configurée (10 minutes par défaut) de lecture effective, le système SHALL suspendre la vidéo, afficher pendant la durée de veille configurée (1 minute par défaut) la rotation de veille existante et reprendre la même vidéo à la position interrompue. Le temps lu sur plusieurs vidéos SHALL se cumuler durant un même créneau. Une modification de ces durées SHALL s'appliquer immédiatement à l'écran d'affichage ouvert, sans rechargement ni perte de la position de lecture, en tenant compte du temps déjà écoulé dans la phase en cours.

#### Scenario: Reprise après diaporama
- **WHEN** une vidéo longue a été lue pendant la durée d'extrait configurée
- **THEN** elle est mise en pause, la veille existante s'affiche pendant la durée de veille configurée et la vidéo reprend à son point d'arrêt

#### Scenario: Vidéo courte
- **WHEN** une vidéo se termine après trois minutes de lecture d'un créneau et que l'extrait est configuré à dix minutes
- **THEN** la vidéo suivante commence et le passage à la veille intervient après sept minutes supplémentaires de lecture effective

#### Scenario: Ordre des playlists
- **WHEN** la dernière vidéo d'une playlist active se termine
- **THEN** la lecture continue avec la première vidéo de la playlist active suivante, ou reboucle sur la première après la dernière

#### Scenario: Aucune playlist active
- **WHEN** aucune playlist active ne contient de vidéo lisible
- **THEN** la veille existante continue sans vidéo ni boucle de tentatives rapide

#### Scenario: Durée d'extrait modifiée pendant la lecture
- **WHEN** l'extrait passe de 10 à 15 minutes alors que 7 minutes ont été lues
- **THEN** la vidéo continue sans interruption et la veille intervient après 8 minutes supplémentaires de lecture effective

#### Scenario: Durée d'extrait réduite sous le temps écoulé
- **WHEN** l'extrait passe de 10 à 5 minutes alors que 7 minutes ont été lues
- **THEN** la vidéo est suspendue immédiatement et la veille s'affiche

#### Scenario: Durée de veille modifiée
- **WHEN** la durée de veille est modifiée pendant une veille entre deux extraits
- **THEN** la veille se termine selon la nouvelle durée en tenant compte du temps déjà écoulé

## ADDED Requirements

### Requirement: Veille sans images pendant la diffusion vidéo
Lorsqu'au moins une playlist active contient une vidéo, la phase de veille entre deux extraits SHALL afficher uniquement les statistiques des dernières parties et le QR de lancement, sans image du diaporama. Si aucune vidéo n'est lisible, la veille SHALL revenir au diaporama d'images.

#### Scenario: Playlist active avec vidéos
- **WHEN** une playlist active contient une vidéo et que la phase de veille commence
- **THEN** l'écran affiche les dernières parties et le QR de lancement sans aucune image du diaporama

#### Scenario: Playlist active sans vidéo
- **WHEN** les playlists actives sont vides
- **THEN** la veille affiche le diaporama d'images existant

#### Scenario: Aucune vidéo lisible
- **WHEN** toutes les vidéos des playlists actives sont en erreur
- **THEN** la veille revient au diaporama d'images jusqu'à ce qu'une vidéo soit lue

#### Scenario: Aucun historique
- **WHEN** aucune partie n'a été jouée pendant la veille sans images
- **THEN** l'écran affiche le titre de l'application et le QR de lancement

### Requirement: Reprise ou vidéo suivante au retour
Le système SHALL appliquer le réglage de reprise au retour de la vidéo après la phase de veille ou après une partie : « reprendre » reprend la vidéo interrompue à sa position (valeur par défaut), « suivante » abandonne la vidéo interrompue et lit la suivante de la playlist depuis son début.

#### Scenario: Reprendre
- **WHEN** le réglage vaut « reprendre » et qu'une vidéo interrompue à 4 min 30 revient
- **THEN** elle reprend à 4 min 30

#### Scenario: Vidéo suivante après la veille
- **WHEN** le réglage vaut « suivante » et que la phase de veille se termine
- **THEN** la vidéo suivante de la playlist démarre depuis son début

#### Scenario: Vidéo suivante après une partie
- **WHEN** le réglage vaut « suivante » et qu'une partie se termine
- **THEN** la vidéo suivante de la playlist démarre depuis son début

#### Scenario: Fin de playlist
- **WHEN** la vidéo interrompue est la dernière de la dernière playlist active et que le réglage vaut « suivante »
- **THEN** la lecture continue avec la première vidéo de la première playlist active

### Requirement: Passage à la vidéo suivante au clavier
En mode affichage, pendant la phase de lecture vidéo, la barre d'espace SHALL passer à la vidéo suivante de la playlist. La touche SHALL être sans effet en dehors de la phase vidéo, y compris pendant une partie ou la phase de veille, et ne SHALL ni faire défiler la page ni mettre la vidéo en pause.

#### Scenario: Espace pendant une vidéo
- **WHEN** une vidéo est en lecture et que l'utilisateur appuie sur la barre d'espace
- **THEN** la vidéo suivante de la playlist démarre

#### Scenario: Espace en dehors de la phase vidéo
- **WHEN** une partie est en cours ou que la phase de veille est affichée et que l'utilisateur appuie sur la barre d'espace
- **THEN** rien ne change

#### Scenario: Appuis répétés
- **WHEN** l'utilisateur appuie plusieurs fois sur la barre d'espace pendant la recherche de la vidéo suivante
- **THEN** un seul passage à la vidéo suivante est effectué

#### Scenario: Lecteur YouTube actif
- **WHEN** le focus est dans le lecteur YouTube et que l'utilisateur appuie sur la barre d'espace
- **THEN** la vidéo suivante démarre et le lecteur ne bascule pas en pause

### Requirement: Fondu audio des vidéos
Le système SHALL appliquer un fondu audio progressif du volume du lecteur, pour les vidéos locales et YouTube, à l'ouverture de chaque vidéo et avant chaque coupure : fin d'extrait, fin naturelle de la vidéo et début de partie. La durée du fondu SHALL être celle du réglage ; la valeur 0 SHALL désactiver le fondu. Le volume SHALL être rétabli au démarrage suivant.

#### Scenario: Fondu d'ouverture
- **WHEN** une vidéo démarre et que la durée de fondu est de 2 secondes
- **THEN** le volume monte progressivement de zéro au volume nominal pendant 2 secondes

#### Scenario: Fondu avant la fin d'un extrait
- **WHEN** la fin de l'extrait approche à moins de la durée du fondu
- **THEN** le volume décroît jusqu'à zéro, puis la vidéo est suspendue à l'échéance

#### Scenario: Fondu avant la fin de la vidéo
- **WHEN** il reste à une vidéo moins que la durée du fondu
- **THEN** le volume décroît jusqu'à zéro avant la vidéo suivante

#### Scenario: Début de partie
- **WHEN** une partie démarre pendant la lecture d'une vidéo
- **THEN** le volume décroît jusqu'à zéro pendant la durée du fondu puis l'affichage de partie remplace la vidéo

#### Scenario: Fondu désactivé
- **WHEN** la durée du fondu vaut 0
- **THEN** les coupures et démarrages restent immédiats

#### Scenario: Volume non modifiable
- **WHEN** le navigateur ne permet pas de modifier le volume du lecteur
- **THEN** la lecture fonctionne sans fondu

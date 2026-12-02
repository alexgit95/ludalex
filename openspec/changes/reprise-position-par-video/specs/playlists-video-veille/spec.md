## MODIFIED Requirements

### Requirement: Reprise ou vidéo suivante au retour
Le système SHALL appliquer le réglage de reprise au retour de la vidéo après la phase de veille ou après une partie, selon trois modes : « reprendre » reprend la vidéo interrompue à sa position (valeur par défaut) ; « suivante » abandonne la vidéo interrompue et lit la suivante de la playlist depuis son début ; « tour de playlist » lit la suivante et mémorise la position de chaque vidéo interrompue, chaque vidéo reprenant à sa position mémorisée quand le tour de playlist revient sur elle. En mode « tour de playlist », la position SHALL être mémorisée par entrée de playlist (une même vidéo présente dans deux playlists a deux positions distinctes) à chaque interruption par la fin d'un extrait, le début, la pause ou la fin d'une partie. Une vidéo terminée ou en erreur SHALL être effacée de la mémoire et repartir du début au tour suivant. Le saut manuel à la vidéo suivante ne SHALL mémoriser aucune position. La mémoire SHALL survivre au remplacement HTMX du fragment mais pas à un rechargement complet.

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

#### Scenario: Tour de playlist à deux vidéos
- **WHEN** le réglage vaut « tour de playlist », que la première vidéo est interrompue à 3 minutes, que la seconde joue 3 minutes puis est interrompue
- **THEN** la première vidéo reprend à 3 minutes, puis la seconde reprend à 3 minutes au tour suivant

#### Scenario: Tour de playlist après une partie
- **WHEN** le réglage vaut « tour de playlist » et qu'une partie interrompt une vidéo à 2 minutes
- **THEN** la vidéo suivante démarre et la vidéo interrompue reprend à 2 minutes quand le tour revient sur elle

#### Scenario: Vidéo terminée
- **WHEN** le réglage vaut « tour de playlist » et qu'une vidéo est lue jusqu'à sa fin
- **THEN** elle repart de 0 au tour suivant

#### Scenario: Saut manuel
- **WHEN** le réglage vaut « tour de playlist » et que l'utilisateur appuie sur la barre d'espace pendant une vidéo
- **THEN** aucune position n'est mémorisée pour la vidéo quittée et elle repart de 0 au tour suivant

#### Scenario: Même vidéo dans deux playlists
- **WHEN** la même vidéo figure dans deux playlists actives et est interrompue à des positions différentes
- **THEN** chaque entrée reprend à sa propre position

#### Scenario: Playlist d'une seule vidéo
- **WHEN** le réglage vaut « tour de playlist » et que la playlist active ne contient qu'une vidéo interrompue à 3 minutes
- **THEN** elle reprend à 3 minutes

#### Scenario: Rechargement complet
- **WHEN** la page d'affichage est rechargée en mode « tour de playlist »
- **THEN** les positions mémorisées sont perdues et la lecture recommence au début de la première playlist active

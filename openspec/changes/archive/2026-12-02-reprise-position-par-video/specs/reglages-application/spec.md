## MODIFIED Requirements

### Requirement: Réglages de reprise et de fondu vidéo
Le système SHALL exposer comme réglages le comportement au retour de la vidéo (0 : reprendre à la position interrompue, valeur par défaut ; 1 : passer à la vidéo suivante depuis son début ; 2 : tour de playlist, la suivante démarre et chaque vidéo reprend à sa position mémorisée au retour du tour) et la durée du fondu audio en secondes (2 par défaut, de 0 à 10, 0 désactivant le fondu). Les valeurs 0 et 1 déjà enregistrées SHALL conserver leur sens. Une modification SHALL s'appliquer à l'écran d'affichage ouvert sans rechargement ni perte de position de lecture.

#### Scenario: Valeurs par défaut
- **WHEN** aucun de ces réglages n'a été enregistré
- **THEN** la vidéo est reprise à sa position et le fondu dure 2 secondes

#### Scenario: Valeur hors bornes
- **WHEN** l'utilisateur saisit 11 pour la durée du fondu ou 3 pour le comportement de reprise
- **THEN** l'enregistrement est refusé avec un message sur le champ concerné

#### Scenario: Modification à chaud
- **WHEN** l'utilisateur passe le comportement de reprise à « suivante » pendant que l'écran est ouvert
- **THEN** le prochain retour de la vidéo lit la vidéo suivante

#### Scenario: Passage au tour de playlist à chaud
- **WHEN** l'utilisateur passe le comportement de reprise à « tour de playlist » pendant que l'écran est ouvert
- **THEN** le prochain retour de la vidéo lit la suivante et mémorise la position de la vidéo interrompue

#### Scenario: Valeur existante conservée
- **WHEN** la valeur 1 était enregistrée avant la mise à jour
- **THEN** le comportement reste « suivante » sans mémorisation de position

### Requirement: Explication de chaque réglage dans l'administration
L'administration SHALL regrouper les réglages par thème (statistiques, veille vidéo, partie en cours) et afficher pour chacun son libellé, une explication exacte de son effet, son unité, sa valeur par défaut et ses bornes. Un réglage booléen SHALL être présenté sous forme de case à cocher. Le réglage de reprise de la vidéo SHALL être présenté sous forme de liste de choix et afficher l'explication de chacun de ses trois modes (reprendre, suivante, tour de playlist). La section de rétablissement des valeurs par défaut SHALL reprendre les mêmes libellés.

#### Scenario: Explication affichée
- **WHEN** l'utilisateur ouvre la page des réglages
- **THEN** chaque réglage affiche son explication, son unité, sa valeur par défaut et ses bornes

#### Scenario: Réglages groupés
- **WHEN** la page est affichée
- **THEN** les réglages apparaissent sous les titres Statistiques, Veille vidéo et Partie en cours

#### Scenario: Modes de reprise expliqués
- **WHEN** l'utilisateur ouvre la page des réglages
- **THEN** le réglage de reprise est une liste de choix et l'explication de chacun des trois modes est affichée

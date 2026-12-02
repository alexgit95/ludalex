## MODIFIED Requirements

### Requirement: Réglages de reprise et de fondu vidéo
Le système SHALL exposer comme réglages le comportement au retour de la vidéo (0 : reprendre à la position interrompue, valeur par défaut ; 1 : passer à la vidéo suivante depuis son début ; 2 : tour de playlist, la suivante démarre et chaque vidéo reprend à sa position mémorisée au retour du tour) et la durée du fondu des vidéos en secondes (2 par défaut, de 0 à 10, 0 désactivant le fondu), qui s'applique à la fois au volume et à l'image. Les valeurs 0 et 1 déjà enregistrées SHALL conserver leur sens. Une modification SHALL s'appliquer à l'écran d'affichage ouvert sans rechargement ni perte de position de lecture.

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

#### Scenario: Fondu image et son
- **WHEN** l'utilisateur affiche la page des réglages
- **THEN** le réglage de fondu indique qu'il s'applique au volume et à l'image

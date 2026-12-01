## ADDED Requirements

### Requirement: Réglages de reprise et de fondu vidéo
Le système SHALL exposer comme réglages le comportement au retour de la vidéo (0 : reprendre à la position interrompue, valeur par défaut ; 1 : passer à la vidéo suivante) et la durée du fondu audio en secondes (2 par défaut, de 0 à 10, 0 désactivant le fondu). Une modification SHALL s'appliquer à l'écran d'affichage ouvert sans rechargement ni perte de position de lecture.

#### Scenario: Valeurs par défaut
- **WHEN** aucun de ces réglages n'a été enregistré
- **THEN** la vidéo est reprise à sa position et le fondu dure 2 secondes

#### Scenario: Valeur hors bornes
- **WHEN** l'utilisateur saisit 11 pour la durée du fondu ou 2 pour le comportement de reprise
- **THEN** l'enregistrement est refusé avec un message sur le champ concerné

#### Scenario: Modification à chaud
- **WHEN** l'utilisateur passe le comportement de reprise à « suivante » pendant que l'écran est ouvert
- **THEN** le prochain retour de la vidéo lit la vidéo suivante

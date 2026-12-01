## ADDED Requirements

### Requirement: Durées du cycle vidéo
Le système SHALL exposer comme réglages la durée d'un extrait vidéo en minutes (10 par défaut, de 1 à 120) et la durée de la veille entre deux extraits en minutes (1 par défaut, de 1 à 60).

#### Scenario: Valeurs par défaut
- **WHEN** aucun de ces réglages n'a été enregistré
- **THEN** l'extrait vaut 10 minutes et la veille 1 minute

#### Scenario: Valeur hors bornes
- **WHEN** l'utilisateur saisit 0 ou 121 pour la durée d'extrait
- **THEN** l'enregistrement est refusé avec un message sur le champ concerné

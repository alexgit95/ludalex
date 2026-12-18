## ADDED Requirements

### Requirement: Filtrer les parties par lieu
Le système SHALL permettre de filtrer la liste paginée des parties par lieu exact ou par absence de lieu, en combinant éventuellement ce filtre avec le jeu sélectionné.

#### Scenario: Filtre sur un lieu exact
- **WHEN** l'utilisateur filtre les parties sur « Cormeilles-en-Parisis »
- **THEN** seules les parties portant exactement ce lieu sont listées, par page

#### Scenario: Filtre sans lieu
- **WHEN** l'utilisateur filtre les parties sur « Sans lieu »
- **THEN** seules les parties dont le lieu est null ou vide sont listées

#### Scenario: Combinaison jeu et lieu
- **WHEN** l'utilisateur combine un jeu et un lieu
- **THEN** seules les parties correspondant aux deux filtres sont listées

#### Scenario: Conservation des filtres dans la pagination
- **WHEN** le filtre lieu ou sans lieu retourne plusieurs pages
- **THEN** les liens de pagination conservent les filtres jeu et lieu

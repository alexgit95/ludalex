## ADDED Requirements

### Requirement: Statistiques par lieu après fusion
Le système SHALL recalculer la répartition des parties par lieu après une fusion validée depuis l'administration, sans conserver dans les caches une version antérieure des libellés.

#### Scenario: Fusion appliquée
- **WHEN** plusieurs lieux sont fusionnés vers un nom canonique
- **THEN** la répartition suivante attribue toutes les parties concernées au nom canonique

#### Scenario: Cache invalidé
- **WHEN** une fusion de lieux est enregistrée
- **THEN** le cache du tableau de bord est invalidé avant le prochain calcul

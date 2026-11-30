## MODIFIED Requirements

### Requirement: Statistiques des joueurs
Le système SHALL afficher deux classements généraux par joueur (victoires et taux de victoire), l'un pour les jeux non coopératifs et l'autre pour les jeux coopératifs, chacun limité aux joueurs ayant au moins le nombre minimal de parties configuré dans le type de jeu concerné. Il SHALL aussi afficher les parties par joueur, les records de score par jeu, les duos jouant le plus ensemble et le nombre de jeux différents par joueur. Les joueurs anonymisés SHALL être comptés dans les totaux de parties mais exclus de tous les classements nominatifs.

#### Scenario: Minimum de parties
- **WHEN** le minimum est de 5 parties et un joueur n'en a joué que 3 à des jeux non coopératifs
- **THEN** il n'apparaît pas dans le classement des jeux non coopératifs

#### Scenario: Séparation des types de jeu
- **WHEN** un joueur a 6 parties de jeux non coopératifs et 2 parties de jeux coopératifs avec un minimum de 5
- **THEN** il apparaît dans le classement non coopératif seulement, calculé uniquement sur ses 6 parties

#### Scenario: Victoire coopérative
- **WHEN** une partie coopérative est gagnée collectivement
- **THEN** chaque participant compte une victoire dans le classement coopératif

#### Scenario: Aucun classement disponible
- **WHEN** aucun joueur n'atteint le minimum pour un type de jeu
- **THEN** le bloc correspondant indique que le minimum de parties n'est pas atteint

#### Scenario: Joueur anonymisé
- **WHEN** un joueur a été anonymisé
- **THEN** ses parties restent comptées dans les totaux mais il est absent des classements

#### Scenario: Scores facultatifs
- **WHEN** un jeu n'a aucune partie avec score
- **THEN** il n'apparaît pas dans les records de score

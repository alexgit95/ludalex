## MODIFIED Requirements

### Requirement: Statistiques des joueurs
Le système SHALL afficher deux classements généraux par joueur (victoires et taux de victoire), l'un pour les jeux non coopératifs et l'autre pour les jeux coopératifs, chacun limité aux joueurs ayant au moins le nombre minimal de parties configuré dans le type de jeu concerné. Il SHALL aussi afficher les parties par joueur, les records de score par jeu, les duos jouant le plus ensemble, le nombre de jeux différents par joueur et, pour chaque joueur non anonymisé, le jeu non coopératif sur lequel son taux de victoire est le plus élevé parmi les jeux admissibles. Le classement du meilleur jeu SHALL utiliser les parties terminées de la période sélectionnée, exclure les jeux coopératifs, exiger au moins le nombre minimal de parties configuré pour chaque couple joueur-jeu, et afficher un seul jeu, le taux de victoire et le ratio victoires/parties. À taux exact égal, le jeu avec le plus grand nombre de parties SHALL gagner; à égalité de parties, le nom du jeu arrivé en premier par ordre alphétique SHALL gagner. Le tableau SHALL indiquer explicitement le minimum configuré pris en compte par joueur et par jeu. Les joueurs anonymisés SHALL être comptés dans les totaux de parties mais exclus de tous les classements nominatifs.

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

#### Scenario: Meilleur jeu par joueur
- **WHEN** un joueur a un taux de victoire de 75 % sur un jeu avec 8 parties et de 60 % sur un autre jeu avec 5 parties, avec un minimum configuré de 5
- **THEN** seul le premier jeu apparaît comme son meilleur jeu, avec le taux et le ratio de victoires sur parties

#### Scenario: Minimum appliqué à chaque jeu
- **WHEN** le minimum est de 5 parties, un joueur a joué 4 parties terminées à un jeu et 5 à un autre
- **THEN** le premier jeu n'est pas pris en compte et le second est admissible

#### Scenario: Seuil affiché
- **WHEN** le minimum configuré est de 5 parties
- **THEN** le bloc indique que seuls les jeux auxquels le joueur a participé à au moins 5 parties terminées sur la période sélectionnée sont pris en compte

#### Scenario: Égalité des meilleurs taux départagée par les parties
- **WHEN** un joueur a le même taux de victoire maximal sur deux jeux non coopératifs admissibles
- **THEN** seul le jeu où il a joué le plus de parties apparaît

#### Scenario: Égalité des taux et des parties départagée par le nom
- **WHEN** un joueur a le même taux de victoire maximal et le même nombre de parties sur deux jeux non coopératifs admissibles
- **THEN** seul le jeu dont le nom arrive en premier par ordre alphétique apparaît

#### Scenario: Jeux coopératifs exclus
- **WHEN** un jeu coopératif est le seul jeu atteint au meilleur taux par un joueur
- **THEN** ce jeu n'est pas pris en compte et le joueur conserve son meilleur jeu non coopératif admissible, ou aucune ligne s'il n'en existe aucun

#### Scenario: Période et parties non terminées
- **WHEN** des parties d'un jeu sont en cours, en pause ou hors de la période sélectionnée
- **THEN** elles ne sont comptées ni dans le taux ni dans le seuil d'admissibilité de ce jeu

#### Scenario: Joueur anonymisé
- **WHEN** un joueur a été anonymisé
- **THEN** ses parties restent comptées dans les totaux mais il est absent des classements

#### Scenario: Scores facultatifs
- **WHEN** un jeu n'a aucune partie avec score
- **THEN** il n'apparaît pas dans les records de score
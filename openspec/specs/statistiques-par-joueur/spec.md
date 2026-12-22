# statistiques-par-joueur Specification

## Purpose
TBD - created by archiving change statistiques-par-jeu-et-joueur. Update Purpose after archive.
## Requirements
### Requirement: Section Par joueur
Le système SHALL proposer, dans les statistiques, une section « Par joueur » permettant de sélectionner un joueur et d'afficher ses statistiques dans les jeux. Le sélecteur SHALL exclure les joueurs anonymisés. Elle SHALL être soumise au même contrôle d'accès que le reste de l'application.

#### Scenario: Sélection d'un joueur
- **WHEN** l'utilisateur sélectionne « Alex »
- **THEN** les statistiques d'Alex s'affichent sur la période courante

#### Scenario: Joueur anonymisé
- **WHEN** un joueur est anonymisé
- **THEN** il n'apparaît pas dans le sélecteur et son identifiant direct n'affiche aucune statistique

#### Scenario: Aucun joueur sélectionné
- **WHEN** l'utilisateur ouvre la section sans sélectionner de joueur
- **THEN** seul le sélecteur est affiché avec une invitation à choisir un joueur

#### Scenario: Accès refusé en production
- **WHEN** une requête sans JWT Cloudflare valide demande la section en `prod`
- **THEN** la réponse est un rejet 401 ou 403

### Requirement: Période de la section Par joueur
Le système SHALL appliquer à tous les blocs de la section « Par joueur » la période choisie parmi 30 jours, 12 mois, année civile et tout l'historique, avec les mêmes libellés et la même valeur par défaut (12 mois) que le tableau de bord global.

#### Scenario: Changement de période
- **WHEN** l'utilisateur choisit « 30 derniers jours »
- **THEN** tous les blocs du joueur sont recalculés sur les 30 derniers jours

#### Scenario: Période inconnue
- **WHEN** la période demandée n'est pas l'une des quatre valeurs
- **THEN** la période par défaut est utilisée

### Requirement: Meilleurs jeux du joueur
Le système SHALL afficher les jeux dans lesquels le joueur a le plus de victoires sur la période, classés par victoires décroissantes, avec pour chaque jeu le nombre de parties, de victoires et le taux de victoire. Les jeux compétitifs et les jeux coopératifs SHALL être présentés dans deux listes séparées. Seules les parties terminées sont comptées, et la victoire d'une équipe ou d'un groupe coopératif compte pour chacun de ses joueurs.

#### Scenario: Meilleurs jeux compétitifs
- **WHEN** Alex a 6 victoires à « Catan » et 2 à « Carcassonne », deux jeux compétitifs
- **THEN** Catan est classé avant Carcassonne dans les meilleurs jeux compétitifs

#### Scenario: Séparation compétitif et coopératif
- **WHEN** Alex a gagné des parties à « Catan » (compétitif) et à « Pandemic » (coopératif)
- **THEN** Catan apparaît uniquement dans la liste compétitive et Pandemic uniquement dans la liste coopérative

#### Scenario: Jeu sans victoire
- **WHEN** le joueur n'a aucune victoire à un jeu
- **THEN** ce jeu ne figure pas dans les meilleurs jeux

#### Scenario: Victoire en équipe
- **WHEN** Alex fait partie d'une équipe gagnante
- **THEN** une victoire lui est comptée pour ce jeu

### Requirement: Jeux les moins réussis du joueur
Le système SHALL afficher les jeux dans lesquels le joueur a le taux de victoire le plus bas sur la période, classés par taux croissant, en ne retenant que les jeux où il a joué au moins le nombre minimal de parties du réglage « Classement : nombre minimal de parties » (5 par défaut). Les jeux compétitifs et les jeux coopératifs SHALL être présentés dans deux listes séparées.

#### Scenario: Taux le plus bas
- **WHEN** Alex a un taux de 10 % à « Catan » et 40 % à « Carcassonne », avec au moins 5 parties à chacun
- **THEN** Catan est classé avant Carcassonne dans les jeux les moins réussis

#### Scenario: Seuil non atteint
- **WHEN** Alex a perdu 3 parties sur 3 à « Dixit » et que le seuil est de 5
- **THEN** Dixit ne figure pas dans les jeux les moins réussis

#### Scenario: Seuil modifié
- **WHEN** le seuil est porté à 10 dans les réglages
- **THEN** seuls les jeux avec au moins 10 parties du joueur sont classés

#### Scenario: Aucun jeu éligible
- **WHEN** aucun jeu n'atteint le seuil pour le joueur
- **THEN** un message indique qu'aucun jeu n'a assez de parties

### Requirement: Joueur sans partie
Le système SHALL afficher un message d'absence de partie lorsque le joueur sélectionné n'a aucune partie terminée sur la période, sans afficher de liste vide ni de taux.

#### Scenario: Aucune partie sur la période
- **WHEN** le joueur n'a joué aucune partie terminée sur la période
- **THEN** un message indique l'absence de partie

### Requirement: Statistiques par joueur sans chargement massif
Les statistiques de la section « Par joueur » SHALL être calculées par des requêtes agrégées côté base, sans charger en mémoire l'ensemble des parties du joueur.

#### Scenario: Joueur avec de nombreuses parties
- **WHEN** un joueur compte 5 000 participations sur la période
- **THEN** les listes sont obtenues par agrégation, sans instancier les 5 000 parties


# statistiques-par-jeu Specification

## Purpose
TBD - created by archiving change statistiques-par-jeu-et-joueur. Update Purpose after archive.
## Requirements
### Requirement: Section Par jeu
Le système SHALL proposer, dans les statistiques, une section « Par jeu » permettant de sélectionner un jeu du catalogue, avec une recherche par nom, et d'afficher ses statistiques. Elle SHALL être soumise au même contrôle d'accès que le reste de l'application.

#### Scenario: Sélection d'un jeu
- **WHEN** l'utilisateur sélectionne « Catan » dans la section « Par jeu »
- **THEN** les statistiques de Catan s'affichent sur la période courante

#### Scenario: Aucun jeu sélectionné
- **WHEN** l'utilisateur ouvre la section sans sélectionner de jeu
- **THEN** seul le sélecteur est affiché avec une invitation à choisir un jeu

#### Scenario: Jeu inconnu
- **WHEN** l'identifiant de jeu demandé n'existe pas
- **THEN** le sélecteur est affiché sans statistiques

#### Scenario: Accès refusé en production
- **WHEN** une requête sans JWT Cloudflare valide demande la section en `prod`
- **THEN** la réponse est un rejet 401 ou 403

### Requirement: Période de la section Par jeu
Le système SHALL appliquer à tous les blocs de la section « Par jeu » la période choisie parmi 30 jours, 12 mois, année civile et tout l'historique, avec les mêmes libellés et la même valeur par défaut (12 mois) que le tableau de bord global.

#### Scenario: Changement de période
- **WHEN** l'utilisateur choisit « Année civile »
- **THEN** tous les blocs du jeu sont recalculés sur l'année en cours

#### Scenario: Période inconnue
- **WHEN** la période demandée n'est pas l'une des quatre valeurs
- **THEN** la période par défaut est utilisée

### Requirement: Champion(s) du jeu sur la période
Le système SHALL afficher le ou les champions du jeu sélectionné, calculés sur la période choisie selon la règle des champions de `statistiques-jeux` (plus de victoires, égalités incluses, joueurs anonymisés exclus).

#### Scenario: Champion unique
- **WHEN** Alex a 5 victoires et Marie 3 sur la période
- **THEN** Alex est affiché comme champion

#### Scenario: Égalité
- **WHEN** Alex et Marie ont 4 victoires chacun, plus que les autres
- **THEN** les deux sont affichés comme champions

#### Scenario: Aucune victoire
- **WHEN** aucun joueur n'a de victoire sur la période
- **THEN** aucun champion n'est affiché

### Requirement: Top 3 des joueurs du jeu
Le système SHALL afficher les trois meilleurs joueurs du jeu sur la période, classés par nombre de victoires décroissant puis par taux de victoire décroissant, avec pour chacun le nombre de parties, de victoires et le taux de victoire. Aucun nombre minimal de parties ne s'applique. Les joueurs anonymisés sont exclus, seules les parties terminées sont comptées, et la victoire d'une équipe ou d'un groupe coopératif compte pour chacun de ses joueurs.

#### Scenario: Top 3
- **WHEN** cinq joueurs ont joué au jeu sur la période
- **THEN** les trois ayant le plus de victoires sont affichés, avec parties, victoires et taux

#### Scenario: Départage par le taux
- **WHEN** deux joueurs ont le même nombre de victoires et des nombres de parties différents
- **THEN** celui au taux de victoire le plus élevé est classé avant l'autre

#### Scenario: Moins de trois joueurs
- **WHEN** seuls deux joueurs ont joué au jeu sur la période
- **THEN** deux lignes sont affichées

#### Scenario: Victoire en équipe
- **WHEN** une partie est gagnée par une équipe de deux joueurs
- **THEN** une victoire est comptée pour chacun d'eux

#### Scenario: Parties non terminées
- **WHEN** une partie du jeu est en cours ou en pause
- **THEN** elle n'est comptée dans aucune statistique de la section

### Requirement: Chiffres clés du jeu
Le système SHALL afficher pour le jeu sélectionné le nombre total de parties terminées sur la période et le score record, c'est-à-dire le score le plus élevé saisi sur la période avec le joueur et la date de la partie. Le bloc du score record SHALL être masqué lorsqu'aucun score n'a été saisi. Aucune statistique de durée n'est affichée.

#### Scenario: Total de parties
- **WHEN** 12 parties terminées du jeu ont eu lieu sur la période
- **THEN** le total affiché est 12

#### Scenario: Score record
- **WHEN** Marie a marqué 142 points le 3 mars, le plus haut score saisi sur la période
- **THEN** le record affiche 142, Marie et le 3 mars

#### Scenario: Aucun score saisi
- **WHEN** aucune participation du jeu n'a de score sur la période
- **THEN** le score record n'est pas affiché

#### Scenario: Jeu sans partie
- **WHEN** le jeu n'a aucune partie terminée sur la période
- **THEN** un message indique l'absence de partie et aucun diagramme ni classement n'est affiché

### Requirement: Évolution des parties du jeu
Le système SHALL afficher l'évolution du nombre de parties terminées du jeu dans le temps sur la période choisie, regroupées par mois, sous forme d'un diagramme rendu côté serveur.

#### Scenario: Évolution mensuelle
- **WHEN** le jeu compte 2 parties en janvier et 5 en février sur la période
- **THEN** le diagramme affiche 2 pour janvier et 5 pour février

#### Scenario: Mois sans partie
- **WHEN** aucune partie n'a eu lieu en mars entre deux mois avec parties
- **THEN** mars est affiché avec la valeur 0

### Requirement: Statistiques par jeu sans chargement massif
Les statistiques de la section « Par jeu » SHALL être calculées par des requêtes agrégées côté base, sans charger en mémoire l'ensemble des parties du jeu, et le sélecteur de jeu SHALL être paginé ou filtré par recherche.

#### Scenario: Jeu avec de nombreuses parties
- **WHEN** un jeu compte 5 000 parties sur la période
- **THEN** les statistiques sont obtenues par agrégation, sans instancier les 5 000 parties


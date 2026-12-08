## ADDED Requirements

### Requirement: Sauvegarder et restaurer les prêts reçus
Le système SHALL exporter en format ZIP v5 l'historique des prêts reçus dans un fichier JSON dédié, avec les associations au jeu, le prêteur, la date de prêt et la date de retour. Le manifeste SHALL compter ces enregistrements. La restauration SHALL accepter les formats v1 à v5; les formats v1 à v4 SHALL être restaurés sans historique de prêts reçus.

#### Scenario: Aller-retour d'une sauvegarde v5
- **WHEN** l'utilisateur sauvegarde puis restaure des jeux ayant des prêts reçus en cours ou terminés
- **THEN** les prêteurs, les dates, les statuts et les associations aux jeux sont conservés sans modification

#### Scenario: Restaurer un ancien format
- **WHEN** l'utilisateur restaure un ZIP v1, v2, v3 ou v4
- **THEN** les données existantes sont restaurées et aucun prêt reçu n'est créé implicitement

#### Scenario: Compteur incohérent
- **WHEN** le nombre de prêts reçus dans le fichier JSON diffère du compteur du manifeste
- **THEN** la restauration est refusée avant toute suppression ou modification des données existantes

#### Scenario: Restauration entre SQLite et PostgreSQL
- **WHEN** une sauvegarde v5 contenant des prêts reçus est restaurée sur l'autre moteur de base pris en charge
- **THEN** les prêts reçus et leurs associations sont conservés
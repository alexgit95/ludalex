# emprunts-recus Specification

## Purpose
Suivi des jeux prêtés à l'utilisateur par un tiers, de leur retour et de leur historique.

## Requirements

### Requirement: Enregistrer un jeu prêté à l'utilisateur
Le système SHALL permettre d'enregistrer qu'un jeu du catalogue est prêté à l'utilisateur par une personne identifiée par un nom, avec une date de prêt par défaut à aujourd'hui. Un jeu SHALL avoir au plus un prêt reçu en cours.

#### Scenario: Prêt reçu enregistré
- **WHEN** l'utilisateur enregistre que Marie lui prête « Catan » le 2026-05-02
- **THEN** un prêt reçu en cours est associé au jeu avec le prêteur et la date indiqués

#### Scenario: Prêteur manquant
- **WHEN** l'utilisateur enregistre un prêt reçu sans nom de prêteur
- **THEN** le système refuse l'enregistrement

#### Scenario: Jeu déjà prêté à l'utilisateur
- **WHEN** l'utilisateur enregistre un nouveau prêt reçu pour un jeu ayant déjà un prêt reçu en cours
- **THEN** le système refuse et conserve le prêt en cours existant

### Requirement: Enregistrer le retour d'un jeu prêté
Le système SHALL permettre de clore un prêt reçu avec une date de retour par défaut à aujourd'hui, SHALL refuser une date de retour antérieure à la date de prêt et SHALL conserver l'enregistrement dans l'historique.

#### Scenario: Retour enregistré
- **WHEN** l'utilisateur déclare le retour du jeu prêté
- **THEN** le prêt reçu est clos avec la date indiquée et le jeu n'est plus en sa possession

#### Scenario: Retour antérieur au prêt
- **WHEN** l'utilisateur saisit une date de retour antérieure à la date de prêt
- **THEN** le système refuse le retour et laisse le prêt en cours

#### Scenario: Nouveau prêt après un retour
- **WHEN** un jeu dont un prêt reçu est clos est prêté de nouveau à l'utilisateur
- **THEN** le système crée un nouvel enregistrement et conserve l'historique précédent

### Requirement: Consulter l'historique des prêts reçus
Le système SHALL afficher sur la fiche du jeu les prêts reçus du plus récent au plus ancien, avec le prêteur, la date de prêt et, lorsqu'il existe, la date de retour.

#### Scenario: Historique d'un jeu prêté plusieurs fois
- **WHEN** un jeu a été prêté à l'utilisateur à plusieurs reprises
- **THEN** sa fiche affiche chaque période de prêt et son statut de retour
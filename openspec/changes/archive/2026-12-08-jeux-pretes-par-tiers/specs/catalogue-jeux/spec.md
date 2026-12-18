## ADDED Requirements

### Requirement: Jeux prêtés reçus visibles au catalogue
Le système SHALL conserver les jeux prêtés par un tiers, y compris ceux qui ont été rendus, dans le catalogue principal et SHALL distinguer visuellement un prêt reçu en cours d'un prêt rendu. Cette distinction SHALL rester accessible sur la fiche du jeu.

#### Scenario: Jeu actuellement prêté
- **WHEN** l'utilisateur consulte le catalogue principal contenant un jeu prêté par un tiers
- **THEN** le jeu apparaît dans la pagination normale avec son statut de prêt reçu en cours et le nom du prêteur

#### Scenario: Jeu rendu
- **WHEN** l'utilisateur consulte le catalogue principal contenant un jeu prêté puis rendu
- **THEN** le jeu reste accessible avec un statut distinct indiquant qu'il a été rendu

#### Scenario: Retour sans suppression du jeu
- **WHEN** l'utilisateur enregistre le retour d'un jeu prêté
- **THEN** le jeu et sa fiche restent accessibles au catalogue
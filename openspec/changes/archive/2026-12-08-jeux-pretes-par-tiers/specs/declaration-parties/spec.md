## ADDED Requirements

### Requirement: Déclaration rétroactive après le retour d'un jeu
Le système SHALL permettre de déclarer ou modifier une partie terminée pour un jeu prêté par un tiers, même si ce jeu a depuis été rendu. La règle de possession applicable au lancement d'une partie en direct SHALL pas bloquer l'enregistrement d'une partie passée.

#### Scenario: Déclarer une partie passée d'un jeu rendu
- **WHEN** l'utilisateur déclare une partie terminée jouée avant le retour d'un jeu prêté par un tiers
- **THEN** la partie est enregistrée selon les règles normales de déclaration rétroactive

#### Scenario: Modifier une partie passée d'un jeu rendu
- **WHEN** l'utilisateur corrige une partie terminée associée à un jeu rendu
- **THEN** la modification est traitée selon les règles normales de modification d'une partie
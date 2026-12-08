## MODIFIED Requirements

### Requirement: Lancer une partie
Le système SHALL permettre de lancer une partie en sélectionnant un jeu actuellement en possession de l'utilisateur et au moins un joueur actif ; la partie passe au statut « en cours » avec la date du jour. Un jeu prêté par un tiers est en possession de l'utilisateur tant que son prêt reçu est en cours. Un jeu rendu SHALL être exclu des choix de lancement et toute demande de lancement le concernant SHALL être refusée.

#### Scenario: Lancement valide
- **WHEN** l'utilisateur lance « Catan » avec Alex, Marie et Paul et qu'aucune partie n'est active
- **THEN** une partie « en cours » est créée et un token de fin de partie est généré

#### Scenario: Jeu prêté reçu en cours
- **WHEN** l'utilisateur lance un jeu prêté par un tiers dont le prêt reçu est toujours en cours
- **THEN** le lancement est autorisé si les autres conditions sont respectées

#### Scenario: Jeu rendu
- **WHEN** l'utilisateur tente de lancer un jeu dont le prêt reçu est terminé
- **THEN** le jeu n'est pas proposé comme choix et le service refuse également une soumission qui le désigne

#### Scenario: Joueur anonymisé
- **WHEN** l'utilisateur tente d'inclure un joueur anonymisé
- **THEN** le système refuse

#### Scenario: Aucun joueur
- **WHEN** l'utilisateur lance une partie sans joueur
- **THEN** le système refuse
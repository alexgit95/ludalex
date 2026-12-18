## Why

La ludothèque doit pouvoir référencer les jeux prêtés à l'utilisateur par un tiers, sans les confondre avec les jeux possédés. Leur statut de retour doit rester visible dans le catalogue principal, tout en empêchant une partie en direct lorsque le jeu a été rendu.

## What Changes

- Ajouter le suivi des prêts reçus, avec le prêteur, les dates de prêt et de retour, et leur historique.
- Garder les jeux prêtés et rendus dans le catalogue principal en distinguant leur statut.
- Exclure les jeux prêtés par des tiers des indicateurs de valeur et d'investissement de la ludothèque.
- Refuser le lancement direct d'un jeu rendu, sans empêcher la déclaration rétroactive de parties.
- Inclure les prêts reçus dans la sauvegarde et la restauration.

## Capabilities

### New Capabilities
- `emprunts-recus`: Suivi des jeux prêtés à l'utilisateur par des tiers et de leur retour.

### Modified Capabilities
- `catalogue-jeux`: Afficher les statuts de prêt reçu et conserver les jeux rendus au catalogue.
- `partie-en-cours`: Interdire le lancement direct d'un jeu rendu, tout en préservant la déclaration rétroactive.
- `declaration-parties`: Confirmer que le retour d'un jeu ne bloque pas la déclaration rétroactive de parties.
- `dashboard-statistiques`: Exclure les jeux prêtés reçus des mesures de valeur de la collection.
- `sauvegarde-restauration`: Exporter et restaurer l'historique des prêts reçus.

## Impact

- Domaine des jeux et des prêts, catalogue paginé et formulaire de lancement de partie en direct.
- Requêtes de valorisation du tableau de bord.
- Format JSON du ZIP de sauvegarde et restauration compatible SQLite et PostgreSQL.
- Modèle de données JPA et documentation du schéma si une nouvelle entité ou relation est retenue.
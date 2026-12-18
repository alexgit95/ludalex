## Why

Le tableau de bord classe actuellement les joueurs sur leur taux de victoire global, sans montrer les jeux où chacun réussit le mieux. Ce classement par jeu permettra de repérer, pour chaque joueur, son meilleur taux de victoire sur la période consultée, sans faire ressortir des résultats trop peu représentatifs.

## What Changes

- Limiter au bloc « Joueurs » le classement du meilleur jeu aux jeux non coopératifs.
- Calculer le taux de victoire sur les parties terminées de la période sélectionnée, uniquement pour les couples joueur-jeu atteignant le minimum configuré.
- Départager les jeux candidats dans cet ordre: taux de victoire exact maximal, nombre de parties jouées maximal, nom du jeu en ordre alphétique.
- Afficher un seul jeu gagnant par joueur, avec son taux et le ratio victoires/parties.
- Indiquer près du classement que seuls les jeux non coopératifs avec au moins le nombre minimal configuré de parties par joueur sont pris en compte.
- Exclure les joueurs anonymisés conformément aux autres classements nominatifs.

## Capabilities

### New Capabilities

Aucune.

### Modified Capabilities

- `dashboard-statistiques`: ajouter un classement du meilleur jeu par joueur, soumis à la période et au minimum de parties configurés.

## Impact

- Agrégations et assemblage de l'instantané dans `StatistiquesGlobalesRepository` et `StatistiquesGlobalesService`.
- Modèle de l'instantané et rendu Thymeleaf du bloc « Joueurs ».
- Tests du dépôt, du service et du rendu des statistiques globales.
- Aucun changement d'API publique, de dépendance ou de schéma de base de données.
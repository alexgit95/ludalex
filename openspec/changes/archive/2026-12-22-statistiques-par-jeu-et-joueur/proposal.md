## Why

Les statistiques ne proposent qu'une vue globale ; les classements par jeu ne sont visibles que sur la fiche d'un jeu et rien n'existe par joueur. Le propriétaire veut analyser un jeu ou un joueur précis, avec les mêmes périodes que le tableau global.

## What Changes

- Ajout, dans la section Statistiques, de deux nouvelles sections à côté de la vue globale (inchangée) : « Par jeu » et « Par joueur », accessibles par une navigation à trois onglets.
- **Par jeu** : sélection d'un jeu, champion(s), top 3 des joueurs avec leurs statistiques, nombre total de parties, score record, évolution des parties dans le temps.
- **Par joueur** : sélection d'un joueur (hors anonymisés), meilleurs jeux (plus de victoires) et jeux les moins réussis (taux de victoire le plus bas, seuil minimal de parties des réglages), jeux compétitifs et coopératifs séparés.
- Les deux sections réutilisent le filtre de période du tableau global (30 jours, 12 mois, année civile, tout l'historique).
- Pas de statistique de durée (donnée inexistante), pas de changement de schéma ni de nouveau réglage.

## Capabilities

### New Capabilities
- `statistiques-par-jeu`: section « Par jeu » (sélecteur, champion(s), top 3, parties totales, score record, évolution, période).
- `statistiques-par-joueur`: section « Par joueur » (sélecteur, meilleurs et moins bons jeux, compétitif/coopératif séparés, période).

### Modified Capabilities
- `dashboard-statistiques`: la navigation Statistiques propose les trois vues (Globale, Par jeu, Par joueur) ; la vue globale reste identique.

## Impact

- Code : package `statistiques` (contrôleurs, service, requêtes agrégées, records), templates `statistiques/`, navigation.
- Données : requêtes en lecture seule sur `Partie` et `Participation` ; aucun changement de schéma ni de `docs/database.puml`.
- Réglage existant réutilisé : `CLASSEMENT_PARTIES_MIN`.
- Tests JUnit, `README.md`, `CHANGELOG.md` et version `pom.xml` (mineure) à mettre à jour.

## 1. Socle et navigation

- [x] 1.1 Extraire la navigation à trois onglets (Globale, Par jeu, Par joueur) et le sélecteur de période dans un fragment Thymeleaf partagé, et l'utiliser dans `statistiques/tableau.html` sans changer la vue globale
- [x] 1.2 Créer les contrôleurs MVC `/statistiques/jeux` et `/statistiques/joueurs` (pages rendues directement, période via `PeriodeStatistiques.depuisCode`, identifiant inconnu = sélecteur seul)

## 2. Statistiques par jeu

- [x] 2.1 Ajouter les requêtes agrégées par jeu et période : top 3 (victoires puis taux), total de parties, score record (joueur, date), parties par jour
- [x] 2.2 Créer le service par jeu : champion(s) sur la période (règle de `statistiques-jeux`, anonymisés exclus), évolution mensuelle avec mois vides à 0, records
- [x] 2.3 Ajouter la recherche de jeux paginée (limite 20) pour le sélecteur
- [x] 2.4 Créer les templates : sélecteur, champion(s), top 3, chiffres clés (record masqué sans score), diagramme d'évolution via `Diagrammes`, message sans partie

## 3. Statistiques par joueur

- [x] 3.1 Ajouter la requête agrégée par joueur et jeu (parties, victoires, jeu coopératif) sur la période
- [x] 3.2 Créer le service par joueur : meilleurs jeux (victoires), moins bons (taux croissant, seuil `CLASSEMENT_PARTIES_MIN`), séparation compétitif et coopératif, 5 jeux par liste
- [x] 3.3 Ajouter la liste des joueurs non anonymisés pour le sélecteur
- [x] 3.4 Créer les templates : sélecteur, listes compétitif et coopératif, messages (aucune partie, aucun jeu au seuil)

## 4. Tests

- [x] 4.1 Tests du service par jeu (champion unique et égalité, top 3 avec départage et moins de trois joueurs, parties non terminées ignorées, victoire d'équipe, record absent, mois vides, jeu sans partie)
- [x] 4.2 Tests du service par joueur (séparation compétitif/coopératif, seuil atteint et non atteint, seuil modifié, anonymisé exclu, joueur sans partie)
- [x] 4.3 Tests des dépôts sur base de test (filtre de période, statut terminé, agrégation sans chargement des parties)
- [x] 4.4 Tests des contrôleurs : période inconnue, identifiant inconnu, accès libre en `dev` et rejet sans JWT en `prod`
- [x] 4.5 Vérifier que la vue globale et la fiche `/jeux/{id}/statistiques` ne changent pas (tests existants au vert)

## 5. Documentation et livraison

- [x] 5.1 Mettre à jour `README.md` (sections Par jeu et Par joueur, périodes, seuil)
- [x] 5.2 Mettre à jour `CHANGELOG.md` (`[Added]`) et incrémenter la version mineure dans `pom.xml` et le changelog
- [x] 5.3 Exécuter la suite de tests avec le Maven de `C:\USINE_LOGICIELLE\apache-maven\bin`

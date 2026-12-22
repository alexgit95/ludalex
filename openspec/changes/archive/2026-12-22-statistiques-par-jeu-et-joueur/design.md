## Context

`/statistiques` (`TableauDeBordController`) charge six blocs HTMX à partir d'un instantané global en cache (`StatistiquesGlobalesService` / `StatistiquesGlobalesRepository`, requêtes JPQL agrégées avec fenêtre de dates `PeriodeStatistiques.Fenetre`). La logique par jeu (`StatistiquesService`, champions) existe mais n'est exposée que sur `/jeux/{id}/statistiques`, sans notion de période. Il n'y a rien par joueur. `Partie` ne porte pas d'heure de début : aucune durée n'est calculable. `Participation.score` est nullable. Le réglage `CLASSEMENT_PARTIES_MIN` existe déjà. Cible Raspberry Pi : requêtes agrégées uniquement.

## Goals / Non-Goals

**Goals:**
- Deux vues « Par jeu » et « Par joueur » à côté de la vue globale, avec les quatre périodes existantes.
- Réutiliser `PeriodeStatistiques`, `Diagrammes`, les blocs HTMX et le réglage de seuil.
- Aucune charge mémoire proportionnelle au nombre de parties.

**Non-Goals:**
- Modifier la vue globale ou la fiche `/jeux/{id}/statistiques`.
- Statistiques de durée, nouveau réglage, changement de schéma.
- Comparaison avec la période précédente dans les nouvelles vues.

## Decisions

1. **Routes** : `GET /statistiques/jeux?jeu={id}&periode=` et `GET /statistiques/joueurs?joueur={id}&periode=`, rendant des pages complètes avec la navigation à trois onglets partagée avec la vue globale (fragment Thymeleaf commun). Les pages sont rendues directement en une requête (pas de blocs HTMX : le calcul d'un jeu ou d'un joueur est léger), la sélection passe par des paramètres GET. Alternative écartée : une seule page avec onglets JavaScript (plus de JS, perte des liens directs).
2. **Pas de cache** pour ces vues : une requête agrégée bornée par jeu ou par joueur est peu coûteuse, et le cache global (invalidé à l'écriture) reste inchangé. Alternative écartée : étendre l'instantané global (taille et recalcul disproportionnés).
3. **Nouveau service et dépôt dédiés** (`StatistiquesJeuPeriodeService`, `StatistiquesJoueurService`, requêtes dans un dépôt `EntityManager` comme `StatistiquesGlobalesRepository`) plutôt que de modifier `StatistiquesService`, pour ne pas toucher la fiche existante. La règle de champion est réutilisée ou factorisée sans changement de comportement.
4. **Requêtes agrégées** (toutes filtrées sur `StatutPartie.TERMINEE`, `datePartie` dans la fenêtre, joueurs non anonymisés) :
   - jeu : `group by joueur` → parties, victoires (top 3 trié par victoires puis taux, `setMaxResults(3)`), le champion se déduit des victoires maximales ; total de parties (`count`) ; record (`max(score)` puis joueur et date de la participation) ; évolution `group by` année-mois (calcul du mois en Java sur des comptes par jour, comme `partiesParJour`, pour rester compatible SQLite et PostgreSQL), mois vides complétés à 0.
   - joueur : `group by jeu` (avec `jeu.cooperatif`) → parties, victoires ; tri et séparation compétitif/coopératif en mémoire sur le résultat agrégé (au plus le nombre de jeux joués) ; « moins bons » filtre `parties >= CLASSEMENT_PARTIES_MIN`, tri par taux croissant puis parties décroissantes.
   - Victoire d'équipe ou coopérative : `Participation.gagnant` est déjà vrai pour chaque joueur concerné ; aucun traitement spécial.
5. **Limite d'affichage** : 5 jeux par liste (meilleurs, moins bons, par type) pour garder la page lisible.
6. **Sélecteurs** : jeu = champ de recherche par nom avec suggestions paginées (HTMX, limite 20), joueur = liste déroulante des joueurs non anonymisés. Un identifiant inconnu affiche le sélecteur seul (pas d'erreur 500).
7. **Sécurité** : routes GET sous le filtre Cloudflare existant ; aucun nouvel accès sans JWT ; paramètres typés (`Long`, période validée par `depuisCode`), aucune donnée d'anonymisé exposée.

## Risks / Trade-offs

- [Mois calculé en Java, jusqu'à ~365 lignes par jeu sur « tout l'historique »] → comptes par jour agrégés en base, volume borné.
- [Taux « moins bons » instable sur peu de parties] → seuil `CLASSEMENT_PARTIES_MIN` ; message si aucun jeu éligible.
- [Score le plus haut non pertinent pour les jeux où moins est mieux] → hypothèse assumée (plus haut) ; non traité dans ce change.
- [Duplication partielle avec `StatistiquesService`] → acceptée pour ne pas régresser la fiche existante ; factorisation limitée à la règle des champions.

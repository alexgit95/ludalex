## Context

Le bloc « Joueurs » du tableau de bord global affiche déjà un classement général par taux de victoire. `StatistiquesGlobalesRepository.joueurs` agrège toutefois uniquement par personne et perd le détail du jeu. L'instantané est calculé par période, conservé par le cache existant et rendu avec les fragments Thymeleaf. Le projet impose des agrégations compatibles SQLite et PostgreSQL, sans chargement massif des parties.

## Goals / Non-Goals

**Goals:**

- Afficher, pour chaque joueur non anonymisé, le jeu non coopératif où son taux de victoire est maximal sur la période sélectionnée.
- Ne comparer que les couples joueur-jeu non coopératifs comptant au moins le minimum de parties configuré.
- Départager les taux égaux par le nombre de parties, puis par le nom du jeu en ordre alphétique.
- Présenter le pourcentage et le ratio victoires/parties, et indiquer explicitement le seuil utilisé.
- Préserver le calcul des statistiques par agrégats, le nombre constant de requêtes et l'invalidation du cache existant.

**Non-Goals:**

- Modifier le classement général, le calcul du taux sur la fiche d'un jeu ou les réglages disponibles.
- Ajouter une période, un filtre, une table persistée ou un changement de schéma.
- Limiter ce nouveau résultat au top 10 : il s'agit d'un résultat par joueur, et non d'un classement tronqué.

## Decisions

- Ajouter une requête agrégée groupée par joueur et jeu. Elle ne retient que les parties terminées de la fenêtre sélectionnée et les joueurs non anonymisés; elle retourne pour chaque couple le nombre de participations et le nombre de victoires. Cela conserve le nombre constant de requêtes et évite d'instancier les parties.
- Lire le minimum existant `CLASSEMENT_PARTIES_MIN` et l'appliquer à chaque couple joueur-jeu. Avec la valeur par défaut 5, un joueur doit avoir participé à au moins cinq parties terminées de ce jeu dans la période.
- Sélectionner dans le service le taux exact maximal de chaque joueur parmi ses jeux non coopératifs admissibles. À taux égal, choisir le jeu avec le plus grand nombre de parties jouées. Si ce nombre est aussi égal, choisir le jeu dont le nom arrive en premier par ordre alphétique. Comparer les taux par fractions exactes pour éviter les effets d'arrondi.
- Ajouter les lignes résultats au modèle `InstantaneStatistiques.Joueurs` et les afficher dans le bloc Thymeleaf « Joueurs », avec jeu, taux arrondi en pourcentage et détail victoires/parties. Le texte explicatif affichera dynamiquement le minimum configuré.
- Réutiliser la période du tableau de bord, les conventions de victoire des participations existantes et le cache global. Aucun changement de schéma ou de dépendance n'est requis.

### Alternatives considered

- Réutiliser directement le classement par jeu de la fiche jeu : il ne fournit pas les statistiques de tous les jeux et ne peut pas identifier le meilleur jeu propre à chaque joueur.
- Inclure les couples sous le seuil : cela ferait remonter des taux fragiles, tels que 100 % sur une seule partie, contrairement au minimum de représentativité déjà configurable.
- Ne conserver qu'un seul jeu en cas d'égalité : cela masquerait des résultats équivalents sans justification métier.

## Risks / Trade-offs

- [Un joueur peut ne pas avoir de jeu admissible dans la période] → L'absence de ligne est attendue; le texte du bloc rappelle le seuil et le message vide doit rester compréhensible.
- [Le nombre de groupes joueur-jeu croît avec la diversité des parties] → La requête retourne des agrégats et non les parties, avec un nombre de requêtes constant; ne pas ajouter de chargement d'entités ou de requête par joueur.
- [Des pourcentages arrondis peuvent sembler identiques alors que les taux diffèrent] → Déterminer le maximum avec les ratios exacts; l'arrondi ne sert qu'à l'affichage.
- [Deux jeux peuvent avoir le même taux et le même nombre de parties] → Départager par ordre alphétique du nom, sans ex æquo, afin d'obtenir toujours une ligne unique par joueur.

## Migration Plan

Aucune migration de données ou de schéma. Déployer l'application normalement; le nouveau bloc utilisera les statistiques existantes et le cache déjà invalidé à l'écriture. En cas de retour arrière, retirer le bloc et les champs d'instantané ajoutés, sans opération sur la base.

## Open Questions

Aucune à ce stade.
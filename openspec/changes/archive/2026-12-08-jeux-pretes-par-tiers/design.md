## Context

Le catalogue persiste chaque jeu dans `Jeu`, avec notamment son prix et sa date d'achat. L'entité `Pret` décrit uniquement un prêt sortant, tandis que le catalogue est paginé et le lancement direct propose actuellement tous les jeux. La déclaration d'une partie terminée est un parcours distinct. Le tableau de bord agrège les prix de tous les jeux et la sauvegarde ZIP v4 exporte les jeux et prêts sortants. Le schéma JPA doit rester compatible SQLite et PostgreSQL; il n'y a pas d'outil de migration de base.

## Goals / Non-Goals

**Goals:**
- Tracer les prêts reçus et leurs retours sans confondre leur historique avec les prêts sortants.
- Garder les jeux prêtés ou rendus dans le catalogue principal et leur fiche.
- Déterminer la disponibilité à partir du prêt reçu courant et empêcher le lancement direct après retour.
- Exclure les jeux prêtés de la valeur et des mesures d'investissement de la collection, sans les retirer des statistiques de parties ni du nombre total de jeux catalogués.
- Préserver la déclaration rétroactive de parties et l'aller-retour des sauvegardes.

**Non-Goals:**
- Modifier le fonctionnement des prêts sortants.
- Interdire la déclaration ou la modification d'une partie terminée selon la possession actuelle du jeu.
- Gérer plusieurs exemplaires physiques d'un même titre ou une acquisition ultérieure d'un jeu déjà marqué comme prêt reçu.

## Decisions

1. **Modéliser les prêts reçus séparément des prêts sortants.** Ajouter une entité d'historique liée à un jeu, avec le nom du prêteur, la date de prêt et une date de retour nullable. Un jeu peut avoir plusieurs prêts reçus terminés dans le temps, mais au plus un prêt reçu en cours. Réutiliser `Pret` avec une direction ou un sens inversé a été écarté, car cela brouillerait ses règles et ses libellés existants.

2. **Dériver la possession du prêt reçu courant.** Un jeu sans historique de prêt reçu est considéré comme appartenant à la ludothèque; un jeu avec un prêt reçu en cours est présent chez l'utilisateur; un jeu dont les prêts reçus sont tous terminés a été rendu. Le retour clôt l'enregistrement courant avec une date, par défaut celle du jour, et ne supprime ni le jeu ni son historique. Les écritures concurrentes d'un même jeu doivent être sérialisées au niveau du jeu, selon le mécanisme déjà employé pour les prêts sortants.

3. **Séparer disponibilité et présence au catalogue.** Le catalogue principal conserve tous les jeux selon sa pagination habituelle et affiche un statut distinct pour le prêt reçu en cours ou rendu. Le lancement direct ne propose que les jeux possédés ou actuellement prêtés à l'utilisateur; le service de création vérifie aussi la disponibilité pour refuser une soumission forgée ou périmée. Les formulaires de déclaration rétroactive restent indépendants de cette règle.

4. **Calculer les mesures de possession à partir des jeux possédés.** La valeur, le prix moyen et les indicateurs d'investissement et d'achat excluent tout jeu ayant un historique de prêt reçu, même si des champs de prix ou d'achat sont renseignés. Les nombres de jeux catalogués et les statistiques de parties continuent de considérer ces jeux. Les requêtes d'agrégation restent bornées et évitent le chargement massif d'entités.

5. **Versionner la sauvegarde.** Ajouter un fichier JSON pour l'historique des prêts reçus au ZIP v5. La restauration v5 rétablit les relations et dates; les ZIP v1 à v4 restent acceptés sans historique de prêt reçu. Le compteur du manifeste doit couvrir le nouveau fichier. Une ancienne version de l'application ne pourra pas restaurer un ZIP v5.

6. **Maintenir la compatibilité des bases et du modèle documenté.** La relation et ses colonnes utilisent les types JPA déjà compatibles SQLite/PostgreSQL. Le diagramme `docs/database.puml` devra représenter la nouvelle entité et sa relation.

## Risks / Trade-offs

- **Un état de possession erroné peut permettre un lancement indu** → vérifier la règle dans le service métier, en plus de filtrer le formulaire, et couvrir le prêt actif, le prêt rendu et la déclaration rétroactive par des tests.
- **Les jeux prêtés peuvent fausser plusieurs chiffres monétaires** → appliquer le même critère d'exclusion à toutes les mesures de valeur et d'investissement, même si un prix est renseigné.
- **L'import d'une sauvegarde peut perdre l'historique si son fichier est mal ordonné ou absent** → ajouter l'entité après les jeux dans l'ordre des fichiers, contrôler son compteur et tester les ZIP v5 ainsi que les anciens formats.
- **La règle dérivée ne modélise pas plusieurs copies physiques** → cette fonctionnalité reste hors périmètre et est explicitement indiquée comme non-goal.

## Migration Plan

- Le schéma Hibernate ajoute la table des prêts reçus au démarrage; aucune migration manuelle n'est requise.
- Les jeux existants sans historique de prêt reçu restent considérés comme possédés.
- La nouvelle version exporte le ZIP v5 et restaure les ZIP v1 à v5; un ZIP v5 ne peut pas être restauré par une version antérieure.
- En cas de retour arrière applicatif, restaurer une sauvegarde antérieure au format v5 si la compatibilité est nécessaire.

## Open Questions

Aucune décision fonctionnelle bloquante restante selon les choix confirmés pendant l'exploration.
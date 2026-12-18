## Context

Les lieux sont enregistrés comme chaînes facultatives sur `Partie.lieu`, limitées à 100 caractères. L'application propose déjà des suggestions à partir des valeurs existantes, mais aucune vue n'agrège ces valeurs ni ne permet de corriger leurs variantes. Le filtre actuel des parties ne porte que sur le jeu. L'administration utilise des contrôleurs MVC protégés par Cloudflare en production et CSRF sur les opérations modifiantes.

## Goals / Non-Goals

**Goals:**
- Liste administrative des lieux distincts avec le nombre de parties associées.
- Identification de l'ensemble des parties sans lieu.
- Fusion explicite de plusieurs libellés exacts vers un nom canonique.
- Filtre paginé des parties par lieu exact ou sans lieu.
- Opération atomique, confirmée, protégée CSRF et invalidant les statistiques après modification.

**Non-Goals:**
- Créer une entité JPA `Lieu` ou normaliser automatiquement les lieux.
- Utiliser la casse, les accents ou des distances textuelles pour deviner les variantes.
- Permettre la suppression ou la conservation d'un lieu sans confirmation explicite.
- Fusionner des lieux depuis l'import ou la sauvegarde; cette opération reste disponible uniquement depuis l'administration.

## Decisions

1. **Conserver les lieux comme chaînes sur `Partie`.** Aucun schéma JPA ni format de sauvegarde ne change. Une requête d'agrégation distincte renvoie les valeurs exactes non nulles et non blanches, accompagnées du nombre de parties.

2. **Ne fusionner que des valeurs exactes explicitement choisies.** L'écran reçoit une liste de cases à cocher. Le nom canonique est une saisie obligatoire de 100 caractères maximum, trimée. Toute variante telle que « Cormeilles » reste distincte jusqu'à sa sélection.

3. **Exécuter une mise à jour en lot transactionnelle.** Le service vérifie le canonical, les valeurs sources et leur existence, puis appelle une mise à jour JPA sur toutes les parties correspondant exactement aux sources. Une sélection vide ou un canonical vide refuse l'opération. `ChangementDonnees` invalide ensuite le cache des données affectées.

4. **Afficher séparément les parties sans lieu.** Une ligne `Sans lieu` est agrégée séparément sans devenir une chaîne stockée. Le filtre utilise `lieu IS NULL OR lieu = ''` selon les parties historiques; les blancs déjà persistés sont normalisés à `null` au moment de la fusion si l'utilisateur les inclut.

5. **Étendre le filtre des parties.** `GET /parties` accepte un filtre optionnel de lieu exact, plus une valeur réservée pour « sans lieu ». Le jeu peut être combiné avec le lieu. La pagination conserve les deux filtres dans les liens.

6. **Protéger l'administration.** Les routes sous `/admin/lieux` exigent le contrôle d'accès existant en production et CSRF en POST. Une confirmation affiche le nombre de parties concernées et les libellés sources avant écriture.

## Risks / Trade-offs

- [Une fusion peut modifier une grande partie de l'historique] → Afficher l'aperçu exact du nombre de parties et exiger une confirmation séparée.
- [Deux lieux visuellement proches peuvent rester distincts] → Le système ne devine rien; seule une sélection explicite les fusionne.
- [Une mise à jour JPA peut être partielle] → L'opération doit être transactionnelle et échouer sans modification en cas de validation invalide.
- [Les statistiques en cache peuvent rester anciennes] → Invalider tout le cache dès qu'une fusion est validée, via le mécanisme d'écriture existant.

## Migration Plan

Aucun changement de schéma ni migration de données n'est nécessaire. Les lieux existants restent inchangés jusqu'à une fusion explicite.

## Open Questions

- Un deuxième filtrage doit-il être proposé directement depuis l'anneau « Parties par lieu » du tableau de bord? Cette proposition conserve un lien vers la liste des parties depuis la gestion administrative, sans décider encore d'un lien depuis les statistiques.

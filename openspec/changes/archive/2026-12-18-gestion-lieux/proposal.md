## Why

Les lieux sont actuellement saisis en texte libre, ce qui produit des variantes de casse, d'orthographe ou de précision difficiles à agréger. L'administration doit permettre de normaliser ces valeurs sans supprimer les parties concernées et de retrouver facilement les parties sans lieu.

## What Changes

- Ajouter une rubrique « Lieux » dans l'administration avec le nombre de parties par libellé.
- Permettre de sélectionner plusieurs libellés existants et de les remplacer par un nom canonique confirmé.
- Ajouter un lien vers les parties sans lieu depuis cette rubrique.
- Ajouter un filtre par lieu et sans lieu dans la liste des parties.
- Mettre à jour les lieux des parties concernées dans une opération atomique protégée par CSRF.

## Capabilities

### New Capabilities

- `gestion-lieux`: Administration des libellés de lieux, fusion et accès aux parties sans lieu.

### Modified Capabilities

- `declaration-parties`: Ajouter le filtre des parties par lieu et les liens vers les lieux sans valeur.
- `dashboard-statistiques`: Actualiser la répartition des parties par lieu après fusion.

## Impact

- Nouveau contrôleur administratif sous `/admin/lieux` et nouvelle vue Thymeleaf.
- Extension du dépôt des parties, du service métier et du filtre paginé des parties.
- Aucun changement de schéma JPA initial : les lieux restent des chaînes facultatives sur les parties.
- Invalidations du cache des statistiques après une fusion.

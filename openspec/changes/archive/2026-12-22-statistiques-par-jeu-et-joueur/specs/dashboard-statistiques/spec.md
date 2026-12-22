## MODIFIED Requirements

### Requirement: Onglet Statistiques
Le système SHALL proposer un onglet « Statistiques » dans la navigation principale ouvrant le tableau de bord `/statistiques`, soumis au même contrôle d'accès que le reste de l'application. Ce tableau de bord SHALL proposer une navigation à trois vues : « Globale » (vue par défaut, inchangée), « Par jeu » et « Par joueur ».

#### Scenario: Accès au tableau de bord
- **WHEN** l'utilisateur clique sur « Statistiques »
- **THEN** le tableau de bord global s'affiche avec la période « 12 derniers mois »

#### Scenario: Navigation entre les vues
- **WHEN** l'utilisateur choisit « Par jeu » ou « Par joueur »
- **THEN** la vue correspondante s'affiche et la vue « Globale » reste accessible

#### Scenario: Accès refusé en production
- **WHEN** une requête sans JWT Cloudflare valide demande `/statistiques` en `prod`
- **THEN** la réponse est un rejet 401 ou 403

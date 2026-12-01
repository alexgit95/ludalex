## ADDED Requirements

### Requirement: Réglages de la vidéo pendant une partie
Le système SHALL exposer comme réglages dédiés à la partie en cours : la durée d'un extrait vidéo en minutes (10 par défaut, de 1 à 120), la durée de l'intermède en tours complets de rotation (2 par défaut, de 1 à 10), le son pendant une partie (booléen, désactivé par défaut), la taille du QR en surimpression en pourcentage de la plus petite dimension de l'écran (20 par défaut, de 10 à 60), la durée de visibilité du QR en secondes (5 par défaut, de 1 à 60) et sa durée de masquage en secondes (15 par défaut, de 0 à 300, 0 le rendant permanent). Une modification SHALL s'appliquer à l'écran d'affichage ouvert sans rechargement ni perte de position de lecture.

#### Scenario: Valeurs par défaut
- **WHEN** aucun de ces réglages n'a été enregistré
- **THEN** l'extrait vaut 10 minutes, l'intermède 2 tours, le son est désactivé, le QR mesure 20 %, visible 5 secondes et caché 15 secondes

#### Scenario: Valeur hors bornes
- **WHEN** l'utilisateur saisit 0 tour d'intermède ou 61 pour la taille du QR, ou 301 pour la durée cachée
- **THEN** l'enregistrement est refusé avec un message sur le champ concerné

#### Scenario: Modification à chaud
- **WHEN** l'utilisateur passe la taille du QR de 20 à 22 pendant que l'écran est ouvert
- **THEN** le QR en surimpression adopte la nouvelle taille sans rechargement

### Requirement: Explication de chaque réglage dans l'administration
L'administration SHALL regrouper les réglages par thème (statistiques, veille vidéo, partie en cours) et afficher pour chacun son libellé, une explication exacte de son effet, son unité, sa valeur par défaut et ses bornes. Un réglage booléen SHALL être présenté sous forme de case à cocher. La section de rétablissement des valeurs par défaut SHALL reprendre les mêmes libellés.

#### Scenario: Explication affichée
- **WHEN** l'utilisateur ouvre la page des réglages
- **THEN** chaque réglage affiche son explication, son unité, sa valeur par défaut et ses bornes

#### Scenario: Réglages groupés
- **WHEN** la page est affichée
- **THEN** les réglages apparaissent sous les titres Statistiques, Veille vidéo et Partie en cours

#### Scenario: Réglage booléen
- **WHEN** l'utilisateur coche ou décoche le son pendant une partie et enregistre
- **THEN** la valeur est enregistrée et la case reflète l'état à la réouverture

## MODIFIED Requirements

### Requirement: Modification depuis l'administration
Le système SHALL permettre de modifier les réglages depuis l'administration, protégée par le contrôle d'accès et par CSRF, avec validation des valeurs (entiers positifs bornés, ou booléens pour les réglages à deux états) et possibilité de revenir à la valeur par défaut.

#### Scenario: Enregistrement valide
- **WHEN** l'utilisateur saisit 12 mois pour le seuil de jeu dormant
- **THEN** la valeur est enregistrée et le cache des statistiques est invalidé

#### Scenario: Valeur invalide
- **WHEN** l'utilisateur saisit une valeur négative, nulle ou hors bornes
- **THEN** l'enregistrement est refusé avec un message sur le champ concerné

#### Scenario: Rétablir les valeurs par défaut
- **WHEN** l'utilisateur rétablit un réglage
- **THEN** sa valeur enregistrée est supprimée et la valeur par défaut s'applique

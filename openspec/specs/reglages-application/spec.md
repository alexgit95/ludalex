# reglages-application Specification

## Purpose
Réglages persistés (clé/valeur) modifiables depuis l'administration, dont les seuils des statistiques.
## Requirements
### Requirement: Réglages persistés
Le système SHALL persister les réglages de l'application sous forme de paires clé/valeur dans une table unique, chaque réglage connu ayant un type, une valeur par défaut et des bornes de validation, et SHALL utiliser la valeur par défaut tant qu'aucune valeur n'est enregistrée.

#### Scenario: Valeur par défaut
- **WHEN** aucun réglage n'a été enregistré
- **THEN** les seuils valent 6 mois (jeu dormant), 5 parties (classement) et 30 jours (prêt long)

#### Scenario: Clé inconnue
- **WHEN** une clé absente du catalogue des réglages est lue ou écrite
- **THEN** elle est rejetée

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

### Requirement: Seuils des statistiques
Le système SHALL exposer comme réglages le délai d'inactivité d'un jeu dormant (mois), le nombre minimal de parties pour figurer au classement des taux de victoire et la durée à partir de laquelle un prêt est long (jours).

#### Scenario: Prise en compte
- **WHEN** un seuil est modifié
- **THEN** le tableau de bord suivant utilise la nouvelle valeur

### Requirement: Durées du cycle vidéo
Le système SHALL exposer comme réglages la durée d'un extrait vidéo en minutes (10 par défaut, de 1 à 120) et la durée de la veille entre deux extraits en minutes (1 par défaut, de 1 à 60).

#### Scenario: Valeurs par défaut
- **WHEN** aucun de ces réglages n'a été enregistré
- **THEN** l'extrait vaut 10 minutes et la veille 1 minute

#### Scenario: Valeur hors bornes
- **WHEN** l'utilisateur saisit 0 ou 121 pour la durée d'extrait
- **THEN** l'enregistrement est refusé avec un message sur le champ concerné

### Requirement: Réglages de reprise et de fondu vidéo
Le système SHALL exposer comme réglages le comportement au retour de la vidéo (0 : reprendre à la position interrompue, valeur par défaut ; 1 : passer à la vidéo suivante depuis son début ; 2 : tour de playlist, la suivante démarre et chaque vidéo reprend à sa position mémorisée au retour du tour) et la durée du fondu des vidéos en secondes (2 par défaut, de 0 à 10, 0 désactivant le fondu), qui s'applique à la fois au volume et à l'image. Les valeurs 0 et 1 déjà enregistrées SHALL conserver leur sens. Une modification SHALL s'appliquer à l'écran d'affichage ouvert sans rechargement ni perte de position de lecture.

#### Scenario: Valeurs par défaut
- **WHEN** aucun de ces réglages n'a été enregistré
- **THEN** la vidéo est reprise à sa position et le fondu dure 2 secondes

#### Scenario: Valeur hors bornes
- **WHEN** l'utilisateur saisit 11 pour la durée du fondu ou 3 pour le comportement de reprise
- **THEN** l'enregistrement est refusé avec un message sur le champ concerné

#### Scenario: Modification à chaud
- **WHEN** l'utilisateur passe le comportement de reprise à « suivante » pendant que l'écran est ouvert
- **THEN** le prochain retour de la vidéo lit la vidéo suivante

#### Scenario: Passage au tour de playlist à chaud
- **WHEN** l'utilisateur passe le comportement de reprise à « tour de playlist » pendant que l'écran est ouvert
- **THEN** le prochain retour de la vidéo lit la suivante et mémorise la position de la vidéo interrompue

#### Scenario: Valeur existante conservée
- **WHEN** la valeur 1 était enregistrée avant la mise à jour
- **THEN** le comportement reste « suivante » sans mémorisation de position

#### Scenario: Fondu image et son
- **WHEN** l'utilisateur affiche la page des réglages
- **THEN** le réglage de fondu indique qu'il s'applique au volume et à l'image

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
L'administration SHALL regrouper les réglages par thème (statistiques, veille vidéo, partie en cours) et afficher pour chacun son libellé, une explication exacte de son effet, son unité, sa valeur par défaut et ses bornes. Un réglage booléen SHALL être présenté sous forme de case à cocher. Le réglage de reprise de la vidéo SHALL être présenté sous forme de liste de choix et afficher l'explication de chacun de ses trois modes (reprendre, suivante, tour de playlist). La section de rétablissement des valeurs par défaut SHALL reprendre les mêmes libellés.

#### Scenario: Explication affichée
- **WHEN** l'utilisateur ouvre la page des réglages
- **THEN** chaque réglage affiche son explication, son unité, sa valeur par défaut et ses bornes

#### Scenario: Réglages groupés
- **WHEN** la page est affichée
- **THEN** les réglages apparaissent sous les titres Statistiques, Veille vidéo et Partie en cours

#### Scenario: Modes de reprise expliqués
- **WHEN** l'utilisateur ouvre la page des réglages
- **THEN** le réglage de reprise est une liste de choix et l'explication de chacun des trois modes est affichée

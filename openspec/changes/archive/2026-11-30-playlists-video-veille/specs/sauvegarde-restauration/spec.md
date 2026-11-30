## MODIFIED Requirements

### Requirement: Export en un seul ZIP
Le système SHALL permettre de télécharger un fichier ZIP unique contenant un manifeste, toutes les données de l'application dans un format JSON indépendant du moteur de base, toutes les images uploadées et toutes les copies locales disponibles d'images par URL encore referencees, avec leurs associations, à l'exception des données de bibliothèque et playlists vidéo, de leurs fichiers et jetons, et de la configuration locale d'upload. Les copies partagees SHALL etre exportees une seule fois et l'export SHALL rester coherent avec le traitement d'arriere-plan.

#### Scenario: Téléchargement
- **WHEN** l'utilisateur clique sur « Télécharger la sauvegarde »
- **THEN** le navigateur reçoit `ludalex-sauvegarde-<date>.zip` contenant `manifest.json`, `donnees/*.json` et `images/*`

#### Scenario: Images par URL
- **WHEN** un jeu ou un joueur utilise une image par URL avec une copie disponible
- **THEN** l'URL, l'association avec sa copie et le fichier de copie figurent dans le ZIP

#### Scenario: Source sans copie et copies partagees
- **WHEN** des sources URL sont sans copie ou partagent la meme copie
- **THEN** les URL sans copie sont exportees sans fichier et chaque fichier partage disponible est inclus une seule fois

#### Scenario: Export concurrent a la collecte
- **WHEN** un travail publie ou nettoie une copie pendant l'export
- **THEN** chaque association exportee possede son fichier dans le ZIP et aucun fichier partiel n'est exporte

#### Scenario: Tokens et secrets exclus
- **WHEN** la sauvegarde est générée
- **THEN** elle ne contient aucun token de fin de partie, aucun secret de configuration et aucun historique d'erreur technique de la collecte

#### Scenario: Vidéos et playlists exclues
- **WHEN** des vidéos et playlists sont présentes lors de la sauvegarde
- **THEN** leurs fichiers, données, jetons et la configuration locale d'upload sont absents du ZIP

### Requirement: Remplacement complet protégé
La restauration SHALL remplacer entièrement les données et les images existantes, uniquement après une confirmation explicite de l'utilisateur et avec une protection CSRF valide. Elle SHALL avertir que les vidéos locales et les playlists seront supprimées sans être restaurées ; leur suppression SHALL avoir lieu uniquement si la restauration réussit. La configuration locale d'upload SHALL être conservée.

#### Scenario: Confirmation requise
- **WHEN** l'utilisateur envoie un ZIP sans avoir saisi la confirmation demandée
- **THEN** le système refuse et ne modifie rien

#### Scenario: CSRF manquant
- **WHEN** la requête de restauration n'a pas de jeton CSRF valide
- **THEN** le système répond 403 et ne modifie rien

#### Scenario: Remplacement
- **WHEN** l'utilisateur confirme la restauration d'un ZIP valide
- **THEN** toutes les données et images existantes sont remplacées par celles du ZIP

#### Scenario: Partie active et tokens
- **WHEN** une restauration réussit
- **THEN** tous les tokens de fin de partie existants sont supprimés

#### Scenario: Suppression des vidéos et playlists
- **WHEN** l'utilisateur confirme une restauration qui réussit alors que des vidéos et playlists existent
- **THEN** leurs métadonnées, jetons et fichiers locaux sont supprimés, aucune playlist n'est restaurée et l'IP et le port locaux restent inchangés

### Requirement: Restauration atomique
La restauration SHALL être atomique : en cas d'échec pendant l'import, les données, images, playlists et vidéos précédentes restent intactes. Les transferts concurrents SHALL être coordonnés avec la restauration et le nettoyage des fichiers vidéo SHALL rester récupérable après interruption.

#### Scenario: Échec en cours d'import
- **WHEN** une erreur survient pendant l'insertion des données
- **THEN** la transaction est annulée, les images extraites sont supprimées et l'état précédent est conservé

#### Scenario: Échec avec vidéos présentes
- **WHEN** une restauration échoue après sa validation alors que des playlists et fichiers vidéo existent
- **THEN** leurs métadonnées et fichiers restent disponibles et aucun upload concurrent ne crée un état incohérent
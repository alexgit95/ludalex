# playlists-video-veille Specification

## Purpose
Bibliothèque et playlists vidéo pour la veille, avec téléversement local sécurisé.

## Requirements

### Requirement: Bibliothèque de vidéos
L'administration SHALL permettre d'ajouter et supprimer des vidéos locales et des liens YouTube valides, de consulter leur disponibilité et de télécharger individuellement chaque fichier local. Les fichiers locaux SHALL être persistés sur un volume dédié et servis en flux avec prise en charge des requêtes de plage. Les URL YouTube SHALL être limitées aux hôtes autorisés et normalisées sans téléchargement serveur de contenu arbitraire.

#### Scenario: Télécharger une vidéo locale
- **WHEN** l'utilisateur authentifié demande le téléchargement d'une vidéo locale disponible
- **THEN** il reçoit le fichier correspondant sans chargement complet en mémoire

#### Scenario: Lien non reconnu
- **WHEN** l'utilisateur soumet une URL qui n'est pas un lien YouTube pris en charge
- **THEN** elle est refusée sans requête serveur vers cette URL

#### Scenario: Suppression d'une vidéo utilisée
- **WHEN** l'utilisateur confirme la suppression d'une vidéo référencée dans des playlists
- **THEN** la vidéo et ses occurrences sont retirées des playlists et son éventuel fichier local est supprimé

### Requirement: Gestion des playlists
L'administration SHALL permettre de créer, nommer, supprimer, activer, désactiver et réordonner les playlists et leurs vidéos. Une vidéo SHALL pouvoir appartenir à plusieurs playlists. Les opérations modifiantes SHALL être protégées par CSRF et par Cloudflare Access en production.

#### Scenario: Playlists mixtes
- **WHEN** l'utilisateur ajoute une vidéo locale et un lien YouTube à une playlist et réordonne leurs entrées
- **THEN** la playlist conserve l'ordre choisi après redémarrage

#### Scenario: Playlists désactivées
- **WHEN** plusieurs playlists sont présentes et certaines sont désactivées
- **THEN** seules les playlists actives et non vides participent à la diffusion

### Requirement: Lecture des playlists en veille
En veille, les playlists actives SHALL être lues dans l'ordre choisi, chacune entièrement et dans l'ordre de ses vidéos, puis recommencer en boucle. Après la durée d'extrait configurée (10 minutes par défaut) de lecture effective, le système SHALL suspendre la vidéo, afficher pendant la durée de veille configurée (1 minute par défaut) la rotation de veille existante et reprendre la même vidéo à la position interrompue. Le temps lu sur plusieurs vidéos SHALL se cumuler durant un même créneau. Une modification de ces durées SHALL s'appliquer immédiatement à l'écran d'affichage ouvert, sans rechargement ni perte de la position de lecture, en tenant compte du temps déjà écoulé dans la phase en cours.

#### Scenario: Reprise après diaporama
- **WHEN** une vidéo longue a été lue pendant la durée d'extrait configurée
- **THEN** elle est mise en pause, la veille existante s'affiche pendant la durée de veille configurée et la vidéo reprend à son point d'arrêt

#### Scenario: Vidéo courte
- **WHEN** une vidéo se termine après trois minutes de lecture d'un créneau et que l'extrait est configuré à dix minutes
- **THEN** la vidéo suivante commence et le passage à la veille intervient après sept minutes supplémentaires de lecture effective

#### Scenario: Ordre des playlists
- **WHEN** la dernière vidéo d'une playlist active se termine
- **THEN** la lecture continue avec la première vidéo de la playlist active suivante, ou reboucle sur la première après la dernière

#### Scenario: Aucune playlist active
- **WHEN** aucune playlist active ne contient de vidéo lisible
- **THEN** la veille existante continue sans vidéo ni boucle de tentatives rapide

#### Scenario: Durée d'extrait modifiée pendant la lecture
- **WHEN** l'extrait passe de 10 à 15 minutes alors que 7 minutes ont été lues
- **THEN** la vidéo continue sans interruption et la veille intervient après 8 minutes supplémentaires de lecture effective

#### Scenario: Durée d'extrait réduite sous le temps écoulé
- **WHEN** l'extrait passe de 10 à 5 minutes alors que 7 minutes ont été lues
- **THEN** la vidéo est suspendue immédiatement et la veille s'affiche

#### Scenario: Durée de veille modifiée
- **WHEN** la durée de veille est modifiée pendant une veille entre deux extraits
- **THEN** la veille se termine selon la nouvelle durée en tenant compte du temps déjà écoulé

### Requirement: Interruption et position de lecture
Le système SHALL suspendre immédiatement la vidéo et son son lorsqu'une partie démarre et SHALL reprendre la position connue après le retour en veille. La position et le créneau SHALL survivre au remplacement HTMX du fragment, mais ne SHALL pas être persistés après rechargement complet ou redémarrage.

#### Scenario: Démarrage d'une partie
- **WHEN** une partie démarre pendant la lecture vidéo
- **THEN** la vidéo et son son s'arrêtent, l'affichage de partie prend priorité et la reprise conserve la position atteinte

#### Scenario: Fragment remplacé en veille
- **WHEN** l'état de veille change et que HTMX remplace le fragment d'affichage
- **THEN** la vidéo reprend à sa position connue sans réinitialiser indûment le créneau de lecture

#### Scenario: Rechargement complet
- **WHEN** la page est rechargée ou l'application redémarre
- **THEN** la lecture recommence au début de la première playlist active

### Requirement: Présentation et disponibilité des lecteurs
La vidéo SHALL occuper le viewport, sans QR ni décor de l'application superposé ; les fichiers locaux SHALL être recadrés si nécessaire. Le système SHALL utiliser le lecteur officiel pour YouTube et le conserver entièrement visible avec ses contrôles et ses publicités, en acceptant des bandes noires si nécessaire. Il SHALL activer le son lorsque le navigateur l'autorise. En cas de vidéo illisible, il SHALL essayer les autres vidéos puis revenir à la veille si aucune ne peut être lue. Un blocage du démarrage avec son SHALL être signalé avec une action explicite de démarrage.

#### Scenario: Vidéo locale plein écran
- **WHEN** le format de la vidéo locale diffère de celui de l'écran
- **THEN** la vidéo remplit le viewport par recadrage sans superposition du QR de lancement

#### Scenario: Lecture avec son bloquée
- **WHEN** le navigateur refuse le démarrage automatique avec son
- **THEN** l'utilisateur peut déclencher explicitement la lecture et la veille reste utilisable

#### Scenario: Lecteur YouTube et écran de formats différents
- **WHEN** le format du lecteur YouTube ne permet pas de remplir l'écran sans masquer une partie du lecteur
- **THEN** le lecteur reste entièrement visible avec des bandes noires si nécessaire

#### Scenario: Vidéo YouTube indisponible
- **WHEN** YouTube refuse l'intégration ou la vidéo ne peut pas être lue
- **THEN** la vidéo suivante est essayée et la veille reprend si aucune vidéo active n'est lisible

### Requirement: Configuration locale de l'upload
L'administration SHALL permettre de définir et conserver une adresse IPv4 privée et un port local valides pour la génération des commandes. Ces valeurs SHALL survivre aux redémarrages et rester propres à l'installation, hors ZIP de sauvegarde. La commande SHALL cibler directement cette adresse et ce port, sans passage par Cloudflare.

#### Scenario: Configuration persistante
- **WHEN** l'utilisateur enregistre une IP privée et un port valides puis redémarre l'application
- **THEN** la prochaine commande utilise ces valeurs

#### Scenario: Valeur invalide
- **WHEN** l'adresse n'est pas une IPv4 privée ou que le port est hors de 1 à 65535
- **THEN** l'enregistrement est refusé avec un message explicite

### Requirement: Téléversement local par jeton
L'administration SHALL générer une commande `curl` pour un seul fichier, avec un jeton aléatoire d'au moins 256 bits, stocké haché, expirant cinq minutes après émission pour démarrer et réservé atomiquement dès la première tentative. L'entrée HTTP locale dédiée SHALL accepter ce jeton sans JWT Cloudflare uniquement pour le dépôt autorisé, même si le transfert commencé dépasse l'expiration. Elle SHALL limiter le nombre de tentatives et les transferts concurrents et ne SHALL pas journaliser le jeton.

#### Scenario: Upload supérieur à 100 Mo
- **WHEN** un utilisateur lance la commande avant expiration depuis le réseau local pour une vidéo valide de plus de 100 Mo
- **THEN** le fichier est envoyé directement à l'entrée locale, écrit en flux et ajouté à la bibliothèque sans transiter par Cloudflare

#### Scenario: Jeton invalide, expiré ou réutilisé
- **WHEN** un envoi est lancé avec un jeton absent, invalide, expiré ou déjà réservé
- **THEN** il est refusé sans publication de fichier ni indication permettant d'identifier le motif précis

#### Scenario: Envois simultanés avec le même jeton
- **WHEN** deux envois utilisent simultanément le même jeton
- **THEN** au plus un envoi est autorisé

#### Scenario: Échec d'envoi
- **WHEN** le transfert échoue ou est interrompu
- **THEN** aucun fichier partiel n'est publié, les temporaires sont nettoyés et un nouveau jeton est nécessaire

### Requirement: Limites des fichiers locaux
Le système SHALL accepter les fichiers déclarés MP4 ou WebM sans inspecter ni valider leur contenu, appliquer une taille maximale configurable initialement fixée à 4 Gio, refuser les noms de fichiers dangereux et les dépôts dépassant les limites ou l'espace disponible. Le stockage et les contrôles SHALL rester bornés en mémoire. Les fichiers SHALL être servis sous le type vidéo déclaré avec `X-Content-Type-Options: nosniff` ; le téléchargement individuel SHALL utiliser `Content-Disposition: attachment`.

#### Scenario: Fichier trop volumineux
- **WHEN** un envoi dépasse la limite configurée
- **THEN** l'envoi est refusé sans publier de vidéo ni laisser de fichier partiel

#### Scenario: Contenu non lisible
- **WHEN** un fichier déclaré MP4 ou WebM contient des données que le navigateur ne peut pas lire
- **THEN** il est accepté sans analyse de contenu et le lecteur applique le repli prévu en cas de vidéo illisible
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
Le système SHALL suspendre immédiatement la vidéo et son son lorsqu'une partie passe en pause ou se termine, et SHALL reprendre la position connue (ou la vidéo suivante selon le réglage) au retour de la phase vidéo. Au démarrage d'une partie, la vidéo SHALL s'arrêter avec le fondu audio puis l'intermède de partie SHALL commencer. La position et le créneau SHALL survivre au remplacement HTMX du fragment, mais ne SHALL pas être persistés après rechargement complet ou redémarrage.

#### Scenario: Démarrage d'une partie
- **WHEN** une partie démarre pendant la lecture vidéo
- **THEN** la vidéo s'arrête avec le fondu audio, l'intermède débute par la confrontation et la reprise conserve la position atteinte

#### Scenario: Mise en pause d'une partie pendant une vidéo
- **WHEN** la partie est mise en pause pendant la lecture d'une vidéo
- **THEN** la vidéo et son son s'arrêtent, l'écran de pause prend priorité et la reprise conserve la position atteinte

#### Scenario: Fin de partie pendant une vidéo
- **WHEN** la partie se termine pendant la lecture d'une vidéo
- **THEN** la vidéo s'arrête, l'écran de victoire s'affiche, puis la veille reprend la lecture selon le réglage de reprise

#### Scenario: Fragment remplacé en veille
- **WHEN** l'état de veille change et que HTMX remplace le fragment d'affichage
- **THEN** la vidéo reprend à sa position connue sans réinitialiser indûment le créneau de lecture

#### Scenario: Fragment remplacé pendant une partie
- **WHEN** l'état de la partie change et que HTMX remplace le fragment d'affichage
- **THEN** la vidéo reprend à sa position connue sans réinitialiser indûment le créneau de lecture

#### Scenario: Rechargement complet
- **WHEN** la page est rechargée ou l'application redémarre
- **THEN** la lecture recommence au début de la première playlist active

### Requirement: Présentation et disponibilité des lecteurs
La vidéo SHALL occuper le viewport, sans décor de l'application superposé ; le seul élément superposé SHALL être le QR de fin de partie en surimpression pendant la phase vidéo d'une partie ; les fichiers locaux SHALL être recadrés si nécessaire. Le système SHALL utiliser le lecteur officiel pour YouTube et le conserver entièrement visible avec ses contrôles et ses publicités, en acceptant des bandes noires si nécessaire. Il SHALL activer le son lorsque le navigateur l'autorise, sous réserve du réglage du son pendant une partie. En cas de vidéo illisible, il SHALL essayer les autres vidéos puis revenir à la veille si aucune ne peut être lue. Un blocage du démarrage avec son SHALL être signalé avec une action explicite de démarrage.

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

#### Scenario: QR de fin de partie sur la vidéo
- **WHEN** la vidéo est lue pendant une partie et que le QR est en phase visible
- **THEN** il est superposé en bas à droite et le reste du lecteur demeure visible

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

### Requirement: Veille sans images pendant la diffusion vidéo
Lorsqu'au moins une playlist active contient une vidéo, la phase de veille entre deux extraits SHALL afficher uniquement les statistiques des dernières parties et le QR de lancement, sans image du diaporama. Si aucune vidéo n'est lisible, la veille SHALL revenir au diaporama d'images.

#### Scenario: Playlist active avec vidéos
- **WHEN** une playlist active contient une vidéo et que la phase de veille commence
- **THEN** l'écran affiche les dernières parties et le QR de lancement sans aucune image du diaporama

#### Scenario: Playlist active sans vidéo
- **WHEN** les playlists actives sont vides
- **THEN** la veille affiche le diaporama d'images existant

#### Scenario: Aucune vidéo lisible
- **WHEN** toutes les vidéos des playlists actives sont en erreur
- **THEN** la veille revient au diaporama d'images jusqu'à ce qu'une vidéo soit lue

#### Scenario: Aucun historique
- **WHEN** aucune partie n'a été jouée pendant la veille sans images
- **THEN** l'écran affiche le titre de l'application et le QR de lancement

### Requirement: Reprise ou vidéo suivante au retour
Le système SHALL appliquer le réglage de reprise au retour de la vidéo après la phase de veille ou après une partie, selon trois modes : « reprendre » reprend la vidéo interrompue à sa position (valeur par défaut) ; « suivante » abandonne la vidéo interrompue et lit la suivante de la playlist depuis son début ; « tour de playlist » lit la suivante et mémorise la position de chaque vidéo interrompue, chaque vidéo reprenant à sa position mémorisée quand le tour de playlist revient sur elle. En mode « tour de playlist », la position SHALL être mémorisée par entrée de playlist (une même vidéo présente dans deux playlists a deux positions distinctes) à chaque interruption par la fin d'un extrait, le début, la pause ou la fin d'une partie. Une vidéo terminée ou en erreur SHALL être effacée de la mémoire et repartir du début au tour suivant. Le saut manuel à la vidéo suivante ne SHALL mémoriser aucune position. La mémoire SHALL survivre au remplacement HTMX du fragment mais pas à un rechargement complet.

#### Scenario: Reprendre
- **WHEN** le réglage vaut « reprendre » et qu'une vidéo interrompue à 4 min 30 revient
- **THEN** elle reprend à 4 min 30

#### Scenario: Vidéo suivante après la veille
- **WHEN** le réglage vaut « suivante » et que la phase de veille se termine
- **THEN** la vidéo suivante de la playlist démarre depuis son début

#### Scenario: Vidéo suivante après une partie
- **WHEN** le réglage vaut « suivante » et qu'une partie se termine
- **THEN** la vidéo suivante de la playlist démarre depuis son début

#### Scenario: Fin de playlist
- **WHEN** la vidéo interrompue est la dernière de la dernière playlist active et que le réglage vaut « suivante »
- **THEN** la lecture continue avec la première vidéo de la première playlist active

#### Scenario: Tour de playlist à deux vidéos
- **WHEN** le réglage vaut « tour de playlist », que la première vidéo est interrompue à 3 minutes, que la seconde joue 3 minutes puis est interrompue
- **THEN** la première vidéo reprend à 3 minutes, puis la seconde reprend à 3 minutes au tour suivant

#### Scenario: Tour de playlist après une partie
- **WHEN** le réglage vaut « tour de playlist » et qu'une partie interrompt une vidéo à 2 minutes
- **THEN** la vidéo suivante démarre et la vidéo interrompue reprend à 2 minutes quand le tour revient sur elle

#### Scenario: Vidéo terminée
- **WHEN** le réglage vaut « tour de playlist » et qu'une vidéo est lue jusqu'à sa fin
- **THEN** elle repart de 0 au tour suivant

#### Scenario: Saut manuel
- **WHEN** le réglage vaut « tour de playlist » et que l'utilisateur appuie sur la barre d'espace pendant une vidéo
- **THEN** aucune position n'est mémorisée pour la vidéo quittée et elle repart de 0 au tour suivant

#### Scenario: Même vidéo dans deux playlists
- **WHEN** la même vidéo figure dans deux playlists actives et est interrompue à des positions différentes
- **THEN** chaque entrée reprend à sa propre position

#### Scenario: Playlist d'une seule vidéo
- **WHEN** le réglage vaut « tour de playlist » et que la playlist active ne contient qu'une vidéo interrompue à 3 minutes
- **THEN** elle reprend à 3 minutes

#### Scenario: Rechargement complet
- **WHEN** la page d'affichage est rechargée en mode « tour de playlist »
- **THEN** les positions mémorisées sont perdues et la lecture recommence au début de la première playlist active

### Requirement: Passage à la vidéo suivante au clavier
En mode affichage, pendant la phase de lecture vidéo, en veille comme pendant une partie, la barre d'espace SHALL passer à la vidéo suivante de la playlist. La touche SHALL être sans effet en dehors de la phase vidéo, y compris pendant l'intermède, la pause, la victoire ou la phase de veille, et ne SHALL ni faire défiler la page ni mettre la vidéo en pause.

#### Scenario: Espace pendant une vidéo
- **WHEN** une vidéo est en lecture, en veille ou pendant une partie, et que l'utilisateur appuie sur la barre d'espace
- **THEN** la vidéo suivante de la playlist démarre

#### Scenario: Espace en dehors de la phase vidéo
- **WHEN** l'intermède de partie, la pause, la victoire ou la phase de veille est affichée et que l'utilisateur appuie sur la barre d'espace
- **THEN** rien ne change

#### Scenario: Appuis répétés
- **WHEN** l'utilisateur appuie plusieurs fois sur la barre d'espace pendant la recherche de la vidéo suivante
- **THEN** un seul passage à la vidéo suivante est effectué

#### Scenario: Lecteur YouTube actif
- **WHEN** le focus est dans le lecteur YouTube et que l'utilisateur appuie sur la barre d'espace
- **THEN** la vidéo suivante démarre et le lecteur ne bascule pas en pause

### Requirement: Fondu audio des vidéos
Le système SHALL appliquer un fondu audio progressif du volume du lecteur, pour les vidéos locales et YouTube, à l'ouverture de chaque vidéo et avant chaque coupure : fin d'extrait, fin naturelle de la vidéo, début de partie, pause et fin de partie. La durée du fondu SHALL être celle du réglage ; la valeur 0 SHALL désactiver le fondu. Le volume SHALL être rétabli au démarrage suivant. Lorsque la lecture est muette, le fondu SHALL être sans objet.

#### Scenario: Fondu d'ouverture
- **WHEN** une vidéo démarre et que la durée de fondu est de 2 secondes
- **THEN** le volume monte progressivement de zéro au volume nominal pendant 2 secondes

#### Scenario: Fondu avant la fin d'un extrait
- **WHEN** la fin de l'extrait approche à moins de la durée du fondu
- **THEN** le volume décroît jusqu'à zéro, puis la vidéo est suspendue à l'échéance

#### Scenario: Fondu avant la fin de la vidéo
- **WHEN** il reste à une vidéo moins que la durée du fondu
- **THEN** le volume décroît jusqu'à zéro avant la vidéo suivante

#### Scenario: Début de partie
- **WHEN** une partie démarre pendant la lecture d'une vidéo
- **THEN** le volume décroît jusqu'à zéro pendant la durée du fondu puis l'intermède de partie remplace la vidéo

#### Scenario: Pause ou fin de partie
- **WHEN** la partie est mise en pause ou se termine pendant la lecture d'une vidéo
- **THEN** le volume décroît jusqu'à zéro pendant la durée du fondu puis l'écran de pause ou de victoire remplace la vidéo

#### Scenario: Fondu désactivé
- **WHEN** la durée du fondu vaut 0
- **THEN** les coupures et démarrages restent immédiats

#### Scenario: Volume non modifiable
- **WHEN** le navigateur ne permet pas de modifier le volume du lecteur
- **THEN** la lecture fonctionne sans fondu

#### Scenario: Lecture muette en partie
- **WHEN** le son est désactivé pendant une partie
- **THEN** aucun fondu audio n'est appliqué

### Requirement: Lecture des playlists pendant une partie
Pendant une partie « en cours », le système SHALL diffuser les playlists actives selon le cycle : extrait vidéo (durée d'extrait de partie, 10 minutes par défaut), puis intermède de N tours complets de la rotation de partie (N réglé, 2 par défaut), puis reprise de la vidéo. La vidéo courante et sa position SHALL être partagées avec la veille : une vidéo interrompue par le début ou la fin d'une partie SHALL reprendre selon le réglage « reprendre / suivante », quel que soit le contexte (veille ou partie) de l'interruption. Les durées de phase SHALL être celles du contexte courant. Un tour SHALL être la séquence complète des vues non vides de la rotation de partie, à dix secondes par vue. Une modification des réglages SHALL s'appliquer à l'écran ouvert sans rechargement ni perte de position, en tenant compte du temps déjà écoulé dans la phase en cours. Sans vidéo lisible dans les playlists actives, la rotation de partie existante SHALL rester inchangée.

#### Scenario: Début de partie pendant une vidéo
- **WHEN** une partie démarre pendant la lecture d'une vidéo et que le fondu audio est de 2 secondes
- **THEN** le volume décroît puis la vidéo est suspendue et l'intermède débute immédiatement par la confrontation

#### Scenario: Cycle en partie
- **WHEN** une partie est en cours, l'extrait de partie est de 10 minutes et l'intermède de 2 tours
- **THEN** la vidéo est lue 10 minutes, la rotation de partie accomplit deux tours complets, puis la vidéo reprend

#### Scenario: Intermède terminé au milieu d'un tour
- **WHEN** le réglage vaut 2 tours et que le second tour n'est pas terminé
- **THEN** la vidéo ne reprend qu'à la fin de ce second tour

#### Scenario: Historiques vides
- **WHEN** aucune partie terminée n'existe
- **THEN** un tour se réduit à la confrontation, et l'intermède dure autant de tours que réglé

#### Scenario: Mémoire partagée avec la veille
- **WHEN** une vidéo lue en veille est interrompue à 4 min 30 par le début d'une partie, et que le réglage vaut « reprendre »
- **THEN** elle reprend à 4 min 30 au premier retour de la phase vidéo

#### Scenario: Durées propres à la partie
- **WHEN** l'extrait de veille vaut 10 minutes et l'extrait de partie 5 minutes
- **THEN** la vidéo est suspendue après 10 minutes en veille et après 5 minutes en partie

#### Scenario: Modification pendant la lecture
- **WHEN** l'extrait de partie passe de 10 à 15 minutes alors que 7 minutes ont été lues
- **THEN** la vidéo continue sans interruption et l'intermède intervient après 8 minutes supplémentaires de lecture effective

#### Scenario: Aucune vidéo lisible
- **WHEN** aucune playlist active ne contient de vidéo lisible
- **THEN** la rotation de partie reste affichée avec ses images du diaporama

### Requirement: Son des vidéos pendant une partie
Le système SHALL lire les vidéos avec le son pendant une partie uniquement si le réglage « son pendant une partie » est activé (désactivé par défaut) ; sinon, la lecture SHALL être muette pour les vidéos locales et YouTube, sans bouton de démarrage avec son. La veille SHALL conserver son comportement actuel. Un changement du réglage SHALL s'appliquer à l'écran ouvert sans rechargement.

#### Scenario: Son désactivé
- **WHEN** une partie est en cours, le réglage est désactivé et une vidéo est lue
- **THEN** la vidéo est lue sans son et aucun bouton de démarrage n'est demandé

#### Scenario: Son activé
- **WHEN** le réglage est activé et que le navigateur autorise le son
- **THEN** la vidéo est lue avec son et le fondu audio s'applique

#### Scenario: Son bloqué par le navigateur
- **WHEN** le réglage est activé et que le navigateur refuse le démarrage avec son
- **THEN** l'action explicite de démarrage existante est proposée

#### Scenario: Veille
- **WHEN** aucune partie n'est en cours
- **THEN** le son suit le comportement existant de la veille, indépendamment du réglage

### Requirement: QR de fin de partie en surimpression clignotant
Pendant la phase vidéo d'une partie « en cours », le système SHALL afficher en surimpression, dans le coin inférieur droit, le QR de fin de partie existant sur un fond blanc avec marge, de façon intermittente : visible pendant la durée « visible » (5 secondes par défaut), puis masqué pendant la durée « cachée » (15 secondes par défaut), en recommençant par la phase visible au début de la phase vidéo. Une durée cachée à 0 SHALL le rendre visible en permanence. Son côté SHALL être la valeur du réglage de taille en pourcentage de la plus petite dimension de l'écran (20 par défaut). Le QR masqué SHALL ne pas être exposé aux technologies d'assistance ni scannable. Le QR SHALL encoder le même lien que celui de la rotation, sans nouveau token, et ne SHALL apparaître ni en veille, ni pendant l'intermède (où le QR de la rotation est visible), ni en pause. Un changement de réglage SHALL s'appliquer sans rechargement. Les transitions SHALL n'animer que `opacity` et SHALL être instantanées sous `prefers-reduced-motion: reduce`.

#### Scenario: Clignotement
- **WHEN** la vidéo est lue pendant une partie avec les durées par défaut
- **THEN** le QR est visible 5 secondes, caché 15 secondes, puis de nouveau visible

#### Scenario: Visible au début de la phase vidéo
- **WHEN** la vidéo démarre ou reprend après un intermède
- **THEN** le QR est visible dès le début de la phase

#### Scenario: Toujours visible
- **WHEN** la durée cachée vaut 0
- **THEN** le QR reste visible pendant toute la phase vidéo

#### Scenario: Taille adaptée à l'écran
- **WHEN** le réglage de taille vaut 22 sur une tablette de 10 pouces
- **THEN** le côté du QR vaut 22 % de la plus petite dimension de l'écran, quelle que soit l'orientation

#### Scenario: Pas de QR en dehors de la phase vidéo d'une partie
- **WHEN** l'écran est en veille, en intermède de partie, en pause ou en victoire
- **THEN** aucun QR en surimpression n'est affiché

#### Scenario: Fin de partie via le QR en surimpression
- **WHEN** un invité scanne le QR visible pendant la vidéo et désigne le gagnant
- **THEN** la partie se termine selon les règles du token de fin de partie existantes

### Requirement: Fondu visuel des vidéos
Le système SHALL faire apparaître et disparaître l'image des lecteurs vidéo (fichiers locaux et YouTube) en fondu d'opacité, aux mêmes moments et sur la même durée que le fondu audio : ouverture de chaque vidéo, fin d'extrait, fin naturelle, début, pause et fin de partie. La durée SHALL être celle du réglage de fondu ; la valeur 0 SHALL désactiver le fondu visuel. Le fondu SHALL partir du fond de la zone vidéo sans laisser apparaître l'écran de veille ou de partie. Un blocage du démarrage avec son SHALL laisser le bouton de démarrage visible. Le saut manuel à la vidéo suivante SHALL rester une coupure franche en sortie, la vidéo suivante apparaissant en fondu. Le fondu visuel SHALL être désactivé si le navigateur demande la réduction des animations.

#### Scenario: Fondu d'ouverture
- **WHEN** une vidéo démarre et que la durée de fondu est de 2 secondes
- **THEN** l'image passe de transparente à opaque en 2 secondes, en même temps que le volume

#### Scenario: Fondu avant la fin d'un extrait
- **WHEN** la fin de l'extrait approche à moins de la durée du fondu
- **THEN** l'image devient progressivement transparente en même temps que le volume décroît

#### Scenario: Début de partie
- **WHEN** une partie démarre pendant la lecture d'une vidéo
- **THEN** l'image s'efface pendant la durée du fondu puis l'intermède de partie remplace la vidéo

#### Scenario: Fondu désactivé
- **WHEN** la durée du fondu vaut 0
- **THEN** l'image apparaît et disparaît immédiatement

#### Scenario: Lecture muette en partie
- **WHEN** le son est désactivé pendant une partie
- **THEN** aucun fondu visuel n'est appliqué

#### Scenario: Lecture bloquée
- **WHEN** le navigateur refuse le démarrage automatique avec son
- **THEN** le bouton de démarrage reste visible

#### Scenario: Saut manuel
- **WHEN** l'utilisateur appuie sur la barre d'espace pendant une vidéo
- **THEN** la vidéo quittée disparaît sans fondu et la suivante apparaît en fondu

#### Scenario: Réduction des animations
- **WHEN** le navigateur demande la réduction des animations
- **THEN** l'image n'est pas modifiée par le fondu

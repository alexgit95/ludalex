## Context

La veille actuelle est pilotée dans le navigateur, alterne images et galerie et remplace son fragment HTMX lorsque l'état change. L'application publique en production exige Cloudflare Access, sauf `/fin/**`. Le ZIP de sauvegarde exclut déjà les secrets et la configuration ; la restauration remplace les données et images après validation. Les fichiers vidéo peuvent dépasser la limite de requête Cloudflare et ne doivent pas encombrer le ZIP.

## Goals / Non-Goals

**Goals:**

- Organiser une bibliothèque et plusieurs playlists mixtes, puis les jouer en veille avec son, reprise et écran rempli.
- Importer les gros fichiers en flux par `curl` sur le réseau local, avec un jeton délivré par l'administration authentifiée et sans modification Cloudflare.
- Supprimer playlists et fichiers vidéo après restauration réussie, tout en préservant l'atomicité et les autres données en cas d'échec.

**Non-Goals:**

- Contourner les publicités, les restrictions de YouTube ou les politiques de lecture automatique du navigateur.
- Synchroniser la position entre plusieurs écrans ou la conserver après redémarrage ou rechargement complet.
- Inclure les vidéos ou playlists dans les sauvegardes, transcoder les vidéos ou télécharger les vidéos YouTube.

## Decisions

### Bibliothèque et playlists

Persister les métadonnées des vidéos et playlists, leur ordre, leur activation et les occurrences ordonnées ; une vidéo peut figurer dans plusieurs playlists. Stocker les fichiers locaux sur un volume dédié sous des noms générés, indépendants du nom reçu. L'administration gère création, suppression, ordre, activation et téléchargement individuel ; la suppression d'une vidéo référencée exige une confirmation et retire ses occurrences. La lecture active parcourt chaque playlist entièrement, puis la suivante et boucle ; les playlists vides ou désactivées sont ignorées.

Pour une première version, accepter les fichiers déclarés MP4 et WebM sans inspection ni validation de leur contenu ; le navigateur cible doit pouvoir les décoder. La limite initiale est de 4 Gio par fichier, configurable, supérieure à 100 Mo ; refuser avant publication si la limite ou l'espace disponible est dépassé. La lecture locale utilise des réponses HTTP permettant les requêtes de plage, sous le type vidéo déclaré avec `X-Content-Type-Options: nosniff`, et n'exige pas de charger un fichier entier en mémoire. Le téléchargement individuel utilise `Content-Disposition: attachment`. Les liens YouTube sont validés et normalisés par identifiant depuis des hôtes autorisés ; aucun téléchargement ni appel serveur vers une URL arbitraire saisie n'est nécessaire.

### Rotation et reprise

Un orchestrateur de page conserve en mémoire l'identifiant de la vidéo, sa position et l'état de la rotation hors du fragment HTMX remplaçable. Il pilote le lecteur HTML vidéo local ou l'API intégrée YouTube. Seul le temps effectivement joué compte pour les dix minutes ; les changements de vidéo dans un créneau ne remettent pas le compteur à zéro. Après dix minutes, suspendre le lecteur et exécuter la rotation de veille existante pendant une minute, puis reprendre. Au démarrage d'une partie, suspendre immédiatement, y compris le son, et reprendre à la position connue après le retour en veille. Rechargement complet ou redémarrage : repartir du début de la première playlist active.

Les lecteurs utilisent tout le viewport sans QR ni décor superposé pendant la vidéo. Pour les fichiers locaux, le recadrage couvre l'écran. Pour YouTube, afficher le lecteur officiel entier avec ses contrôles et ses publicités ; si nécessaire, accepter des bandes noires pour éviter de masquer une partie du lecteur. Repli vers la veille en cas de lecteur ou de liste indisponible, en essayant chaque vidéo au plus une fois par cycle d'erreur pour éviter une boucle rapide. Signaler un blocage de lecture automatique et proposer une action explicite pour démarrer avec son ; ne pas prétendre que le son automatique est garanti.

### Entrée d'upload locale distincte

L'administration ordinaire, protégée par JWT et CSRF, émet un jeton aléatoire d'au moins 256 bits, stocké uniquement sous forme d'empreinte, limité à une seule tentative de fichier, expirant après cinq minutes pour le démarrage et non réutilisable dès réservation atomique. Un transfert démarré peut se poursuivre après expiration ; une erreur ou une interruption exige un nouveau jeton. L'interface génère une commande `curl` avec l'adresse IPv4 privée et le port configurés, et un chemin de fichier à remplacer. Ne jamais journaliser le jeton ou l'URL de commande. L'IP et le port sont une configuration locale persistante, distincte des playlists et hors ZIP ; une restauration les conserve. Ce choix par défaut est à confirmer avant implémentation.

Utiliser une entrée HTTP distincte avec une surface réduite à la seule opération de dépôt ; ne pas publier l'ensemble des routes Spring sur le port local. La validation du jeton et l'écriture se font en flux vers un temporaire borné, puis publication atomique sans analyse du contenu vidéo. Rejeter les noms de chemin reçus, contenir les fichiers dans le volume dédié, nettoyer les temporaires après échec et redémarrage, limiter les transferts concurrents et le débit des tentatives. Les erreurs ne révèlent pas la validité détaillée des jetons. Prévoir des limites de taille, temps d'inactivité et espace disque.

La séparation de l'entrée et le filtrage réseau doivent être vérifiés au niveau du listener, de Docker et du pare-feu, et non déduits d'un header `X-Forwarded-*` fourni par le client. Le port local ne doit pas être publié sur Internet ni rendre `/fin/**` ou les autres routes accessibles. Aucun changement de règle Cloudflare n'est nécessaire. HTTP en clair sur le LAN est un risque explicitement accepté : une personne observant le trafic peut intercepter le jeton et la vidéo. Ne pas s'appuyer sur l'absence de TLS pour autoriser d'autres opérations.

### Sauvegarde et restauration

Exclure les données de bibliothèque et playlists, leurs jetons et les fichiers vidéo du ZIP. Avant confirmation, annoncer leur suppression irréversible et recommander le téléchargement individuel préalable. Coordonner la restauration avec les uploads et modifications vidéo. Après validation du ZIP, préparer les nouvelles images et mettre à l'écart les anciennes images et vidéos sur leurs volumes respectifs avant de modifier la base. Installer les nouvelles images avant le commit ; en cas d'échec précommit, retirer ces images et rétablir les fichiers déplacés. Supprimer les métadonnées vidéo dans la même transaction que l'import.

Le journal de restauration porte un identifiant commun aux deux volumes. Un manifeste conservé avant toute mutation et un indicateur de préparation permettent d'annuler même une opération partiellement effectuée. Un marqueur inscrit dans la même transaction que l'import indique si le commit a réussi : au redémarrage, sans marqueur, rétablir les fichiers précédents ; avec marqueur, terminer le nettoyage. La récupération s'exécute avant l'ouverture du port d'upload ; une récupération impossible empêche de poursuivre silencieusement. Après commit, un nettoyage échoué est repris ultérieurement sans annoncer à tort une restauration annulée. Les réglages génériques existants gardent leur fonctionnement ; la configuration locale IP/port est traitée séparément et conservée.

## Risks / Trade-offs

- [Exception de sécurité] → L'entrée sans JWT est limitée à un port et une opération dédiés, avec jeton à usage unique et pare-feu ; la règle de projet qui n'autorise actuellement que `/fin/**` doit être explicitement révisée avant implémentation.
- [Interception sur LAN] → HTTP est un choix de l'utilisateur ; jeton bref, usage unique et isolation réseau réduisent la fenêtre sans supprimer le risque.
- [Autoplay ou restrictions YouTube] → Informer l'utilisateur et prévoir activation manuelle ou retour en veille ; valider sur le navigateur et les vidéos réellement utilisés.
- [Différence de ratio YouTube] → Conserver le lecteur officiel entièrement visible et accepter des bandes noires si nécessaire.
- [Fichiers volumineux] → Flux bornés, contrôle de capacité, requêtes de plage, volume persistant, limites et nettoyage ; pas de transcodage sur Raspberry Pi.
- [Restauration et arrêt brutal] → Coordination des opérations, mise à l'écart et reprise du nettoyage ; tests de panne avant et après commit.

## Migration Plan

Avant déploiement, sauvegarder les données et les images, configurer un volume vidéo et une adresse/port locaux dédiés, puis limiter ce port au LAN par le pare-feu. Mettre à jour la politique de sécurité, le modèle de données et la documentation ; annoncer la suppression des vidéos lors des restaurations et incrémenter la version majeure. En cas de retour arrière, restaurer une sauvegarde antérieure et ne pas attendre de cette sauvegarde qu'elle rétablisse les vidéos ; conserver séparément les fichiers téléchargés individuellement.

## Open Questions

- Vérifier sur l'appareil cible Chromium le démarrage avec son et le lecteur YouTube entièrement visible.
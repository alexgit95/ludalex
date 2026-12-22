# Changelog

Format basé sur [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/). La version est identique dans le `pom.xml`.

## [14.2.0] - 2026-12-22

### Added
- Onglet Statistiques : navigation à trois vues (Globale, Par jeu, Par joueur) ; la vue globale est inchangée.
- Vue « Par jeu » (`/statistiques/jeux`) : recherche d'un jeu, champion(s), top 3 des joueurs, nombre de parties, score record et évolution des parties, avec les périodes de la vue globale. Requêtes agrégées dans `StatistiquesDetailRepository`, sans changement de schéma.
- Vue « Par joueur » (`/statistiques/joueurs`) : meilleurs jeux (victoires) et jeux les moins réussis (taux, seuil de parties des réglages), jeux compétitifs et coopératifs séparés, mêmes périodes. Cache PWA `ludalex-statique-14.2.0`.

## [14.1.0] - 2026-12-18

### Added
- Page Admin > Lieux (`/admin/lieux`) : liste des lieux distincts avec compteurs, fusion de plusieurs lieux vers un nom canonique avec aperçu et confirmation (CSRF), via une mise à jour groupée de `partie.lieu` (schéma inchangé) et invalidation du cache de statistiques.
- Filtres de la liste des parties par lieu exact et par « sans lieu », combinables avec le jeu et conservés dans la pagination ; lien depuis l'administration vers les parties sans lieu. Cache PWA `ludalex-statique-14.1.0`.

## [14.0.1] - 2026-12-18

### Changed
- Le classement « Meilleur jeu par joueur » ne prend plus en compte les jeux coopératifs. Le meilleur jeu est choisi par taux de victoire exact, puis nombre de parties jouées par le joueur, puis nom du jeu en ordre alphétique. Cache PWA `ludalex-statique-14.0.1`.

## [14.0.0] - 2026-12-08

### Added
- Suivi des jeux prêtés par des tiers, avec prêteur, dates de prêt et de retour, historique sur la fiche et statut dans le catalogue. Le lancement direct est bloqué après retour, sans empêcher la déclaration rétroactive de parties.
- Les jeux prêtés reçus sont exclus de la valeur, du prix moyen et des indicateurs d'achat et d'investissement de la ludothèque.
- Sauvegarde ZIP v5 incluant l'historique des prêts reçus et son compteur au manifeste.

### Changed
- Le tableau de bord distingue le total de jeux catalogués des jeux possédés utilisés pour les mesures monétaires. Cache PWA `ludalex-statique-14.0.0`.

### [BREAKING CHANGE]
- Les sauvegardes produites au format v5 ne peuvent pas être restaurées par les versions antérieures à 14.0.0. **Migration** : avant la mise à jour, conserver une sauvegarde v1 à v4 si un retour arrière est envisagé. Les nouvelles versions restaurent toujours les ZIP v1 à v4, mais ceux-ci ne contiennent pas l'historique des prêts reçus.

## [13.6.0] - 2026-12-02

### Added
- Fondu visuel des vidéos (locales et YouTube) : l'opacité des lecteurs suit la courbe du fondu audio (`fixerOpacite` dans `affichage-videos.js`), à l'ouverture et avant fin d'extrait, fin de vidéo, début, pause ou fin de partie. La zone garde son fond uni. Pas de fondu d'image si la durée vaut 0, en partie sans son ou avec `prefers-reduced-motion` ; le saut à la barre d'espace reste franc en sortie.

### Changed
- Réglage `VIDEO_FONDU_SECONDES` : libellé et explication « Fondu audio et vidéo » (clé et valeurs inchangées). Cache PWA `ludalex-statique-13.6.0`.

## [13.5.0] - 2026-12-02

### Added
- Mode de reprise vidéo « tour de playlist » (valeur 2 du réglage `VIDEO_REPRISE_SUIVANTE`) : la vidéo suivante démarre au retour de la veille ou d'une partie, et chaque vidéo reprend là où elle s'était arrêtée quand le tour de playlist revient sur elle. Positions mémorisées côté navigateur (`affichage-videos.js`), par entrée de playlist ; une vidéo terminée, en erreur ou sautée à la barre d'espace repart de 0 ; positions perdues au rechargement complet. YouTube reprend via `playerVars.start`.
- `ReglageCle.Choix` : réglage à liste de choix, affiché dans l'administration avec l'explication de chaque mode.

### Changed
- Réglage `VIDEO_REPRISE_SUIVANTE` : liste de choix 0 (reprendre), 1 (suivante), 2 (tour de playlist) à la place de la case à cocher ; les valeurs 0 et 1 déjà enregistrées gardent leur sens. `EtatAffichage.repriseSuivante` (booléen) devient `reprise` (`reprendre`, `suivante`, `tour`) et `data-reprise-suivante` devient `data-reprise`. Cache PWA `ludalex-statique-13.5.0`.

## [13.4.0] - 2026-12-01

### Added
- Tableau Statistiques : meilleur jeu par joueur selon son taux de victoire sur la période choisie, avec le ratio victoires/parties et les jeux ex æquo. Le minimum de parties configuré est appliqué séparément à chaque joueur et chaque jeu, et affiché dans le bloc.

## [13.3.0] - 2026-12-01

### Added
- Diffusion vidéo pendant une partie en cours : extrait vidéo, puis intermède de N tours complets de la rotation de partie (confrontation, historique du jeu, historique global), puis reprise. La vidéo courante et sa position sont partagées avec la veille ; les durées de phase sont propres au contexte (`affichage-videos.js` : contexte `veille`/`partie`, `RotationVideo.recommencerPhase`). Au démarrage d'une partie, fondu audio puis intermède immédiat ; pause et fin de partie interrompent la vidéo avec fondu.
- Réglages `PARTIE_VIDEO_EXTRAIT_MINUTES` (10, de 1 à 120), `PARTIE_INTERMEDE_TOURS` (2, de 1 à 10), `PARTIE_SON_ACTIF` (booléen, désactivé), `PARTIE_QR_TAILLE_POURCENT` (20, de 10 à 60), `PARTIE_QR_VISIBLE_SECONDES` (5, de 1 à 60) et `PARTIE_QR_CACHE_SECONDES` (15, de 0 à 300) ; ils sont exposés dans `EtatAffichage.ParametresPartie`, la signature `EN_COURS` et les `data-*` de `#rotation`, et s'appliquent à chaud.
- Petit QR de fin de partie en surimpression de la vidéo (même lien et même token que la rotation), clignotant, de taille réglable en `vmin` (`--taille-qr`, classes `qr-compact`/`qr-cache`).
- Lecture muette des vidéos pendant une partie sauf réglage de son activé ; la barre d'espace passe à la vidéo suivante aussi pendant la vidéo d'une partie.
- Administration des réglages : thèmes (Statistiques, Veille vidéo, Partie en cours), explication, unité, défaut et bornes pour chaque réglage, cases à cocher pour les réglages à deux états (`ReglageCle` : groupe, description, unité, booléen).

### Changed
- La rotation de partie n'affiche plus d'images du diaporama tant qu'une vidéo est lisible (repli sur les images sinon) ; elle repart de la confrontation à chaque intermède.
- Le réglage `VIDEO_REPRISE_SUIVANTE` est présenté comme une case à cocher (valeur stockée inchangée : 0 ou 1). Cache PWA `ludalex-statique-13.3.0`.

## [13.2.0] - 2026-11-30

### Added
- Veille sans images pendant la diffusion vidéo : si une playlist active contient une vidéo (`LecturePlaylistService.videosDisponibles`, `EtatAffichage.videosActives`), la pause entre deux extraits n'affiche que la galerie des dernières parties et le QR de lancement permanent (`affichage.js`, classe `stats-seules`) ; repli sur le diaporama si aucune vidéo n'est lisible (`data-repli-images`).
- Réglages `VIDEO_REPRISE_SUIVANTE` (0 reprendre, 1 vidéo suivante ; 0 par défaut) appliqué au retour après la veille ou une partie, et `VIDEO_FONDU_SECONDES` (2, de 0 à 10).
- La barre d'espace passe à la vidéo suivante pendant la lecture vidéo de l'écran Affichage.
- Fondu audio d'ouverture et de fermeture (vidéos locales et YouTube) : fin d'extrait, fin de vidéo et début de partie (remplacement HTMX différé de la durée du fondu).

### Changed
- La signature de veille et les attributs `data-` de `#veille-rotation` intègrent l'indicateur vidéo et les nouveaux réglages (application à chaud). Cache PWA `ludalex-statique-13.2.0`.

## [13.1.0] - 2026-11-30

### Added
- Réglages d'administration `VIDEO_EXTRAIT_MINUTES` (10, de 1 à 120) et `VIDEO_VEILLE_MINUTES` (1, de 1 à 60) pour le cycle vidéo de la veille ; ils sont inclus dans la sauvegarde et s'appliquent immédiatement à l'écran ouvert (signature de l'état de veille, `data-extrait-minutes`/`data-veille-minutes`, `RotationVideo.configurer`) en conservant le temps déjà écoulé.

### Changed
- Le classement des taux de victoire des joueurs est scindé en deux classements, jeux non coopératifs et jeux coopératifs, avec le même minimum de parties appliqué à chacun (`InstantaneStatistiques.Joueurs.classementCooperatif`, requête `joueursParType`). Cache PWA `ludalex-statique-13.1.0`.

## [13.0.0] - 2026-11-30

### Changed
- Restauration coordonnée des images, vidéos et données avec journal sur les volumes, marqueur transactionnel et reprise après interruption ; les accès sont bloqués pendant le remplacement.

### [BREAKING CHANGE]
- Ajout de la table `journal_restauration` et nécessité de conserver les volumes d'images et de vidéos pour la reprise. **Migration** : sauvegarder la base et les deux volumes avant déploiement ; Hibernate crée la table. En cas d'échec de récupération, réparer l'accès aux volumes puis redémarrer.

## [12.0.0] - 2026-11-30

### Changed
- Une restauration réussie supprime les vidéos, playlists et jetons d'upload existants ; l'adresse locale est conservée et l'administration avertit avant confirmation.

### [BREAKING CHANGE]
- Les playlists et vidéos ne sont pas restaurées depuis le ZIP. **Migration** : télécharger les vidéos individuellement avant toute restauration et conserver séparément leur organisation.

## [11.3.0] - 2026-11-30

### Changed
- Les vidéos, playlists, jetons et la configuration locale d'upload sont explicitement exclus du ZIP ; les réglages génériques restent exportés.

## [11.2.0] - 2026-11-30

### Changed
- La position et le temps de lecture survivent aux remplacements HTMX et aux interruptions par une partie ; les lecteurs sont suspendus hors veille. Cache PWA `ludalex-statique-11.2.0`.

## [11.1.0] - 2026-11-30

### Added
- Lecteurs plein écran pour vidéos locales et YouTube, avec son lorsque le navigateur l'autorise, démarrage manuel et repli pour une vidéo indisponible.

## [11.0.0] - 2026-11-30

### Added
- Diffusion paginée des playlists actives en veille : dix minutes de lecture effective alternent avec une minute de diaporama.

### [BREAKING CHANGE]
- Une playlist active interrompt désormais la veille existante pour diffuser ses vidéos. **Migration** : désactiver les playlists pour conserver uniquement le diaporama ; vérifier le son et YouTube sur l'écran Chromium cible.

## [10.0.0] - 2026-11-30

### Added
- Volume Docker dédié aux vidéos et au réglage local ; port d'upload lié à localhost et désactivé par défaut dans les deux stacks.

### [BREAKING CHANGE]
- Nouvelle configuration d'upload LAN et nouveau volume persistant. **Migration** : sauvegarder la base et les volumes, définir explicitement l'IP LAN et le port, activer l'entrée et filtrer le port Docker avant utilisation ; aucune modification Cloudflare n'est requise.

## [9.1.0] - 2026-11-30

### Added
- Dépôt vidéo en flux limité en taille et en espace, avec délai d'inactivité, concurrence bornée, publication atomique et nettoyage des fichiers partiels ; test de transfert de 101 Mio.

## [9.0.0] - 2026-11-30

### Added
- Entrée HTTP dédiée, désactivée par défaut, réservée au dépôt vidéo par jeton à usage unique ; aucune route applicative ou de fin de partie n'y est exposée.

### [BREAKING CHANGE]
- Nouvelle exception d'accès local sans JWT Cloudflare pour le seul dépôt vidéo. **Migration** : n'activer cette entrée qu'après isolation du port sur le réseau local et vérification du pare-feu ; aucun changement Cloudflare n'est nécessaire.

## [8.1.0] - 2026-11-30

### Added
- Administration : configuration persistante de l'IP et du port locaux et génération protégée d'une commande `curl.exe` avec jeton à usage unique ; le port de réception reste à implémenter.

## [8.0.0] - 2026-11-30

### Added
- Configuration persistante de l'IP privée et du port d'upload, génération de jetons hachés à durée limitée et réservation atomique à usage unique ; l'interface d'émission et l'entrée locale restent en cours de réalisation.

### [BREAKING CHANGE]
- Ajout de la table des jetons de dépôt vidéo, exclue des sauvegardes. **Migration** : sauvegarder la base avant déploiement ; Hibernate crée la nouvelle table.

## [7.3.0] - 2026-11-30

### Added
- Administration paginée des playlists et de la bibliothèque : création, activation, ordre, ajout de liens YouTube, disponibilité et suppressions confirmées, avec protection CSRF et Cloudflare Access.

## [7.2.0] - 2026-11-30

### Added
- Vidéos locales : stockage borné sans analyse du contenu, lecture avec plages HTTP et téléchargement individuel protégé, avec nettoyage des fichiers partiels et en-tête `nosniff`.

## [7.1.0] - 2026-11-30

### Added
- Services de gestion des playlists et des vidéos locales ou YouTube : ordre, activation, validation des liens et suppression confirmée des références, avec suppression du fichier après commit.
- Stockage vidéo en flux borné et nettoyage des fichiers temporaires, sans analyse du contenu ; interface d'administration et lecture encore en cours de réalisation.

## [7.0.0] - 2026-11-30

### Added
- Modèle persistant des vidéos et playlists ordonnées, avec partage des vidéos entre playlists ; ces données sont exclues des exports ZIP.

### [BREAKING CHANGE]
- Le schéma ajoute les tables vidéo et playlist. **Migration** : sauvegarder la base avant déploiement ; Hibernate crée les nouvelles tables. La gestion et la lecture des vidéos restent en cours de réalisation.
## [6.0.0] - 2026-11-18

### Added
- Veille : galerie des cinq dernières parties, insérée aléatoirement après 2 à 5 images, et QR de lancement sur une image sur deux. Le QR ouvre `/parties/direct`, protégé par Cloudflare Access en production et CSRF pour le lancement.
- Podium : scores au format `4V`, alternative accessible et lauriers autour de la première place.

### Changed
- En portrait, la vue du jeu empile podium, trois dernières parties et QR de fin ; en paysage, elle conserve cinq parties. La galerie partagée présente les cinq derniers résultats sous forme de médaillons avec les gagnants et les résultats coopératifs.
- La veille actualise ses résultats après modification des données ; cache statique PWA `ludalex-statique-6.0.0`.

### [BREAKING CHANGE]
- La veille affiche désormais la galerie et un QR de lancement, et la vue portrait du jeu est limitée à trois parties au lieu de cinq. **Migration** : reconstruire et redéployer l'image Docker ; le téléphone doit pouvoir joindre l'origine publique et disposer d'un accès Cloudflare en production. Aucun bypass Cloudflare supplémentaire ni changement de schéma ou de sauvegarde n'est nécessaire.

## [5.0.0] - 2026-11-18

### Added
- Écran Affichage : historiques récents du jeu et tous jeux, et podium des trois premiers rangs par nombre de victoires avec égalités, trois joueurs visibles au maximum par rang, compteur des autres ex æquo, révélation progressive et respect du mouvement réduit.
- Chargement borné des parties, participations en lot et classement agrégé ; actualisation après modification des données sans recalcul à chaque interrogation.

### Changed
- Pendant une partie, rotation de vues de 10 secondes avec images intercalées et QR de fin de partie toujours visible ; cache statique PWA `ludalex-statique-5.0.0`.
- Le diaporama sélectionne les fichiers `portrait_` en portrait et les autres en paysage, avec fond LUDALEX en l'absence d'image adaptée.

### [BREAKING CHANGE]
- L'écran VS n'est plus permanent pendant une partie et les images `portrait_` ne sont plus affichées en paysage. **Migration** : préfixer les images destinées au portrait par `portrait_`, conserver les autres pour le paysage et reconstruire l'image Docker. Aucun changement de schéma ni de sauvegarde.

## [4.0.0] - 2026-11-13

### Added
- Admin > Copies des images distantes : bandeau d'état de la récupération (active ou en pause) et bouton **Activer / Mettre en pause** (`POST /admin/images/activer` et `/admin/images/pause`, CSRF et Cloudflare Access en prod, idempotents, suivi HTMX actualisé).
- Propriété `ludalex.images.copies.demarrage-actif` (défaut `false`, variable Docker `LUDALEX_IMAGES_COPIES_DEMARRAGE_ACTIF`, ajoutée aux fichiers compose et à `.env.example`) pour démarrer actif ; `EtatCopies`, interrupteur en mémoire.
- Tests : démarrage en pause ou actif, aucun téléchargement ni tentative en pause, inscription des nouvelles références pendant la pause, reprise avec échéances passées, pause laissant finir le téléchargement en cours, commandes répétées, CSRF, JWT exigé en `prod`, page « désactivé par la configuration ».

### Changed
- Le téléchargement des copies est **en pause à chaque démarrage** et n'est pas mémorisé : un redémarrage remet en pause. L'inscription des références, la purge des orphelins et le nettoyage local continuent ; les copies restent « en attente » sans accès réseau ni tentative consommée.
- La mise en pause laisse finir le téléchargement déjà commencé sans en démarrer d'autre ; la pause évite aussi la lecture en base chaque seconde. L'affichage des images est inchangé.
- Si `ludalex.images.copies.actif=false`, la page d'administration l'indique sans proposer de bouton. Cache statique PWA `ludalex-statique-4.0.0`.

### [BREAKING CHANGE]
- Comportement fonctionnel : après mise à jour, plus aucune image n'est téléchargée tant que la récupération n'est pas activée. **Migration** : cliquer sur « Activer la récupération » dans Admin > Copies des images distantes, ou définir `LUDALEX_IMAGES_COPIES_DEMARRAGE_ACTIF=true` (variable Docker) pour retrouver l'ancien comportement. Aucun changement de base, de volume ni de format de sauvegarde.

## [3.0.0] - 2026-11-13

### Added
- Onglet **Statistiques** (`/statistiques`) : tableau de bord global en chiffres et diagrammes SVG/CSS rendus côté serveur (barres, anneaux, calendrier de chaleur, courbes, tableaux de données accessibles), sans JavaScript ni dépendance supplémentaire, aux couleurs de la charte. Périodes : 30 jours, 12 mois (défaut), année civile, tout l'historique ; blocs chargés en HTMX à partir d'un même instantané.
- Contenu : chiffres clés (parties et évolution, jeux joués, joueurs actifs, ludothèque, valeur, prêts, série de semaines), activité (par mois, par jour de semaine, calendrier, cumul, lieux), jeux (plus joués, plus gagnés coopératifs, jamais joués, dormants, coopératif/compétitif, taux de victoire coopératif et jeu le plus difficile, variantes, coût par partie), joueurs (classement, parties, jeux différents, records de score, duos), ludothèque (achats, investissement cumulé, plus chers, qualité des données), prêts (par mois, emprunteurs, durée moyenne, en cours et longs). Les joueurs anonymisés comptent dans les totaux mais sont exclus des classements nominatifs.
- Cache en mémoire de 10 minutes par période (`ludalex.statistiques.cache-ttl`), un seul calcul à la fois, vidé après le commit de toute écriture (écouteur JPA `ChangementDonnees` sur jeux, joueurs, prêts, parties, participations, équipes et réglages, signal explicite à la restauration) : aucun bouton d'actualisation.
- Admin > **Réglages** (`/admin/reglages`) : seuils des statistiques modifiables et rétablissables (jeu dormant 6 mois, classement 5 parties minimum, prêt long 30 jours), validés et protégés par CSRF et Cloudflare Access ; table générique `reglage` (clé/valeur, catalogue `ReglageCle`).
- Index `partie(date_partie, statut)` ; `docs/database.puml` mis à jour.
- Tests : périodes, géométrie des diagrammes, cache (expiration, concurrence, invalidation pendant calcul), invalidation par chaque chemin d'écriture et après commit seulement, requêtes sur H2 et SQLite, nombre de requêtes constant, rendu des blocs (échappement, aucune ressource externe), réglages, JWT exigé en `prod`.

### Changed
- Le ZIP de sauvegarde passe au format v4 : `donnees/reglages.json` (tous les réglages présents en base) et compteur `reglages` au manifeste ; la restauration accepte les formats v1 à v4, les réglages revenant aux valeurs par défaut pour v1 à v3, et refuse avant toute suppression une clé inconnue, une valeur invalide, un doublon ou un compteur incohérent.
- Navigation principale et menu burger : lien « Statistiques » ; cache statique PWA `ludalex-statique-3.0.0`.

### [BREAKING CHANGE]
- Les archives v4 ne peuvent pas être restaurées par les versions précédentes. **Migration** : sauvegarder la base et le volume avant mise à jour ; Hibernate ajoute la table `reglage` sans migration de données. Pour revenir à une ancienne version, utiliser un ZIP v1 à v3 pris avant la mise à jour, pas un ZIP v4.

## [2.0.0] - 2026-11-13

### Added
- Copie locale automatique des images par URL des jeux et des joueurs (avatar et victoire), y compris les URL existantes : collecte par lots, téléchargement unique à la fois, protection SSRF, limite de 2 Mo, validation du contenu et écriture en flux sur le volume persistant.
- Table `copie_image` : copie partagée par URL exacte, état durable, échéances et trois tentatives au maximum ; reprise après redémarrage, nettoyage des copies orphelines et relance des échecs.
- Admin > Copies des images distantes (`/admin/images`) : compteurs, stockage occupé, références paginées, erreurs, dates et relances protégées par CSRF et Cloudflare Access en prod, actualisation HTMX.

### Changed
- Images : priorité à l'URL distante, puis copie locale sur toute erreur de chargement d'image, puis secours terminal sans boucle ; fragments HTMX, aperçus et écran Affichage inclus. Aucune interception des autres ressources.
- ZIP v3 : associations URL/copie et fichiers disponibles dédupliqués, lecture des ZIP v1/v2 conservée ; coordination avec les publications du worker pendant les sauvegardes et restaurations.
- Cache statique PWA `ludalex-statique-2.0.0` ; modèle PlantUML, documentation et tests mis à jour.

### [BREAKING CHANGE]
- Les images par URL sont désormais copiées sur le volume ; prévoir l'espace disque et conserver `/data/images` avec la base lors d'un redéploiement.
- Les ZIP v3 nécessitent LUDALEX 2.0.0 ou ultérieur. **Migration** : sauvegarder la base et le volume avant mise à jour ; Hibernate ajoute la table et la collecte démarre automatiquement. Les ZIP v1/v2 restent restaurables. Pour revenir à une ancienne version, utiliser les données, le volume et un ZIP du format accepté sauvegardés avant mise à jour, pas un ZIP v3.

## [1.0.0] - 2026-11-13

### Added
- Jeux : indicateur de campagnes, enquêtes ou versions; chaque partie peut conserver un libellé libre affiché dans l'historique, y compris pour les parties lancées en direct.

### Changed
- Le ZIP de sauvegarde passe au format v2 et transporte l'indicateur du jeu et la variante de chaque partie. La restauration continue d'accepter les archives v1.

### [BREAKING CHANGE]
- Les archives v2 ne peuvent pas être restaurées par les versions précédentes de l'application. **Migration** : mettre à jour vers la version 1.0.0 ou ultérieure avant de restaurer un ZIP v2; conserver un ZIP v1 pour revenir à une ancienne version.

## [0.13.3] - 2026-11-13

### Added
- Page Admin : affichage de la version du POM et des 7 premiers caractères du SHA de commit lorsqu'il est disponible; en exécution locale sans SHA, la version seule est affichée.

## [0.13.2] - 2026-11-13

### Changed
- La route `/` ouvre directement la ludothèque en redirigeant vers `/jeux`; le lancement PWA et le logo continuent d'utiliser `/`.

### Fixed
- Ludothèque : le titre, le bouton « Ajouter un jeu » et le message d'absence de jeux sont alignés sur le bord gauche de la grille centrée, sur petits et grands écrans.

## [0.13.0] - 2026-11-13

### Added
- Écran Affichage, partie en cours : cartouche « VS » (épées croisées en SVG, pulsation de 4 % sur 2,8 s, désactivée avec `prefers-reduced-motion`) ; duel, VS entre chaque paire à partir de trois joueurs, colonnes d'équipes nommées séparées par le VS, libellé « Ensemble » pour un jeu coopératif, aucun VS pour un joueur seul.
- `PresentationJoueurs` (mode et groupes d'affichage) exposé par `EtatAffichage.presentation()`, avec tests unitaires.

### Changed
- Écran Affichage : l'image du jeu devient le fond (floutée, assombrie) sur la couleur de fond du jeu, aussi pendant la pause ; le titre du jeu reste affiché en haut ; QR code réduit en coin.
- Cache du service worker `ludalex-statique-0.13.0`.

### Fixed
- Écran Affichage : les avatars des joueurs n'étaient plus rognés en bas de l'écran et sont nettement plus grands (taille selon la hauteur de l'écran, grille `minmax(0, 1fr)`).

## [0.12.2] - 2026-11-12

### Added
- Healthcheck de l'application dans `docker-compose.portainer.yml` : requête HTTP locale sur le port 8181 via bash (`/dev/tcp`, sans curl), toutes les 30 s, 120 s de démarrage toléré ; aucun changement de code.

## [0.12.1] - 2026-11-12

### Added
- `docker-compose.portainer.yml` : stack prête à déployer dans Portainer ou Arcane (image Docker Hub arm64, PostgreSQL, volumes, variables obligatoires contrôlées) ; aucun changement de code ni de pipeline.

## [0.12.0] - 2026-11-12

### Added
- Menu burger sur petit écran (icône en trois lianes, panneau parchemin sous l'en-tête, `aria-expanded`, fermeture au clic extérieur et sur Échap) ; sans JavaScript la navigation reste visible.
- Aperçu (image et nom) du jeu choisi dans le formulaire de déclaration d'une partie, mis à jour par le fragment HTMX existant (`hx-swap-oob`).
- Décor SVG de coupe (`static/decor/coupe.svg`).

### Changed
- Ludothèque : le champion passe sous le titre, sur un petit parchemin avec coupe, avatar et nom (tous les champions à égalité, à la ligne), hauteur réservée pour l'alignement.
- Ludothèque : grille limitée à 2 colonnes puis 3 dès 40 rem, centrée (largeur 40 rem).
- `PartieController` expose le jeu sélectionné au formulaire et au fragment de résultat ; cache du service worker `ludalex-statique-0.12.0`.
- Tests : aperçu du jeu, ligne champion réservée, burger accessible, grille, décors.

## [0.11.0] - 2026-11-13

### Added
- Charte graphique « heroic fantasy » sobre : palette crème / parchemin en variables CSS, lierres SVG très discrets (`static/decor/`), titres en serif, texte lisible, focus visible doré.
- `CharteGraphiqueTest` : contrastes WCAG AA des couples texte/fond, absence de ressource externe et de couleur en dur hors variables, présence des décors.

### Changed
- `ludalex.css` et `affichage.css` entièrement restylés (en-tête, navigation, formulaires, boutons, cartes, tableaux, `details`, progression, pages d'erreur, page publique de fin de partie, Affichage avec cartouches parchemin lisibles sur toute couleur de jeu) ; aucun changement fonctionnel.
- Couleurs de thème PWA (`theme-color`, manifeste) alignées ; cache du service worker `ludalex-statique-0.11.0` incluant `/decor/`.
- Les couleurs de fond des jeux servent de cadre ; le texte repose sur un cartouche clair.

## [0.10.0] - 2026-11-12

### Added
- Page Admin **Import MyLudo** (`/admin/import-myludo`, JWT Cloudflare exigé en `prod`, CSRF) : envoi des exports JSON de la collection et/ou des parties, analyse à blanc, correspondance des joueurs, confirmation, import.
- Import du **delta seul** : une partie du fichier est déjà présente si une partie en base du même jeu et du même jour partage au moins un joueur avec elle, chaque partie en base n'en couvrant qu'une (appariement exact d'abord, puis meilleur recouvrement). Les manches identiques d'un même jour sont conservées, un réimport n'ajoute rien, les parties existantes ne sont jamais modifiées.
- Jeux : créés depuis la collection (nom, prix, date d'acquisition) ou depuis les parties ; jeu existant non modifié hormis prix et date d'achat vides ; caractère coopératif déduit des parties puis du mécanisme « Coopération ». Joueurs : rapprochement par nom normalisé, choix modifiable, doublons de nom d'une partie numérotés (« Anonyme », « Anonyme 2 »).
- Conversion des parties : scores, gagnants, équipes (4 maximum), résultat victoire/défaite des jeux coopératifs, lieu ; parties ignorées avec leur raison (exclue, future, sans joueur, sans gagnant en jeu non coopératif) ; avertissements (lieu tronqué, équipes ignorées, prix ou date d'achat invalides).
- Barre de progression par phases avec compteur et élément en cours, suivie par interrogation HTMX toutes les secondes (204 tant que l'état est à jour) ; une seule analyse ou un seul import à la fois, sur un fil dédié.
- Rapport de réussite (compteurs, ignorées par raison, avertissements) ou d'erreur diagnostiquable (fichier, entrée, jeu et date, champ, cause, ligne et colonne d'un JSON mal formé) ; message générique et journalisation pour une erreur inattendue ; contenu des fichiers toujours échappé à l'affichage.
- Import atomique (une transaction, lots de 500) : le plan est recalculé sur l'état réel de la base juste avant l'écriture ; aucune modification de schéma ni du format de sauvegarde.
- Réglages `ludalex.import-myludo.duree-session` (30m) et `ludalex.import-myludo.lignes-max` (200). Durée, commentaire, notes, images et métadonnées MyLudo ne sont pas importés.
- Tests : lecteurs, appariement, import sur base réelle avec les exports d'exemple (manches multiples, coopératif, équipes, « Anonyme », deuxième import, export plus récent, existants intacts, échec annulé), orchestration (verrou, expiration, erreurs), contrôleur et rendu (progression, plan, rapport échappé, erreur), JWT exigé en `prod`.

### Changed
- Page Admin : lien vers l'import ; styles de progression et de détails dans `ludalex.css`.
- Aucun changement de schéma de base de données.

## [0.9.0] - 2026-11-12

### Added
- Page Admin **Sauvegarde et restauration** (`/admin/sauvegarde`, JWT Cloudflare exigé en `prod`).
- Export : un seul ZIP `ludalex-sauvegarde-<date>.zip` écrit en flux dans la réponse HTTP (lecture par lots de 500 sans entités gérées, images copiées par flux). Format v1 : `donnees/*.json` (joueurs, jeux, parties, équipes, participations, prêts) indépendant du moteur, `images/*` pour les images uploadées réellement présentes (une image manquante est exportée comme absente), `manifest.json` (version du format, version applicative, date, compteurs). Tokens de fin de partie exclus ; images par URL conservées comme simple adresse.
- Restauration par réupload du ZIP sans modification, y compris d'un moteur à l'autre (SQLite ↔ PostgreSQL) : nouveaux identifiants générés avec table de correspondance, sans dépendre des séquences ni auto-incréments.
- Protection de la restauration : mot de confirmation `RESTAURER` (en-tête), jeton CSRF, ZIP reçu en corps brut puis écrit dans un fichier temporaire plafonné (`ludalex.sauvegarde.taille-max`, 512MB), supprimé en toutes circonstances, une seule restauration à la fois (409 sinon), contrôle de l'espace disque.
- Validation complète avant toute suppression : chemins dangereux (zip slip), entrées hors liste, nombre d'entrées, taille et taux de décompression mesurés à la lecture, images de format réel autorisé et de 2 Mo maximum, noms d'images générés par l'application, version de format, valeurs des enregistrements, adresses d'image http(s), références entre fichiers et compteurs du manifeste.
- Application atomique : suppression et insertion par lots dans une seule transaction (rollback complet en cas d'échec) ; images préparées dans un répertoire caché du volume puis installées après le commit, images orphelines supprimées, restes d'une restauration interrompue nettoyés au démarrage.
- Réglages `ludalex.sauvegarde.taille-max`, `taille-decompressee-max` (1GB), `entrees-max` (10000), `ratio-max` (200) et `repertoire-temporaire`.
- Tests : validation (51 cas dont zip slip, bombe de décompression, images non conformes, version inconnue, références incohérentes, ZIP corrompu), orchestration (nettoyage, verrou, taille), aller-retour sur base réelle (relations, images, tokens, orphelines, 1 100 enregistrements par lots, archive aux identifiants quelconques, atomicité), exhaustivité des entités exportées, contrôleur (CSRF, confirmation, 400/413) et JWT exigé en `prod`.

### Changed
- `StockageImages` expose le volume (`racine()`) et la validation d'un nom de fichier (`estNomValide`).
- Aucun changement de schéma de base de données.

## [0.8.0] - 2026-11-12

### Added
- Écran Affichage (`/affichage`, JWT Cloudflare exigé en `prod`) : partie en cours (image et couleur de fond du jeu, avatars, QR code), pause (joueur suivant en grand, sans QR), victoire animée (15 s, défaite coopérative incluse) et veille.
- Mise à jour par interrogation HTMX toutes les 3 s de `/affichage/etat` : réponse 204 tant que l'état (signature) n'a pas changé, fragment sinon ; rechargement complet après trois échecs (session Cloudflare expirée) et demande de maintien d'écran allumé.
- QR code de fin de partie généré côté serveur en SVG avec ZXing `core` (nouvelle dépendance Java pure, compatible arm64). Le token en clair n'est jamais stocké en base : gardé en mémoire, il est régénéré à chaque ouverture de la page (l'ancien est invalidé) et renouvelé lorsqu'il expire dans moins de 24 h.
- Origine publique du QR déduite de la requête (`X-Forwarded-*`) ou imposée par `ludalex.affichage.url-publique` ; réglages `ludalex.affichage.duree-victoire` (15s) et `ludalex.affichage.renouvellement-token` (24h).
- Diaporama de veille : fondu à deux couches avec une seule image préchargée, images de `static/diaporama/` énumérées au démarrage, quatre illustrations SVG embarquées, fond neutre LUDALEX si le dossier est vide.
- Tests : QR (décodage réel, fidélité du SVG), origine publique, renouvellement du token, états de l'écran (horloge figée), parcours web sur base réelle (QR, pause, victoire, défaite, 204), images du diaporama, JWT exigé en `prod`.

### Changed
- `docs/fin-de-partie-qr.md` : comportement du QR côté écran Affichage et nouveaux réglages.
- Aucun changement de schéma de base de données.

## [0.7.0] - 2026-11-12

### Added
- Parties en direct (`/parties/direct`) : lancement (jeu, joueurs actifs, équipes facultatives), pause avec le joueur à qui c'était de jouer (obligatoire et participant), reprise, fin avec gagnants (plusieurs possibles), scores facultatifs ou résultat victoire/défaite pour un jeu coopératif.
- Une seule partie active (en cours ou en pause) à la fois : lancer une seconde partie impose de terminer d'abord la précédente en renseignant sa fin ; la fin et le lancement sont atomiques (si le lancement est invalide, la partie précédente reste active). Lancements simultanés sérialisés (l'application n'a qu'une instance).
- Lien public de fin de partie `/fin/{token}`, accessible sans JWT Cloudflare : terminer la partie (gagnants, scores facultatifs, résultat coopératif) ou la mettre en pause. Le token est la seule autorisation : 256 bits aléatoires, seule l'empreinte SHA-256 est stockée, rattaché à une partie, **à usage unique** (consommation atomique, annulée si l'action échoue), valable 7 jours, invalidé par la pause, la fin ou un nouveau token.
- Réponse identique (404, page neutre) pour un lien inconnu, mal formé, expiré, déjà utilisé ou dont la partie n'est plus en cours ; la page n'expose que le jeu et les joueurs de sa partie, sans lien ni ressource vers le reste de l'application.
- Protection des liens : limitation de débit par adresse (30 requêtes par minute, 429 avec `Retry-After`) avant Spring Security et avant tout accès à la base ; en-têtes `Cache-Control: no-store`, `Referrer-Policy: no-referrer`, `X-Robots-Tag: noindex`.
- Réglages `ludalex.fin.validite` (7d), `ludalex.fin.limite-par-minute` (30) et `ludalex.fin.en-tete-ip` ; en `prod`, l'adresse du client est lue dans `CF-Connecting-IP`.
- Tables `token_fin_partie` et colonne `terminee_le` de `partie` (voir `docs/database.puml`).
- Tests : règles de la fin en direct, token (génération, hachage, expiration, usage unique), cycle de vie sur base réelle (atomicité, retour arrière, lancements et consommations simultanés), page publique (inconnu, expiré, utilisé, autre partie, CSRF, en-têtes, 429), écrans du propriétaire, accès sans JWT limité à `/fin/**` en `prod`.

### Changed
- La suppression d'une partie supprime aussi ses tokens de fin de partie.
- La liste des parties n'offre plus la modification d'une partie en cours ou en pause et propose le lien « Partie en direct ».
- `PartieService` : constructeur et règles de gagnants partagés entre parties déclarées et parties en direct.

## [0.6.0] - 2026-11-12

### Added
- Statistiques par jeu sur la fiche (chargement HTMX, `/jeux/{id}/statistiques`) : classement des joueurs (parties jouées, victoires, taux de victoire arrondi), champion(s) et dix dernières parties terminées (date, lieu, joueurs, scores, gagnants).
- Champion(s) d'un jeu : le ou les joueurs ayant le plus de victoires (au moins une) ; en cas d'égalité tous les ex æquo ; aucun minimum de parties ; jeux coopératifs et compétitifs regroupés (une victoire coopérative compte pour chaque participant) ; les joueurs anonymisés restent dans le classement mais ne peuvent pas être champions.
- Symbole de champion sur les vignettes de la liste des jeux : avatar de chaque champion, plusieurs en cas d'égalité, rien sans victoire.
- Calculs par requêtes agrégées sur les parties terminées uniquement (parties en cours ou en pause ignorées) ; les champions d'une page de 24 jeux s'obtiennent en un nombre constant de requêtes (vérifié par test).
- Interface `ChampionsDesJeux` dans le module des jeux, implémentée par les statistiques.
- Tests : service, requêtes agrégées JPA, intégration (égalité, anonymisation, coopératif, dix dernières parties, nombre de requêtes), contrôleur.

### Changed
- La fiche d'un jeu charge désormais sa zone de statistiques ; la vignette de la liste affiche les champions.
- `PartieRepository` : requête des dernières parties d'un jeu par statut.

## [0.5.0] - 2026-11-12

### Added
- Parties (`/parties`) : déclaration d'une partie terminée (jeu, joueurs, date du jour par défaut, lieu facultatif, gagnants, scores facultatifs), modification, suppression avec confirmation HTMX, liste paginée (20 par page) de la plus récente à la plus ancienne avec filtre par jeu.
- Gagnants multiples ; un gagnant doit participer à la partie ; un joueur ne peut figurer qu'une fois ; date non future ; joueurs anonymisés refusés pour une nouvelle partie (conservés dans une partie existante).
- Équipes propres à une partie (4 au plus, nom facultatif, un joueur par équipe) : une équipe gagnante rend gagnants tous ses membres ; une équipe sans membre est refusée.
- Jeux coopératifs : résultat victoire ou défaite à la place des gagnants ; une victoire compte pour chaque participant. Le formulaire s'adapte au jeu choisi (HTMX).
- Lieu en texte libre (100 caractères) avec autocomplétion HTMX sur les lieux déjà saisis (10 suggestions au plus, sans doublon, insensible à la casse, caractères `%` et `_` traités littéralement).
- Tables `partie`, `participation` et `equipe` (voir `docs/database.puml`) ; champs de pause (`statut`, `joueur_suivant_id`) prévus pour le change `partie-en-cours`.
- Tests : règles métier (Mockito), persistance réelle (clés étrangères, modification en place, suppression avec équipes, anonymisation), contrôleur et autocomplétion.

### Changed
- Les interfaces `ParticipationsJoueur` et `PartiesJeu` sont désormais implémentées par les parties réelles : un joueur ayant des parties est anonymisé à la suppression, et la suppression d'un jeu ayant des parties est refusée. Les implémentations provisoires sont supprimées.
- `JeuService.tousParNom()` ajouté pour les listes de choix.

## [0.4.0] - 2026-11-12

### Added
- Ludothèque (`/jeux`) : jeux avec nom, image (upload ou URL), prix, date d'achat et indicateur coopératif ; liste en vignettes paginées (24 par page, fond de la couleur du jeu), fiche détail, création, modification et suppression avec confirmation HTMX.
- Couleur de fond calculée à l'enregistrement, modifiable à la main (case « Choisir la couleur manuellement ») ; conservée si l'image ne change pas, recalculée si elle change. Seules les couleurs `#RRGGBB` sont acceptées.
- Contrôles : nom obligatoire (200 caractères), prix positif avec deux décimales au plus, date d'achat non future.
- Prêts : prêter un jeu à une personne (texte libre, 100 caractères), enregistrer le retour, historique complet sur la fiche, emprunteur courant sur la vignette. Un seul prêt en cours par jeu, garanti par un verrou pessimiste (test de concurrence).
- Suppression d'un jeu refusée s'il a des parties (interface `PartiesJeu`, implémentation provisoire à remplacer par le change `parties`) ; sinon suppression du jeu, de ses prêts et de son image.
- Emplacements réservés pour le symbole de champion (liste) et les statistiques (fiche), alimentés par le change `statistiques`.
- Tables `jeu` et `pret` (voir `docs/database.puml`) ; bean `Clock` pour les dates du jour.
- Tests : services, dépôts JPA, contrôleur, concurrence des prêts.

### Changed
- `EntreeImage` déplacé du package `joueurs` vers `images` pour être partagé avec les jeux.
- Fragment de saisie de couleur : case à cocher pour choisir la couleur à la main.

## [0.3.0] - 2026-11-12

### Added
- Gestion des joueurs (Admin, `/admin/joueurs`) : fiches sans compte avec nom, avatar et image de victoire (fichier uploadé ou URL), liste paginée (20 par page), création, modification, retrait d'une image.
- Nom obligatoire (100 caractères maximum) et unique parmi les joueurs actifs, sans tenir compte de la casse (colonne `nom_normalise`, indépendante du moteur).
- Suppression par **anonymisation** quand le joueur a des parties (nom « Joueur supprimé », images effacées du volume, fiche conservée), suppression définitive sinon, avec confirmation HTMX.
- Les joueurs anonymisés ne sont ni modifiables ni proposés pour une partie (`JoueurService.selectionnables`).
- Page `/admin` d'accueil de l'administration.
- Interface `ParticipationsJoueur` avec implémentation provisoire (aucune participation), à remplacer par le change `parties`.
- Table `joueur` (voir `docs/database.puml`).
- Tests : service, dépôt JPA, contrôleur d'administration (création, doublon, image invalide, CSRF, modification, suppression, pagination).

### Changed
- `ServiceImages` : `enregistrerUpload` et `enregistrerUrl` pour les images sans couleur de fond (aucun téléchargement distant).

## [0.2.0] - 2026-11-12

### Added
- Composant d'image réutilisable (`ImageSource`) : fichier uploadé (JPEG, PNG, GIF, WebP, 2 Mo maximum, type vérifié par signature) stocké sur le volume sous un nom généré, ou simple URL http(s) jamais copiée.
- Restitution en flux des images du volume (`GET /images/{nom}`, cache privé d'un an) sans possibilité de sortir du volume.
- Protection SSRF des requêtes sortantes : refus des adresses de boucle, privées, de lien local, métadonnées cloud, ULA, CGNAT ; contrôle à la résolution DNS de la connexion (anti DNS rebinding), redirections revalidées (5 maximum), délai et taille plafonnés.
- Calcul unique de la couleur de fond à l'enregistrement : décodage avec sous-échantillonnage, classe de couleur la plus fréquente (blanc, noir et transparent ignorés), repli neutre `#3a3a3a`, choix manuel conservé.
- Lecture du format WebP (TwelveMonkeys `imageio-webp`, Java pur, compatible arm64).
- Fragments Thymeleaf de saisie (upload ou URL, aperçu, couleur) et d'affichage d'image avec image par défaut.
- Configuration `ludalex.images.repertoire` (en Docker : `LUDALEX_IMAGES_REPERTOIRE`, valeur `/data/images`) et limites d'upload multipart de 2 Mo.
- Tests : formats, stockage, traversal de chemin, SSRF, téléchargement (taille, redirections, délai), couleur, service, contrôleur.

### Changed
- Aucune modification de comportement existant ; dépendances ajoutées : `imageio-webp` et `httpclient5`.

## [0.1.0] - 2026-11-12

### Added
- Socle de l'application Spring Boot 4 / Java 25 (`com.alexgit95.ludalex`), Maven Wrapper pour le build Docker.
- Profils `dev` (SQLite, HTTP, sans authentification, profil par défaut) et `prod` (PostgreSQL, cookies `Secure`, `X-Forwarded-*`).
- Contrôle d'accès par Cloudflare Access en `prod` : validation du JWT `Cf-Access-Jwt-Assertion` (signature, expiration, émetteur, audience), 401 sans JWT valide, 403 en cas de mauvaise audience, aucune identité stockée.
- Démarrage refusé en `prod` sans `CF_ACCESS_TEAM_DOMAIN`, `CF_ACCESS_AUD` ou si le mode d'accès n'est pas `cloudflare` ; `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` obligatoires.
- Exception de sécurité limitée au chemin `/fin/**` (le contrôleur sera ajouté par le change `partie-en-cours`).
- Protection CSRF sur toutes les requêtes modifiantes, jeton transmis aux requêtes HTMX.
- Interface Thymeleaf + HTMX (servi en local), CSS maison, pages d'erreur sans détail technique, PWA installable (manifeste, icônes, service worker limité aux ressources statiques).
- `Dockerfile` avec `-Xmx384m`, GC série, mode headless et volume `/data/images` ; `docker-compose.yml` (application + PostgreSQL) et `.env.example`.
- Tests : JWT valide, expiré, mauvaise audience, mauvais émetteur, signature inconnue, absent, header d'identité forgé, accès libre en `dev`, exception `/fin/**`, CSRF, démarrage `prod`.

### Changed
- Version du `pom.xml` fixée à `0.1.0` (balise `<version>` valide).
- `Dockerfile` : l'ENTRYPOINT lit les options JVM dans `JAVA_OPTS`.

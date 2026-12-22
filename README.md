# LUDALEX

Application web (PWA) **mono-utilisateur** de gestion de ludothèque personnelle : jeux, prêts, parties, statistiques et écran d'affichage. Les joueurs sont de simples fiches déclarées dans l'application, sans compte. Cible de déploiement : Raspberry Pi.

Les spécifications détaillées sont dans le dossier `openspec/` ; le plan des changes est dans `docs/plan-des-changes.md`.

## État d'avancement

Version courante : **14.2.0**. Disponible : profils, sécurité, interface de base, PWA, conteneurisation, images avec copies locales automatiques et suivi admin, joueurs, ludothèque, prêts reçus, parties, statistiques par jeu et tableau de bord global, réglages, parties en direct, écran Affichage, playlists vidéo, sauvegarde/restauration import MyLudo et charte graphique heroic fantasy. La validation de la lecture vidéo sur l'appareil Chromium cible reste à réaliser.

## Playlists vidéo

Dans **Admin > Vidéos et playlists**, il est possible de créer, activer et ordonner plusieurs playlists, d'ajouter des liens YouTube et de choisir l'ordre de leurs vidéos. Une vidéo peut figurer dans plusieurs playlists. La suppression d'une vidéo exige une confirmation et la retire de toutes les playlists. Les fichiers locaux disponibles peuvent être téléchargés individuellement.

En veille, les playlists actives sont jouées dans l'ordre : des extraits de lecture effective (10 minutes par défaut) alternent avec une pause de diaporama et de galerie (1 minute par défaut). Les deux durées se règlent dans **Admin > Réglages** et s'appliquent à l'écran ouvert en quelques secondes, sans rechargement ni perte de position (le temps déjà écoulé est conservé ; si la nouvelle durée est inférieure, la bascule est immédiate). La vidéo reprend au même endroit après une partie ou un remplacement d'écran ; un rechargement complet repart au début. Les vidéos locales remplissent l'écran par recadrage ; le lecteur YouTube reste entier, avec des bandes noires si nécessaire. Les publicités et les restrictions YouTube restent applicables. Si le navigateur bloque la lecture avec son, utiliser le bouton de démarrage affiché. Une vidéo illisible est sautée ; si aucune n'est lisible, le diaporama continue.

**Veille sans images.** Tant qu'au moins une playlist active contient une vidéo, la pause entre deux extraits n'affiche plus d'images : seules la galerie des dernières parties et le QR de lancement (permanent) sont visibles (titre LUDALEX et QR s'il n'y a aucun historique). Si aucune vidéo n'est lisible, ou si les playlists actives sont vides, le diaporama d'images revient comme avant.

**Retour de la vidéo.** Le réglage *Au retour de la vidéo* (**Admin > Réglages**, liste de choix) définit, après la pause de veille ou après une partie, l'un des trois modes suivants :
- *Reprendre* (défaut) : la vidéo interrompue reprend à sa position ;
- *Suivante* : la vidéo interrompue est abandonnée, la suivante de la playlist démarre depuis son début ;
- *Tour de playlist* : la suivante démarre, et chaque vidéo reprend là où elle s'était arrêtée quand le tour de playlist revient sur elle (position mémorisée par entrée de playlist ; une vidéo terminée ou sautée à la barre d'espace repart du début ; positions perdues au rechargement de la page).

**Barre d'espace.** Sur l'écran Affichage, pendant la lecture d'une vidéo (en veille comme pendant une partie), la barre d'espace passe à la vidéo suivante ; elle est sans effet pendant l'intermède de partie, la pause, la victoire ou la pause de veille. Si le focus est dans le lecteur YouTube, la touche peut être captée par YouTube (le focus est rendu automatiquement au document quand c'est possible).

**Fondu audio et vidéo.** Le volume et l'image montent à l'ouverture de chaque vidéo (locale ou YouTube) et descendent avant chaque coupure : fin d'extrait, fin de la vidéo, début, pause ou fin d'une partie (le remplacement de l'écran est alors retardé de la durée du fondu). La durée se règle dans **Admin > Réglages** (2 s par défaut, de 0 à 10 ; 0 désactive), et s'applique à l'image comme au son ; le saut à la barre d'espace coupe sans fondu mais la vidéo suivante apparaît en fondu. Pas de fondu d'image pendant une partie sans son, ni si le navigateur demande la réduction des animations. Limites : sur iOS/Safari le volume n'est pas modifiable (pas de fondu audio) et le fondu n'est pas garanti sur les publicités YouTube.

**Vidéo pendant une partie.** Pendant une partie en cours, les playlists actives sont aussi diffusées : un extrait vidéo (10 minutes par défaut), puis un intermède de N tours complets de la rotation de partie (confrontation, historique du jeu, historique global, 10 secondes par vue ; 2 tours par défaut), puis la vidéo reprend. Au démarrage d'une partie pendant une vidéo, le son décroît puis l'intermède commence immédiatement par la confrontation ; la pause et la fin de partie interrompent la vidéo avec fondu. La vidéo courante et sa position sont partagées avec la veille (réglage *Au retour de la vidéo* : reprendre ou vidéo suivante). Tant qu'une vidéo est lisible, la rotation de partie n'affiche plus d'images du diaporama. Les vidéos sont muettes pendant une partie sauf si *Son des vidéos pendant une partie* est coché.

**QR de fin de partie sur la vidéo.** Pendant la vidéo, un petit QR de fin de partie (le même lien que celui de la rotation, sans nouveau token) est superposé en bas à droite sur fond blanc ; il clignote : visible 5 secondes, caché 15 secondes (réglables ; une durée cachée de 0 le laisse permanent). Sa taille se règle en pourcentage de la plus petite dimension de l'écran (20 par défaut) : environ 22 sur une tablette de 10 pouces scannée à 10 cm, environ 16 sur une télévision de 40 pouces scannée de 50 cm à 1 m. À ajuster après un essai sur l'écran réel.

La page **Ajouter une vidéo locale** conserve l'IP privée et le port locaux et génère une commande `curl.exe` avec un jeton à usage unique valable cinq minutes pour démarrer l'envoi. Remplacer `CHEMIN_DU_FICHIER` par le chemin local du fichier, puis lancer la commande. MP4 et WebM sont acceptés sans analyse du contenu ; la taille maximale par défaut est de 4 Gio. L'adresse locale et les vidéos ne figurent pas dans le ZIP.

L'entrée HTTP distincte est désactivée par défaut. Pour l'utiliser avec Docker :

1. Définir `LUDALEX_VIDEOS_UPLOAD_ACTIF=true`, `LUDALEX_UPLOAD_BIND_IP` sur l'IP privée du Raspberry Pi et, si nécessaire, `LUDALEX_UPLOAD_PORT` sur le port local choisi ; redéployer la stack.
2. Autoriser ce port uniquement depuis le LAN et vérifier le filtrage des ports publiés par Docker, notamment la chaîne `DOCKER-USER` le cas échéant. Ne pas configurer de redirection de port sur le routeur et vérifier qu'il n'est pas accessible depuis Internet.
3. Renseigner la même IP et le même port dans **Admin > Vidéos et playlists > Ajouter une vidéo locale**. L'administration reste protégée par Cloudflare Access et aucun changement de règle Cloudflare n'est nécessaire.

Le trafic HTTP local, notamment le jeton et le fichier, est en clair sur le LAN : ce risque est accepté. Le jeton est utilisable une seule fois ; après un échec, générer une nouvelle commande. Par défaut, Docker ne lie le port qu'à `127.0.0.1`, et le serveur reste désactivé.

## Parties en direct

L'écran **Parties > Partie en direct** (`/parties/direct`) suit une partie pendant qu'elle se joue.

- **Lancer** : choisir un jeu en possession de l'utilisateur et les joueurs (équipes facultatives). Un jeu prêté par un tiers reste lançable jusqu'à son retour ; un jeu rendu n'est plus proposé et le service refuse également une soumission directe. Un lien/QR de fin de partie est alors généré.
- **Une seule partie à la fois** : lancer une seconde partie demande d'abord de terminer la précédente (gagnants, scores facultatifs ou victoire/défaite). Si le lancement est invalide, la partie précédente reste inchangée.
- **Pause** : indiquer à quel joueur c'était de jouer ; **Reprendre** relance la partie et génère un nouveau lien.
- **Terminer** : désigner le ou les gagnants (ou une équipe), scores en option ; pour un jeu coopératif, victoire ou défaite.

### Lien de fin de partie (`/fin/{token}`)

N'importe quel appareil peut terminer ou mettre en pause la partie via ce lien, **sans authentification Cloudflare**. Le token est la seule autorisation : aléatoire (256 bits), stocké haché, à usage unique, valable 7 jours, limité à sa partie, et il ne révèle rien d'autre que le jeu et les joueurs de cette partie. Un lien inconnu, expiré ou déjà utilisé donne toujours la même page neutre. Le nombre de requêtes par adresse est limité (30 par minute).

Il faut une règle Cloudflare Access de type Bypass limitée à `/fin/*` : voir `docs/fin-de-partie-qr.md`. Le QR code qui encode ce lien est affiché par l'écran Affichage (ci-dessous).

## Écran Affichage

`/affichage` est conçu pour tourner en continu sur une télé ou une tablette (plein écran, lisible de loin). Il se met à jour tout seul (interrogation légère toutes les 3 s) :

- **Partie en cours** : rotation toutes les 10 s entre les joueurs, une image, les dernières parties du jeu et son podium, une image, les dernières parties tous jeux confondus, puis une image. Les historiques vides sont sautés ; le QR de fin de partie reste visible sur chaque vue. En portrait, la vue du jeu présente le podium, les trois dernières parties et le QR à la verticale ; en paysage, cinq parties restent affichées. Le podium indique les victoires sous la forme `4V` et entoure la première place de lauriers ; il regroupe les trois meilleurs nombres de victoires, avec au plus trois joueurs par rang et un compteur des autres ex æquo. Il révèle les rangs du troisième au premier pendant les cinq premières secondes ou immédiatement si le navigateur demande un mouvement réduit.
- **Partie en pause** : le joueur à qui c'est de jouer, en grand, sans QR code, sur le même fond.
- **Victoire** : animation du ou des vainqueurs pendant 15 s après la fin de la partie (message de défaite pour une défaite coopérative), puis retour à la veille.
- **Veille** : diaporama en fondu d'illustrations, entrecoupé d'une galerie des cinq dernières parties après 2 à 5 images choisies aléatoirement. Un QR apparaît une image sur deux pour ouvrir le formulaire de lancement ; il ne lance pas de partie et demande Cloudflare Access en production. Les noms commençant par `portrait_` sont réservés au portrait, les autres au paysage ; sans image adaptée, l'écran affiche LUDALEX. Pour en ajouter, déposer des images (`svg`, `png`, `jpg`, `jpeg`, `gif`, `webp`, 2 Mo maximum) dans `src/main/resources/static/diaporama/` et reconstruire ; voir le README de ce dossier pour l'ordre d'affichage.

Le QR de fin change à chaque ouverture ou rechargement de la page (un QR scanné avant le rechargement n'est plus valable). Le QR de lancement utilise la même origine publique et reste protégé par Cloudflare Access en production ; aucun bypass supplémentaire n'est nécessaire. L'écran demande au navigateur de rester allumé lorsque c'est possible.

La session Cloudflare Access dure un mois : à l'expiration, après trois échecs de mise à jour, la page se recharge et Cloudflare redemande la connexion ; une intervention humaine est donc nécessaire une fois par mois.

Réglages : `ludalex.affichage.url-publique` (origine du QR, déduite de la requête par défaut ; utile en `dev` pour qu'un téléphone joigne le poste), `ludalex.affichage.duree-victoire` (`15s`), `ludalex.affichage.renouvellement-token` (`24h`).

## Sauvegarde et restauration

L'écran **Admin > Sauvegarde et restauration** (`/admin/sauvegarde`) permet de sauvegarder les données de ludothèque et les images, et de les transférer entre moteurs de base.

- **Sauvegarde** : « Télécharger la sauvegarde » fournit un seul fichier `ludalex-sauvegarde-<date>.zip` avec les données (joueurs, jeux, prêts sortants et reçus, parties, participations, équipes, réglages), les images uploadées et les copies disponibles des images par URL avec leurs associations. Les copies partagées sont incluses une seule fois ; les URL sans copie restent exportées. Les vidéos, playlists, jetons, configuration locale et erreurs techniques de collecte ne sont pas sauvegardés. Télécharger les vidéos individuellement pour les conserver. Le fichier est écrit en flux (lecture par lots de 500 enregistrements), sans charger la base en mémoire.
- **Restauration** : on ré-uploade le ZIP **tel quel**, sans le modifier. Elle **remplace tout** (données et images) et n'est lancée qu'après saisie du mot `RESTAURER` et avec un jeton CSRF valide. Les vidéos locales, playlists et jetons d'upload existants sont supprimés sans être restaurés ; l'IP et le port locaux sont conservés. Une sauvegarde faite en `dev` (SQLite) se restaure en `prod` (PostgreSQL) et inversement. Les archives v1 à v4 restent acceptées; les prêts reçus sont absents des formats v1 à v4. Les archives v5 nécessitent LUDALEX 14.0.0 ou ultérieur; les versions antérieures ne savent pas les restaurer. Les copies absentes sont automatiquement planifiées ; les copies restaurées ne sont pas retéléchargées. Gardez la sauvegarde et les volumes d'avant mise à jour pour revenir à une ancienne version. Les liens de fin de partie existants deviennent invalides.
- **Sûreté** : le ZIP est entièrement validé avant la moindre suppression (chemins dangereux ou « zip slip », entrées hors `manifest.json`, `donnees/`, `images/`, nombre d'entrées, taille et taux de décompression, images réelles PNG/JPEG/GIF/WebP de 2 Mo maximum, version du format, références cohérentes, compteurs du manifeste). Les images et vidéos sont mises à l'écart de façon réversible ; un journal et un marqueur transactionnel permettent de revenir en arrière ou de terminer le nettoyage après interruption. Les requêtes attendent pendant le remplacement ; si la récupération est impossible, l'accès reste bloqué jusqu'à réparation et redémarrage. Une seule restauration à la fois.
- **Limites** : le ZIP est reçu comme corps brut de la requête (pas en multipart) et écrit dans un fichier temporaire. Réglages : `ludalex.sauvegarde.taille-max` (512MB), `ludalex.sauvegarde.taille-decompressee-max` (1GB), `ludalex.sauvegarde.entrees-max` (10000), `ludalex.sauvegarde.ratio-max` (200) et `ludalex.sauvegarde.repertoire-temporaire` (répertoire temporaire du système par défaut, variable Docker `LUDALEX_SAUVEGARDE_REPERTOIRE_TEMPORAIRE`). Derrière Cloudflare, l'envoi est limité par l'offre (100 Mo en gratuit).

### Format de sauvegarde (version 5)

```
manifest.json            formatVersion, appVersion, date, compteurs par type
donnees/joueurs.json     un tableau JSON par type : joueurs, jeux, emprunts_recus, parties, equipes, participations, prets, reglages
images/<nom>.<ext>       uploads et copies disponibles référencés par les données
```

`donnees/reglages.json` (obligatoire à partir de la v4) contient les paires `{cle, valeur}` de la table `reglage` : tout réglage présent en base, y compris ajouté plus tard, est exporté sans changer le format. `donnees/emprunts_recus.json` (obligatoire à partir de la v5) conserve le prêteur, les dates de prêt et de retour, et le lien au jeu. Une clé inconnue, une valeur invalide, une référence absente ou un compteur incohérent font refuser l'archive avant toute suppression. Les dates sont en ISO-8601, les décimaux en chaînes, les images par `{type: UPLOAD|URL, reference, copie}` : `copie` est le nom facultatif du fichier de secours pour une source URL. Les associations de `copie_image` sont intégrées aux images, pas à un tableau de travaux techniques. `jeux.json` inclut l'indicateur `plusieursVariantes`; `parties.json` inclut le libellé facultatif `variante`. Les identifiants d'origine (`idSauvegarde`) ne servent que de références : de nouveaux identifiants sont générés à la restauration, ce qui rend le format indépendant du moteur. Les archives v1 à v4 sans prêts reçus sont restaurées sans en créer. **Règle d'évolution** : chaque entité JPA doit être exportée ou explicitement exclue (un test le vérifie) ; un changement incompatible incrémente `formatVersion`, la restauration refuse toute version inconnue, et une évolution du format est un breaking change documenté dans le changelog.

## Import MyLudo

L'écran **Admin > Import MyLudo** (`/admin/import-myludo`) reprend votre historique MyLudo : jeux possédés, joueurs et parties (date, lieu, scores, équipes, résultat coopératif) ; les statistiques se recalculent ensuite depuis les parties.

1. **Fichiers** : envoyer l'export de la **collection** et/ou celui des **parties** (JSON, 2 Mo maximum chacun). Exemples anonymisés : `docs/exemple-my-ludo/`.
2. **Analyse** (rien n'est écrit) : nombre de jeux et de parties à ajouter, déjà présentes ou ignorées (avec la raison), avertissements, et **correspondance des joueurs** : chaque nom de l'export est associé par défaut à la fiche de même nom (casse, accents et espaces ignorés), au choix à une autre fiche ou à un nouveau joueur.
3. **Import** avec barre de progression (phase, `n sur total`, élément en cours), puis un message de réussite avec les compteurs, ou un message d'erreur précis : fichier, numéro d'entrée, jeu et date, champ, cause, et ligne/colonne d'un JSON mal formé. En cas d'erreur, rien n'est enregistré (une seule transaction).

**Delta seulement, rien n'est écrasé.** Une partie du fichier est considérée comme déjà présente si, pour le même jeu et le même jour, une partie en base partage au moins un joueur avec elle ; chaque partie en base ne « couvre » qu'une seule partie du fichier, si bien que plusieurs manches identiques le même jour sont conservées. Réimporter le même fichier n'ajoute rien, un export plus récent n'ajoute que les nouvelles parties. Les parties existantes ne sont jamais modifiées ; un jeu existant n'est pas modifié (seuls son prix et sa date d'achat vides sont complétés).

**Conversion** : un jeu est coopératif si une de ses parties l'est (ou par le mécanisme « Coopération ») ; une partie coopérative devient une victoire ou une défaite ; scores tous nuls = pas de score ; deux joueurs de même nom dans une partie (« Anonyme ») deviennent « Anonyme » et « Anonyme 2 » ; un prix de 0 est considéré inconnu. **Parties ignorées** (listées avec leur raison) : exclues dans MyLudo, datées dans le futur, sans joueur, ou sans gagnant dans un jeu non coopératif. **Non importés** : durée, commentaire, notes, images et métadonnées des jeux (éditeurs, thèmes...).

L'analyse ou le rapport est conservé en mémoire 30 minutes (`ludalex.import-myludo.duree-session`), les listes détaillées sont limitées à 200 lignes (`ludalex.import-myludo.lignes-max`). Une seule analyse ou un seul import à la fois.

## Charte graphique

Thème « heroic fantasy » sobre, sur toute l'application (y compris l'écran Affichage) : fond crème et parchemin très discret, petits lierres en filigrane (coin de l'en-tête, séparateurs de titres, coins des cartes), titres en police à empattements et texte en sans-serif pour rester très lisible. Aucune police ni ressource externe : polices du système uniquement.

- Les couleurs sont des variables CSS au début de `static/css/ludalex.css` (`:root`) ; `affichage.css` les réutilise. Les contrastes texte/fond respectent WCAG AA (vérifié par `CharteGraphiqueTest`).
- **Menu burger** : sur petit écran (< 40 rem) avec JavaScript, la navigation est repliée derrière un bouton (icône en trois lianes) qui ouvre un panneau parchemin sous l'en-tête ; fermeture au clic extérieur ou sur Échap ; sans JavaScript, la navigation reste affichée.
- Les décors sont de petits SVG dans `static/decor/` (`parchemin.svg`, `lierre-coin.svg`, `lierre-separateur.svg`) ; pour en ajouter un, le déposer dans ce dossier et le référencer par une variable `--decor-*`.
- La couleur de fond propre à chaque jeu est conservée comme cadre ; le texte repose toujours sur un cartouche clair.
- Pour changer de police, modifier `--police-titre` / `--police-texte` (une police embarquée devra être placée dans `static/`, jamais chargée depuis un CDN).

## Statistiques

### Tableau de bord (onglet Statistiques, `/statistiques`)

Vue globale en chiffres et diagrammes (barres, anneaux, calendrier de chaleur, courbes) rendus **en SVG et CSS par le serveur**, sans JavaScript ni bibliothèque supplémentaire, aux couleurs de la charte. Chaque diagramme a une alternative textuelle et un tableau de données. Seules les parties **terminées** sont comptées.

- **Période** : 30 derniers jours, 12 derniers mois (défaut), année civile ou tout l'historique ; elle s'applique à tous les blocs. Une période inconnue revient à 12 mois.
- **Chiffres clés** : parties (avec l'évolution par rapport à la période précédente de même durée), jeux joués sur le total, joueurs actifs, ludothèque (dont coopératifs), valeur et prix moyen, prêts, série de semaines consécutives avec au moins une partie.
- **Activité** : parties par mois (par jour sur 30 jours), par jour de la semaine, calendrier de chaleur, cumul, répartition par lieu.
- **Jeux** : plus joués, coopératifs les plus gagnés, jamais joués, dormants, compétitif/coopératif, taux de victoire coopératif et jeu le plus difficile, variantes, coût par partie (jeux avec prix, sur tout l'historique).
- **Joueurs** : deux classements par taux de victoire, l'un pour les jeux non coopératifs et l'autre pour les jeux coopératifs (victoire collective comptée pour chaque participant), chacun avec le nombre minimal de parties du type de jeu ; meilleur jeu non coopératif par joueur (taux et ratio victoires/parties), parties par joueur, jeux différents joués, records de score par jeu et duos les plus fréquents. Pour le meilleur jeu, le minimum configuré s'applique à chaque couple joueur-jeu (5 parties par défaut). En cas d'égalité de taux, le jeu avec le plus grand nombre de parties gagne; à égalité de parties, le nom de jeu alphabétique gagne. Les joueurs anonymisés comptent dans les totaux mais pas dans les classements.
- **Ludothèque** : achats par mois et par année (jeux avec date d'achat), investissement cumulé, jeux les plus chers, jeux sans prix ou sans date d'achat.
- **Prêts** : par mois, principaux emprunteurs, durée moyenne des prêts rendus, prêts en cours dont ceux dépassant le seuil de prêt long.
- **Hors périmètre** (données absentes) : durée des parties, heure de jeu, retards de prêt.

**Cache** : un instantané par période est conservé 10 minutes en mémoire (`ludalex.statistiques.cache-ttl`) ; tous les blocs d'un affichage proviennent du même instantané et l'heure de mise à jour est indiquée. Le cache est vidé dès qu'une donnée change (parties, jeux, prêts, joueurs, réglages, restauration, import MyLudo) : il n'y a donc pas de bouton d'actualisation. Le premier accès après expiration ou modification recalcule les chiffres. Calculs par requêtes agrégées en nombre constant, compatibles SQLite et PostgreSQL.

### Vues « Par jeu » et « Par joueur » (`/statistiques/jeux`, `/statistiques/joueurs`)

Trois onglets en haut de l'onglet Statistiques : **Globale** (inchangée), **Par jeu** et **Par joueur**. Les deux nouvelles vues reprennent le filtre de période de la vue globale (30 jours, 12 mois par défaut, année civile, tout l'historique), ne comptent que les parties terminées et excluent les joueurs anonymisés.

- **Par jeu** : recherche d'un jeu par nom (20 résultats au plus), puis champion(s) de la période (égalités incluses), top 3 des joueurs (victoires, parties, taux ; classés par victoires puis taux, sans minimum de parties), nombre de parties, score record (plus haut score saisi, avec joueur et date ; masqué si aucun score) et évolution des parties (par mois, par jour sur 30 jours). Aucune statistique de durée : la donnée n'existe pas.
- **Par joueur** : choix d'un joueur, puis pour les jeux compétitifs et pour les jeux coopératifs, séparément : les meilleurs jeux (plus de victoires) et les jeux les moins réussis (taux de victoire le plus bas, avec le nombre minimal de parties du réglage « Classement », 5 par défaut), 5 lignes au plus par liste. La victoire d'une équipe ou d'un groupe coopératif compte pour chaque joueur.

Ces vues sont calculées à la demande par requêtes agrégées (sans cache) et sans changement de schéma.

### Réglages (Admin > Réglages, `/admin/reglages`)

La page **Admin > Réglages** regroupe les réglages par thème (Statistiques, Veille vidéo, Partie en cours) avec, pour chacun, une explication de son effet, son unité, sa valeur par défaut et ses bornes ; un réglage à deux états est une case à cocher. Tous sont modifiables et rétablissables :

- **Statistiques** : jeu dormant (6 mois sans partie), nombre minimal de parties aux classements (5), prêt long (30 jours).
- **Veille vidéo** : durée d'un extrait (10 minutes, de 1 à 120), durée de la veille entre deux extraits (1 minute, de 1 à 60), au retour de la vidéo (reprendre à la position, vidéo suivante ou tour de playlist) et durée du fondu audio et vidéo (2 secondes, de 0 à 10) ; ces deux derniers s'appliquent aussi pendant une partie.
- **Partie en cours** : durée d'un extrait (10 minutes, de 1 à 120), intermède (2 tours, de 1 à 10), son des vidéos (désactivé), taille du QR en surimpression (20 %, de 10 à 60), QR visible (5 secondes, de 1 à 60) et QR caché (15 secondes, de 0 à 300).

Ils sont stockés dans la table générique `reglage` (seules les valeurs modifiées) et inclus dans la sauvegarde et la restauration.

### Statistiques d'un jeu

La fiche d'un jeu affiche ses statistiques, calculées sur les parties **terminées** :

- **Classement** : parties jouées, victoires et taux de victoire (victoires / parties) de chaque joueur, sans minimum de parties. Jeux coopératifs et compétitifs sont traités de la même façon : une victoire coopérative compte pour chaque participant.
- **Champion** : le joueur qui a le plus de victoires (au moins une). En cas d'égalité, tous les premiers sont champions. Un joueur anonymisé reste dans le classement mais ne peut pas être champion.
- **Liste des jeux** : chaque vignette porte l'avatar du ou des champions.
- **Dix dernières parties** : date, lieu, joueurs, scores et gagnants.

## Parties

L'écran **Parties** (`/parties`) liste les parties de la plus récente à la plus ancienne (filtre par jeu) et permet d'en déclarer après coup.

- **Déclaration** : choisir le jeu (son image s'affiche dès le choix pour confirmer visuellement), cocher les joueurs, indiquer la date (aujourd'hui par défaut, jamais dans le futur), le lieu (facultatif), la campagne/enquête/version si le jeu en propose, et les scores (facultatifs).
- **Jeu compétitif** : désigner au moins un gagnant parmi les participants ; plusieurs gagnants sont possibles.
- **Jeu coopératif** : choisir « Victoire » ou « Défaite » ; une victoire compte pour chaque participant.
- **Équipes** : jusqu'à 4 équipes propres à la partie (nom facultatif) ; désigner une équipe gagnante rend gagnants tous ses membres.
- **Lieu** : texte libre ; en tapant, les lieux déjà saisis sont proposés (10 au plus).
- **Filtres** : la liste se filtre par jeu, par lieu exact (`/parties?lieu=…`) ou sur les parties sans lieu (`/parties?sansLieu=true`) ; les filtres se combinent et sont conservés dans la pagination.
- **Fusion des lieux** (Admin > Lieux, `/admin/lieux`) : liste les lieux distincts avec leur nombre de parties et un lien vers les parties sans lieu. Cocher plusieurs lieux, saisir le nom canonique (100 caractères au plus), vérifier l'aperçu du nombre de parties modifiées puis confirmer. La correspondance est exacte (casse et espaces compris) ; les statistiques sont recalculées immédiatement.
- **Modification et suppression** : une partie peut être corrigée ou supprimée (confirmation). Un joueur anonymisé reste dans ses anciennes parties mais ne peut pas être ajouté à une nouvelle.
- Un jeu ayant des parties ne peut pas être supprimé ; un joueur ayant des parties est anonymisé au lieu d'être supprimé.

## Ludothèque

L'écran **Ludothèque** (`/jeux`) liste les jeux en vignettes (image, titre dessous, fond de la couleur du jeu), 2 par ligne sur petit écran et 3 sur grand écran. L'ouverture de `/` (logo ou lancement PWA) redirige vers cette liste; son titre et l'action « Ajouter un jeu » sont alignés sur le bord gauche de la grille centrée. Sous le titre de chaque vignette, un petit parchemin affiche la coupe, l'avatar et le nom du ou des champions (à la ligne en cas d'égalité) ; la hauteur est réservée pour les jeux sans champion.

- **Jeu** : nom (obligatoire), image (upload ou URL), prix (positif, deux décimales), date d'achat (pas dans le futur), jeu coopératif ou non, et indicateur de campagnes/enquêtes/versions. Sans image, une image par défaut est affichée.
- **Couleur de fond** : calculée à l'enregistrement depuis l'image ; « Choisir la couleur manuellement » permet de la corriger. Elle est conservée tant que l'image ne change pas.
- **Fiche** : date d'achat, prix, type, prêts sortants et reçus avec leurs historiques ; zone réservée aux statistiques de parties.
- **Prêts sortants** : « Prêter » demande l'emprunteur (texte libre) et la date (aujourd'hui par défaut) ; « Enregistrer le retour » clôt le prêt. Un jeu ne peut être prêté qu'à une personne à la fois ; l'historique est conservé, l'emprunteur courant apparaît sur la vignette.
- **Prêts reçus** : enregistrer le prêteur et la date de réception, puis la date de retour. Le jeu reste dans le catalogue après le retour, avec un statut distinct. Les jeux prêtés reçus n'augmentent pas la valeur ni l'investissement de la ludothèque. Ils sont lançables en direct tant qu'ils sont chez vous; la déclaration rétroactive de parties reste possible après leur retour.
- **Suppression** : avec confirmation ; refusée si le jeu a des parties. Elle supprime aussi l'historique des prêts et l'image uploadée.

## Administration des joueurs

La page **Admin** (`/admin`) affiche la version du POM et les 7 premiers caractères du SHA de commit lorsqu'il est disponible. En exécution locale sans SHA, seule la version est affichée.

L'écran **Admin > Joueurs** (`/admin/joueurs`) gère les fiches de joueurs, sans compte ni lien avec Cloudflare.

- Un joueur a un **nom** (obligatoire, 100 caractères, unique sans tenir compte de la casse), un **avatar** et une **image de victoire** facultatifs (upload ou URL, voir Images).
- Sans image, une image par défaut est affichée.
- La **suppression** demande une confirmation. Un joueur qui a des parties est **anonymisé** : son nom devient « Joueur supprimé », ses images sont effacées et ses parties restent consultables. Sans partie, il est supprimé définitivement.
- Un joueur anonymisé n'est plus modifiable ni proposé pour une nouvelle partie.

## Images

Chaque image (jeu, joueur) est soit un **fichier uploadé**, soit une **URL**.

- **Upload** : JPEG, PNG, GIF ou WebP, 2 Mo maximum, type vérifié sur le contenu. Le fichier est stocké sur le volume (`ludalex.images.repertoire`, par défaut `./data/images`, `/data/images` en Docker) sous un nom généré et servi par `/images/{nom}`.
- **URL** : l'adresse d'origine reste prioritaire. Toutes les images distantes référencées (jeux, avatars et images de victoire) sont copiées préventivement sur le même volume, une fois par URL exacte, sous un nom `copie-<uuid>.<ext>`. Le navigateur essaie la copie disponible sur toute erreur de chargement de l'image (404, refus, réseau, contenu indécodable), puis l'image par défaut ; les images décoratives sont retirées seulement après les échecs. Aucun autre type de ressource n'est concerné, et aucune boucle de repli n'est possible.
- **Collecte automatique** : découverte par lots au démarrage puis toutes les minutes, nouvelles références signalées après commit, un téléchargement à la fois en flux. Le **téléchargement est en pause à chaque démarrage** : les copies sont inscrites « en attente » (sans accès réseau ni tentative consommée) et ne sont récupérées qu'après activation depuis **Admin > Copies des images distantes** (bouton Activer / Mettre en pause, sans redémarrage). La mise en pause laisse finir le téléchargement déjà commencé sans en démarrer d'autre ; l'état n'est pas mémorisé (un redémarrage remet en pause). Pour démarrer actif, définir `ludalex.images.copies.demarrage-actif=true` (variable Docker `LUDALEX_IMAGES_COPIES_DEMARRAGE_ACTIF=true`). Les copies et états survivent au redémarrage et à la recréation du conteneur avec le même volume et la même base. Les copies devenues inutiles sont nettoyées ; une copie partagée est conservée tant qu'une fiche référence son URL. Une copie dont le fichier disparaît est replanifiée.
- **Suivi** : **Admin > Copies des images distantes** (`/admin/images`) affiche l'état de la récupération (active ou en pause), les compteurs en attente/en cours/disponibles/en échec, l'espace occupé, les fiches concernées, dates et erreurs, par pages de 20, avec actualisation toutes les 5 secondes. Relance individuelle ou de tous les échecs, protégée par CSRF et Cloudflare Access en prod.
- **Tentatives et limites** : au plus trois tentatives pour une erreur transitoire, avec au moins une minute puis quinze minutes d'attente ; refus SSRF et format invalide sans relance automatique. Une URL déjà morte avant la première copie reste irrécupérable. Une URL copiée n'est pas rafraîchie automatiquement si son contenu change. Le repli attend l'événement d'erreur du navigateur : une connexion suspendue n'entraîne pas un repli immédiat. Le réglage `ludalex.images.copies.actif=false` désactive totalement le worker (notamment dans les tests), sans supprimer les copies ; la page d'administration l'indique alors sans proposer de bouton.
- **Couleur de fond** : calculée une seule fois à l'enregistrement (image réduite, couleur la plus fréquente, hors blanc, noir et transparent), stockée et modifiable à la main ; `#3a3a3a` en cas d'échec. Le téléchargement ponctuel servant au calcul est distinct de la copie en arrière-plan, qui ne modifie pas la couleur choisie.
- **Sécurité SSRF** : tout téléchargement refuse les adresses locales ou privées (y compris après redirection ou résolution DNS) et plafonne délai et taille. Une URL du réseau local peut être enregistrée, mais sa couleur reste neutre.

### Mise à jour vers 4.0.0

La récupération automatique des copies d'images démarre désormais **en pause**. Après la mise à jour, aucune image n'est téléchargée tant qu'on n'a pas cliqué sur « Activer la récupération » dans Admin > Copies des images distantes, ou défini `LUDALEX_IMAGES_COPIES_DEMARRAGE_ACTIF=true` pour retrouver l'ancien comportement. Aucun changement de base, de volume ni de format de sauvegarde.

### Mise à jour vers 3.0.0

Sauvegarder la base et le volume des images avant déploiement. Hibernate ajoute la table `reglage` et l'index des dates de parties sans outil de migration ; aucune donnée à migrer, les seuils valent leurs valeurs par défaut. Les nouveaux ZIP v4 ne sont pas lisibles par les versions antérieures : pour revenir en arrière, utiliser un ZIP v1 à v3 pris avant la mise à jour.

### Mise à jour vers 2.0.0

Sauvegarder la base et le volume des images avant déploiement. Hibernate ajoute la table `copie_image` sans outil de migration ; la collecte des URL existantes démarre automatiquement. Prévoir l'espace disque supplémentaire (2 Mo maximum par copie) et conserver le volume `/data/images` avec les données. Les anciens ZIP v1/v2 restent lisibles ; les ZIP v3 ne sont pas lisibles par les anciennes versions. Un retour arrière doit utiliser les données et le volume d'avant mise à jour, pas un ZIP v3.

## Technologies

- Java 25, Spring Boot 4.x, Spring Security, Spring Data JPA
- Thymeleaf + HTMX (servi localement), CSS maison, PWA minimale
- SQLite (dev) et PostgreSQL (prod), schéma généré par Hibernate (pas de migration)
- Docker / docker-compose

## Profils

| Profil | Usage | Base | Authentification |
|---|---|---|---|
| `dev` (défaut) | Développement local, HTTP | SQLite (`ludalex-dev.db`) | **Aucune** |
| `prod` | Docker, HTTPS terminé par Cloudflare | PostgreSQL | **Cloudflare Access obligatoire** |

### Variables d'environnement (prod)

| Variable | Rôle |
|---|---|
| `DB_URL` | URL JDBC PostgreSQL |
| `DB_USERNAME` / `DB_PASSWORD` | Identifiants de la base |
| `CF_ACCESS_TEAM_DOMAIN` | Domaine d'équipe Cloudflare (`xxx.cloudflareaccess.com`) |
| `CF_ACCESS_AUD` | Audience (AUD) de l'application Cloudflare Access |
| `JAVA_OPTS` | Optionnelle, options JVM (défaut : `-Xmx384m -XX:+UseSerialGC -Djava.awt.headless=true`) |
| `LUDALEX_IMAGES_REPERTOIRE` | Optionnelle, volume des images (défaut Docker : `/data/images`) |
| `LUDALEX_VIDEOS_REPERTOIRE` | Volume des vidéos et de la configuration locale (défaut Docker : `/data/videos`) |
| `LUDALEX_VIDEOS_UPLOAD_ACTIF` | Active l'entrée HTTP de dépôt local (défaut : `false`) |
| `LUDALEX_UPLOAD_BIND_IP` / `LUDALEX_UPLOAD_PORT` | IP et port publiés par Docker pour l'upload (défaut : `127.0.0.1:8182`) |
| `LUDALEX_VIDEOS_TAILLE_MAX` | Taille maximale d'un fichier vidéo (défaut : `4GB`) |

Toutes les variables obligatoires manquantes font échouer le démarrage avec un message explicite.

## Authentification

L'application ne gère ni compte, ni mot de passe, ni rôle.

- **prod** : chaque requête doit porter un JWT Cloudflare Access valide (header `Cf-Access-Jwt-Assertion`) : signature, expiration, émetteur et audience. Sans JWT valide : 401 ; mauvaise audience : 403. Aucune identité n'est conservée.
- **dev** : tout est autorisé, sans login ni JWT. Ce mode ne peut pas être activé en `prod`.
- **Exceptions** : `/fin/**` est protégé par son token de fin de partie ; voir `docs/fin-de-partie-qr.md`. Le port local distinct d'upload vidéo n'expose que le dépôt par jeton à usage unique, sans cookie ni JWT, et doit être isolé du réseau public.
- Le CSRF est actif sur les requêtes applicatives modifiantes, y compris l'émission d'un jeton d'upload ; le dépôt local n'utilise pas de cookie.

## Lancer en local (dev)

```bash
C:\USINE_LOGICIELLE\apache-maven\bin\mvn spring-boot:run
```

L'application est servie sur <http://localhost:8181>.

## Lancer avec Docker (prod)

```bash
cp .env.example .env   # puis renseigner les valeurs
docker compose up --build
```

- La JVM est limitée par `-Xmx` (Raspberry Pi) et tourne en mode headless.
- Les images uploadées seront stockées sur le volume `/data/images`.
- Cloudflare doit publier l'application derrière Access, avec la règle Bypass limitée à `/fin/*`.

### Portainer / Arcane

`docker-compose.portainer.yml` est une stack prête à coller (Portainer : Stacks > Add stack ; Arcane : Projects) qui utilise l'image Docker Hub `<DOCKERHUB_USERNAME>/ludalex` (arm64). Les deux services ont un healthcheck : PostgreSQL via `pg_isready`, l'application via une requête HTTP sur son port 8181 (sans curl, avec 120 s de démarrage toléré), visible comme « healthy » dans Portainer ou Arcane. Variables à renseigner dans l'interface : `DOCKERHUB_USERNAME`, `DB_USERNAME`, `DB_PASSWORD`, `CF_ACCESS_TEAM_DOMAIN`, `CF_ACCESS_AUD` ; facultatives : `LUDALEX_TAG` (défaut `latest`), `LUDALEX_PORT` (défaut `8181`), `POSTGRES_DB`, `JAVA_OPTS`.

## Tests

```bash
C:\USINE_LOGICIELLE\apache-maven\bin\mvn test
```

Les tests du minuteur et des interruptions vidéo s'exécutent séparément avec `node --test src/test/js/*.test.js` ; Node.js n'est pas nécessaire au fonctionnement de l'application.

## Documentation

- `docs/database.puml` : modèle de données (PlantUML)
- `docs/fin-de-partie-qr.md` : fin de partie par QR code et configuration Cloudflare
- `docs/exemple-my-ludo/` : exports MyLudo anonymisés servant de jeu d'essai
- `docs/plan-des-changes.md` : plan et décisions du projet
- `CHANGELOG.md` : journal des modifications

## Why

En veille vidéo avec le réglage « passer à la vidéo suivante », la vidéo interrompue est abandonnée : quand le tour de playlist revient sur elle, elle repart de son début. Avec une playlist de deux vidéos et des extraits de 3 minutes, on revoit donc indéfiniment les 3 premières minutes de chacune. Le propriétaire veut, après un tour complet, reprendre chaque vidéo là où elle s'était arrêtée.

## What Changes

- Le réglage de reprise passe de 2 états (reprendre / suivante) à 3 modes :
  - **Reprendre** (0, défaut) : la vidéo interrompue reprend à sa position (inchangé).
  - **Suivante** (1) : la vidéo interrompue est abandonnée, la suivante démarre depuis son début (inchangé).
  - **Tour de playlist** (2, nouveau) : la suivante démarre, et chaque vidéo reprend à sa position mémorisée quand le tour revient sur elle.
- L'administration des réglages affiche ce réglage sous forme de liste de choix, avec l'explication de chacun des trois modes.
- Mode « tour de playlist » :
  - une position est mémorisée par entrée de playlist (la même vidéo dans deux playlists a deux positions distinctes) ;
  - la position est enregistrée à chaque interruption (fin d'extrait en veille, début, pause ou fin de partie) ;
  - une vidéo terminée ou en erreur voit sa position effacée et repart de 0 au tour suivant ;
  - la barre d'espace (saut manuel) ne mémorise aucune position ;
  - la mémoire est volatile côté navigateur : perdue au rechargement complet, conservée au remplacement HTMX du fragment.
- Les valeurs 0 et 1 déjà enregistrées gardent leur sens : pas de breaking change.

## Capabilities

### New Capabilities

### Modified Capabilities
- `playlists-video-veille`: requirement « Reprise ou vidéo suivante au retour » (3 modes, mémoire de position par entrée de playlist).
- `reglages-application`: le réglage de reprise devient un choix à trois valeurs présenté avec l'explication de chaque mode.

## Impact

- Java : `ReglageCle` (réglage à choix, bornes 0 à 2), `AffichageService`, `EtatAffichage` (booléen `repriseSuivante` remplacé par un mode), `templates/admin/reglages.html` (liste de choix et explication des modes), `templates/affichage/etat.html` (attribut `data-reprise`).
- JS : `affichage-videos.js` (mémoire de positions, restauration local et YouTube via `playerVars.start`), éventuel petit module pour la mémoire, tests dans `src/test/js/`.
- Aucun changement de schéma ni de `docs/database.puml` (le réglage reste un entier stocké sous la même clé).
- `README.md`, `CHANGELOG.md` et version du `pom.xml` à mettre à jour ; tests Java des réglages et de l'état d'affichage.

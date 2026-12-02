## Why

Le fondu audio adoucit déjà l'ouverture et la coupure des vidéos, mais l'image apparaît et disparaît brutalement (écran qui passe d'un coup de la veille ou de la partie à la vidéo, et inversement). Un fondu visuel synchronisé avec le fondu audio rend les transitions cohérentes.

## What Changes

- Les lecteurs vidéo (fichier local et YouTube) apparaissent et disparaissent en fondu d'opacité, aux mêmes moments et sur la même durée que le fondu audio : ouverture d'une vidéo, fin d'extrait, fin naturelle, début, pause et fin de partie.
- Aucun nouveau réglage : la durée est celle du réglage existant « Fondu audio des vidéos » ; 0 désactive aussi le fondu visuel.
- Pendant une partie dont le son est désactivé, le fondu audio est sans objet donc le fondu visuel l'est aussi (comportement inchangé).
- Le saut manuel à la barre d'espace reste une coupure franche en sortie ; la vidéo suivante apparaît en fondu.
- Le réglage est renommé dans l'administration : « Fondu audio et vidéo des vidéos (secondes) » (clé inchangée).

## Capabilities

### New Capabilities

### Modified Capabilities
- `playlists-video-veille`: nouveau requirement « Fondu visuel des vidéos ».
- `reglages-application`: le libellé et l'explication du réglage de fondu mentionnent l'image.

## Impact

- JS : `affichage-videos.js` (l'opacité des lecteurs suit la courbe du fondu audio) ; tests dans `src/test/js/`.
- Java : libellé et explication de `VIDEO_FONDU_SECONDES` dans `ReglageCle` ; test du catalogue.
- Aucune évolution de schéma, de clé de réglage ni de `docs/database.puml` ; pas de breaking change.
- `README.md`, `CHANGELOG.md`, version du `pom.xml` et cache PWA (`sw.js`) à mettre à jour.

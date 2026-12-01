## Why

Quand une playlist vidéo est active, la veille alterne vidéos et diaporama d'images, ce qui dilue la diffusion vidéo. Entre deux extraits, seules les statistiques des dernières parties et le QR de lancement ont de la valeur. Les coupures de son sont par ailleurs brutales (fin d'extrait, fin de vidéo, début de partie) et l'écran ne permet pas de passer à la vidéo suivante.

## What Changes

- En veille, si au moins une playlist active contient une vidéo, le diaporama d'images n'est plus affiché : la phase de veille entre deux extraits ne montre que les statistiques des dernières parties et le QR de lancement (affiché en permanence). Le cycle extrait/veille est conservé.
- Si aucune vidéo n'est lisible (playlist active vide, toutes les vidéos en erreur), la veille revient au diaporama d'images actuel.
- Nouveau réglage d'administration : au retour de la vidéo (après la veille ou une partie), reprendre la vidéo interrompue à sa position (comportement actuel, par défaut) ou passer à la vidéo suivante de la playlist.
- En mode affichage, la barre d'espace passe à la vidéo suivante de la playlist pendant la lecture vidéo.
- Fondu audio d'ouverture et de fermeture des vidéos locales et YouTube (volume du lecteur), y compris au début d'une partie ; durée réglable en administration, 0 pour désactiver.

Aucun breaking change : les valeurs par défaut conservent le comportement existant, sauf le fondu (2 s par défaut, désactivable).

## Capabilities

### New Capabilities

Aucune.

### Modified Capabilities

- `playlists-video-veille`: veille sans images pendant la diffusion, reprise ou vidéo suivante, touche espace, fondu audio.
- `diaporama-veille`: exception au diaporama quand des vidéos sont lisibles ; QR de lancement permanent dans ce cas.
- `reglages-application`: réglages de reprise (reprendre ou suivante) et de durée du fondu.

## Impact

- Java : `AffichageService`, `EtatAffichage` (indicateur de diffusion vidéo, signature), `ReglageCle` et service de réglages, page d'administration des réglages, requête de détection d'une playlist active non vide.
- Front : `affichage.js` (rotation sans images, QR permanent), `affichage-videos.js` (reprise/suivante, touche espace, fondu, repli images), `etat.html` (attributs `data-`).
- Documentation : `README.md`, `CHANGELOG.md`, version `pom.xml`.
- Limites connues : le volume des vidéos est en lecture seule sur iOS/Safari (pas de fondu) ; les publicités YouTube ne sont pas garanties couvertes par le fondu.

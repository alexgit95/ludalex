## 1. Réglage à trois modes (Java)

- [x] 1.1 Étendre `ReglageCle` : notion de réglage à choix (valeur, libellé, explication par mode) ; `VIDEO_REPRISE_SUIVANTE` de 0 à 2, défaut 0, libellé « Au retour de la vidéo »
- [x] 1.2 Remplacer `repriseSuivante` (booléen) par un mode de reprise dans `EtatAffichage` et `AffichageService`
- [x] 1.3 `templates/admin/reglages.html` : liste de choix avec l'explication de chacun des trois modes ; section de rétablissement inchangée
- [x] 1.4 `templates/affichage/etat.html` : attribut `data-reprise` (veille et partie) à la place de `data-reprise-suivante`

## 2. Mémoire de position (JS)

- [x] 2.1 Mémoire de positions (dans affichage-videos.js) par `entreeId` (enregistrer, lire, effacer, ignorer une position proche de la fin)
- [x] 2.2 `affichage-videos.js` : lire le mode `data-reprise`, enregistrer la position avant `detruireLecteur()` au retour en mode `tour`, sans enregistrement au saut par barre d'espace
- [x] 2.3 Restaurer la position : `currentTime` après `loadedmetadata` pour le local, `playerVars.start` à la création du lecteur YouTube
- [x] 2.4 Effacer la position sur `ended` et sur erreur

## 3. Tests

- [x] 3.1 Java : `ReglagesServiceTest` (valeurs 0, 1, 2 valides, 3 refusé), `AffichageServiceTest`, `AffichageControllerTest` (`data-reprise`), `ReglagesAdminControllerTest` (liste de choix et explications)
- [x] 3.2 JS : mémoire de positions, tour à deux vidéos, partie, vidéo terminée, saut manuel, même vidéo dans deux playlists, playlist d'une vidéo, YouTube (`playerVars.start`) ; adapter les tests existants utilisant `repriseSuivante`

## 4. Documentation et version

- [x] 4.1 `README.md` : décrire les trois modes de reprise
- [x] 4.2 `CHANGELOG.md` (`[Added]`, `[Changed]`) et incrémenter la version dans `pom.xml` et le changelog (identiques)

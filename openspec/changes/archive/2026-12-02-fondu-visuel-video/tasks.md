## 1. Fondu visuel (JS)

- [x] 1.1 `affichage-videos.js` : `fixerVolume` applique aussi l'opacité aux conteneurs `#lecteur-local` et `#lecteur-youtube` (le fondu suit la courbe audio, zone au fond uni)
- [x] 1.2 Le bouton de démarrage est un enfant de la zone (non affecté par l'opacité des lecteurs) : aucun changement nécessaire
- [x] 1.3 Désactiver le fondu visuel si `prefers-reduced-motion: reduce` (opacité à 1)
- [x] 1.4 Vérifier que le saut à la barre d'espace reste franc en sortie et que la vidéo suivante apparaît en fondu

## 2. Libellé du réglage (Java)

- [x] 2.1 `ReglageCle.VIDEO_FONDU_SECONDES` : libellé « Fondu audio et vidéo des vidéos (secondes) » et explication mentionnant l'image ; adapter les tests concernés

## 3. Tests

- [x] 3.1 JS : opacité 0 vers 1 à l'ouverture, 1 vers 0 avant fin d'extrait, avant partie, fondu 0, partie sans son, lecture bloquée (opacité 1), saut espace ; enrichir les mocks des lecteurs (propriété `style`)

## 4. Documentation et version

- [x] 4.1 `README.md` : décrire le fondu visuel
- [x] 4.2 `CHANGELOG.md` (`[Added]`, `[Changed]`), version du `pom.xml` identique, cache PWA `sw.js`

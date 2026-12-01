## 1. Réglages

- [x] 1.1 Ajouter `VIDEO_REPRISE_SUIVANTE` (0..1, défaut 0) et `VIDEO_FONDU_SECONDES` (0..10, défaut 2) à `ReglageCle`
- [x] 1.2 Adapter la page d'administration des réglages (liste « Reprendre / Suivante », champ durée du fondu, rétablissement par défaut)
- [x] 1.3 Tests JUnit : valeurs par défaut, bornes, clé inconnue

## 2. Serveur d'affichage

- [x] 2.1 Détecter une playlist active contenant au moins une vidéo (requête paginée/limitée)
- [x] 2.2 Ajouter `videosActives`, la reprise et le fondu à `EtatAffichage` et à la signature de veille dans `AffichageService`
- [x] 2.3 Exposer les `data-` correspondants dans `etat.html` (`#veille-rotation`)
- [x] 2.4 Tests JUnit/Mockito : veille avec/sans playlist active non vide, signature modifiée par les réglages

## 3. Veille sans images (front)

- [x] 3.1 `affichage.js` : si `data-videos` et pas de repli, ne plus afficher d'images, garder la vue « global » et le QR permanent
- [x] 3.2 `affichage-videos.js` : signaler le repli sur les images (aucune vidéo lisible) et le réinitialiser
- [x] 3.3 Mettre à jour les tests JS (`src/test/js`)

## 4. Reprise ou suivante

- [x] 4.1 `reprendre()` : appliquer le réglage après veille et après partie
- [x] 4.2 Tests JS : reprendre, suivante après veille, suivante après partie, fin de playlist

## 5. Barre d'espace

- [x] 5.1 Gestionnaire `keydown` (phase vidéo uniquement, `preventDefault`, anti-rafale) et gestion du focus de l'iframe YouTube
- [x] 5.2 Tests JS : en vidéo, hors vidéo, appuis répétés

## 6. Fondu audio

- [x] 6.1 Module de fondu (volume local et `setVolume` YouTube), détection d'un volume non modifiable, durée 0 = désactivé
- [x] 6.2 Fondu d'ouverture, fondu avant fin d'extrait et avant fin de vidéo
- [x] 6.3 Fondu avant début de partie : différer l'échange HTMX puis relancer la requête d'état
- [x] 6.4 Tests JS avec horloge simulée

## 7. Documentation et livraison

- [x] 7.1 Mettre à jour `README.md` (veille sans images, réglages, touche espace, fondu, limites iOS/YouTube)
- [x] 7.2 Mettre à jour `CHANGELOG.md` et incrémenter la version (identique dans `pom.xml`)
- [x] 7.3 Lancer les tests avec le Maven de `C:\USINE_LOGICIELLE\apache-maven\bin`

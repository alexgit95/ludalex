## 1. Réglages (back)

- [x] 1.1 Étendre `ReglageCle` : groupe, description exacte, unité, type (entier ou booléen) ; renseigner les 5 réglages existants
- [x] 1.2 Ajouter les 6 réglages de partie (extrait, intermède en tours, son, taille du QR, QR visible, QR caché) avec défauts et bornes
- [x] 1.3 Adapter `ReglagesService` et la validation pour le type booléen (0/1)
- [x] 1.4 Tests JUnit : défauts, bornes, booléen, clé inconnue, rétablissement

## 2. Administration des réglages

- [x] 2.1 Regrouper les lignes par thème dans le contrôleur et le modèle
- [x] 2.2 Refondre `admin/reglages.html` : titres par groupe, explication, unité, défaut, bornes, case à cocher pour le booléen, section de rétablissement avec les mêmes libellés
- [x] 2.3 Tests du contrôleur (affichage des explications, enregistrement, valeur invalide, booléen)

## 3. État d'affichage

- [x] 3.1 Exposer dans `EtatAffichage` les paramètres de `EN_COURS` (extrait, tours, son, taille, QR visible, QR caché) et les inclure dans la signature
- [x] 3.2 Placer ces valeurs en `data-*` sur `#rotation` dans `etat.html`
- [x] 3.3 Tests `AffichageServiceTest` et `AffichageControllerTest`

## 4. Cycle vidéo (JS)

- [x] 4.1 `rotation-video.js` : durées par contexte (veille, partie) avec état partagé
- [x] 4.2 `affichage-videos.js` : « en diffusion » (`#veille-rotation` ou `#rotation`), ne plus suspendre au début d'une partie, fondu puis intermède immédiat
- [x] 4.3 Compter les tours de rotation pour terminer l'intermède de partie
- [x] 4.4 Pause et victoire : suspension avec fondu, reprise selon le réglage « reprendre / suivante »
- [x] 4.5 Barre d'espace opérationnelle en phase vidéo d'une partie
- [x] 4.6 Lecture muette sans fondu ni bouton quand le son en partie est désactivé
- [x] 4.7 Tests JS (`src/test/js`) : cycle partagé, durées par contexte, tours, mémoire de position

## 5. Rotation de partie

- [x] 5.1 `affichage.js` : retirer les images de la rotation quand une vidéo est lisible, rétablir si aucune
- [x] 5.2 Redémarrer à la confrontation à chaque intermède et signaler la fin de tour
- [x] 5.3 Tests JS de la rotation (tours, vues vides sautées, sans images)

## 6. QR en surimpression

- [x] 6.1 CSS : mode compact `position: fixed` bas-droit, fond blanc avec marge, taille `--taille-qr` en `vmin`, transition `opacity`, `prefers-reduced-motion`
- [x] 6.2 JS : activer le mode compact en phase vidéo, clignotement visible/caché, durée cachée 0 = permanent, réapplication après `htmx:afterSettle`
- [x] 6.3 `visibility: hidden` et `aria-hidden` pendant la phase cachée ; aucun QR compact en veille, intermède, pause ou victoire
- [x] 6.4 Tests JS du minuteur de clignotement et des modes

## 7. Documentation et livraison

- [x] 7.1 Mettre à jour `README.md` (diffusion en partie, réglages, taille du QR selon l'écran)
- [x] 7.2 Mettre à jour `CHANGELOG.md` et incrémenter la version dans `pom.xml` (versions identiques)
- [x] 7.3 Exécuter la suite de tests avec le Maven de `C:\USINE_LOGICIELLE\apache-maven\bin`
- [ ] 7.4 Vérification manuelle du scan du QR sur la tablette 10 pouces (≈ 22 %) et sur la TV 40 pouces (≈ 16 %)

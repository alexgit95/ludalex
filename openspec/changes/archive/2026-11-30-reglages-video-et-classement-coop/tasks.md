## 1. Réglages de durée

- [x] 1.1 Ajouter `VIDEO_EXTRAIT_MINUTES` (10, 1 à 120) et `VIDEO_VEILLE_MINUTES` (1, 1 à 60) à `ReglageCle`
- [x] 1.2 Vérifier l'affichage et l'enregistrement dans l'administration des réglages et la restauration de sauvegarde
- [x] 1.3 Tests : valeurs par défaut, bornes, rétablissement, validation de sauvegarde

## 2. État d'affichage

- [x] 2.1 Injecter `ReglagesService` dans `AffichageService` et ajouter `extraitMinutes` et `veilleMinutes` à `EtatAffichage`
- [x] 2.2 Inclure les deux durées dans la signature de l'état VEILLE
- [x] 2.3 Exposer `data-extrait-minutes` et `data-veille-minutes` sur `#veille-rotation` dans `etat.html`
- [x] 2.4 Tests : l'état VEILLE reflète les réglages et sa signature change quand un réglage change

## 3. Cycle vidéo côté navigateur

- [x] 3.1 Remplacer les constantes de `rotation-video.js` par des durées configurables (`configurer`) avec conservation du temps écoulé de la phase
- [x] 3.2 Appeler la configuration depuis `affichage-videos.js` à chaque remplacement du fragment et réarmer le minuteur (bascule immédiate si l'écoulé dépasse la nouvelle durée)
- [x] 3.3 Tests JS (`src/test/js`) : défauts, allongement, réduction sous l'écoulé, changement pendant la veille

## 4. Classements par type de jeu

- [x] 4.1 Ajouter `cooperatif` à `JoueurResultat` et au `group by` de `StatistiquesGlobalesRepository.joueurs()`
- [x] 4.2 Produire dans `StatistiquesGlobalesService` deux classements (non coopératif, coopératif) avec seuil minimal appliqué à chacun, anonymisés exclus
- [x] 4.3 Ajouter `classementCooperatif` à `InstantaneStatistiques.Joueurs` et afficher deux blocs dans `statistiques/blocs.html`
- [x] 4.4 Tests : séparation par type, seuil par type, victoire collective, défaite, anonymisés, liste vide

## 5. Documentation et livraison

- [x] 5.1 Mettre à jour `README.md`
- [x] 5.2 Mettre à jour `CHANGELOG.md` et incrémenter la version identique dans `pom.xml`
- [x] 5.3 Exécuter la suite de tests Maven complète

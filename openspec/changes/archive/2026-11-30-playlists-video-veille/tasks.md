## 1. Décisions et préparation

- [x] 1.1 Confirmer avec l'utilisateur les formats MP4/WebM, la limite initiale de 4 Gio, le redémarrage de lecture au rechargement et l'exclusion de l'IP et du port du ZIP.
- [ ] 1.2 Vérifier sur l'appareil cible les contraintes du lecteur YouTube intégré, du recadrage et de la lecture automatique avec son ; arrêter ou définir un repli explicite si le plein écran demandé est incompatible.
- [x] 1.3 Faire approuver et mettre à jour la politique de sécurité du projet pour l'entrée locale dédiée sans JWT, sans modifier la protection des routes publiques.

## 2. Modèle et bibliothèque

- [x] 2.1 Créer les entités et accès de bibliothèque, playlists, ordre, activation et occurrences compatibles SQLite/PostgreSQL ; mettre à jour `docs/database.puml` et les tests.
- [x] 2.2 Implémenter les services de gestion des vidéos et playlists, le contrôle des liens YouTube, la confirmation de suppression et les tests des règles d'ordre et de références.
- [x] 2.3 Implémenter le volume vidéo sans analyse du contenu, les limites de taille, les noms générés, la lecture en flux avec plages et le téléchargement individuel sécurisé ; tester les limites et les fichiers illisibles.
- [x] 2.4 Ajouter l'administration Thymeleaf/HTMX de la bibliothèque et des playlists, avec activation, réordonnancement, suppression, téléchargement et protections JWT/CSRF ; tester les parcours.

## 3. Upload local

- [x] 3.1 Implémenter la configuration persistante locale d'IP et port, leurs validations et l'interface d'administration de génération de commande `curl` ; tester la persistance et les entrées invalides.
- [x] 3.2 Implémenter l'émission protégée et la réservation atomique des jetons hachés, limités à une tentative et expirant au démarrage ; tester expiration, concurrence, réutilisation et absence de fuite dans les journaux.
- [x] 3.3 Créer l'entrée HTTP dédiée à la seule opération de dépôt, sans cookie ni accès aux autres routes ; vérifier son isolation du listener public, le rejet des headers forgés et les protections du reste de l'application.
- [x] 3.4 Implémenter l'écriture en flux borné, les limites de taille, d'espace, de durée et de concurrence, la publication atomique et le nettoyage des temporaires ; tester les échecs et redémarrages.
- [x] 3.5 Configurer le volume et le port dédiés dans les configurations Docker concernées et documenter le filtrage LAN, le risque HTTP et la commande sans changement Cloudflare.

## 4. Lecture en veille

- [x] 4.1 Implémenter l'orchestration des playlists actives et des créneaux de dix minutes de lecture effective / une minute de veille ; tester ordre, boucle, vidéos courtes et listes vides.
- [x] 4.2 Intégrer les lecteurs locaux et YouTube, la couverture de l'écran, le son et les replis conformes aux restrictions du navigateur et de YouTube.
- [x] 4.3 Préserver position et minuteur lors des remplacements HTMX et interruptions par une partie ; arrêter le son et tester la reprise, les rechargements et les vidéos indisponibles.
- [ ] 4.4 Vérifier dans un navigateur réel sur les appareils cibles le plein écran, le recadrage, les commandes YouTube, l'autoplay, l'absence de QR superposé et la stabilité mémoire en longue durée.

## 5. Sauvegarde et restauration

- [x] 5.1 Exclure les données et fichiers vidéo ainsi que la configuration locale du ZIP, sans régresser sur l'export générique des réglages existants ; tester anciens et nouveaux ZIP.
- [x] 5.2 Ajouter l'avertissement de suppression et coordonner restauration, lectures et uploads ; supprimer playlists et vidéos après réussite en conservant la configuration locale.
- [x] 5.3 Coordonner transaction, images et vidéos avec un journal sur les deux volumes et un marqueur de commit en base ; rétablir les fichiers avant commit ou terminer le nettoyage après redémarrage, et tester les pannes à chaque étape.

## 6. Documentation et validation

- [x] 6.1 Mettre à jour README et documentation d'exploitation : administration, `curl`, réseau local HTTP, formats, limites, YouTube, sauvegarde, suppression et retour arrière.
- [x] 6.2 Incrémenter la version majeure dans le POM et le CHANGELOG, documenter les breaking changes et leurs étapes de migration.
- [ ] 6.3 Exécuter les tests ciblés Java et sécurité avec le Maven imposé, les tests de restauration et les vérifications navigateur ; vérifier les deux moteurs et consigner toute limite non testée.

## Validations différées après archivage

Les tâches 1.2, 4.4 et 6.3 restent ouvertes et devront être réalisées ultérieurement : lecture locale et YouTube avec son sur le Chromium cible, plein écran et stabilité longue durée, tests sur PostgreSQL réel et vérification Docker ainsi que de l'isolation réseau du port d'upload. Les essais en mode H2 PostgreSQL ne remplacent pas un test sur PostgreSQL réel.
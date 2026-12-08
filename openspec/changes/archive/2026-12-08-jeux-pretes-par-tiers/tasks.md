## 1. Modèle et règles métier

- [x] 1.1 Créer l'entité et le dépôt des prêts reçus, avec prêteur, dates, historique par jeu et garantie d'un seul prêt reçu en cours; mettre à jour `docs/database.puml`.
- [x] 1.2 Implémenter l'enregistrement et le retour d'un prêt reçu, avec validation des noms et dates, verrouillage des écritures concurrentes et tests unitaires.
- [x] 1.3 Exposer sur la fiche du jeu l'historique des prêts reçus, du plus récent au plus ancien.

## 2. Catalogue et disponibilité des parties

- [x] 2.1 Afficher dans le catalogue principal et la fiche le statut du prêt reçu en cours ou rendu, sans supprimer ni masquer les jeux rendus.
- [x] 2.2 Filtrer les jeux rendus des choix de lancement direct et refuser aussi leur lancement dans le service métier; tester les prêts en cours, les retours et les tentatives invalides.
- [x] 2.3 Vérifier par des tests que la création et la modification rétroactives de parties restent permises pour un jeu rendu.

## 3. Valorisation et statistiques

- [x] 3.1 Exclure les jeux prêtés reçus des agrégats de valeur, prix moyen, achats et investissement de la ludothèque, sans les exclure du catalogue ni des statistiques de parties.
- [x] 3.2 Ajouter des tests d'agrégation couvrant les jeux possédés avec/sans prix, les prêts reçus en cours et les jeux rendus.

## 4. Sauvegarde et restauration

- [x] 4.1 Ajouter les prêts reçus au ZIP v5 et au manifeste, en conservant l'ordre d'import et la validation du compteur.
- [x] 4.2 Restaurer les prêts reçus avec leurs jeux et dates; accepter les ZIP v1 à v4 sans en créer, et tester les formats ainsi que les moteurs SQLite/PostgreSQL pris en charge.

## 5. Documentation et validation

- [x] 5.1 Mettre à jour `README.md`, `CHANGELOG.md` et la version de `pom.xml` conformément aux règles du projet.
- [x] 5.2 Exécuter les tests ciblés puis la suite Maven avec le binaire requis, et corriger toute régression liée au changement.
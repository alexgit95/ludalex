## 1. Agrégation et service métier

- [x] 1.1 Ajouter au dépôt des parties les requêtes de lieux distincts avec compteurs, de parties sans lieu et de mise à jour en lot des lieux exacts.
- [x] 1.2 Ajouter un service de fusion avec validation du nom canonique, des lieux sources, de la sélection non vide et d'une transaction atomique.
- [x] 1.3 Invalider le cache des données statistiques après une fusion validée.

## 2. Interface administrative

- [x] 2.1 Ajouter `Admin > Lieux` à la navigation et afficher les lieux distincts avec leurs compteurs.
- [x] 2.2 Ajouter la sélection multiple, le champ du nom canonique, l'aperçu du nombre de parties affectées et la confirmation CSRF.
- [x] 2.3 Ajouter depuis « Sans lieu » un lien vers la liste filtrée des parties concernées.

## 3. Filtre des parties

- [x] 3.1 Étendre la liste des parties avec un filtre lieu exact et sans lieu, combinable avec le filtre jeu.
- [x] 3.2 Conserver les filtres jeu et lieu dans la pagination.

## 4. Tests et documentation

- [x] 4.1 Ajouter les tests JUnit et MVC pour la liste, les compteurs, la validation, la fusion atomique, CSRF et les liens sans lieu.
- [x] 4.2 Ajouter les tests de filtres combinés, pagination et recalcul des statistiques après fusion.
- [x] 4.3 Mettre à jour `README.md` et `CHANGELOG.md`, puis incrémenter la version du `pom.xml` et du changelog.

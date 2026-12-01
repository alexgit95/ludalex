## 1. Agrégation et sélection métier

- [x] 1.1 Ajouter au dépôt une agrégation par joueur et jeu sur les parties terminées de la période, avec exclusion des joueurs anonymisés et comptage des parties et victoires.
- [x] 1.2 Sélectionner dans le service le ou les jeux au taux exact maximal de chaque joueur parmi les couples atteignant le minimum configuré; ajouter au modèle les lignes avec taux et ratio.
- [x] 1.3 Ajouter les tests du dépôt et du service couvrant la période, le seuil par joueur-jeu, les parties exclues, les joueurs anonymisés et les ex æquo.

## 2. Présentation et livraison

- [x] 2.1 Ajouter le classement au bloc « Joueurs » avec nom du jeu, taux, ratio victoires/parties et texte d’aide indiquant dynamiquement le minimum configuré.
- [x] 2.2 Vérifier le rendu et la compatibilité des agrégations avec SQLite et PostgreSQL dans les tests existants; exécuter les tests Java concernés avec le Maven imposé par le dépôt.
- [x] 2.3 Mettre à jour `README.md`, ajouter l’entrée correspondante au `CHANGELOG.md` et incrémenter à l’identique la version du `pom.xml` et celle du changelog.
# declaration-parties Specification

## Purpose
Déclaration, modification, suppression et liste des parties terminées, scores, gagnants et lieux avec autocomplétion.
## Requirements
### Requirement: Déclaration d'une partie terminée
Le système SHALL permettre de déclarer une partie terminée en sélectionnant un jeu, au moins un joueur actif, une date, un lieu facultatif, au moins un gagnant (jeu compétitif) et des scores facultatifs.

#### Scenario: Partie compétitive valide
- **WHEN** l'utilisateur déclare une partie de « Catan » avec Alex, Marie et Paul, gagnant Marie, scores 8, 10 et 6
- **THEN** la partie est enregistrée avec les trois participations, Marie marquée gagnante

#### Scenario: Date par défaut
- **WHEN** l'utilisateur ouvre le formulaire de déclaration
- **THEN** la date proposée est celle du jour

#### Scenario: Date future
- **WHEN** l'utilisateur saisit une date postérieure à aujourd'hui
- **THEN** le système refuse

#### Scenario: Aucun gagnant
- **WHEN** l'utilisateur valide une partie compétitive sans gagnant
- **THEN** le système refuse

#### Scenario: Plusieurs gagnants
- **WHEN** l'utilisateur désigne deux gagnants
- **THEN** les deux participations sont marquées gagnantes

#### Scenario: Gagnant hors participants
- **WHEN** un gagnant ne figure pas parmi les joueurs de la partie
- **THEN** le système refuse

#### Scenario: Joueur en double
- **WHEN** le même joueur est ajouté deux fois à la partie
- **THEN** le système refuse

#### Scenario: Joueur anonymisé
- **WHEN** l'utilisateur cherche à ajouter un joueur anonymisé
- **THEN** il n'est pas proposé et la soumission le contenant est refusée

### Requirement: Scores facultatifs
Le système SHALL accepter des scores numériques entiers, saisis pour tout ou partie des joueurs, ou aucun.

#### Scenario: Aucun score
- **WHEN** l'utilisateur déclare une partie sans score
- **THEN** la partie est enregistrée avec des scores vides

#### Scenario: Score non numérique
- **WHEN** l'utilisateur saisit « abc » comme score
- **THEN** le système refuse

### Requirement: Lieu en texte libre avec autocomplétion
Le système SHALL accepter un lieu facultatif en texte libre (100 caractères maximum) et proposer, pendant la saisie, les lieux déjà utilisés dans des parties précédentes.

#### Scenario: Suggestions
- **WHEN** l'utilisateur tape « Mai » et qu'une partie existe au lieu « Maison de Marie »
- **THEN** « Maison de Marie » est proposé

#### Scenario: Aucune suggestion
- **WHEN** aucun lieu connu ne correspond à la saisie
- **THEN** aucune suggestion n'est affichée et la saisie libre reste possible

#### Scenario: Nombre limité de suggestions
- **WHEN** plus de dix lieux correspondent
- **THEN** au plus dix suggestions sont renvoyées, sans doublon

#### Scenario: Lieu trop long
- **WHEN** l'utilisateur saisit un lieu de plus de 100 caractères
- **THEN** le système refuse

### Requirement: Liste des parties
Le système SHALL afficher la liste paginée des parties, de la plus récente à la plus ancienne, avec filtre par jeu.

#### Scenario: Liste filtrée
- **WHEN** l'utilisateur filtre sur « Catan »
- **THEN** seules les parties de ce jeu sont listées, par page

### Requirement: Modification et suppression d'une partie
Le système SHALL permettre de modifier une partie terminée avec les mêmes règles de validité qu'à la création, et de la supprimer après confirmation.

#### Scenario: Correction du gagnant
- **WHEN** l'utilisateur change le gagnant d'une partie terminée
- **THEN** la modification est enregistrée

#### Scenario: Suppression confirmée
- **WHEN** l'utilisateur confirme la suppression d'une partie
- **THEN** la partie, ses participations et ses équipes sont supprimées

### Requirement: Vérification des participations d'un joueur
Le système SHALL indiquer si un joueur a participé à au moins une partie, pour permettre l'anonymisation ou la suppression physique du joueur.

#### Scenario: Joueur avec participation
- **WHEN** le service des joueurs demande si un joueur a des participations
- **THEN** la réponse est affirmative s'il figure dans au moins une partie

### Requirement: Aperçu du jeu choisi
Le formulaire de déclaration d'une partie SHALL afficher l'image et le nom du jeu sélectionné dès le choix, et les retirer si aucun jeu n'est sélectionné.

#### Scenario: Choix d'un jeu
- **WHEN** l'utilisateur sélectionne un jeu
- **THEN** son image et son nom apparaissent dans le formulaire

#### Scenario: Aucun jeu
- **WHEN** aucun jeu n'est sélectionné
- **THEN** aucun aperçu n'est affiché

### Requirement: Variante libre d'une partie terminée
Pour un jeu marqué comme proposant des campagnes, enquêtes ou versions, le formulaire de déclaration ou de modification d'une partie SHALL permettre de saisir un libellé libre facultatif de 200 caractères maximum. Le libellé SHALL être conservé avec la partie et affiché dans l'historique. Désactiver ultérieurement l'indicateur du jeu SHALL conserver les libellés des parties déjà enregistrées.

#### Scenario: Déclarer une partie avec une variante
- **WHEN** l'utilisateur déclare une partie d'un jeu proposant des variantes et saisit un libellé
- **THEN** la partie est enregistrée avec ce libellé et celui-ci apparaît dans l'historique

#### Scenario: Déclarer une partie sans variante
- **WHEN** l'utilisateur déclare une partie d'un jeu proposant des variantes sans renseigner le libellé
- **THEN** la partie est enregistrée sans variante

#### Scenario: Jeu sans variantes
- **WHEN** l'utilisateur déclare une partie d'un jeu ne proposant pas de variantes
- **THEN** aucun champ de variante n'est présenté et la partie est enregistrée sans variante

#### Scenario: Désactiver les variantes du jeu
- **WHEN** l'utilisateur désactive l'indicateur d'un jeu qui possède des parties avec variantes
- **THEN** les variantes des parties existantes restent enregistrées et visibles dans l'historique

#### Scenario: Libellé trop long
- **WHEN** l'utilisateur saisit un libellé de plus de 200 caractères
- **THEN** la soumission est refusée

### Requirement: Déclaration rétroactive après le retour d'un jeu
Le système SHALL permettre de déclarer ou modifier une partie terminée pour un jeu prêté par un tiers, même si ce jeu a depuis été rendu. La règle de possession applicable au lancement d'une partie en direct SHALL pas bloquer l'enregistrement d'une partie passée.

#### Scenario: Déclarer une partie passée d'un jeu rendu
- **WHEN** l'utilisateur déclare une partie terminée jouée avant le retour d'un jeu prêté par un tiers
- **THEN** la partie est enregistrée selon les règles normales de déclaration rétroactive

#### Scenario: Modifier une partie passée d'un jeu rendu
- **WHEN** l'utilisateur corrige une partie terminée associée à un jeu rendu
- **THEN** la modification est traitée selon les règles normales de modification d'une partie

### Requirement: Filtrer les parties par lieu
Le système SHALL permettre de filtrer la liste paginée des parties par lieu exact ou par absence de lieu, en combinant éventuellement ce filtre avec le jeu sélectionné.

#### Scenario: Filtre sur un lieu exact
- **WHEN** l'utilisateur filtre les parties sur « Cormeilles-en-Parisis »
- **THEN** seules les parties portant exactement ce lieu sont listées, par page

#### Scenario: Filtre sans lieu
- **WHEN** l'utilisateur filtre les parties sur « Sans lieu »
- **THEN** seules les parties dont le lieu est null ou vide sont listées

#### Scenario: Combinaison jeu et lieu
- **WHEN** l'utilisateur combine un jeu et un lieu
- **THEN** seules les parties correspondant aux deux filtres sont listées

#### Scenario: Conservation des filtres dans la pagination
- **WHEN** le filtre lieu ou sans lieu retourne plusieurs pages
- **THEN** les liens de pagination conservent les filtres jeu et lieu


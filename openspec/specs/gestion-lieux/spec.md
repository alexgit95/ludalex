# gestion-lieux Specification

## Purpose
TBD - created by archiving change gestion-lieux. Update Purpose after archive.
## Requirements
### Requirement: Consulter les lieux utilisés
L'administration SHALL afficher les libellés de lieux distincts utilisés par les parties, avec le nombre de parties associées, et SHALL afficher séparément le nombre de parties sans lieu.

#### Scenario: Liste des lieux
- **WHEN** l'utilisateur ouvre Administration > Lieux
- **THEN** chaque lieu exact est listé avec le nombre de parties qui l'utilisent

#### Scenario: Parties sans lieu
- **WHEN** des parties ont un lieu null ou vide
- **THEN** elles sont comptées dans une ligne « Sans lieu » distincte

### Requirement: Fusionner plusieurs lieux
Le système SHALL permettre de sélectionner plusieurs libellés existants exacts, de saisir un nom canonique obligatoire de 100 caractères maximum et de remplacer tous les lieux sources par ce nom canonique après confirmation CSRF.

#### Scenario: Fusion valide
- **WHEN** l'utilisateur sélectionne « Cormeilles-en-Parisis », « COrmeilles en Parisis » et « Cormeilles », saisit « Cormeilles-en-Parisis », confirme et valide
- **THEN** toutes les parties correspondant exactement à ces trois libellés utilisent le nom canonique

#### Scenario: Aucun lieu sélectionné
- **WHEN** l'utilisateur confirme une fusion sans lieu source
- **THEN** le système refuse sans modifier les parties

#### Scenario: Nom canonique vide ou trop long
- **WHEN** l'utilisateur saisit un nom vide ou supérieur à 100 caractères
- **THEN** le système refuse sans modifier les parties

#### Scenario: Confirmation d'opération
- **WHEN** l'utilisateur sélectionne des lieux puis ouvre la confirmation
- **THEN** le système affiche les libellés sources et le nombre de parties qui seront modifiées

#### Scenario: CSRF manquant
- **WHEN** une requête de fusion ne porte pas de jeton CSRF valide
- **THEN** le système répond 403 et ne modifie aucune partie

### Requirement: Liens vers les parties sans lieu
L'administration SHALL fournir un lien depuis la ligne « Sans lieu » vers la liste paginée des parties dont le lieu est null ou vide.

#### Scenario: Ouvrir les parties sans lieu
- **WHEN** l'utilisateur clique sur « Sans lieu »
- **THEN** la liste des parties n'affiche que les parties dont le lieu est null ou vide


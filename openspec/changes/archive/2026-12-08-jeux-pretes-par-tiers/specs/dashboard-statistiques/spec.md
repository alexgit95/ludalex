## MODIFIED Requirements

### Requirement: Chiffres clés
Le système SHALL afficher le nombre de parties de la période avec son évolution par rapport à la période précédente de même durée, le nombre de jeux distincts joués sur le total des jeux catalogués, le nombre de joueurs actifs, le nombre de jeux coopératifs catalogués, la valeur et le prix moyen des jeux possédés, les prêts en cours et de la période, et la série de semaines consécutives avec au moins une partie. Les jeux prêtés par un tiers SHALL être exclus de la valeur, du prix moyen et du nombre de jeux possédés sans prix; leurs parties restent incluses dans les statistiques de parties.

#### Scenario: Évolution
- **WHEN** 12 parties ont été jouées sur la période et 8 sur la précédente
- **THEN** le chiffre clé affiche 12 avec une évolution de +50 %

#### Scenario: Valeur partielle
- **WHEN** 3 jeux possédés sur 40 n'ont pas de prix et d'autres jeux du catalogue sont prêtés par des tiers
- **THEN** la valeur et le prix moyen excluent les jeux prêtés, et le chiffre « sans prix » porte sur les seuls jeux possédés

#### Scenario: Parties jouées avec un jeu prêté
- **WHEN** un jeu actuellement prêté ou déjà rendu a des parties terminées pendant la période
- **THEN** ces parties restent comptées dans les statistiques de parties

### Requirement: Statistiques de la ludothèque
Le système SHALL afficher les achats par mois et par année, l'investissement cumulé, les jeux les plus chers et le nombre de jeux possédés sans prix ou sans date d'achat. Les jeux prêtés par des tiers SHALL être exclus de ces mesures de possession et d'investissement, même si un prix ou une date d'achat leur est renseigné.

#### Scenario: Date d'achat absente
- **WHEN** un jeu possédé n'a pas de date d'achat
- **THEN** il est exclu des achats par mois et compté parmi les jeux possédés sans date d'achat

#### Scenario: Jeu prêté exclu de l'investissement
- **WHEN** un jeu prêté par un tiers a un prix et une date d'achat renseignés
- **THEN** il n'augmente ni les achats, ni l'investissement cumulé, ni les jeux les plus chers, ni les compteurs de jeux possédés sans prix ou sans date
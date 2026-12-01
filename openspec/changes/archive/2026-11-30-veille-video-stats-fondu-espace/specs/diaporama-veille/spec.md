## ADDED Requirements

### Requirement: Veille réduite aux statistiques pendant la diffusion vidéo
Par exception aux exigences du diaporama d'images, lorsque des vidéos de playlists actives sont lisibles, la veille SHALL ne pas afficher d'images, SHALL afficher la vue des dernières parties lorsque l'historique n'est pas vide et SHALL afficher le QR de lancement en permanence au lieu de l'alterner une fois sur deux.

#### Scenario: QR permanent
- **WHEN** la phase de veille s'affiche pendant la diffusion vidéo
- **THEN** le QR de lancement reste visible pendant toute la phase

#### Scenario: Repli sur les images
- **WHEN** aucune vidéo n'est lisible
- **THEN** le diaporama d'images et l'alternance du QR s'appliquent comme avant

#### Scenario: Historique modifié pendant la veille
- **WHEN** une partie se termine ou l'historique change pendant la veille sans images
- **THEN** la vue des dernières parties est mise à jour sans rechargement

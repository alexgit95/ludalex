## MODIFIED Requirements

### Requirement: Rotation pendant une partie
Pendant une partie en cours, l'écran SHALL alterner toutes les dix secondes les vues confrontation, historique du jeu en cours avec champions et historique tous jeux, en intercalant une image adaptée du diaporama entre chaque vue. La rotation SHALL commencer par la confrontation. Une vue d'historique vide SHALL être sautée et le diaporama SHALL avancer à chaque passage. Le QR SHALL rester visible et lisible sur toutes les vues, y compris le fond neutre. Lorsqu'au moins une playlist active contient une vidéo lisible, les images du diaporama SHALL être retirées de la rotation, qui SHALL alors constituer l'intermède du cycle vidéo de partie : elle commence par la confrontation à chaque intermède et se compose de tours complets des vues non vides.

#### Scenario: Rotation complète
- **WHEN** les deux historiques contiennent des parties terminées et qu'aucune vidéo n'est lisible
- **THEN** la séquence est confrontation, image, historique du jeu, image, historique global, image, puis confrontation, avec dix secondes par vue

#### Scenario: Historique du jeu vide
- **WHEN** aucune partie terminée n'existe pour le jeu en cours
- **THEN** la vue d'historique du jeu est sautée sans écran vide

#### Scenario: Aucun historique
- **WHEN** aucune partie terminée n'existe et qu'aucune vidéo n'est lisible
- **THEN** la rotation alterne confrontation et diaporama sans vue d'historique vide

#### Scenario: Partie mise en pause ou terminée
- **WHEN** la partie est mise en pause ou terminée pendant une vue de la rotation
- **THEN** la rotation s'interrompt et l'écran affiche l'état de pause ou de victoire selon les règles existantes

#### Scenario: Rafraîchissement sans changement
- **WHEN** une interrogation périodique ne révèle pas de changement pertinent
- **THEN** la rotation et le QR ne sont pas réinitialisés

#### Scenario: Rotation sans images avec vidéos
- **WHEN** une playlist active contient une vidéo lisible et que les deux historiques contiennent des parties terminées
- **THEN** la séquence d'un tour est confrontation, historique du jeu, historique global, sans image du diaporama, avec dix secondes par vue

#### Scenario: Intermède de partie
- **WHEN** l'intermède de partie débute après une vidéo
- **THEN** la rotation commence par la confrontation et le QR de fin de partie est visible en permanence

#### Scenario: Aucune vidéo lisible
- **WHEN** toutes les vidéos des playlists actives sont en erreur
- **THEN** la rotation de partie retrouve ses images du diaporama

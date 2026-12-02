## Context

Le fondu audio est piloté par `lancerFondu(de, vers, dureeMs, fin)` qui appelle `fixerVolume(valeur)` toutes les 50 ms. Il est déclenché à l'ouverture (`ouvrir`), avant la fin d'extrait (`planifierFondu`), avant la fin naturelle (`surveillerFin`) et avant le remplacement du fragment par une partie (`fondreAvantPartie`). La durée `fonduMs` vaut 0 en partie sans son. La zone `#zone-videos` (fond `--video-fond`) est affichée ou masquée par `afficherZone`/`masquerZone` sans transition.

## Goals / Non-Goals

**Goals:**
- Fondu visuel d'entrée et de sortie, synchronisé avec le fondu audio, en veille comme en partie.
- Aucun nouveau réglage.

**Non-Goals:**
- Fondu enchaîné entre deux vidéos ou avec la veille (la zone passe par son fond uni).
- Fondu visuel lors du saut à la barre d'espace.
- Durée visuelle indépendante de la durée audio.

## Decisions

1. **Réutiliser la durée `fonduMs` (option A).** Un seul réglage ; image et son restent synchrones. Alternative écartée : réglage dédié, plus de configuration pour un gain faible. Limite assumée : en partie sans son, `fonduMs` vaut 0 et il n'y a donc pas de fondu visuel.
2. **L'opacité suit le volume.** `fixerVolume(valeur)` applique aussi `opacity = valeur` aux conteneurs des lecteurs (`#lecteur-local`, `#lecteur-youtube`), sans CSS de transition ni minuterie supplémentaire : l'image suit exactement la courbe audio, y compris quand le fondu est interrompu. Alternative écartée : classes CSS avec `transition`, qui exigeraient de dupliquer la planification des sorties.
3. **Le fondu porte sur les lecteurs, pas sur la zone.** Pendant l'ouverture, la zone garde son fond uni (`--video-fond`) : le fondu part de ce fond plutôt que de laisser transparaître l'écran de veille ou de partie derrière.
4. **Bouton de démarrage inchangé.** Le bouton « Démarrer la vidéo » est un enfant de la zone, pas des lecteurs : il reste visible même quand l'opacité des lecteurs est à 0.
5. **Saut à la barre d'espace.** Coupure franche en sortie, fondu d'entrée sur la vidéo suivante (comportement naturel de la décision 2).
6. **Réduction des animations.** Le fondu étant piloté par JS, il est désactivé si `prefers-reduced-motion: reduce` (opacité maintenue à 1) ; le fondu audio n'est pas concerné.

## Risks / Trade-offs

- [YouTube : écran noir ou vignette propre au lecteur pendant le chargement] → l'entrée peut sembler moins nette qu'avec un fichier local ; accepté.
- [Pas de fondu image en partie sans son] → documenté ; un réglage dédié pourra être ajouté plus tard.
- [Mises à jour d'opacité toutes les 50 ms sur Raspberry Pi] → une propriété composée par le GPU, pas de relayout ; coût négligeable.

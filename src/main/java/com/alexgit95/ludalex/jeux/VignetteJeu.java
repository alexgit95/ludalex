package com.alexgit95.ludalex.jeux;

/** Vignette de la liste : le jeu et ses informations de prêts courants ou reçus. */
public record VignetteJeu(Jeu jeu, String emprunteur, EmpruntRecuJeu empruntRecu) {
}

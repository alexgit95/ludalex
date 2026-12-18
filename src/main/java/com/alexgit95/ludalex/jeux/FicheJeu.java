package com.alexgit95.ludalex.jeux;

import java.util.List;

/** Fiche détail avec les prêts sortants et reçus du jeu. */
public record FicheJeu(Jeu jeu, Pret enCours, List<Pret> historique,
	EmpruntRecu empruntRecuEnCours, List<EmpruntRecu> historiqueEmpruntsRecus) {
}

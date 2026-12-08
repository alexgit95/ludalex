package com.alexgit95.ludalex.jeux;

import java.time.LocalDate;

/** Dernière période de prêt reçu d'un jeu, utilisée pour le catalogue. */
public record EmpruntRecuJeu(Long jeuId, String preteur, LocalDate datePret, LocalDate dateRetour) {

    public boolean estEnCours() {
        return dateRetour == null;
    }
}
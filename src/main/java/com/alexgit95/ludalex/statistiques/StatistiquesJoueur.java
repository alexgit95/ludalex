package com.alexgit95.ludalex.statistiques;

import java.util.List;

/** Statistiques d'un joueur sur une période, jeux compétitifs et coopératifs séparés. */
public record StatistiquesJoueur(Long joueurId, String joueur, long parties, Section competitifs,
        Section cooperatifs, int seuil) {

    /** Taux de victoire arrondi à l'entier le plus proche. */
    public record LigneJeu(String nom, long parties, long victoires) {

        public int tauxPourcent() {
            return parties == 0 ? 0 : (int) Math.round(100.0 * victoires / parties);
        }
    }

    public record Section(List<LigneJeu> meilleurs, List<LigneJeu> moinsBons) {
    }

    public boolean vide() {
        return parties == 0;
    }
}

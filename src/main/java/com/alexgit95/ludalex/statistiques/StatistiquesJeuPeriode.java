package com.alexgit95.ludalex.statistiques;

import java.util.List;

import com.alexgit95.ludalex.statistiques.InstantaneStatistiques.Barre;
import com.alexgit95.ludalex.statistiques.StatistiquesDetailRepository.ScoreRecord;

/** Statistiques d'un jeu sur une période ; {@code record} est nul si aucun score n'a été saisi. */
public record StatistiquesJeuPeriode(Long jeuId, String jeu, long parties, List<String> champions,
        List<LigneJoueur> top, ScoreRecord record, List<Barre> evolution, String titreEvolution) {

    /** Taux de victoire arrondi à l'entier le plus proche. */
    public record LigneJoueur(String nom, long parties, long victoires) {

        public int tauxPourcent() {
            return parties == 0 ? 0 : (int) Math.round(100.0 * victoires / parties);
        }
    }

    public boolean vide() {
        return parties == 0;
    }
}

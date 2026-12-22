package com.alexgit95.ludalex.statistiques;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alexgit95.ludalex.jeux.JeuRepository;
import com.alexgit95.ludalex.statistiques.PeriodeStatistiques.Fenetre;
import com.alexgit95.ludalex.statistiques.StatistiquesDetailRepository.JeuTrouve;
import com.alexgit95.ludalex.statistiques.StatistiquesDetailRepository.ResultatJoueurJeu;
import com.alexgit95.ludalex.statistiques.StatistiquesGlobalesRepository.JourCompte;
import com.alexgit95.ludalex.statistiques.StatistiquesJeuPeriode.LigneJoueur;

/** Vue « Par jeu » : champion(s), top 3, total de parties, score record et évolution sur la période. */
@Service
@Transactional(readOnly = true)
public class StatistiquesJeuPeriodeService {

    static final int TOP = 3;
    static final int RECHERCHE_MAX = 20;

    private static final Comparator<ResultatJoueurJeu> ORDRE = Comparator
            .comparingLong(ResultatJoueurJeu::victoires).reversed()
            .thenComparing(Comparator.comparingDouble((ResultatJoueurJeu r) -> taux(r)).reversed())
            .thenComparing(r -> r.nom().toLowerCase(Locale.ROOT))
            .thenComparing(ResultatJoueurJeu::joueurId);

    private final StatistiquesDetailRepository depot;
    private final JeuRepository jeux;
    private final Clock horloge;

    public StatistiquesJeuPeriodeService(StatistiquesDetailRepository depot, JeuRepository jeux, Clock horloge) {
        this.depot = depot;
        this.jeux = jeux;
        this.horloge = horloge;
    }

    /** Résultat vide si le jeu n'existe pas. */
    public Optional<StatistiquesJeuPeriode> pourJeu(Long jeuId, PeriodeStatistiques periode) {
        return jeux.findById(jeuId).map(jeu -> calculer(jeu.getId(), jeu.getNom(), periode));
    }

    /** Jeux dont le nom contient le texte ; vide si le texte est vide. */
    public List<JeuTrouve> rechercher(String texte) {
        if (texte == null || texte.isBlank()) {
            return List.of();
        }
        return depot.rechercherJeux(texte.trim(), RECHERCHE_MAX);
    }

    private StatistiquesJeuPeriode calculer(Long jeuId, String nom, PeriodeStatistiques periode) {
        Fenetre fenetre = periode.fenetre(LocalDate.now(horloge));
        long parties = depot.totalParties(jeuId, fenetre.debut(), fenetre.fin());
        if (parties == 0) {
            return new StatistiquesJeuPeriode(jeuId, nom, 0, List.of(), List.of(), null, List.of(), "");
        }
        List<ResultatJoueurJeu> classes = depot.joueursDuJeu(jeuId, fenetre.debut(), fenetre.fin()).stream()
                .sorted(ORDRE).toList();
        long meilleur = classes.stream().mapToLong(ResultatJoueurJeu::victoires).max().orElse(0);
        List<String> champions = meilleur <= 0 ? List.of() : classes.stream()
                .filter(r -> r.victoires() == meilleur).map(ResultatJoueurJeu::nom).toList();
        List<LigneJoueur> top = classes.stream().limit(TOP)
                .map(r -> new LigneJoueur(r.nom(), r.parties(), r.victoires())).toList();

        Map<LocalDate, Long> parJour = depot.partiesParJour(jeuId, fenetre.debut(), fenetre.fin()).stream()
                .collect(Collectors.toMap(JourCompte::jour, JourCompte::nombre, Long::sum));
        LocalDate debut = StatistiquesGlobalesService.debutEffectif(fenetre, parJour.keySet());
        StatistiquesGlobalesService.Serie serie = StatistiquesGlobalesService.serie(periode, parJour, debut,
                fenetre.fin());
        return new StatistiquesJeuPeriode(jeuId, nom, parties, champions, top,
                depot.recordScore(jeuId, fenetre.debut(), fenetre.fin()).orElse(null),
                Diagrammes.barres(serie.libelles(), serie.valeurs()),
                periode == PeriodeStatistiques.JOURS_30 ? "Parties par jour" : "Parties par mois");
    }

    private static double taux(ResultatJoueurJeu r) {
        return r.parties() == 0 ? 0 : (double) r.victoires() / r.parties();
    }
}

package com.alexgit95.ludalex.statistiques;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.joueurs.JoueurRepository;
import com.alexgit95.ludalex.reglages.ReglageCle;
import com.alexgit95.ludalex.reglages.ReglagesService;
import com.alexgit95.ludalex.statistiques.PeriodeStatistiques.Fenetre;
import com.alexgit95.ludalex.statistiques.StatistiquesDetailRepository.ResultatJeuJoueur;
import com.alexgit95.ludalex.statistiques.StatistiquesJoueur.LigneJeu;
import com.alexgit95.ludalex.statistiques.StatistiquesJoueur.Section;

/** Vue « Par joueur » : meilleurs jeux et jeux les moins réussis, compétitifs et coopératifs séparés. */
@Service
@Transactional(readOnly = true)
public class StatistiquesJoueurService {

    static final int LIGNES = 5;

    private static final Comparator<ResultatJeuJoueur> MEILLEURS = Comparator
            .comparingLong(ResultatJeuJoueur::victoires).reversed()
            .thenComparing(Comparator.comparingDouble(StatistiquesJoueurService::taux).reversed())
            .thenComparing(r -> r.nom().toLowerCase(Locale.ROOT)).thenComparing(ResultatJeuJoueur::jeuId);

    private static final Comparator<ResultatJeuJoueur> MOINS_BONS = Comparator
            .comparingDouble(StatistiquesJoueurService::taux)
            .thenComparing(Comparator.comparingLong(ResultatJeuJoueur::parties).reversed())
            .thenComparing(r -> r.nom().toLowerCase(Locale.ROOT)).thenComparing(ResultatJeuJoueur::jeuId);

    private final StatistiquesDetailRepository depot;
    private final JoueurRepository joueurs;
    private final ReglagesService reglages;
    private final Clock horloge;

    public StatistiquesJoueurService(StatistiquesDetailRepository depot, JoueurRepository joueurs,
            ReglagesService reglages, Clock horloge) {
        this.depot = depot;
        this.joueurs = joueurs;
        this.reglages = reglages;
        this.horloge = horloge;
    }

    /** Joueurs proposés au choix : les joueurs non anonymisés. */
    public List<Joueur> selectionnables() {
        return joueurs.findByAnonymiseFalseOrderByNomNormaliseAsc();
    }

    /** Résultat vide si le joueur n'existe pas ou est anonymisé. */
    public Optional<StatistiquesJoueur> pourJoueur(Long joueurId, PeriodeStatistiques periode) {
        return joueurs.findById(joueurId).filter(joueur -> !joueur.isAnonymise())
                .map(joueur -> calculer(joueur, periode));
    }

    private StatistiquesJoueur calculer(Joueur joueur, PeriodeStatistiques periode) {
        Fenetre fenetre = periode.fenetre(LocalDate.now(horloge));
        int seuil = reglages.valeur(ReglageCle.CLASSEMENT_PARTIES_MIN);
        List<ResultatJeuJoueur> jeux = depot.jeuxDuJoueur(joueur.getId(), fenetre.debut(), fenetre.fin());
        long parties = jeux.stream().mapToLong(ResultatJeuJoueur::parties).sum();
        return new StatistiquesJoueur(joueur.getId(), joueur.getNom(), parties,
                section(jeux, false, seuil), section(jeux, true, seuil), seuil);
    }

    private static Section section(List<ResultatJeuJoueur> jeux, boolean cooperatif, int seuil) {
        List<ResultatJeuJoueur> type = jeux.stream().filter(j -> j.cooperatif() == cooperatif).toList();
        return new Section(
                type.stream().filter(j -> j.victoires() > 0).sorted(MEILLEURS).limit(LIGNES)
                        .map(StatistiquesJoueurService::ligne).toList(),
                type.stream().filter(j -> j.parties() >= seuil).sorted(MOINS_BONS).limit(LIGNES)
                        .map(StatistiquesJoueurService::ligne).toList());
    }

    private static LigneJeu ligne(ResultatJeuJoueur r) {
        return new LigneJeu(r.nom(), r.parties(), r.victoires());
    }

    private static double taux(ResultatJeuJoueur r) {
        return r.parties() == 0 ? 0 : (double) r.victoires() / r.parties();
    }
}

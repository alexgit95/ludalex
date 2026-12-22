package com.alexgit95.ludalex.statistiques;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.joueurs.JoueurRepository;
import com.alexgit95.ludalex.reglages.ReglageCle;
import com.alexgit95.ludalex.reglages.ReglagesService;
import com.alexgit95.ludalex.statistiques.StatistiquesDetailRepository.ResultatJeuJoueur;
import com.alexgit95.ludalex.statistiques.StatistiquesJoueur.LigneJeu;

class StatistiquesJoueurServiceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 6, 15);

    private final StatistiquesDetailRepository depot = mock(StatistiquesDetailRepository.class);
    private final JoueurRepository joueurs = mock(JoueurRepository.class);
    private final ReglagesService reglages = mock(ReglagesService.class);
    private StatistiquesJoueurService service;
    private Joueur alex;

    @BeforeEach
    void preparer() {
        Clock horloge = Clock.fixed(AUJOURDHUI.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new StatistiquesJoueurService(depot, joueurs, reglages, horloge);
        alex = new Joueur("Alex");
        ReflectionTestUtils.setField(alex, "id", 1L);
        when(joueurs.findById(1L)).thenReturn(Optional.of(alex));
        when(reglages.valeur(ReglageCle.CLASSEMENT_PARTIES_MIN)).thenReturn(5);
    }

    private void jeux(ResultatJeuJoueur... resultats) {
        when(depot.jeuxDuJoueur(eq(1L), any(), any())).thenReturn(List.of(resultats));
    }

    @Test
    void unJoueurInconnuNeDonneAucuneStatistique() {
        assertThat(service.pourJoueur(99L, PeriodeStatistiques.TOUT)).isEmpty();
    }

    @Test
    void unJoueurAnonymiseNeDonneAucuneStatistique() {
        alex.anonymiser();

        assertThat(service.pourJoueur(1L, PeriodeStatistiques.TOUT)).isEmpty();
    }

    @Test
    void lesJoueursSelectionnablesExcluentLesAnonymises() {
        when(joueurs.findByAnonymiseFalseOrderByNomNormaliseAsc()).thenReturn(List.of(alex));

        assertThat(service.selectionnables()).containsExactly(alex);
    }

    @Test
    void unJoueurSansPartieEstVide() {
        jeux();

        StatistiquesJoueur stats = service.pourJoueur(1L, PeriodeStatistiques.MOIS_12).orElseThrow();

        assertThat(stats.vide()).isTrue();
        assertThat(stats.competitifs().meilleurs()).isEmpty();
        assertThat(stats.cooperatifs().moinsBons()).isEmpty();
    }

    @Test
    void lesMeilleursJeuxSontClassesParVictoiresDecroissantes() {
        jeux(new ResultatJeuJoueur(1L, "Carcassonne", false, 4, 2), new ResultatJeuJoueur(2L, "Catan", false, 8, 6));

        List<LigneJeu> meilleurs = service.pourJoueur(1L, PeriodeStatistiques.TOUT).orElseThrow()
                .competitifs().meilleurs();

        assertThat(meilleurs).extracting(LigneJeu::nom).containsExactly("Catan", "Carcassonne");
        assertThat(meilleurs.get(0).tauxPourcent()).isEqualTo(75);
    }

    @Test
    void unJeuSansVictoireNeFigurePasParmiLesMeilleurs() {
        jeux(new ResultatJeuJoueur(1L, "Catan", false, 6, 0));

        assertThat(service.pourJoueur(1L, PeriodeStatistiques.TOUT).orElseThrow().competitifs().meilleurs())
                .isEmpty();
    }

    @Test
    void lesJeuxCompetitifsEtCooperatifsSontSepares() {
        jeux(new ResultatJeuJoueur(1L, "Catan", false, 8, 6), new ResultatJeuJoueur(2L, "Pandemic", true, 8, 4));

        StatistiquesJoueur stats = service.pourJoueur(1L, PeriodeStatistiques.TOUT).orElseThrow();

        assertThat(stats.competitifs().meilleurs()).extracting(LigneJeu::nom).containsExactly("Catan");
        assertThat(stats.cooperatifs().meilleurs()).extracting(LigneJeu::nom).containsExactly("Pandemic");
    }

    @Test
    void lesMoinsReussisSontClassesParTauxCroissant() {
        jeux(new ResultatJeuJoueur(1L, "Carcassonne", false, 10, 4), new ResultatJeuJoueur(2L, "Catan", false, 10, 1));

        assertThat(service.pourJoueur(1L, PeriodeStatistiques.TOUT).orElseThrow().competitifs().moinsBons())
                .extracting(LigneJeu::nom).containsExactly("Catan", "Carcassonne");
    }

    @Test
    void lEgaliteDeTauxEstDepartageeParLeNombreDeParties() {
        jeux(new ResultatJeuJoueur(1L, "Petit", false, 5, 1), new ResultatJeuJoueur(2L, "Grand", false, 10, 2));

        assertThat(service.pourJoueur(1L, PeriodeStatistiques.TOUT).orElseThrow().competitifs().moinsBons())
                .extracting(LigneJeu::nom).containsExactly("Grand", "Petit");
    }

    @Test
    void unJeuSousLeSeuilNEstPasParmiLesMoinsReussis() {
        jeux(new ResultatJeuJoueur(1L, "Dixit", false, 3, 0));

        StatistiquesJoueur stats = service.pourJoueur(1L, PeriodeStatistiques.TOUT).orElseThrow();

        assertThat(stats.competitifs().moinsBons()).isEmpty();
        assertThat(stats.seuil()).isEqualTo(5);
    }

    @Test
    void leSeuilDesReglagesEstApplique() {
        when(reglages.valeur(ReglageCle.CLASSEMENT_PARTIES_MIN)).thenReturn(10);
        jeux(new ResultatJeuJoueur(1L, "Catan", false, 9, 0), new ResultatJeuJoueur(2L, "Dixit", false, 10, 0));

        assertThat(service.pourJoueur(1L, PeriodeStatistiques.TOUT).orElseThrow().competitifs().moinsBons())
                .extracting(LigneJeu::nom).containsExactly("Dixit");
    }

    @Test
    void lesListesSontLimiteesACinqLignes() {
        jeux(new ResultatJeuJoueur(1L, "A", false, 9, 1), new ResultatJeuJoueur(2L, "B", false, 9, 2),
                new ResultatJeuJoueur(3L, "C", false, 9, 3), new ResultatJeuJoueur(4L, "D", false, 9, 4),
                new ResultatJeuJoueur(5L, "E", false, 9, 5), new ResultatJeuJoueur(6L, "F", false, 9, 6),
                new ResultatJeuJoueur(7L, "G", false, 9, 7));

        StatistiquesJoueur stats = service.pourJoueur(1L, PeriodeStatistiques.TOUT).orElseThrow();

        assertThat(stats.competitifs().meilleurs()).extracting(LigneJeu::nom)
                .containsExactly("G", "F", "E", "D", "C");
        assertThat(stats.competitifs().moinsBons()).hasSize(5);
        assertThat(stats.parties()).isEqualTo(63);
    }

    @Test
    void laPeriodeEstTransmiseALaRequete() {
        jeux();

        service.pourJoueur(1L, PeriodeStatistiques.ANNEE);

        verify(depot).jeuxDuJoueur(1L, LocalDate.of(2026, 1, 1), AUJOURDHUI);
    }
}

package com.alexgit95.ludalex.statistiques;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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

import com.alexgit95.ludalex.jeux.Jeu;
import com.alexgit95.ludalex.jeux.JeuRepository;
import com.alexgit95.ludalex.statistiques.StatistiquesDetailRepository.ResultatJoueurJeu;
import com.alexgit95.ludalex.statistiques.StatistiquesDetailRepository.ScoreRecord;
import com.alexgit95.ludalex.statistiques.StatistiquesGlobalesRepository.JourCompte;

class StatistiquesJeuPeriodeServiceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 6, 15);

    private final StatistiquesDetailRepository depot = mock(StatistiquesDetailRepository.class);
    private final JeuRepository jeux = mock(JeuRepository.class);
    private StatistiquesJeuPeriodeService service;

    @BeforeEach
    void preparer() {
        Clock horloge = Clock.fixed(AUJOURDHUI.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new StatistiquesJeuPeriodeService(depot, jeux, horloge);
        Jeu jeu = new Jeu("Catan");
        ReflectionTestUtils.setField(jeu, "id", 7L);
        when(jeux.findById(7L)).thenReturn(Optional.of(jeu));
        when(depot.recordScore(eq(7L), any(), any())).thenReturn(Optional.empty());
        when(depot.partiesParJour(eq(7L), any(), any())).thenReturn(List.of());
    }

    private void parties(long total, ResultatJoueurJeu... resultats) {
        when(depot.totalParties(eq(7L), any(), any())).thenReturn(total);
        when(depot.joueursDuJeu(eq(7L), any(), any())).thenReturn(List.of(resultats));
    }

    @Test
    void unJeuInconnuNeDonneAucuneStatistique() {
        assertThat(service.pourJeu(99L, PeriodeStatistiques.TOUT)).isEmpty();
    }

    @Test
    void unJeuSansPartieEstVide() {
        parties(0);

        StatistiquesJeuPeriode stats = service.pourJeu(7L, PeriodeStatistiques.MOIS_12).orElseThrow();

        assertThat(stats.vide()).isTrue();
        assertThat(stats.top()).isEmpty();
        assertThat(stats.evolution()).isEmpty();
    }

    @Test
    void leChampionUniqueEstLeJoueurAvecLePlusDeVictoires() {
        parties(8, new ResultatJoueurJeu(1L, "Alex", 8, 5), new ResultatJoueurJeu(2L, "Marie", 8, 3));

        StatistiquesJeuPeriode stats = service.pourJeu(7L, PeriodeStatistiques.TOUT).orElseThrow();

        assertThat(stats.champions()).containsExactly("Alex");
        assertThat(stats.parties()).isEqualTo(8);
    }

    @Test
    void lEgaliteDonneTousLesChampions() {
        parties(8, new ResultatJoueurJeu(1L, "Alex", 4, 4), new ResultatJoueurJeu(2L, "Marie", 4, 4),
                new ResultatJoueurJeu(3L, "Zoe", 4, 1));

        StatistiquesJeuPeriode stats = service.pourJeu(7L, PeriodeStatistiques.TOUT).orElseThrow();

        assertThat(stats.champions()).containsExactly("Alex", "Marie");
    }

    @Test
    void sansVictoireIlNYAPasDeChampion() {
        parties(2, new ResultatJoueurJeu(1L, "Alex", 2, 0));

        assertThat(service.pourJeu(7L, PeriodeStatistiques.TOUT).orElseThrow().champions()).isEmpty();
    }

    @Test
    void leTopTroisEstClasseParVictoiresPuisParTauxSansSeuil() {
        parties(30, new ResultatJoueurJeu(1L, "Alex", 10, 4), new ResultatJoueurJeu(2L, "Marie", 5, 4),
                new ResultatJoueurJeu(3L, "Zoe", 1, 1), new ResultatJoueurJeu(4L, "Yan", 9, 0),
                new ResultatJoueurJeu(5L, "Eve", 2, 2));

        List<StatistiquesJeuPeriode.LigneJoueur> top = service.pourJeu(7L, PeriodeStatistiques.TOUT)
                .orElseThrow().top();

        assertThat(top).extracting(StatistiquesJeuPeriode.LigneJoueur::nom).containsExactly("Marie", "Alex", "Eve");
        assertThat(top.get(0).tauxPourcent()).isEqualTo(80);
    }

    @Test
    void moinsDeTroisJoueursDonnentMoinsDeTroisLignes() {
        parties(3, new ResultatJoueurJeu(1L, "Alex", 3, 2), new ResultatJoueurJeu(2L, "Marie", 3, 1));

        assertThat(service.pourJeu(7L, PeriodeStatistiques.TOUT).orElseThrow().top()).hasSize(2);
    }

    @Test
    void leScoreRecordEstTransmisQuandIlExiste() {
        parties(1, new ResultatJoueurJeu(1L, "Alex", 1, 1));
        when(depot.recordScore(eq(7L), any(), any()))
                .thenReturn(Optional.of(new ScoreRecord(142, "Marie", LocalDate.of(2026, 3, 3))));

        StatistiquesJeuPeriode stats = service.pourJeu(7L, PeriodeStatistiques.TOUT).orElseThrow();

        assertThat(stats.record().score()).isEqualTo(142);
        assertThat(stats.record().joueur()).isEqualTo("Marie");
    }

    @Test
    void sansScoreLeRecordEstAbsent() {
        parties(1, new ResultatJoueurJeu(1L, "Alex", 1, 1));

        assertThat(service.pourJeu(7L, PeriodeStatistiques.TOUT).orElseThrow().record()).isNull();
    }

    @Test
    void lEvolutionMensuelleCompleteLesMoisSansPartieParZero() {
        parties(7, new ResultatJoueurJeu(1L, "Alex", 7, 3));
        when(depot.partiesParJour(eq(7L), any(), any())).thenReturn(List.of(
                new JourCompte(LocalDate.of(2026, 4, 10), 2), new JourCompte(LocalDate.of(2026, 4, 20), 3),
                new JourCompte(LocalDate.of(2026, 6, 1), 2)));

        StatistiquesJeuPeriode stats = service.pourJeu(7L, PeriodeStatistiques.TOUT).orElseThrow();

        assertThat(stats.titreEvolution()).isEqualTo("Parties par mois");
        assertThat(stats.evolution()).extracting(b -> b.valeur()).containsExactly(5L, 0L, 2L);
    }

    @Test
    void sur30JoursLEvolutionEstJournaliere() {
        parties(1, new ResultatJoueurJeu(1L, "Alex", 1, 1));

        StatistiquesJeuPeriode stats = service.pourJeu(7L, PeriodeStatistiques.JOURS_30).orElseThrow();

        assertThat(stats.titreEvolution()).isEqualTo("Parties par jour");
        assertThat(stats.evolution()).hasSize(30);
    }

    @Test
    void laPeriodeEstTransmiseAuxRequetes() {
        parties(1, new ResultatJoueurJeu(1L, "Alex", 1, 1));

        service.pourJeu(7L, PeriodeStatistiques.JOURS_30);

        verify(depot).totalParties(7L, AUJOURDHUI.minusDays(29), AUJOURDHUI);
    }

    @Test
    void laRechercheVideOuBlancheNInterrogePasLaBase() {
        assertThat(service.rechercher(null)).isEmpty();
        assertThat(service.rechercher("  ")).isEmpty();
        verify(depot, never()).rechercherJeux(any(), anyInt());
    }

    @Test
    void laRechercheEstLimiteeEtSansEspacesAutour() {
        service.rechercher("  cat ");

        verify(depot).rechercherJeux("cat", StatistiquesJeuPeriodeService.RECHERCHE_MAX);
    }
}

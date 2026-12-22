package com.alexgit95.ludalex.statistiques;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.alexgit95.ludalex.images.EntreeImage;
import com.alexgit95.ludalex.jeux.Jeu;
import com.alexgit95.ludalex.jeux.JeuSaisie;
import com.alexgit95.ludalex.jeux.JeuService;
import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.joueurs.JoueurService;
import com.alexgit95.ludalex.parties.PartieSaisie;
import com.alexgit95.ludalex.parties.PartieService;
import com.alexgit95.ludalex.parties.ResultatCooperatif;
import com.alexgit95.ludalex.statistiques.StatistiquesDetailRepository.ResultatJeuJoueur;
import com.alexgit95.ludalex.statistiques.StatistiquesDetailRepository.ResultatJoueurJeu;

/** Requêtes agrégées, services et pages « Par jeu » et « Par joueur » sur une base réelle. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:statsdetail;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@AutoConfigureMockMvc
class StatistiquesDetailIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JeuService jeux;
    @Autowired
    private JoueurService joueurs;
    @Autowired
    private PartieService parties;
    @Autowired
    private StatistiquesDetailRepository depot;
    @Autowired
    private StatistiquesJeuPeriodeService serviceJeu;
    @Autowired
    private StatistiquesJoueurService serviceJoueur;

    private Jeu jeu(String nom, boolean cooperatif) {
        return jeux.creer(new JeuSaisie(nom, null, null, cooperatif, null, EntreeImage.inchangee()));
    }

    private Joueur joueur(String prefixe) {
        return joueurs.creer(prefixe + "-" + UUID.randomUUID(), EntreeImage.inchangee(), EntreeImage.inchangee());
    }

    private void partie(Jeu jeu, LocalDate date, List<Joueur> participants, Map<Long, Integer> scores,
            List<Joueur> gagnants) {
        parties.declarer(new PartieSaisie(jeu.getId(), date, null, participants.stream().map(Joueur::getId).toList(),
                scores, gagnants.stream().map(Joueur::getId).toList(), null, null, null, null));
    }

    @Test
    void lesRequetesParJeuAgregentVictoiresScoreEtPeriode() {
        Jeu jeu = jeu("Agrege-" + UUID.randomUUID(), false);
        Joueur alex = joueur("Alex");
        Joueur marie = joueur("Marie");
        LocalDate recent = LocalDate.now().minusDays(3);
        LocalDate ancien = LocalDate.now().minusYears(3);
        partie(jeu, recent, List.of(alex, marie), Map.of(alex.getId(), 50, marie.getId(), 30), List.of(alex));
        partie(jeu, recent, List.of(alex, marie), Map.of(alex.getId(), 90, marie.getId(), 20), List.of(alex));
        partie(jeu, ancien, List.of(alex, marie), Map.of(marie.getId(), 200), List.of(marie));

        LocalDate debut = LocalDate.now().minusDays(29);
        List<ResultatJoueurJeu> recents = depot.joueursDuJeu(jeu.getId(), debut, LocalDate.now());

        assertThat(depot.totalParties(jeu.getId(), debut, LocalDate.now())).isEqualTo(2);
        assertThat(depot.totalParties(jeu.getId(), null, LocalDate.now())).isEqualTo(3);
        assertThat(recents).extracting(ResultatJoueurJeu::nom, ResultatJoueurJeu::parties, ResultatJoueurJeu::victoires)
                .contains(org.assertj.core.groups.Tuple.tuple(alex.getNom(), 2L, 2L),
                        org.assertj.core.groups.Tuple.tuple(marie.getNom(), 2L, 0L));
        assertThat(depot.recordScore(jeu.getId(), debut, LocalDate.now()).orElseThrow().score()).isEqualTo(90);
        assertThat(depot.recordScore(jeu.getId(), null, LocalDate.now()).orElseThrow().joueur())
                .isEqualTo(marie.getNom());
        assertThat(depot.partiesParJour(jeu.getId(), debut, LocalDate.now())).hasSize(1);
    }

    @Test
    void sansScoreSaisiAucunRecord() {
        Jeu jeu = jeu("SansScore-" + UUID.randomUUID(), false);
        Joueur alex = joueur("Alex");
        partie(jeu, LocalDate.now().minusDays(1), List.of(alex), null, List.of(alex));

        assertThat(depot.recordScore(jeu.getId(), null, LocalDate.now())).isEmpty();
    }

    @Test
    void unJoueurAnonymiseEstExcluDesStatistiquesDuJeu() {
        Jeu jeu = jeu("Anonyme-" + UUID.randomUUID(), false);
        Joueur alex = joueur("Alex");
        Joueur parti = joueur("Parti");
        partie(jeu, LocalDate.now().minusDays(1), List.of(alex, parti), null, List.of(parti));
        joueurs.supprimer(parti.getId());

        StatistiquesJeuPeriode stats = serviceJeu.pourJeu(jeu.getId(), PeriodeStatistiques.TOUT).orElseThrow();

        assertThat(stats.parties()).isEqualTo(1);
        assertThat(stats.top()).extracting(StatistiquesJeuPeriode.LigneJoueur::nom).containsExactly(alex.getNom());
        assertThat(stats.champions()).isEmpty();
    }

    @Test
    void lesPartiesEnCoursNeSontPasCompteesEtLaVictoireEnEquipeCompteParJoueur() {
        Jeu coop = jeu("Coop-" + UUID.randomUUID(), true);
        Joueur alex = joueur("Alex");
        Joueur marie = joueur("Marie");
        parties.declarer(new PartieSaisie(coop.getId(), LocalDate.now().minusDays(1), null,
                List.of(alex.getId(), marie.getId()), null, List.of(), null, null, null, ResultatCooperatif.VICTOIRE));

        StatistiquesJeuPeriode stats = serviceJeu.pourJeu(coop.getId(), PeriodeStatistiques.TOUT).orElseThrow();

        assertThat(stats.champions()).containsExactlyInAnyOrder(alex.getNom(), marie.getNom());
        assertThat(depot.jeuxDuJoueur(alex.getId(), null, LocalDate.now()))
                .extracting(ResultatJeuJoueur::cooperatif, ResultatJeuJoueur::victoires)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(true, 1L));
    }

    @Test
    void laRechercheDeJeuxEchappeLesJokers() {
        String marque = UUID.randomUUID().toString();
        jeu("100%-" + marque, false);
        jeu("1000-" + marque, false);

        assertThat(depot.rechercherJeux("100%-" + marque, 20)).hasSize(1);
        assertThat(depot.rechercherJeux("1_0-" + marque, 20)).isEmpty();
        assertThat(depot.rechercherJeux(marque.toUpperCase(), 20)).hasSize(2);
    }

    @Test
    void laRechercheEstLimitee() {
        String marque = UUID.randomUUID().toString();
        for (int i = 0; i < 3; i++) {
            jeu("Lim" + i + "-" + marque, false);
        }

        assertThat(depot.rechercherJeux(marque, 2)).hasSize(2);
    }

    @Test
    void lePageParJeuAfficheChampionTopEtRecord() throws Exception {
        String nomJeu = "PageJeu-" + UUID.randomUUID();
        Jeu jeu = jeu(nomJeu, false);
        Joueur alex = joueur("Alex");
        Joueur marie = joueur("Marie");
        partie(jeu, LocalDate.now().minusDays(2), List.of(alex, marie),
                Map.of(alex.getId(), 77, marie.getId(), 12), List.of(alex));

        mvc.perform(get("/statistiques/jeux").param("jeu", jeu.getId().toString()).param("periode", "tout"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(nomJeu)))
                .andExpect(content().string(containsString("Champion")))
                .andExpect(content().string(containsString("Top 3 des joueurs")))
                .andExpect(content().string(containsString("Score record")))
                .andExpect(content().string(containsString("77")))
                .andExpect(content().string(containsString("Évolution")))
                .andExpect(content().string(not(containsString("urée"))))
                .andExpect(content().string(containsString("Par joueur")));
    }

    @Test
    void lePageParJeuSansScoreMasqueLeRecord() throws Exception {
        Jeu jeu = jeu("PageSansScore-" + UUID.randomUUID(), false);
        Joueur alex = joueur("Alex");
        partie(jeu, LocalDate.now().minusDays(2), List.of(alex), null, List.of(alex));

        mvc.perform(get("/statistiques/jeux").param("jeu", jeu.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Score record"))));
    }

    @Test
    void lePageParJeuSansPartieAfficheUnMessage() throws Exception {
        Jeu jeu = jeu("PageVide-" + UUID.randomUUID(), false);

        mvc.perform(get("/statistiques/jeux").param("jeu", jeu.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucune partie terminée sur cette période")));
    }

    @Test
    void unJeuInconnuAfficheLeSelecteurSeul() throws Exception {
        mvc.perform(get("/statistiques/jeux").param("jeu", "999999999")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Rechercher un jeu")))
                .andExpect(content().string(not(containsString("Chiffres clés"))));
    }

    @Test
    void laRechercheListeLesJeuxTrouvesEtEchappeLeTexte() throws Exception {
        String marque = UUID.randomUUID().toString();
        jeu("Rech-" + marque, false);

        mvc.perform(get("/statistiques/jeux").param("q", marque)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Rech-" + marque)));
        mvc.perform(get("/statistiques/jeux").param("q", "<script>x</script>")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<script>x"))))
                .andExpect(content().string(containsString("Aucun jeu trouvé")));
    }

    @Test
    void lesPeriodesInconnuesRevientAuxDouzeMois() throws Exception {
        mvc.perform(get("/statistiques/jeux").param("periode", "<x>")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<x>"))));
        mvc.perform(get("/statistiques/joueurs").param("periode", "<x>")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<x>"))));
    }

    @Test
    void laPageParJoueurSepareCompetitifsEtCooperatifs() throws Exception {
        Jeu competitif = jeu("Comp-" + UUID.randomUUID(), false);
        Jeu coop = jeu("Coop-" + UUID.randomUUID(), true);
        Joueur alex = joueur("Alex");
        Joueur marie = joueur("Marie");
        partie(competitif, LocalDate.now().minusDays(2), List.of(alex, marie), null, List.of(alex));
        parties.declarer(new PartieSaisie(coop.getId(), LocalDate.now().minusDays(1), null,
                List.of(alex.getId(), marie.getId()), null, List.of(), null, null, null, ResultatCooperatif.VICTOIRE));

        mvc.perform(get("/statistiques/joueurs").param("joueur", alex.getId().toString()).param("periode", "tout"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Jeux compétitifs")))
                .andExpect(content().string(containsString("Jeux coopératifs")))
                .andExpect(content().string(containsString(competitif.getNom())))
                .andExpect(content().string(containsString(coop.getNom())))
                .andExpect(content().string(containsString("Meilleurs (plus de victoires)")))
                .andExpect(content().string(containsString("Moins réussis")))
                .andExpect(content().string(containsString("Aucun jeu avec au moins 5 parties")));
    }

    @Test
    @Transactional
    void unJoueurAnonymiseNEstPasProposeNiAffiche() throws Exception {
        Jeu jeu = jeu("PourAnon-" + UUID.randomUUID(), false);
        Joueur alex = joueur("Alex");
        Joueur parti = joueur("Parti");
        partie(jeu, LocalDate.now().minusDays(1), List.of(alex, parti), null, List.of(alex));
        joueurs.supprimer(parti.getId());

        assertThat(serviceJoueur.selectionnables()).extracting(Joueur::getId).doesNotContain(parti.getId());
        mvc.perform(get("/statistiques/joueurs").param("joueur", parti.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Choisissez un joueur")));
    }

    @Test
    void unJoueurSansPartieAfficheUnMessage() throws Exception {
        Joueur alex = joueur("Seul");

        mvc.perform(get("/statistiques/joueurs").param("joueur", alex.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucune partie terminée sur cette période")));
    }

    @Test
    void laPageGlobaleProposeLesTroisOnglets() throws Exception {
        mvc.perform(get("/statistiques")).andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/statistiques/jeux?periode=12m\"")))
                .andExpect(content().string(containsString("href=\"/statistiques/joueurs?periode=12m\"")))
                .andExpect(content().string(containsString("/statistiques/bloc/kpi?periode=12m")));
    }
}

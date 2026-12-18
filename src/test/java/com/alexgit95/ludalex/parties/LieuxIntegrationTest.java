package com.alexgit95.ludalex.parties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.alexgit95.ludalex.donnees.DonneesModifiees;
import com.alexgit95.ludalex.images.EntreeImage;
import com.alexgit95.ludalex.jeux.Jeu;
import com.alexgit95.ludalex.jeux.JeuSaisie;
import com.alexgit95.ludalex.jeux.JeuService;
import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.joueurs.JoueurService;
import com.alexgit95.ludalex.parties.PartieRepository.LieuCompte;

import jakarta.persistence.EntityManager;

/** Fusion des lieux et filtres de liste sur base réelle (H2). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:lieux;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@Import(LieuxIntegrationTest.Compteur.class)
class LieuxIntegrationTest {

    static class Compteur {
        static final AtomicInteger EVENEMENTS = new AtomicInteger();

        @EventListener(DonneesModifiees.class)
        void compter() {
            EVENEMENTS.incrementAndGet();
        }
    }

    @Autowired
    private LieuxService lieux;
    @Autowired
    private PartieService parties;
    @Autowired
    private JeuService jeux;
    @Autowired
    private JoueurService joueurs;
    @Autowired
    private PlatformTransactionManager gestionnaire;
    @Autowired
    private EntityManager em;

    private Jeu catan;
    private Jeu azul;
    private Joueur marie;

    @BeforeEach
    void preparer() {
        new TransactionTemplate(gestionnaire).executeWithoutResult(statut -> {
            for (String entite : List.of("TokenFinPartie", "Participation", "Equipe", "Partie")) {
                em.createQuery("delete from " + entite).executeUpdate();
            }
        });
        catan = jeux.creer(new JeuSaisie("Catan-" + UUID.randomUUID(), null, null, false, null,
                EntreeImage.inchangee()));
        azul = jeux.creer(new JeuSaisie("Azul-" + UUID.randomUUID(), null, null, false, null,
                EntreeImage.inchangee()));
        marie = joueurs.creer("Marie-" + UUID.randomUUID(), EntreeImage.inchangee(), EntreeImage.inchangee());
        Compteur.EVENEMENTS.set(0);
    }

    private void partie(Jeu jeu, String lieu) {
        parties.declarer(new PartieSaisie(jeu.getId(), null, lieu, List.of(marie.getId()), null,
                List.of(marie.getId()), null, null, null, null));
    }

    private long compte(String lieu) {
        return lieux.lieux().stream().filter(l -> l.lieu().equals(lieu)).mapToLong(LieuCompte::parties).sum();
    }

    @Test
    void listeLesLieuxDistinctsAvecCompteursEtLesPartiesSansLieu() {
        partie(catan, "Cormeilles");
        partie(azul, "Cormeilles");
        partie(catan, "COrmeilles en Parisis");
        partie(catan, null);
        partie(azul, "  ");

        assertThat(compte("Cormeilles")).isEqualTo(2);
        assertThat(compte("COrmeilles en Parisis")).isEqualTo(1);
        assertThat(lieux.lieux()).extracting(LieuCompte::lieu).doesNotContainNull().noneMatch(String::isBlank);
        assertThat(lieux.partiesSansLieu()).isEqualTo(2);
    }

    @Test
    void fusionneLesLieuxExactsSeulementEtInvalideLeCache() {
        partie(catan, "Cormeilles-en-Parisis");
        partie(catan, "COrmeilles en Parisis");
        partie(azul, "Cormeilles");
        partie(azul, "Maison");
        Compteur.EVENEMENTS.set(0);

        int modifiees = lieux.fusionner(List.of("COrmeilles en Parisis", "Cormeilles"), "  Cormeilles-en-Parisis ");

        assertThat(modifiees).isEqualTo(2);
        assertThat(compte("Cormeilles-en-Parisis")).isEqualTo(3);
        assertThat(compte("Maison")).isEqualTo(1);
        assertThat(compte("Cormeilles")).isZero();
        assertThat(Compteur.EVENEMENTS.get()).isPositive();
    }

    @Test
    void refuseUneFusionInvalideSansRienModifier() {
        partie(catan, "Cormeilles");
        Compteur.EVENEMENTS.set(0);

        assertThatThrownBy(() -> lieux.fusionner(List.of(), "Nom")).isInstanceOf(LieuInvalideException.class);
        assertThatThrownBy(() -> lieux.fusionner(null, "Nom")).isInstanceOf(LieuInvalideException.class);
        assertThatThrownBy(() -> lieux.fusionner(List.of("Cormeilles"), "  ")).isInstanceOf(LieuInvalideException.class);
        assertThatThrownBy(() -> lieux.fusionner(List.of("Cormeilles"), "x".repeat(101)))
                .isInstanceOf(LieuInvalideException.class);
        assertThatThrownBy(() -> lieux.fusionner(List.of("Cormeilles", "Inconnu"), "Nom"))
                .isInstanceOf(LieuInvalideException.class);

        assertThat(compte("Cormeilles")).isEqualTo(1);
        assertThat(Compteur.EVENEMENTS.get()).isZero();
    }

    @Test
    void apercuCompteLesPartiesAffectees() {
        partie(catan, "Cormeilles");
        partie(azul, "Cormeilles");
        partie(azul, "Maison");

        var apercu = lieux.apercu(List.of("Cormeilles"), "Cormeilles-en-Parisis");

        assertThat(apercu.parties()).isEqualTo(2);
        assertThat(apercu.canonique()).isEqualTo("Cormeilles-en-Parisis");
        assertThat(compte("Cormeilles")).isEqualTo(2);
    }

    @Test
    void filtreLesPartiesParLieuSansLieuEtJeu() {
        partie(catan, "Salon");
        partie(azul, "Salon");
        partie(catan, null);
        partie(azul, "Terrasse");

        assertThat(parties.lister(null, "Salon", false, 0).getTotalElements()).isEqualTo(2);
        assertThat(parties.lister(catan.getId(), "Salon", false, 0).getTotalElements()).isEqualTo(1);
        assertThat(parties.lister(null, null, true, 0).getTotalElements()).isEqualTo(1);
        assertThat(parties.lister(catan.getId(), null, true, 0).getTotalElements()).isEqualTo(1);
        assertThat(parties.lister(azul.getId(), null, true, 0).getTotalElements()).isZero();
        assertThat(parties.lister(null, "Inconnu", false, 0).getTotalElements()).isZero();
        assertThat(parties.lister(null, null, false, 0).getTotalElements()).isEqualTo(4);
    }

    @Test
    void lesFiltresSontPagines() {
        for (int i = 0; i < PartieService.TAILLE_PAGE + 3; i++) {
            partie(catan, "Salon");
        }

        var premiere = parties.lister(null, "Salon", false, 0);
        var seconde = parties.lister(null, "Salon", false, 1);

        assertThat(premiere.getTotalElements()).isEqualTo(PartieService.TAILLE_PAGE + 3);
        assertThat(premiere.getContent()).hasSize(PartieService.TAILLE_PAGE);
        assertThat(seconde.getContent()).hasSize(3);
    }
}

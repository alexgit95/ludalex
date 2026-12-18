package com.alexgit95.ludalex.parties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.alexgit95.ludalex.images.EntreeImage;
import com.alexgit95.ludalex.jeux.Jeu;
import com.alexgit95.ludalex.jeux.JeuSaisie;
import com.alexgit95.ludalex.jeux.JeuService;
import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.joueurs.JoueurService;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:lieuxweb;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@AutoConfigureMockMvc
class LieuxAdminControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private PartieService parties;
    @Autowired
    private LieuxService lieux;
    @Autowired
    private JeuService jeux;
    @Autowired
    private JoueurService joueurs;

    private Jeu jeu;
    private Joueur joueur;

    @BeforeEach
    void preparer() {
        jeu = jeux.creer(new JeuSaisie("Jeu-" + UUID.randomUUID(), null, null, false, null, EntreeImage.inchangee()));
        joueur = joueurs.creer("Joueur-" + UUID.randomUUID(), EntreeImage.inchangee(), EntreeImage.inchangee());
    }

    private void partie(String lieu) {
        parties.declarer(new PartieSaisie(jeu.getId(), null, lieu, List.of(joueur.getId()), null,
                List.of(joueur.getId()), null, null, null, null));
    }

    @Test
    void afficheLesLieuxLeurCompteurEtLeLienDesPartiesSansLieu() throws Exception {
        String lieu = "Lieu-" + UUID.randomUUID();
        partie(lieu);
        partie(lieu);
        partie(null);

        mvc.perform(get("/admin/lieux")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Lieux")))
                .andExpect(content().string(containsString(lieu)))
                .andExpect(content().string(containsString("/parties?sansLieu=true")))
                .andExpect(content().string(containsString("name=\"sources\"")));
        mvc.perform(get("/admin")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/admin/lieux")));
    }

    @Test
    void afficheUneConfirmationAvecLesLibellesEtLeNombreDeParties() throws Exception {
        String lieu = "Source-" + UUID.randomUUID();
        partie(lieu);
        partie(lieu);

        mvc.perform(post("/admin/lieux/apercu").with(csrf()).param("sources", lieu).param("canonique", "Cible"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Confirmer la fusion")))
                .andExpect(content().string(containsString(lieu)))
                .andExpect(content().string(containsString("<span>2</span>")));
    }

    @Test
    void fusionneApresConfirmation() throws Exception {
        String a = "A-" + UUID.randomUUID();
        String b = "B-" + UUID.randomUUID();
        String canonique = "Canon-" + UUID.randomUUID();
        partie(a);
        partie(b);
        partie(b);

        mvc.perform(post("/admin/lieux/fusionner").with(csrf()).param("sources", a, b).param("canonique", canonique))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("message", "Lieux fusionnés : 3 partie(s) mise(s) à jour"));

        assertThat(lieux.lieux()).extracting(PartieRepository.LieuCompte::lieu)
                .contains(canonique).doesNotContain(a, b);
        mvc.perform(get("/parties").param("lieu", canonique)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Lieu :")));
    }

    @Test
    void refuseLesFusionsInvalidesSansRienModifier() throws Exception {
        String lieu = "Garde-" + UUID.randomUUID();
        partie(lieu);

        mvc.perform(post("/admin/lieux/fusionner").with(csrf()).param("canonique", "Nom"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sélectionnez au moins un lieu")));
        mvc.perform(post("/admin/lieux/fusionner").with(csrf()).param("sources", lieu).param("canonique", " "))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Le nom du lieu est obligatoire")));
        mvc.perform(post("/admin/lieux/fusionner").with(csrf()).param("sources", lieu)
                .param("canonique", "x".repeat(101))).andExpect(status().isOk())
                .andExpect(content().string(containsString("ne doit pas dépasser")));
        mvc.perform(post("/admin/lieux/apercu").with(csrf()).param("canonique", "Nom")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sélectionnez au moins un lieu")));

        assertThat(lieux.lieux()).extracting(PartieRepository.LieuCompte::lieu).contains(lieu);
    }

    @Test
    void refuseLesRequetesSansJetonCsrf() throws Exception {
        String lieu = "Csrf-" + UUID.randomUUID();
        partie(lieu);

        mvc.perform(post("/admin/lieux/apercu").param("sources", lieu).param("canonique", "Nom"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/lieux/fusionner").param("sources", lieu).param("canonique", "Nom"))
                .andExpect(status().isForbidden());

        assertThat(lieux.lieux()).extracting(PartieRepository.LieuCompte::lieu).contains(lieu);
    }

    @Test
    void listeLesPartiesSansLieuEtConserveLesFiltresDansLaPagination() throws Exception {
        for (int i = 0; i < PartieService.TAILLE_PAGE + 1; i++) {
            partie(null);
        }
        String lieu = "Seul-" + UUID.randomUUID();
        partie(lieu);

        mvc.perform(get("/parties").param("sansLieu", "true").param("jeu", jeu.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sans lieu")))
                .andExpect(content().string(not(containsString("à " + lieu))))
                .andExpect(content().string(containsString("sansLieu=true")))
                .andExpect(content().string(containsString("page=1")));
        mvc.perform(get("/parties").param("lieu", lieu)).andExpect(status().isOk())
                .andExpect(content().string(containsString("à " + lieu)));
    }
}

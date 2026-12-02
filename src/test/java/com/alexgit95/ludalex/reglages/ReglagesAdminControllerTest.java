package com.alexgit95.ludalex.reglages;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reglagesweb;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@AutoConfigureMockMvc
class ReglagesAdminControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ReglagesService reglages;

    @Test
    void afficheLesValeursEtLesDefauts() throws Exception {
        mvc.perform(get("/admin/reglages")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Jeu dormant")))
                .andExpect(content().string(containsString("name=\"PRET_LONG_JOURS\"")))
                .andExpect(content().string(containsString("name=\"VIDEO_EXTRAIT_MINUTES\"")))
                .andExpect(content().string(containsString("name=\"VIDEO_VEILLE_MINUTES\"")))
                .andExpect(content().string(containsString("name=\"VIDEO_REPRISE_SUIVANTE\"")))
                .andExpect(content().string(containsString("<option value=\"2\"")))
                .andExpect(content().string(containsString("Tour de playlist")))
                .andExpect(content().string(containsString("la vidéo interrompue reprend à sa position")))
                .andExpect(content().string(containsString("name=\"VIDEO_FONDU_SECONDES\"")))
                .andExpect(content().string(containsString("name=\"PARTIE_INTERMEDE_TOURS\"")))
                .andExpect(content().string(containsString("name=\"PARTIE_QR_TAILLE_POURCENT\"")))
                .andExpect(content().string(containsString("name=\"PARTIE_QR_VISIBLE_SECONDES\"")))
                .andExpect(content().string(containsString("name=\"PARTIE_QR_CACHE_SECONDES\"")))
                .andExpect(content().string(containsString("name=\"PARTIE_VIDEO_EXTRAIT_MINUTES\"")))
                .andExpect(content().string(containsString("type=\"checkbox\"")))
                .andExpect(content().string(containsString("name=\"PARTIE_SON_ACTIF\"")))
                .andExpect(content().string(containsString("<h2>Partie en cours</h2>")))
                .andExpect(content().string(containsString("<h2>Veille vidéo</h2>")))
                .andExpect(content().string(containsString("<h2>Statistiques</h2>")))
                .andExpect(content().string(containsString("Nombre de tours complets de la rotation de partie")))
                .andExpect(content().string(containsString("Un jeu sans aucune partie depuis ce nombre de mois")));
    }

    /** Formulaire complet aux valeurs par défaut ; les paires {@code nom, valeur} passées remplacent celles par défaut. */
    private static MockHttpServletRequestBuilder formulaireComplet(String... surcharges) {
        Map<String, String> valeurs = new LinkedHashMap<>();
        valeurs.put("JEU_DORMANT_MOIS", "6");
        valeurs.put("CLASSEMENT_PARTIES_MIN", "5");
        valeurs.put("PRET_LONG_JOURS", "30");
        valeurs.put("VIDEO_EXTRAIT_MINUTES", "10");
        valeurs.put("VIDEO_VEILLE_MINUTES", "1");
        valeurs.put("VIDEO_REPRISE_SUIVANTE", "0");
        valeurs.put("VIDEO_FONDU_SECONDES", "2");
        valeurs.put("PARTIE_VIDEO_EXTRAIT_MINUTES", "10");
        valeurs.put("PARTIE_INTERMEDE_TOURS", "2");
        valeurs.put("PARTIE_QR_TAILLE_POURCENT", "20");
        valeurs.put("PARTIE_QR_VISIBLE_SECONDES", "5");
        valeurs.put("PARTIE_QR_CACHE_SECONDES", "15");
        for (int i = 0; i < surcharges.length; i += 2) {
            valeurs.put(surcharges[i], surcharges[i + 1]);
        }
        MockHttpServletRequestBuilder requete = post("/admin/reglages").with(csrf());
        valeurs.forEach(requete::param);
        return requete;
    }

    @Test
    void enregistreUneValeurValideEtLaRetabli() throws Exception {
        mvc.perform(formulaireComplet("JEU_DORMANT_MOIS", "9", "VIDEO_EXTRAIT_MINUTES", "15",
                "VIDEO_VEILLE_MINUTES", "2", "VIDEO_REPRISE_SUIVANTE", "2", "VIDEO_FONDU_SECONDES", "0"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/reglages"));
        assertThat(reglages.valeur(ReglageCle.JEU_DORMANT_MOIS)).isEqualTo(9);
        assertThat(reglages.valeur(ReglageCle.VIDEO_REPRISE_SUIVANTE)).isEqualTo(2);
        assertThat(reglages.valeur(ReglageCle.VIDEO_FONDU_SECONDES)).isZero();
        assertThat(reglages.valeur(ReglageCle.VIDEO_EXTRAIT_MINUTES)).isEqualTo(15);
        assertThat(reglages.valeur(ReglageCle.VIDEO_VEILLE_MINUTES)).isEqualTo(2);

        mvc.perform(post("/admin/reglages/JEU_DORMANT_MOIS/retablir").with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(reglages.valeur(ReglageCle.JEU_DORMANT_MOIS)).isEqualTo(6);
    }

    @Test
    void uneCaseDecocheeEnregistreZeroEtUneCaseCocheeUn() throws Exception {
        mvc.perform(formulaireComplet("PARTIE_SON_ACTIF", "1")).andExpect(status().is3xxRedirection());
        assertThat(reglages.valeur(ReglageCle.PARTIE_SON_ACTIF)).isEqualTo(1);
        mvc.perform(get("/admin/reglages")).andExpect(content().string(containsString("checked")));

        mvc.perform(formulaireComplet()).andExpect(status().is3xxRedirection());
        assertThat(reglages.valeur(ReglageCle.PARTIE_SON_ACTIF)).isZero();
    }

    @Test
    void enregistreLesReglagesDeLaPartieEnCours() throws Exception {
        mvc.perform(formulaireComplet("PARTIE_VIDEO_EXTRAIT_MINUTES", "20",
                "PARTIE_INTERMEDE_TOURS", "3", "PARTIE_QR_TAILLE_POURCENT", "22",
                "PARTIE_QR_VISIBLE_SECONDES", "8", "PARTIE_QR_CACHE_SECONDES", "0"))
                .andExpect(status().is3xxRedirection());
        assertThat(reglages.valeur(ReglageCle.PARTIE_VIDEO_EXTRAIT_MINUTES)).isEqualTo(20);
        assertThat(reglages.valeur(ReglageCle.PARTIE_INTERMEDE_TOURS)).isEqualTo(3);
        assertThat(reglages.valeur(ReglageCle.PARTIE_QR_TAILLE_POURCENT)).isEqualTo(22);
        assertThat(reglages.valeur(ReglageCle.PARTIE_QR_VISIBLE_SECONDES)).isEqualTo(8);
        assertThat(reglages.valeur(ReglageCle.PARTIE_QR_CACHE_SECONDES)).isZero();
        mvc.perform(post("/admin/reglages/PARTIE_INTERMEDE_TOURS/retablir").with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(reglages.valeur(ReglageCle.PARTIE_INTERMEDE_TOURS)).isEqualTo(2);
    }

    @Test
    void refuseUneValeurDePartieHorsBornes() throws Exception {
        mvc.perform(formulaireComplet("PARTIE_INTERMEDE_TOURS", "0", "PARTIE_QR_TAILLE_POURCENT", "61",
                "PARTIE_QR_CACHE_SECONDES", "301"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Saisir un entier entre 1 et 10")))
                .andExpect(content().string(containsString("Saisir un entier entre 10 et 60")))
                .andExpect(content().string(containsString("Saisir un entier entre 0 et 300")));
        assertThat(reglages.valeur(ReglageCle.PARTIE_INTERMEDE_TOURS)).isEqualTo(2);
    }

    @Test
    void refuseUneValeurInvalideEtReaffichePageSansRienEnregistrer() throws Exception {
        mvc.perform(formulaireComplet("JEU_DORMANT_MOIS", "-1", "CLASSEMENT_PARTIES_MIN", "8"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Saisir un entier entre 1 et 120")));
        assertThat(reglages.valeur(ReglageCle.CLASSEMENT_PARTIES_MIN)).isEqualTo(5);
    }

    @Test
    void refuseUneRequeteSansJetonCsrf() throws Exception {
        mvc.perform(post("/admin/reglages").param("JEU_DORMANT_MOIS", "9")).andExpect(status().isForbidden());
    }
}

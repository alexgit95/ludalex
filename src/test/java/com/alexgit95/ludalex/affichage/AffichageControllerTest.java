package com.alexgit95.ludalex.affichage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;

import com.alexgit95.ludalex.images.EntreeImage;
import com.alexgit95.ludalex.jeux.Jeu;
import com.alexgit95.ludalex.jeux.JeuSaisie;
import com.alexgit95.ludalex.jeux.JeuService;
import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.joueurs.JoueurService;
import com.alexgit95.ludalex.parties.FinSaisie;
import com.alexgit95.ludalex.parties.LancementSaisie;
import com.alexgit95.ludalex.parties.Partie;
import com.alexgit95.ludalex.parties.PartieEnCoursService;
import com.alexgit95.ludalex.parties.PartieRepository;
import com.alexgit95.ludalex.parties.PartieSaisie;
import com.alexgit95.ludalex.parties.PartieService;
import com.alexgit95.ludalex.parties.ResultatCooperatif;
import com.alexgit95.ludalex.parties.TokenFinService;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:affichageweb;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@AutoConfigureMockMvc
class AffichageControllerTest {

    private static final Pattern SIGNATURE = Pattern.compile("name=\"signature\" value=\"([^\"]+)\"");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PartieEnCoursService enCours;

    @Autowired
    private PartieService parties;

    @Autowired
    private TokenFinService tokens;

    @Autowired
    private QrFinPartie qr;

    @Autowired
    private JeuService jeux;

    @Autowired
    private JoueurService joueurs;

    @Autowired
    private PartieRepository repertoire;

    @BeforeEach
    void viderLEcran() {
        enCours.active().ifPresent(vue -> parties.supprimer(vue.partie().getId()));
        repertoire.terminesDepuis(java.time.Instant.now().minusSeconds(60), PageRequest.of(0, 50))
                .forEach(p -> parties.supprimer(p.getId()));
    }

    private Jeu jeu(String nom, boolean cooperatif) {
        return jeux.creer(new JeuSaisie(nom + "-" + UUID.randomUUID(), null, null, cooperatif, null,
                EntreeImage.inchangee()));
    }

    private Joueur joueur(String nom) {
        return joueurs.creer(nom + "-" + UUID.randomUUID(), EntreeImage.inchangee(), EntreeImage.inchangee());
    }

    private Partie lancer(Jeu jeu, Joueur... participants) {
        return enCours.lancer(new LancementSaisie(jeu.getId(),
                java.util.Arrays.stream(participants).map(Joueur::getId).toList(), null, null));
    }

    private String page() throws Exception {
        return mvc.perform(get("/affichage")).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
    }

    private String signature(String html) {
        Matcher m = SIGNATURE.matcher(html);
        assertThat(m.find()).as("signature présente").isTrue();
        return m.group(1);
    }

    @Test
    void montreLeDiaporamaQuandAucunePartieNEstActive() throws Exception {
        String html = mvc.perform(get("/affichage")).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"diaporama\"")))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("data-images=")
            .contains("/js/htmx.min.js").contains("/js/affichage.js")
            .contains("/js/rotation-video.js").contains("/js/affichage-videos.js")
            .contains("id=\"zone-videos\"").contains("hx-get=\"/affichage/etat\"")
                .contains("hx-trigger=\"every 3s\"").contains("QR code pour lancer une partie");
    }

            @Test
            void actualiseLHistoriqueDeVeilleApresModificationDesParties() throws Exception {
            Jeu jeu = jeu("Veille", false);
            Joueur anne = joueur("Anne");
            String signature = signature(page());
            mvc.perform(get("/affichage/etat").param("signature", signature)).andExpect(status().isNoContent());

            Partie ancienne = parties.declarer(new PartieSaisie(jeu.getId(), java.time.LocalDate.now().minusDays(1), null,
                List.of(anne.getId()), null, List.of(anne.getId()), null, null, null, null));
            var resultat = mvc.perform(get("/affichage/etat").param("signature", signature)).andExpect(status().isOk())
                .andReturn();
            HistoriqueAffichage.Donnees historique = (HistoriqueAffichage.Donnees) resultat.getModelAndView()
                .getModel().get("historique");
            assertThat(historique.global()).extracting(ligne -> ligne.partie().getId()).contains(ancienne.getId());
            String nouvelleSignature = signature(resultat.getResponse().getContentAsString());
            mvc.perform(get("/affichage/etat").param("signature", nouvelleSignature)).andExpect(status().isNoContent());

            parties.supprimer(ancienne.getId());
            mvc.perform(get("/affichage/etat").param("signature", nouvelleSignature)).andExpect(status().isOk());
            }

            @Test
            void laGalerieDeVeilleMontreLesGagnantsEtLesDefaitesSansAutresParticipants() throws Exception {
            Jeu jeu = jeu("Galerie", false);
            Jeu cooperatif = jeu("Cooperatif", true);
            Joueur gagnant = joueur("Gagnant");
            Joueur perdant = joueur("Perdant");
            parties.declarer(new PartieSaisie(jeu.getId(), java.time.LocalDate.now().minusDays(1), null,
                List.of(gagnant.getId(), perdant.getId()), null, List.of(gagnant.getId()), null, null, null, null));
            parties.declarer(new PartieSaisie(jeu.getId(), java.time.LocalDate.now(), null,
                List.of(gagnant.getId(), perdant.getId()), null, List.of(gagnant.getId()), null, null, null, null));
            parties.declarer(new PartieSaisie(cooperatif.getId(), java.time.LocalDate.now(), null,
                List.of(perdant.getId()), null, null, null, null, null, ResultatCooperatif.DEFAITE));

            String html = page();
            Matcher galerie = Pattern.compile("<section class=\"galerie-affichage\".*?</section>", Pattern.DOTALL)
                .matcher(html);
            assertThat(galerie.find()).isTrue();
            assertThat(galerie.group()).contains(jeu.getNom(), cooperatif.getNom(), gagnant.getNom(), "Défaite collective")
                .doesNotContain(perdant.getNom());
            assertThat(galerie.group().split(Pattern.quote(jeu.getNom()), -1)).hasSize(3);
            assertThat(html).contains("QR code pour lancer une partie");
            }

    @Test
    void montreLaPartieEnCoursAvecUnQrCode() throws Exception {
        Jeu jeu = jeu("Catan", false);
        Joueur anne = joueur("Anne");
        Joueur marc = joueur("Marc");
        lancer(jeu, anne, marc);

        String html = page();

        assertThat(html).contains(jeu.getNom()).contains(anne.getNom()).contains(marc.getNom())
                .contains("<svg").contains("Scannez pour terminer la partie").contains("class=\"vs\"")
            .contains("/icons/defaut.svg").contains("data-images").contains("qr-commun")
            .doesNotContain("fond-jeu");
    }

    @Test
    void exposeLesReglagesDeLaVideoPendantUnePartieSurLaRotation() throws Exception {
        lancer(jeu("Carcassonne", false), joueur("Anne"));

        String html = page();

        assertThat(html).contains("id=\"rotation\"").contains("--taille-qr:20vmin")
                .contains("data-extrait-minutes=\"10\"").contains("data-intermede-tours=\"2\"")
                .contains("data-son=\"false\"").contains("data-qr-visible=\"5\"").contains("data-qr-cache=\"15\"")
                .contains("data-videos=\"false\"").contains("data-reprise-suivante=\"false\"")
                .contains("data-fondu-secondes=\"2\"");
    }

    @Test
    void neRecalculeNiHistoriqueNiQrQuandLaVeilleEstInchangee() {
        AffichageService affichage = org.mockito.Mockito.mock(AffichageService.class);
        OriginePublique origine = org.mockito.Mockito.mock(OriginePublique.class);
        HistoriqueAffichage historique = org.mockito.Mockito.mock(HistoriqueAffichage.class);
        CodeQr codeQr = org.mockito.Mockito.mock(CodeQr.class);
        var requete = new org.springframework.mock.web.MockHttpServletRequest();
        var reponse = new org.springframework.mock.web.MockHttpServletResponse();
        var model = new org.springframework.ui.ConcurrentModel();
        EtatAffichage veille = new EtatAffichage(EtatAffichage.Type.VEILLE, null, null, List.of(), false,
                List.of(), "VEILLE:1");
        org.mockito.Mockito.when(origine.depuis(requete)).thenReturn("https://ludalex.example.org");
        org.mockito.Mockito.when(affichage.etat("https://ludalex.example.org", false)).thenReturn(veille);

        new AffichageController(affichage, origine, historique, codeQr).etat("VEILLE:1", requete, reponse, model);

        assertThat(reponse.getStatus()).isEqualTo(204);
        org.mockito.Mockito.verifyNoInteractions(historique, codeQr);
    }

        @Test
        void afficheLesHistoriquesEtLePodiumEtLesActualiseSansChangerLeToken() throws Exception {
        Jeu jeu = jeu("Podium", false);
        Joueur anne = joueur("Anne");
        Joueur marc = joueur("Marc");
        Partie ancienne = parties.declarer(new PartieSaisie(jeu.getId(), java.time.LocalDate.now().minusDays(1), null,
            List.of(anne.getId(), marc.getId()), null, List.of(anne.getId()), null, null, null, null));
        Partie active = lancer(jeu, anne, marc);
        String html = page();
        String signature = signature(html);
        String token = qr.courant(active.getId()).orElseThrow();

        assertThat(html).contains("data-vue=\"jeu\"").contains("data-vue=\"global\"")
            .contains("class=\"podium\"").contains("Champion").contains("gagnant")
            .contains(anne.getNom()).contains(marc.getNom());

        parties.declarer(new PartieSaisie(jeu.getId(), java.time.LocalDate.now(), null,
            List.of(anne.getId(), marc.getId()), null, List.of(marc.getId()), null, null, null, null));
        String fragment = mvc.perform(get("/affichage/etat").param("signature", signature))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(fragment).contains("data-rang=\"1\"").contains(anne.getNom()).contains(marc.getNom());
        assertThat(qr.courant(active.getId())).contains(token);
        assertThat(tokens.verifier(token)).isPresent();

        String signatureActualisee = signature(fragment);
        parties.modifier(ancienne.getId(), new PartieSaisie(jeu.getId(), java.time.LocalDate.now().minusDays(1), null,
            List.of(anne.getId(), marc.getId()), null, List.of(marc.getId()), null, null, null, null));
        String apresModification = mvc.perform(get("/affichage/etat").param("signature", signatureActualisee))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(apresModification).contains("2V").contains("aria-label=\"2 victoires\"");
        assertThat(qr.courant(active.getId())).contains(token);
        }

        @Test
        void lesHistoriquesAffichentLeResultatCooperatifEtLaSuppressionActualiseLaVue() throws Exception {
        Jeu jeu = jeu("Cooperatif", true);
        Joueur anne = joueur("Anne");
        Partie ancienne = parties.declarer(new PartieSaisie(jeu.getId(), java.time.LocalDate.now().minusDays(1), null,
            List.of(anne.getId()), null, null, null, null, null, ResultatCooperatif.DEFAITE));
        lancer(jeu, anne);
        String html = page();
        String signature = signature(html);

        assertThat(html).contains("Défaite collective").contains("data-vue=\"jeu\"")
            .doesNotContain("Champion");
        parties.supprimer(ancienne.getId());
        String fragment = mvc.perform(get("/affichage/etat").param("signature", signature))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(fragment).doesNotContain("data-vue=\"jeu\"");
        }

    @Test
    void limiteLesExAequoVisiblesEtIndiqueLesAutres() throws Exception {
        Jeu jeu = jeu("Egalites", true);
        Joueur alice = joueur("Alice");
        Joueur benoit = joueur("Benoit");
        Joueur claire = joueur("Claire");
        Joueur david = joueur("David");
        Joueur elise = joueur("Elise");
        List<Long> ids = List.of(alice.getId(), benoit.getId(), claire.getId(), david.getId(), elise.getId());
        parties.declarer(new PartieSaisie(jeu.getId(), java.time.LocalDate.now().minusDays(1), null,
                ids, null, null, null, null, null, ResultatCooperatif.VICTOIRE));
        lancer(jeu, alice);

        String html = page();
        Matcher joueursPodium = Pattern.compile("<ul class=\"rang-joueurs\">(.*?)</ul>", Pattern.DOTALL).matcher(html);
        assertThat(joueursPodium.find()).isTrue();
        assertThat(joueursPodium.group(1)).contains(alice.getNom(), benoit.getNom(), claire.getNom())
                .doesNotContain(david.getNom(), elise.getNom());
        assertThat(html).contains("+2 autres ex æquo");
    }

    @Test
    void remplaceLeVsParEnsemblePourUnJeuCooperatif() throws Exception {
        lancer(jeu("Pandemic", true), joueur("Anne"), joueur("Marc"));

        assertThat(page()).contains("Ensemble").doesNotContain("class=\"vs\"");
    }

    @Test
    void neMontrePasDeVsPourUnJoueurSeul() throws Exception {
        lancer(jeu("Solitaire", false), joueur("Anne"));

        assertThat(page()).doesNotContain("class=\"vs\"").doesNotContain("Ensemble");
    }

    @Test
    void metUnVsEntreChaquePaireDeJoueursAuDelaDeDeux() throws Exception {
        lancer(jeu("Catan", false), joueur("Anne"), joueur("Marc"), joueur("Léa"));

        assertThat(page().split("class=\"vs\"", -1)).hasSize(3);
    }

    @Test
    void chaqueChargementDeLaPageGenereUnNouveauTokenEtInvalideLAncien() throws Exception {
        Partie partie = lancer(jeu("Catan", false), joueur("Anne"));

        page();
        String premier = qr.courant(partie.getId()).orElseThrow();
        assertThat(tokens.verifier(premier)).isPresent();
        page();
        String second = qr.courant(partie.getId()).orElseThrow();

        assertThat(second).isNotEqualTo(premier);
        assertThat(tokens.verifier(premier)).isEmpty();
        assertThat(tokens.verifier(second)).isPresent();
    }

    @Test
    void repondVideTantQueLEtatNeChangeEtNeRegenerePasLeToken() throws Exception {
        Partie partie = lancer(jeu("Catan", false), joueur("Anne"));
        String signature = signature(page());
        String token = qr.courant(partie.getId()).orElseThrow();

        mvc.perform(get("/affichage/etat").param("signature", signature)).andExpect(status().isNoContent())
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get("/affichage/etat").param("signature", signature)).andExpect(status().isNoContent());

        assertThat(qr.courant(partie.getId())).contains(token);
        assertThat(tokens.verifier(token)).isPresent();
    }

    @Test
    void renvoieLeFragmentQuandLaSignatureEstPerimeeOuAbsente() throws Exception {
        lancer(jeu("Catan", false), joueur("Anne"));

        mvc.perform(get("/affichage/etat").param("signature", "perimee")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"zone-affichage\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("<html"))));
        mvc.perform(get("/affichage/etat")).andExpect(status().isOk());
    }

    @Test
    void passeDeLaVeilleALaPartieDesQuElleEstLancee() throws Exception {
        String signatureVeille = signature(page());
        Jeu jeu = jeu("Catan", false);
        lancer(jeu, joueur("Anne"));

        mvc.perform(get("/affichage/etat").param("signature", signatureVeille)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(jeu.getNom())));
    }

    @Test
    void annonceLePauseSansQrCodeEtDesigneLeJoueurSuivant() throws Exception {
        Joueur anne = joueur("Anne");
        Joueur marc = joueur("Marc");
        Partie partie = lancer(jeu("Catan", false), anne, marc);
        String signature = signature(page());
        String token = qr.courant(partie.getId()).orElseThrow();

        enCours.pauser(partie.getId(), marc.getId());

        String fragment = mvc.perform(get("/affichage/etat").param("signature", signature))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(fragment).contains("Partie en pause").contains(marc.getNom()).contains("de jouer")
                .doesNotContain("<svg").doesNotContain("Scannez");
        assertThat(tokens.verifier(token)).isEmpty();
    }

    @Test
    void celebreLeVainqueurApresLaFinParToken() throws Exception {
        Joueur anne = joueur("Anne");
        Joueur marc = joueur("Marc");
        Partie partie = lancer(jeu("Catan", false), anne, marc);
        String signature = signature(page());
        String token = qr.courant(partie.getId()).orElseThrow();

        enCours.terminerViaToken(token, new FinSaisie(List.of(anne.getId()), null, null, null));

        String fragment = mvc.perform(get("/affichage/etat").param("signature", signature))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(fragment).contains("Victoire !").contains("vainqueur anime").contains(anne.getNom())
                .doesNotContain(marc.getNom()).doesNotContain("<svg");
    }

    @Test
    void annonceUneDefaiteCooperative() throws Exception {
        Joueur anne = joueur("Anne");
        Partie partie = lancer(jeu("Pandemic", true), anne);
        String signature = signature(page());
        String token = qr.courant(partie.getId()).orElseThrow();

        enCours.terminerViaToken(token, new FinSaisie(List.of(), null, null, ResultatCooperatif.DEFAITE));

        String fragment = mvc.perform(get("/affichage/etat").param("signature", signature))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(fragment).contains("Défaite collective").doesNotContain("vainqueur anime");
    }
}

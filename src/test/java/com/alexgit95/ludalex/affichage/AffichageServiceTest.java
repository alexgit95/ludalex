package com.alexgit95.ludalex.affichage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.alexgit95.ludalex.jeux.Jeu;
import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.parties.DetailPartie;
import com.alexgit95.ludalex.parties.Participation;
import com.alexgit95.ludalex.parties.Partie;
import com.alexgit95.ludalex.parties.PartieEnCoursService;
import com.alexgit95.ludalex.parties.PartieRepository;
import com.alexgit95.ludalex.parties.PartieService;
import com.alexgit95.ludalex.parties.ResultatCooperatif;
import com.alexgit95.ludalex.parties.StatutPartie;
import com.alexgit95.ludalex.parties.VuePartie;
import com.alexgit95.ludalex.reglages.ReglageCle;
import com.alexgit95.ludalex.videos.LecturePlaylistService;
import com.alexgit95.ludalex.reglages.ReglagesService;

class AffichageServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-12T10:00:00Z");
    private static final String ORIGINE = "https://ludalex.example.org";

    private PartieEnCoursService enCours;
    private PartieService parties;
    private PartieRepository repertoire;
    private QrFinPartie qr;
    private CodeQr codeQr;
    private DiaporamaImages diaporama;
    private ReglagesService reglages;
    private LecturePlaylistService lecture;
    private AffichageService service;

    @BeforeEach
    void preparer() {
        enCours = mock(PartieEnCoursService.class);
        parties = mock(PartieService.class);
        repertoire = mock(PartieRepository.class);
        qr = mock(QrFinPartie.class);
        codeQr = mock(CodeQr.class);
        diaporama = mock(DiaporamaImages.class);
        reglages = mock(ReglagesService.class);
        lecture = mock(LecturePlaylistService.class);
        service = new AffichageService(enCours, parties, repertoire, qr, codeQr, diaporama,
                new AffichageProperties(Duration.ofSeconds(15), Duration.ofHours(24), ""), reglages, lecture,
                Clock.fixed(MAINTENANT, ZoneOffset.UTC));
        when(reglages.valeur(ReglageCle.VIDEO_EXTRAIT_MINUTES)).thenReturn(10);
        when(reglages.valeur(ReglageCle.VIDEO_VEILLE_MINUTES)).thenReturn(1);
        when(reglages.valeur(ReglageCle.VIDEO_REPRISE_SUIVANTE)).thenReturn(0);
        when(reglages.valeur(ReglageCle.VIDEO_FONDU_SECONDES)).thenReturn(2);
        when(enCours.active()).thenReturn(Optional.empty());
        when(repertoire.terminesDepuis(any(), any())).thenReturn(List.of());
        when(diaporama.urls()).thenReturn(List.of("/diaporama/a.svg", "/diaporama/b.svg"));
        when(codeQr.svg(anyString())).thenReturn("<svg>qr</svg>");
    }

    private static Joueur joueur(long id, String nom) {
        Joueur joueur = new Joueur(nom);
        ReflectionTestUtils.setField(joueur, "id", id);
        return joueur;
    }

    private static Partie partie(long id, StatutPartie statut) {
        Partie partie = new Partie(new Jeu("Catan"), LocalDate.of(2026, 11, 12));
        ReflectionTestUtils.setField(partie, "id", id);
        partie.setStatut(statut);
        return partie;
    }

    private static VuePartie vue(Partie partie, Joueur suivant, Joueur... joueurs) {
        List<Participation> participations = java.util.Arrays.stream(joueurs)
                .map(j -> new Participation(partie, j)).toList();
        return new VuePartie(partie, partie.getJeu(), participations, List.of(), suivant);
    }

    private Partie termineeIlYA(long id, Duration age) {
        Partie partie = partie(id, StatutPartie.TERMINEE);
        partie.setTermineeLe(MAINTENANT.minus(age));
        return partie;
    }

    @Test
    void montreLeDiaporamaEnVeille() {
        EtatAffichage etat = service.etat(ORIGINE, false);

        assertThat(etat.type()).isEqualTo(EtatAffichage.Type.VEILLE);
        assertThat(etat.images()).containsExactly("/diaporama/a.svg", "/diaporama/b.svg");
        assertThat(etat.signature()).isEqualTo("VEILLE:0:10:1:false:reprendre:2");
        assertThat(etat.videosActives()).isFalse();
        assertThat(etat.reprise()).isEqualTo("reprendre");
        assertThat(etat.fonduSecondes()).isEqualTo(2);
        assertThat(etat.extraitMinutes()).isEqualTo(10);
        assertThat(etat.veilleMinutes()).isEqualTo(1);
        assertThat(etat.qrSvg()).isNull();
        verify(codeQr, never()).svgLancement(anyString());
        verify(qr, never()).regenerer(any());
        assertThat(etat.vue()).isNull();
        assertThat(etat.fond()).isNull();
    }

    @Test
    void signalePlaylistActiveEtReglagesVideoDansLaSignatureDeVeille() {
        String avant = service.etat(ORIGINE, false).signature();
        when(lecture.videosDisponibles()).thenReturn(true);
        EtatAffichage avecVideos = service.etat(ORIGINE, false);
        when(reglages.valeur(ReglageCle.VIDEO_REPRISE_SUIVANTE)).thenReturn(1);
        EtatAffichage suivante = service.etat(ORIGINE, false);
        when(reglages.valeur(ReglageCle.VIDEO_REPRISE_SUIVANTE)).thenReturn(2);
        EtatAffichage tour = service.etat(ORIGINE, false);
        when(reglages.valeur(ReglageCle.VIDEO_FONDU_SECONDES)).thenReturn(0);
        EtatAffichage sansFondu = service.etat(ORIGINE, false);

        assertThat(avecVideos.videosActives()).isTrue();
        assertThat(avecVideos.images()).containsExactly("/diaporama/a.svg", "/diaporama/b.svg");
        assertThat(avecVideos.signature()).isNotEqualTo(avant);
        assertThat(suivante.reprise()).isEqualTo("suivante");
        assertThat(suivante.signature()).isNotEqualTo(avecVideos.signature());
        assertThat(tour.reprise()).isEqualTo("tour");
        assertThat(tour.signature()).isNotEqualTo(suivante.signature());
        assertThat(sansFondu.fonduSecondes()).isZero();
        assertThat(sansFondu.signature()).isNotEqualTo(tour.signature());
    }

    @Test
    void unModeDeRepriseInconnuRepliSurReprendre() {
        assertThat(EtatAffichage.modeReprise(-1)).isEqualTo("reprendre");
        assertThat(EtatAffichage.modeReprise(3)).isEqualTo("reprendre");
        assertThat(EtatAffichage.modeReprise(0)).isEqualTo("reprendre");
        assertThat(EtatAffichage.modeReprise(1)).isEqualTo("suivante");
        assertThat(EtatAffichage.modeReprise(2)).isEqualTo("tour");
    }

    @Test
    void laSignatureDeVeilleChangeQuandUnReglageDeDureeChange() {
        String avant = service.etat(ORIGINE, false).signature();
        when(reglages.valeur(ReglageCle.VIDEO_EXTRAIT_MINUTES)).thenReturn(15);
        EtatAffichage apresExtrait = service.etat(ORIGINE, false);
        when(reglages.valeur(ReglageCle.VIDEO_VEILLE_MINUTES)).thenReturn(3);
        EtatAffichage apresVeille = service.etat(ORIGINE, false);

        assertThat(apresExtrait.signature()).isNotEqualTo(avant);
        assertThat(apresExtrait.extraitMinutes()).isEqualTo(15);
        assertThat(apresVeille.signature()).isNotEqualTo(apresExtrait.signature());
        assertThat(apresVeille.veilleMinutes()).isEqualTo(3);
    }

    @Test
    void cherchePartiesTermineesDepuisQuinzeSecondes() {
        service.etat(ORIGINE, false);

        ArgumentCaptor<Instant> depuis = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(repertoire).terminesDepuis(depuis.capture(), page.capture());
        assertThat(depuis.getValue()).isEqualTo(MAINTENANT.minusSeconds(15));
        assertThat(page.getValue().getPageSize()).isEqualTo(1);
    }

    @Test
    void montreLaPartieEnCoursAvecUnQrCodeVersLeLienDeFin() {
        Partie partie = partie(5L, StatutPartie.EN_COURS);
        when(enCours.active()).thenReturn(Optional.of(vue(partie, null, joueur(1, "Anne"), joueur(2, "Marc"))));
        when(qr.obtenir(partie)).thenReturn("CLAIR");

        EtatAffichage etat = service.etat(ORIGINE, false);

        assertThat(etat.type()).isEqualTo(EtatAffichage.Type.EN_COURS);
        assertThat(etat.qrSvg()).isEqualTo("<svg>qr</svg>");
        assertThat(etat.vue().participations()).hasSize(2);
        assertThat(etat.images()).containsExactly("/diaporama/a.svg", "/diaporama/b.svg");
        verify(codeQr).svg("https://ludalex.example.org/fin/CLAIR");
        verify(qr, never()).regenerer(any());
        verify(repertoire, never()).terminesDepuis(any(), any());
    }

    @Test
    void exposeLesParametresDeLaVideoPendantUnePartie() {
        Partie partie = partie(5L, StatutPartie.EN_COURS);
        when(enCours.active()).thenReturn(Optional.of(vue(partie, null, joueur(1, "Anne"))));
        when(qr.obtenir(partie)).thenReturn("CLAIR");
        when(lecture.videosDisponibles()).thenReturn(true);
        when(reglages.valeur(ReglageCle.PARTIE_VIDEO_EXTRAIT_MINUTES)).thenReturn(12);
        when(reglages.valeur(ReglageCle.PARTIE_INTERMEDE_TOURS)).thenReturn(3);
        when(reglages.valeur(ReglageCle.PARTIE_SON_ACTIF)).thenReturn(1);
        when(reglages.valeur(ReglageCle.PARTIE_QR_TAILLE_POURCENT)).thenReturn(22);
        when(reglages.valeur(ReglageCle.PARTIE_QR_VISIBLE_SECONDES)).thenReturn(7);
        when(reglages.valeur(ReglageCle.PARTIE_QR_CACHE_SECONDES)).thenReturn(0);

        EtatAffichage etat = service.etat(ORIGINE, false);

        assertThat(etat.videosActives()).isTrue();
        assertThat(etat.reprise()).isEqualTo("reprendre");
        assertThat(etat.fonduSecondes()).isEqualTo(2);
        assertThat(etat.partie()).isEqualTo(new EtatAffichage.ParametresPartie(12, 3, true, 22, 7, 0));
    }

    @Test
    void laSignatureDePartieChangeQuandUnReglageDePartieOuLesVideosChangent() {
        Partie partie = partie(5L, StatutPartie.EN_COURS);
        when(enCours.active()).thenReturn(Optional.of(vue(partie, null, joueur(1, "Anne"))));
        when(qr.obtenir(partie)).thenReturn("CLAIR");
        String base = service.etat(ORIGINE, false).signature();

        when(reglages.valeur(ReglageCle.PARTIE_INTERMEDE_TOURS)).thenReturn(4);
        String tours = service.etat(ORIGINE, false).signature();
        when(reglages.valeur(ReglageCle.PARTIE_SON_ACTIF)).thenReturn(1);
        String son = service.etat(ORIGINE, false).signature();
        when(reglages.valeur(ReglageCle.PARTIE_QR_TAILLE_POURCENT)).thenReturn(30);
        String taille = service.etat(ORIGINE, false).signature();
        when(reglages.valeur(ReglageCle.PARTIE_QR_CACHE_SECONDES)).thenReturn(9);
        String cache = service.etat(ORIGINE, false).signature();
        when(lecture.videosDisponibles()).thenReturn(true);
        String videos = service.etat(ORIGINE, false).signature();
        when(reglages.valeur(ReglageCle.VIDEO_FONDU_SECONDES)).thenReturn(0);
        String fondu = service.etat(ORIGINE, false).signature();

        assertThat(java.util.Set.of(base, tours, son, taille, cache, videos, fondu)).hasSize(7);
    }

    @Test
    void regenereLeTokenALOuvertureDeLaPage() {
        Partie partie = partie(5L, StatutPartie.EN_COURS);
        when(enCours.active()).thenReturn(Optional.of(vue(partie, null, joueur(1, "Anne"))));
        when(qr.regenerer(partie)).thenReturn("NEUF");

        service.etat(ORIGINE, true);

        verify(codeQr).svg("https://ludalex.example.org/fin/NEUF");
        verify(qr, never()).obtenir(any());
    }

    @Test
    void neMontrePasDeQrCodeEnPauseEtDesigneLeJoueurSuivant() {
        Partie partie = partie(5L, StatutPartie.EN_PAUSE);
        Joueur marc = joueur(2, "Marc");
        when(enCours.active()).thenReturn(Optional.of(vue(partie, marc, joueur(1, "Anne"), marc)));

        EtatAffichage etat = service.etat(ORIGINE, false);

        assertThat(etat.type()).isEqualTo(EtatAffichage.Type.EN_PAUSE);
        assertThat(etat.qrSvg()).isNull();
        assertThat(etat.vue().joueurSuivant()).isSameAs(marc);
        assertThat(etat.signature()).isEqualTo("EN_PAUSE:5:2");
        verify(qr, never()).obtenir(any());
        verify(qr, never()).regenerer(any());
        verify(codeQr, never()).svg(anyString());
    }

    @Test
    void gereUnePauseSansJoueurSuivant() {
        Partie partie = partie(5L, StatutPartie.EN_PAUSE);
        when(enCours.active()).thenReturn(Optional.of(vue(partie, null, joueur(1, "Anne"))));

        assertThat(service.etat(ORIGINE, false).signature()).isEqualTo("EN_PAUSE:5:null");
    }

    @Test
    void celebreLesVainqueursUneFoisLaPartieTerminee() {
        Partie terminee = termineeIlYA(9L, Duration.ofSeconds(5));
        when(repertoire.terminesDepuis(any(), any())).thenReturn(List.of(terminee));
        Joueur anne = joueur(1, "Anne");
        Joueur marc = joueur(2, "Marc");
        Participation gagnante = new Participation(terminee, anne);
        gagnante.setGagnant(true);
        when(parties.detail(9L)).thenReturn(new DetailPartie(terminee,
                List.of(gagnante, new Participation(terminee, marc)), List.of()));

        EtatAffichage etat = service.etat(ORIGINE, false);

        assertThat(etat.type()).isEqualTo(EtatAffichage.Type.VICTOIRE);
        assertThat(etat.vainqueurs()).containsExactly(anne);
        assertThat(etat.defaite()).isFalse();
        assertThat(etat.signature()).isEqualTo("VICTOIRE:9:" + terminee.getTermineeLe().toEpochMilli());
    }

    @Test
    void annonceUneDefaiteCooperative() {
        Partie terminee = termineeIlYA(9L, Duration.ofSeconds(2));
        terminee.setResultatCooperatif(ResultatCooperatif.DEFAITE);
        when(repertoire.terminesDepuis(any(), any())).thenReturn(List.of(terminee));
        when(parties.detail(9L)).thenReturn(new DetailPartie(terminee,
                List.of(new Participation(terminee, joueur(1, "Anne"))), List.of()));

        EtatAffichage etat = service.etat(ORIGINE, false);

        assertThat(etat.type()).isEqualTo(EtatAffichage.Type.VICTOIRE);
        assertThat(etat.defaite()).isTrue();
        assertThat(etat.vainqueurs()).isEmpty();
    }

    @Test
    void laPartieActivePrendLePasSurLaVictoireRecente() {
        Partie active = partie(5L, StatutPartie.EN_COURS);
        when(enCours.active()).thenReturn(Optional.of(vue(active, null, joueur(1, "Anne"))));
        when(qr.obtenir(active)).thenReturn("CLAIR");

        assertThat(service.etat(ORIGINE, false).type()).isEqualTo(EtatAffichage.Type.EN_COURS);
        verify(repertoire, never()).terminesDepuis(any(), any());
    }

    @Test
    void lesSignaturesSontStablesEtDistinctesSelonLEtat() {
        Partie partie = partie(5L, StatutPartie.EN_COURS);
        when(enCours.active()).thenReturn(Optional.of(vue(partie, null, joueur(1, "Anne"))));
        when(qr.obtenir(partie)).thenReturn("CLAIR");
        String premiere = service.etat(ORIGINE, false).signature();
        String seconde = service.etat(ORIGINE, false).signature();
        when(qr.obtenir(partie)).thenReturn("AUTRE");
        String apresRenouvellement = service.etat(ORIGINE, false).signature();
        when(enCours.active()).thenReturn(Optional.empty());
        String veille = service.etat(ORIGINE, false).signature();

        assertThat(premiere).isEqualTo(seconde).isNotEqualTo(apresRenouvellement).isNotEqualTo(veille);
        assertThat(apresRenouvellement).isNotEqualTo(veille);
        assertThat(premiere).startsWith("EN_COURS:5:").doesNotContain("CLAIR");
    }

    @Test
    void lesModificationsDesDonneesInvalidantLaVueNeRenouvellentPasLeQr() {
        Partie partie = partie(5L, StatutPartie.EN_COURS);
        when(enCours.active()).thenReturn(Optional.of(vue(partie, null, joueur(1, "Anne"))));
        when(qr.obtenir(partie)).thenReturn("CLAIR");
        String signature = service.etat(ORIGINE, false).signature();

        service.donneesModifiees();

        assertThat(service.etat(ORIGINE, false).signature()).isNotEqualTo(signature);
        verify(qr, never()).regenerer(any());
    }

    @Test
    void lesModificationsInvalidantLaVeilleChangentSaSignature() {
        String signature = service.etat(ORIGINE, false).signature();
        assertThat(service.etat(ORIGINE, false).signature()).isEqualTo(signature);

        service.donneesModifiees();

        assertThat(service.etat(ORIGINE, false).signature()).isNotEqualTo(signature);
    }
}

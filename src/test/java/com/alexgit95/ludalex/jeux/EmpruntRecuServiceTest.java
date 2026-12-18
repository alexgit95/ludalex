package com.alexgit95.ludalex.jeux;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EmpruntRecuServiceTest {

    private static final Clock HORLOGE = Clock.fixed(Instant.parse("2026-11-12T10:00:00Z"), ZoneOffset.UTC);

    private JeuRepository jeux;
    private EmpruntRecuRepository empruntsRecus;
    private EmpruntRecuService service;
    private Jeu catan;

    @BeforeEach
    void preparer() {
        jeux = mock(JeuRepository.class);
        empruntsRecus = mock(EmpruntRecuRepository.class);
        catan = new Jeu("Catan");
        when(jeux.trouverPourMiseAJour(1L)).thenReturn(Optional.of(catan));
        when(empruntsRecus.save(any(EmpruntRecu.class))).thenAnswer(appel -> appel.getArgument(0));
        service = new EmpruntRecuService(jeux, empruntsRecus, HORLOGE);
    }

    @Test
    void enregistreUnEmpruntRecuEnCours() {
        EmpruntRecu emprunt = service.enregistrer(1L, "  Marie ", LocalDate.of(2026, 5, 2));

        assertThat(emprunt.getPreteur()).isEqualTo("Marie");
        assertThat(emprunt.getDatePret()).isEqualTo(LocalDate.of(2026, 5, 2));
        assertThat(emprunt.estEnCours()).isTrue();
        verify(jeux).trouverPourMiseAJour(1L);
    }

    @Test
    void utiliseLaDateDuJourParDefaut() {
        assertThat(service.enregistrer(1L, "Marie", null).getDatePret()).isEqualTo(LocalDate.of(2026, 11, 12));
    }

    @Test
    void refuseUnPreteurVideOuTropLong() {
        assertThatThrownBy(() -> service.enregistrer(1L, " ", null))
                .isInstanceOf(EmpruntRecuInvalideException.class).hasMessageContaining("obligatoire");
        assertThatThrownBy(() -> service.enregistrer(1L, null, null))
                .isInstanceOf(EmpruntRecuInvalideException.class);
        assertThatThrownBy(() -> service.enregistrer(1L, "a".repeat(101), null))
                .isInstanceOf(EmpruntRecuInvalideException.class);
        verify(empruntsRecus, never()).save(any(EmpruntRecu.class));
    }

    @Test
    void refuseUnJeuDejaPreteAUtilisateur() {
        when(empruntsRecus.trouverEnCours(1L))
                .thenReturn(Optional.of(new EmpruntRecu(catan, "Paul", LocalDate.of(2026, 5, 1))));

        assertThatThrownBy(() -> service.enregistrer(1L, "Marie", null))
                .isInstanceOf(EmpruntRecuInvalideException.class).hasMessageContaining("déjà prêté");
        verify(empruntsRecus, never()).save(any(EmpruntRecu.class));
    }

    @Test
    void refuseUnJeuInconnu() {
        when(jeux.trouverPourMiseAJour(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.enregistrer(9L, "Marie", null))
                .isInstanceOf(JeuIntrouvableException.class);
        assertThatThrownBy(() -> service.retourner(9L, null)).isInstanceOf(JeuIntrouvableException.class);
    }

    @Test
    void clotureLEmpruntAvecSaDateDeRetour() {
        EmpruntRecu enCours = new EmpruntRecu(catan, "Marie", LocalDate.of(2026, 5, 2));
        when(empruntsRecus.trouverEnCours(1L)).thenReturn(Optional.of(enCours));

        EmpruntRecu clos = service.retourner(1L, LocalDate.of(2026, 5, 20));

        assertThat(clos.getDateRetour()).isEqualTo(LocalDate.of(2026, 5, 20));
        assertThat(clos.estEnCours()).isFalse();
    }

    @Test
    void utiliseLaDateDuJourPourLeRetourParDefaut() {
        when(empruntsRecus.trouverEnCours(1L))
                .thenReturn(Optional.of(new EmpruntRecu(catan, "Marie", LocalDate.of(2026, 5, 2))));

        assertThat(service.retourner(1L, null).getDateRetour()).isEqualTo(LocalDate.of(2026, 11, 12));
    }

    @Test
    void accepteUnRetourLeJourDuPret() {
        when(empruntsRecus.trouverEnCours(1L))
                .thenReturn(Optional.of(new EmpruntRecu(catan, "Marie", LocalDate.of(2026, 5, 2))));

        assertThat(service.retourner(1L, LocalDate.of(2026, 5, 2)).estEnCours()).isFalse();
    }

    @Test
    void refuseUnRetourAnterieurAuPret() {
        EmpruntRecu enCours = new EmpruntRecu(catan, "Marie", LocalDate.of(2026, 5, 2));
        when(empruntsRecus.trouverEnCours(1L)).thenReturn(Optional.of(enCours));

        assertThatThrownBy(() -> service.retourner(1L, LocalDate.of(2026, 5, 1)))
                .isInstanceOf(EmpruntRecuInvalideException.class).hasMessageContaining("précéder");
        assertThat(enCours.estEnCours()).isTrue();
    }

    @Test
    void refuseLeRetourDUnJeuNonPrete() {
        when(empruntsRecus.trouverEnCours(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.retourner(1L, null))
                .isInstanceOf(EmpruntRecuInvalideException.class).hasMessageContaining("pas prêté");
    }
}
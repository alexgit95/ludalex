package com.alexgit95.ludalex.sauvegarde;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AccesRestaurationTest {
    @Test
    void laRequeteDeRestaurationNePrendPasLeVerrouDeLecture() throws Exception {
        AccesRestauration acces = new AccesRestauration();
        acces.ouvrir();
        var requete = new MockHttpServletRequest("POST", "/admin/sauvegarde/restaurer");
        var reponse = new MockHttpServletResponse();
        acces.doFilter(requete, reponse, (entree, sortie) -> {
            boolean acquis = acces.exclusif().tryLock();
            assertThat(acquis).isTrue();
            if (acquis) {
                acces.exclusif().unlock();
            }
        });
    }

    @Test
    void lesAutresRequetesPrennentUnVerrouDeLecture() throws Exception {
        AccesRestauration acces = new AccesRestauration();
        acces.ouvrir();
        var requete = new MockHttpServletRequest("GET", "/admin");
        var reponse = new MockHttpServletResponse();
        acces.doFilter(requete, reponse, (entree, sortie) -> {
            boolean acquis = acces.exclusif().tryLock();
            assertThat(acquis).isFalse();
            if (acquis) {
                acces.exclusif().unlock();
            }
        });
    }

    @Test
    void refuseLesRequetesAvantOuvertureOuApresErreur() throws Exception {
        AccesRestauration acces = new AccesRestauration();
        var reponse = new MockHttpServletResponse();
        acces.doFilter(new MockHttpServletRequest("GET", "/"), reponse,
                (entree, sortie) -> { throw new AssertionError("Requête non bloquée"); });
        assertThat(reponse.getStatus()).isEqualTo(503);
    }

    @Test
    void attendLaRestaurationEtRefuseSiLaRecuperationEchoue() throws Exception {
        AccesRestauration acces = new AccesRestauration();
        acces.ouvrir();
        acces.exclusif().lock();
        try (var executeur = java.util.concurrent.Executors.newSingleThreadExecutor()) {
            var reponse = new MockHttpServletResponse();
            var resultat = executeur.submit(() -> {
                acces.doFilter(new MockHttpServletRequest("GET", "/admin"), reponse,
                        (entree, sortie) -> { throw new AssertionError("Requête non bloquée"); });
                return reponse.getStatus();
            });
            try {
                org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> resultat.get(150, java.util.concurrent.TimeUnit.MILLISECONDS))
                        .isInstanceOf(java.util.concurrent.TimeoutException.class);
                acces.fermer();
            } finally {
                acces.exclusif().unlock();
            }
            assertThat(resultat.get()).isEqualTo(503);
        }
    }
}
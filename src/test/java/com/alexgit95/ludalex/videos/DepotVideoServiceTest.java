package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class DepotVideoServiceTest {
    private final JetonUploadVideoService jetons = mock(JetonUploadVideoService.class);
    private final StockageVideos stockage = mock(StockageVideos.class);
    private final PlaylistService playlists = mock(PlaylistService.class);
    private final CoordinationVideos coordination = new CoordinationVideos();
    private final com.alexgit95.ludalex.sauvegarde.AccesRestauration acces = accesOuvert();
    private final DepotVideoService service = new DepotVideoService(jetons, stockage, playlists, coordination, acces);

    private static com.alexgit95.ludalex.sauvegarde.AccesRestauration accesOuvert() {
        var acces = new com.alexgit95.ludalex.sauvegarde.AccesRestauration();
        acces.ouvrir();
        return acces;
    }

    @Test
    void neLitPasLeFluxAvecUnJetonInvalide() throws IOException {
        assertThat(service.deposer("invalide", new ByteArrayInputStream(new byte[1]))).isFalse();
        verify(stockage, never()).enregistrer(any(), any());
    }

    @Test
    void supprimeLeFichierSiLaBaseEchoue() throws IOException {
        var flux = new ByteArrayInputStream(new byte[1]);
        when(jetons.reserver("jeton")).thenReturn(Optional.of(new JetonUploadVideoService.Depot("Film", "mp4")));
        when(stockage.enregistrer(flux, "mp4")).thenReturn("fichier.mp4");
        when(playlists.ajouterLocale("Film", "fichier.mp4")).thenThrow(new IllegalStateException("base"));
        assertThatThrownBy(() -> service.deposer("jeton", flux)).isInstanceOf(IllegalStateException.class);
        verify(stockage).supprimerImmediat("fichier.mp4");
    }

    @Test
    void attendLaFinDeLaRestaurationAvantDeReserverLeJeton() throws Exception {
        coordination.restauration().lock();
        try (var executeur = java.util.concurrent.Executors.newSingleThreadExecutor()) {
            var resultat = executeur.submit(() -> service.deposer("invalide", new ByteArrayInputStream(new byte[1])));
            try {
                assertThatThrownBy(() -> resultat.get(150, java.util.concurrent.TimeUnit.MILLISECONDS))
                        .isInstanceOf(java.util.concurrent.TimeoutException.class);
            } finally {
                coordination.restauration().unlock();
            }
            assertThat(resultat.get()).isFalse();
        }
    }
}
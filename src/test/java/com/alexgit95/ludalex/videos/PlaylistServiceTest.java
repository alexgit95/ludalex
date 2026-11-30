package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlaylistServiceTest {
    private PlaylistRepository playlists;
    private VideoRepository videos;
    private EntreePlaylistRepository entrees;
    private StockageVideos stockage;
    private PlaylistService service;

    @BeforeEach
    void preparer() {
        playlists = mock(PlaylistRepository.class);
        videos = mock(VideoRepository.class);
        entrees = mock(EntreePlaylistRepository.class);
        stockage = mock(StockageVideos.class);
        when(playlists.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(videos.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        service = new PlaylistService(playlists, videos, entrees, stockage);
    }

    @Test
    void creeUnePlaylistDesactiveeApresLaDerniere() {
        when(playlists.findTopByOrderByPositionDesc()).thenReturn(Optional.of(new Playlist("Autre", true, 3)));
        Playlist playlist = service.creerPlaylist("  Veille  ");
        assertThat(playlist.getNom()).isEqualTo("Veille");
        assertThat(playlist.isActive()).isFalse();
        assertThat(playlist.getPosition()).isEqualTo(4);
    }

    @Test
    void valideLeNomEtLeLienAvantEnregistrement() {
        Video video = service.ajouterYoutube("  Vidéo ", "https://youtu.be/abcdefghijk");
        assertThat(video.getReference()).isEqualTo("abcdefghijk");
        assertThat(video.getType()).isEqualTo(Video.Type.YOUTUBE);
        assertThatThrownBy(() -> service.creerPlaylist(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.ajouterYoutube("Vidéo", "https://evil.example/abcdefghijk"))
                .isInstanceOf(IllegalArgumentException.class);
        verify(playlists, never()).save(any());
    }

    @Test
    void refuseUnePlaylistInconnue() {
        assertThatThrownBy(() -> service.ajouterVideo(1L, 2L)).isInstanceOf(java.util.NoSuchElementException.class);
        verify(entrees, never()).save(any());
    }

    @Test
    void suppressionNecessiteUneConfirmationEtProgrammeLeFichierLocal() {
        Video video = new Video("Locale", Video.Type.LOCALE, "video.mp4");
        when(videos.findById(1L)).thenReturn(Optional.of(video));
        assertThatThrownBy(() -> service.supprimerVideo(1L, false)).isInstanceOf(IllegalArgumentException.class);
        verify(videos, never()).delete(any());
        service.supprimerVideo(1L, true);
        verify(entrees).supprimerParVideo(1L);
        verify(videos).delete(video);
        verify(stockage).supprimerApresCommit("video.mp4");
    }

    @Test
    void ajouteUneVideoLocaleApresVerificationDeSaReference() {
        Video video = service.ajouterLocale(" Locale ", "video.mp4");
        assertThat(video.getNom()).isEqualTo("Locale");
        assertThat(video.getType()).isEqualTo(Video.Type.LOCALE);
        verify(stockage).trouver("video.mp4");
        verify(videos).save(video);
    }
}
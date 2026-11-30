package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import jakarta.persistence.EntityManager;

@DataJpaTest(properties = "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect")
@Import({ PlaylistService.class, StockageVideos.class })
class PlaylistRepositoryTest {
    @Autowired private PlaylistRepository playlists;
    @Autowired private VideoRepository videos;
    @Autowired private EntreePlaylistRepository entrees;
    @Autowired private EntityManager entityManager;
        @Autowired private PlaylistService service;

    @Test
    void persistePlaylistsActivesEtVideosPartageesDansLeurOrdre() {
        Playlist seconde = playlists.save(new Playlist("Seconde", true, 2));
        Playlist premiere = playlists.save(new Playlist("Premiere", true, 1));
        playlists.save(new Playlist("Inactive", false, 0));
        Video locale = videos.save(new Video("Locale", Video.Type.LOCALE, "video.mp4"));
        Video youtube = videos.save(new Video("YouTube", Video.Type.YOUTUBE, "abcdefghijk"));
        entrees.save(new EntreePlaylist(premiere, locale, 2));
        entrees.save(new EntreePlaylist(premiere, youtube, 1));
        entrees.save(new EntreePlaylist(seconde, locale, 1));
        entityManager.flush();
        entityManager.clear();

        assertThat(playlists.findByActiveTrueOrderByPositionAscIdAsc())
                .extracting(Playlist::getNom).containsExactly("Premiere", "Seconde");
        assertThat(entrees.findByPlaylistIdOrderByPositionAscIdAsc(premiere.getId()))
                .extracting(entree -> entree.getVideo().getNom()).containsExactly("YouTube", "Locale");
        assertThat(entrees.findByPlaylistIdOrderByPositionAscIdAsc(seconde.getId()))
                .extracting(entree -> entree.getVideo().getId()).containsExactly(locale.getId());
    }

    @Test
    void reordonneLesOccurrencesEtRefuseLesIdentifiantsEtrangers() {
        Playlist playlist = playlists.save(new Playlist("Veille", true, 0));
        Video video = videos.save(new Video("Locale", Video.Type.LOCALE, "video.mp4"));
        EntreePlaylist premiere = entrees.save(new EntreePlaylist(playlist, video, 0));
        EntreePlaylist seconde = entrees.save(new EntreePlaylist(playlist, video, 1));

        service.reordonnerVideos(playlist.getId(), java.util.List.of(seconde.getId(), premiere.getId()));
        entityManager.flush();
        entityManager.clear();
        assertThat(entrees.findByPlaylistIdOrderByPositionAscIdAsc(playlist.getId()))
                .extracting(EntreePlaylist::getId).containsExactly(seconde.getId(), premiere.getId());
        assertThatThrownBy(() -> service.reordonnerVideos(playlist.getId(),
                java.util.List.of(seconde.getId(), seconde.getId()))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.reordonnerVideos(playlist.getId(),
                java.util.List.of(seconde.getId(), Long.MAX_VALUE))).isInstanceOf(IllegalArgumentException.class);
    }

        @Test
        void supprimerUneVideoConfirmeeRetireSesOccurrencesDansToutesLesPlaylists() {
                Playlist premiere = playlists.save(new Playlist("Premiere", true, 0));
                Playlist seconde = playlists.save(new Playlist("Seconde", true, 1));
                Video video = videos.save(new Video("YouTube", Video.Type.YOUTUBE, "abcdefghijk"));
                entrees.save(new EntreePlaylist(premiere, video, 0));
                entrees.save(new EntreePlaylist(seconde, video, 0));
                service.supprimerVideo(video.getId(), true);
                entityManager.flush();
                assertThat(videos.existsById(video.getId())).isFalse();
                assertThat(entrees.findByPlaylistIdOrderByPositionAscIdAsc(premiere.getId())).isEmpty();
                assertThat(entrees.findByPlaylistIdOrderByPositionAscIdAsc(seconde.getId())).isEmpty();
        }

            @Test
            void deplaceUnePlaylistEtUneOccurrenceSansToucherLesAutresListes() {
                Playlist premiere = playlists.save(new Playlist("Premiere", true, 0));
                Playlist seconde = playlists.save(new Playlist("Seconde", true, 1));
                Video video = videos.save(new Video("Vidéo", Video.Type.YOUTUBE, "abcdefghijk"));
                EntreePlaylist entreePremiere = entrees.save(new EntreePlaylist(premiere, video, 0));
                EntreePlaylist entreeSeconde = entrees.save(new EntreePlaylist(premiere, video, 1));
                service.deplacerPlaylist(seconde.getId(), -1);
                service.deplacerVideo(premiere.getId(), entreeSeconde.getId(), -1);
                entityManager.flush();
                entityManager.clear();
                assertThat(playlists.findByActiveTrueOrderByPositionAscIdAsc()).extracting(Playlist::getId)
                        .containsExactly(seconde.getId(), premiere.getId());
                assertThat(entrees.findByPlaylistIdOrderByPositionAscIdAsc(premiere.getId()))
                        .extracting(EntreePlaylist::getId).containsExactly(entreeSeconde.getId(), entreePremiere.getId());
                assertThatThrownBy(() -> service.deplacerVideo(seconde.getId(), entreeSeconde.getId(), 1))
                        .isInstanceOf(IllegalArgumentException.class);
            }

        @Test
        void reordonneEtSupprimeLesPlaylistsSansSupprimerLesVideosPartagees() {
                Playlist premiere = playlists.save(new Playlist("Premiere", true, 0));
                Playlist seconde = playlists.save(new Playlist("Seconde", true, 1));
                Video video = videos.save(new Video("Locale", Video.Type.LOCALE, "video.mp4"));
                entrees.save(new EntreePlaylist(premiere, video, 0));
                entrees.save(new EntreePlaylist(seconde, video, 0));

                service.reordonnerPlaylists(java.util.List.of(seconde.getId(), premiere.getId()));
                entityManager.flush();
                assertThat(playlists.findByActiveTrueOrderByPositionAscIdAsc()).extracting(Playlist::getId)
                                .containsExactly(seconde.getId(), premiere.getId());
                assertThatThrownBy(() -> service.reordonnerPlaylists(java.util.List.of(premiere.getId(), premiere.getId())))
                                .isInstanceOf(IllegalArgumentException.class);

                service.supprimerPlaylist(premiere.getId());
                entityManager.flush();
                assertThat(videos.existsById(video.getId())).isTrue();
                assertThat(entrees.findByPlaylistIdOrderByPositionAscIdAsc(seconde.getId())).hasSize(1);
        }
}
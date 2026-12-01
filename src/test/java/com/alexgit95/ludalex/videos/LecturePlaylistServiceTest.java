package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest(properties = "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect")
@Import(LecturePlaylistService.class)
class LecturePlaylistServiceTest {
    @Autowired private PlaylistRepository playlists;
    @Autowired private VideoRepository videos;
    @Autowired private EntreePlaylistRepository entrees;
    @Autowired private LecturePlaylistService lecture;

    @Test
    void parcourtLesPlaylistsActivesEtBoucleSansChargerTouteLaListe() {
        Playlist premiere = playlists.save(new Playlist("Première", true, 0));
        Playlist inactive = playlists.save(new Playlist("Inactive", false, 1));
        Playlist seconde = playlists.save(new Playlist("Seconde", true, 2));
        Video locale = videos.save(new Video("Locale", Video.Type.LOCALE, "video.mp4"));
        Video youtube = videos.save(new Video("YouTube", Video.Type.YOUTUBE, "abcdefghijk"));
        EntreePlaylist entreeLocale = entrees.save(new EntreePlaylist(premiere, locale, 0));
        entrees.save(new EntreePlaylist(inactive, locale, 0));
        EntreePlaylist entreeYoutube = entrees.save(new EntreePlaylist(seconde, youtube, 0));
        assertThat(lecture.prochaine(null)).get().satisfies(video -> {
            assertThat(video.entreeId()).isEqualTo(entreeLocale.getId());
            assertThat(video.source()).isEqualTo("/videos/" + locale.getId() + "/lecture");
        });
        assertThat(lecture.prochaine(entreeLocale.getId())).get()
                .extracting(LecturePlaylistService.VideoSuivante::entreeId).isEqualTo(entreeYoutube.getId());
        assertThat(lecture.prochaine(entreeYoutube.getId())).get()
                .extracting(LecturePlaylistService.VideoSuivante::entreeId).isEqualTo(entreeLocale.getId());
    }

    @Test
    void retourneVideSansVideoActive() {
        playlists.save(new Playlist("Vide", true, 0));
        assertThat(lecture.prochaine(null)).isEmpty();
        assertThat(lecture.videosDisponibles()).isFalse();
    }

    @Test
    void detecteUneVideoDansUnePlaylistActiveSeulement() {
        Playlist inactive = playlists.save(new Playlist("Inactive", false, 0));
        Video locale = videos.save(new Video("Locale", Video.Type.LOCALE, "video.mp4"));
        entrees.save(new EntreePlaylist(inactive, locale, 0));
        assertThat(lecture.videosDisponibles()).isFalse();

        Playlist active = playlists.save(new Playlist("Active", true, 1));
        entrees.save(new EntreePlaylist(active, locale, 0));
        assertThat(lecture.videosDisponibles()).isTrue();
    }
}
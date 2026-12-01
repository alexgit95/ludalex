package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect"
})
class PlaylistSqliteTest {
    @Autowired private PlaylistRepository playlists;
    @Autowired private VideoRepository videos;
    @Autowired private EntreePlaylistRepository entrees;
    @Autowired private EntityManager entityManager;

    @Test
    @Transactional
    void persisteEtRelitUnePlaylistEtSesVideosSurSqlite() {
        Playlist playlist = playlists.save(new Playlist("Veille", true, 1));
        Video video = videos.save(new Video("Locale", Video.Type.LOCALE, "video.mp4"));
        entrees.save(new EntreePlaylist(playlist, video, 1));
        entityManager.flush();
        entityManager.clear();

        assertThat(playlists.findByActiveTrueOrderByPositionAscIdAsc())
                .extracting(Playlist::getNom).contains("Veille");
        assertThat(entrees.findByPlaylistIdOrderByPositionAscIdAsc(playlist.getId()))
                .extracting(entree -> entree.getVideo().getReference()).containsExactly("video.mp4");
    }
}
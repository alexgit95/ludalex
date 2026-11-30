package com.alexgit95.ludalex.sauvegarde;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.alexgit95.ludalex.videos.EntreePlaylist;
import com.alexgit95.ludalex.videos.EntreePlaylistRepository;
import com.alexgit95.ludalex.videos.Playlist;
import com.alexgit95.ludalex.videos.PlaylistRepository;
import com.alexgit95.ludalex.videos.StockageVideos;
import com.alexgit95.ludalex.videos.Video;
import com.alexgit95.ludalex.videos.VideoRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect"
})
class RestaurationVideosSqliteTest {
    private static final Path DOSSIER = dossier();
    @Autowired private SauvegardeExport export;
    @Autowired private RestaurationSauvegarde restauration;
    @Autowired private PlaylistRepository playlists;
    @Autowired private VideoRepository videos;
    @Autowired private EntreePlaylistRepository entrees;
    @Autowired private StockageVideos stockage;
    @Autowired private JournalRestaurationRepository journaux;

    @DynamicPropertySource
    static void volumes(DynamicPropertyRegistry registre) {
        registre.add("ludalex.images.repertoire", () -> DOSSIER.resolve("images").toString());
        registre.add("ludalex.videos.repertoire", () -> DOSSIER.resolve("videos").toString());
    }

    @Test
    void restaureUneSauvegardeEtSupprimeLesVideos() throws Exception {
        String fichier = stockage.enregistrer(new ByteArrayInputStream(new byte[] { 1, 2, 3 }), "mp4");
        Playlist playlist = playlists.save(new Playlist("Veille", true, 0));
        Video video = videos.save(new Video("Vidéo", Video.Type.LOCALE, fichier));
        entrees.save(new EntreePlaylist(playlist, video, 0));
        ByteArrayOutputStream archive = new ByteArrayOutputStream();
        export.ecrire(archive);

        restauration.restaurer(new ByteArrayInputStream(archive.toByteArray()));

        assertThat(playlists.count()).isZero();
        assertThat(videos.count()).isZero();
        assertThat(entrees.count()).isZero();
        assertThat(journaux.count()).isZero();
        assertThat(DOSSIER.resolve("videos").resolve(fichier)).doesNotExist();
    }

    private static Path dossier() {
        try {
            return Files.createTempDirectory("ludalex-sqlite-restauration-");
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }
}

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:restaurationvideospostgres;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'",
    "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect"
})
class RestaurationVideosPostgresTest extends RestaurationVideosSqliteTest {
}
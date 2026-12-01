package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@EnabledIfSystemProperty(named = "ludalex.test.gros-upload", matches = "true")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:gros-upload;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "ludalex.videos.upload.actif=true", "ludalex.videos.upload.port=0"
})
class GrosUploadVideoTest {
    private static final long TAILLE = 101L * 1024 * 1024;
    private static final Path VOLUME = volume();
    @Autowired private ServeurUploadVideo serveur;
    @Autowired private JetonUploadVideoService jetons;
    @Autowired private VideoRepository videos;

    @DynamicPropertySource
    static void volume(DynamicPropertyRegistry registre) {
        registre.add("ludalex.videos.repertoire", VOLUME::toString);
    }

    @Test
    void televersePlusDeCentMoEnFlux() throws Exception {
        String jeton = jetons.generer("Gros fichier", "mp4");
        HttpRequest requete = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                + serveur.portEffectif() + "/upload-video")).timeout(Duration.ofMinutes(2))
                .header("Authorization", "Bearer " + jeton)
                .PUT(HttpRequest.BodyPublishers.ofInputStream(FluxGenere::new)).build();
        var reponse = HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
        assertThat(reponse.statusCode()).isEqualTo(201);
        Video video = videos.findAll().stream().filter(element -> element.getNom().equals("Gros fichier"))
                .findFirst().orElseThrow();
        Path fichier = VOLUME.resolve(video.getReference());
        try {
            assertThat(Files.size(fichier)).isEqualTo(TAILLE);
        } finally {
            Files.deleteIfExists(fichier);
        }
    }

    private static final class FluxGenere extends InputStream {
        private long restant = TAILLE;

        @Override
        public int read() {
            if (restant == 0) {
                return -1;
            }
            restant--;
            return 0;
        }

        @Override
        public int read(byte[] tampon, int debut, int longueur) {
            if (longueur == 0) {
                return 0;
            }
            if (restant == 0) {
                return -1;
            }
            int taille = (int) Math.min(restant, longueur);
            Arrays.fill(tampon, debut, debut + taille, (byte) 0);
            restant -= taille;
            return taille;
        }
    }

    private static Path volume() {
        try {
            return Files.createTempDirectory("ludalex-gros-upload-");
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
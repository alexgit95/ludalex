package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:upload-video;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "ludalex.videos.upload.actif=true",
        "ludalex.videos.upload.port=0",
        "ludalex.videos.upload.inactivite=2s",
        "ludalex.videos.taille-max=32B"
})
class ServeurUploadVideoIntegrationTest {
    private static final Path VOLUME = volume();
    private final HttpClient client = HttpClient.newHttpClient();
    @Autowired private ServeurUploadVideo serveur;
    @Autowired private JetonUploadVideoService jetons;
    @Autowired private VideoRepository videos;

    @DynamicPropertySource
    static void volume(DynamicPropertyRegistry registre) {
        registre.add("ludalex.videos.repertoire", VOLUME::toString);
    }

    @Test
    void limiteLePortALUniqueDepotEtIgnoreLesHeadersForges() throws Exception {
        assertThat(envoyer("/", "GET", null, "").statusCode()).isEqualTo(404);
        assertThat(envoyer("/fin/faux", "GET", null, "").statusCode()).isEqualTo(404);
        assertThat(envoyer("/videos/1/lecture", "GET", null, "").statusCode()).isEqualTo(404);
        assertThat(envoyer("/upload-video", "PUT", null, "abc").statusCode()).isEqualTo(401);
        assertThat(envoyer("/upload-video?token=faux", "PUT", null, "abc").statusCode()).isEqualTo(404);
    }

    @Test
    void accepteUneFoisLeJetonEtEnregistreLaVideo() throws Exception {
        String jeton = jetons.generer("Film local", "mp4");
        assertThat(envoyer("/upload-video", "PUT", jeton, "abc").statusCode()).isEqualTo(201);
        assertThat(envoyer("/upload-video", "PUT", jeton, "abc").statusCode()).isEqualTo(401);
        Video video = videos.findAll().stream().filter(element -> element.getNom().equals("Film local"))
                .findFirst().orElseThrow();
        assertThat(Files.readString(VOLUME.resolve(video.getReference()))).isEqualTo("abc");
        assertThat(video.getType()).isEqualTo(Video.Type.LOCALE);
    }

    @Test
    void refuseUnFichierTropGrosEtConsommeLeJeton() throws Exception {
        String jeton = jetons.generer("Trop gros", "webm");
        assertThat(envoyer("/upload-video", "PUT", jeton, "x".repeat(33)).statusCode()).isEqualTo(400);
        assertThat(envoyer("/upload-video", "PUT", jeton, "abc").statusCode()).isEqualTo(401);
        assertThat(videos.findAll()).noneMatch(element -> element.getNom().equals("Trop gros"));
        try (var fichiers = Files.newDirectoryStream(VOLUME, "upload-*.tmp")) {
            assertThat(fichiers.iterator().hasNext()).isFalse();
        }
    }

    @Test
    void interromptUnDepotInactifEtNeReutilisePasLeJeton() throws Exception {
        String jeton = jetons.generer("Interrompu", "mp4");
        try (var socket = new java.net.Socket("127.0.0.1", serveur.portEffectif())) {
            socket.setSoTimeout(7000);
            String entetes = "PUT /upload-video HTTP/1.1\r\nHost: localhost\r\nAuthorization: Bearer "
                    + jeton + "\r\nContent-Length: 20\r\n\r\na";
            socket.getOutputStream().write(entetes.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            socket.getOutputStream().flush();
            try {
                assertThat(socket.getInputStream().read()).isEqualTo(-1);
            } catch (java.net.SocketException exception) {
                assertThat(exception).hasMessageContaining("reset");
            }
        }
        assertThat(envoyer("/upload-video", "PUT", jeton, "abc").statusCode()).isEqualTo(401);
        assertThat(videos.findAll()).noneMatch(element -> element.getNom().equals("Interrompu"));
    }

    @Test
    void neJournalisePasLeJetonEnCasDEchec() throws Exception {
        var journal = (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(ServeurUploadVideo.class);
        var capture = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
        capture.start();
        journal.addAppender(capture);
        try {
            String jeton = jetons.generer("Échec", "mp4");
            assertThat(envoyer("/upload-video", "PUT", jeton, "x".repeat(33)).statusCode()).isEqualTo(400);
            assertThat(capture.list).isNotEmpty().allSatisfy(evenement ->
                    assertThat(evenement.getFormattedMessage()).doesNotContain(jeton));
        } finally {
            journal.detachAppender(capture);
            capture.stop();
        }
    }

    private HttpResponse<String> envoyer(String chemin, String methode, String jeton, String corps) throws Exception {
        HttpRequest.Builder requete = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + serveur.portEffectif() + chemin))
                .timeout(Duration.ofSeconds(10)).header("X-Forwarded-For", "192.168.1.1")
                .method(methode, HttpRequest.BodyPublishers.ofString(corps));
        if (jeton != null) {
            requete.header("Authorization", "Bearer " + jeton);
        }
        return client.send(requete.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static Path volume() {
        try {
            return Files.createTempDirectory("ludalex-upload-video-");
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
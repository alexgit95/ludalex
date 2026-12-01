package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "DB_URL=jdbc:h2:mem:upload-prod;DB_CLOSE_DELAY=-1",
        "DB_USERNAME=sa", "DB_PASSWORD=",
        "CF_ACCESS_TEAM_DOMAIN=equipe.cloudflareaccess.com", "CF_ACCESS_AUD=audience-ludalex",
        "ludalex.videos.upload.actif=true", "ludalex.videos.upload.port=0"
})
@ActiveProfiles("prod")
@AutoConfigureMockMvc
class ServeurUploadVideoProdTest {
    private static final Path VOLUME = volume();
    @Autowired private ServeurUploadVideo serveur;
    @Autowired private JetonUploadVideoService jetons;
    @Autowired private MockMvc mvc;

    @DynamicPropertySource
    static void volume(DynamicPropertyRegistry registre) {
        registre.add("ludalex.videos.repertoire", VOLUME::toString);
    }

    @Test
    void separeLeDepotLocalDesRoutesPubliquesEnProduction() throws Exception {
        mvc.perform(get("/admin/videos")).andExpect(status().isUnauthorized());
        mvc.perform(post("/admin/videos/upload/commande").with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(get("/videos/1/lecture")).andExpect(status().isUnauthorized());
        String jeton = jetons.generer("Film prod", "webm");
        HttpClient client = HttpClient.newHttpClient();
        URI base = URI.create("http://127.0.0.1:" + serveur.portEffectif());
        HttpResponse<String> refusFin = client.send(HttpRequest.newBuilder(base.resolve("/fin/faux")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(refusFin.statusCode()).isEqualTo(404);
        HttpResponse<String> depot = client.send(HttpRequest.newBuilder(base.resolve("/upload-video"))
                .header("Authorization", "Bearer " + jeton).PUT(HttpRequest.BodyPublishers.ofString("video")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(depot.statusCode()).isEqualTo(201);
    }

    private static Path volume() {
        try {
            return Files.createTempDirectory("ludalex-upload-prod-");
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
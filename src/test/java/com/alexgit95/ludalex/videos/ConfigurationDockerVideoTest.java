package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

class ConfigurationDockerVideoTest {
    @Test
    void lesStacksLientLePortALocalhostEtDesactiventLeDepotParDefaut() throws IOException {
        for (String nom : List.of("docker-compose.yml", "docker-compose.portainer.yml")) {
            try (var flux = Files.newInputStream(Path.of(nom))) {
                Map<?, ?> document = new Yaml().load(flux);
                Map<?, ?> services = (Map<?, ?>) document.get("services");
                Map<?, ?> app = (Map<?, ?>) services.get("app");
                assertThat(((List<?>) app.get("ports"))
                    .contains("${LUDALEX_UPLOAD_BIND_IP:-127.0.0.1}:${LUDALEX_UPLOAD_PORT:-8182}:8182")).isTrue();
                assertThat(((List<?>) app.get("volumes")).contains("videos:/data/videos")).isTrue();
                Map<?, ?> environnement = (Map<?, ?>) app.get("environment");
                assertThat(environnement.get("LUDALEX_VIDEOS_UPLOAD_ACTIF"))
                        .isEqualTo("${LUDALEX_VIDEOS_UPLOAD_ACTIF:-false}");
                assertThat(environnement.get("LUDALEX_VIDEOS_UPLOAD_LIAISON")).isEqualTo("0.0.0.0");
                assertThat(((Map<?, ?>) document.get("volumes")).containsKey("videos")).isTrue();
            }
        }
    }
}
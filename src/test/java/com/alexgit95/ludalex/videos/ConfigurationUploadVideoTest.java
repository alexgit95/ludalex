package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigurationUploadVideoTest {
    @TempDir Path racine;

    @Test
    void conserveLAdresseEntreDeuxInstances() {
        ConfigurationUploadVideo configuration = new ConfigurationUploadVideo(racine.toString());
        assertThat(configuration.lire()).isEmpty();
        configuration.enregistrer("192.168.1.20", 8182);
        assertThat(new ConfigurationUploadVideo(racine.toString()).lire())
                .contains(new ConfigurationUploadVideo.Adresse("192.168.1.20", 8182));
    }

    @Test
    void accepteUniquementDesIpv4PriveesEtUnPortValide() {
        ConfigurationUploadVideo configuration = new ConfigurationUploadVideo(racine.toString());
        for (String adresse : new String[] { "10.0.0.1", "172.16.0.1", "172.31.255.255", "192.168.1.1" }) {
            configuration.enregistrer(adresse, 1);
            assertThat(configuration.lire().orElseThrow().ip()).isEqualTo(adresse);
        }
        for (String adresse : new String[] { "127.0.0.1", "8.8.8.8", "172.32.0.1", "192.168.1.256",
                "192.168.001.1", "localhost", "192.168.1.1;echo", "::1", "" }) {
            assertThatThrownBy(() -> configuration.enregistrer(adresse, 8182))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> configuration.enregistrer("192.168.1.1", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> configuration.enregistrer("192.168.1.1", 65536))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(configuration.lire().orElseThrow().ip()).isEqualTo("192.168.1.1");
    }
}
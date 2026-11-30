package com.alexgit95.ludalex.sauvegarde;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FichiersRestaurationTest {
    private static final String IMAGE = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa.png";
    private static final String VIDEO = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb.mp4";
    @TempDir Path racine;
    private Path images;
    private Path videos;
    private FichiersRestauration fichiers;
    private String id;

    @BeforeEach
    void preparer() throws IOException {
        images = Files.createDirectory(racine.resolve("images"));
        videos = Files.createDirectory(racine.resolve("videos"));
        fichiers = new FichiersRestauration(images, videos);
        id = UUID.randomUUID().toString();
        Files.writeString(images.resolve(IMAGE), "ancienne image");
        Files.writeString(videos.resolve(VIDEO), "ancienne vidéo");
        Files.writeString(videos.resolve("upload.properties"), "configuration");
    }

    @Test
    void annuleUneInstallationEtRestaureLesDeuxVolumes() throws IOException {
        fichiers.preparer(id, Set.of(IMAGE));
        Files.writeString(fichiers.destinationImage(id, IMAGE), "nouvelle image");
        fichiers.mettreDeCote(id);
        fichiers.installer(id);
        fichiers.annuler(id);
        assertThat(Files.readString(images.resolve(IMAGE))).isEqualTo("ancienne image");
        assertThat(Files.readString(videos.resolve(VIDEO))).isEqualTo("ancienne vidéo");
        assertThat(Files.readString(videos.resolve("upload.properties"))).isEqualTo("configuration");
        assertThat(fichiers.journalImages(id)).doesNotExist();
    }

    @Test
    void termineUnRetourArriereDejaPartiellementEffectue() throws IOException {
        fichiers.preparer(id, Set.of(IMAGE));
        Files.writeString(fichiers.destinationImage(id, IMAGE), "nouvelle image");
        fichiers.mettreDeCote(id);
        fichiers.installer(id);
        Files.delete(images.resolve(IMAGE));
        Files.move(fichiers.journalImages(id).resolve("ancien").resolve(IMAGE), images.resolve(IMAGE));
        fichiers.annuler(id);
        assertThat(Files.readString(images.resolve(IMAGE))).isEqualTo("ancienne image");
        assertThat(Files.readString(videos.resolve(VIDEO))).isEqualTo("ancienne vidéo");
    }

    @Test
    void reprendLeNettoyageApresUneAnnulationTerminee() throws IOException {
        fichiers.preparer(id, Set.of(IMAGE));
        Files.writeString(fichiers.destinationImage(id, IMAGE), "nouvelle image");
        fichiers.mettreDeCote(id);
        fichiers.installer(id);
        Files.delete(images.resolve(IMAGE));
        Files.move(fichiers.journalImages(id).resolve("ancien").resolve(IMAGE), images.resolve(IMAGE));
        Files.move(fichiers.journalVideos(id).resolve("ancien").resolve(VIDEO), videos.resolve(VIDEO));
        Files.createFile(fichiers.journalImages(id).resolve("annule"));
        Files.delete(fichiers.journalImages(id).resolve("nouvelles.properties"));
        fichiers.annuler(id);
        assertThat(Files.readString(images.resolve(IMAGE))).isEqualTo("ancienne image");
        assertThat(Files.readString(videos.resolve(VIDEO))).isEqualTo("ancienne vidéo");
        assertThat(fichiers.journalImages(id)).doesNotExist();
    }

    @Test
    void annuleUneMiseDeCoteInterrompueAvantPreparationComplete() throws IOException {
        fichiers.preparer(id, Set.of(IMAGE));
        Files.writeString(fichiers.destinationImage(id, IMAGE), "nouvelle image");
        Files.move(videos.resolve(VIDEO), fichiers.journalVideos(id).resolve("ancien").resolve(VIDEO));
        fichiers.annuler(id);
        assertThat(Files.readString(images.resolve(IMAGE))).isEqualTo("ancienne image");
        assertThat(Files.readString(videos.resolve(VIDEO))).isEqualTo("ancienne vidéo");
    }

    @Test
    void nettoieApresCommitSansEffacerLesImagesInstallees() throws IOException {
        fichiers.preparer(id, Set.of(IMAGE));
        Files.writeString(fichiers.destinationImage(id, IMAGE), "nouvelle image");
        fichiers.mettreDeCote(id);
        fichiers.installer(id);
        fichiers.nettoyer(id);
        assertThat(Files.readString(images.resolve(IMAGE))).isEqualTo("nouvelle image");
        assertThat(videos.resolve(VIDEO)).doesNotExist();
        assertThat(videos.resolve("upload.properties")).exists();
    }

    @Test
    void refuseLesVolumesImbriquesEtLesNomsDangereux() {
        FichiersRestauration imbriques = new FichiersRestauration(images, images.resolve("videos"));
        assertThatThrownBy(() -> imbriques.preparer(id, Set.of())).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> fichiers.destinationImage(id, "../secret"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.unit.DataSize;

class StockageVideosTest {
    @TempDir Path racine;

    @Test
    void enregistreSansAnalyserLeContenuEtGenereUnNom() throws IOException {
        StockageVideos stockage = new StockageVideos(racine.toString(), DataSize.ofBytes(10));
        byte[] contenu = { 1, 2, 3 };
        String nom = stockage.enregistrer(new ByteArrayInputStream(contenu), "MP4");
        assertThat(nom).matches("[0-9a-f-]{36}\\.mp4");
        assertThat(Files.readAllBytes(stockage.trouver(nom))).isEqualTo(contenu);
        assertThatThrownBy(() -> stockage.trouver("../" + nom)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refuseLesFichiersTropGrosEtNettoieLeTemporaire() throws IOException {
        StockageVideos stockage = new StockageVideos(racine.toString(), DataSize.ofBytes(2));
        assertThatThrownBy(() -> stockage.enregistrer(new ByteArrayInputStream(new byte[3]), "webm"))
                .isInstanceOf(IOException.class);
        try (var fichiers = Files.list(racine)) {
            assertThat(fichiers).isEmpty();
        }
    }

    @Test
    void supprimeLeTemporaireSiLeFluxEstInterrompu() throws IOException {
        StockageVideos stockage = new StockageVideos(racine.toString(), DataSize.ofBytes(10));
        java.io.InputStream flux = new java.io.InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("Transfert interrompu");
            }
        };
        assertThatThrownBy(() -> stockage.enregistrer(flux, "mp4")).isInstanceOf(IOException.class);
        try (var fichiers = Files.list(racine)) {
            assertThat(fichiers).isEmpty();
        }
    }

    @Test
    void refuseUnFormatNonAutoriseEtNettoieLesRestesAuDemarrage() throws IOException {
        StockageVideos stockage = new StockageVideos(racine.toString(), DataSize.ofBytes(10));
        assertThatThrownBy(() -> stockage.enregistrer(new ByteArrayInputStream(new byte[1]), "../mp4"))
                .isInstanceOf(IllegalArgumentException.class);
        Path reste = Files.createFile(racine.resolve("upload-reste.tmp"));
        stockage.nettoyerTemporaires();
        assertThat(reste).doesNotExist();
    }

    @Test
    void supprimeLeFichierSeulementApresCommit() throws IOException {
        StockageVideos stockage = new StockageVideos(racine.toString(), DataSize.ofBytes(10));
        String nom = stockage.enregistrer(new ByteArrayInputStream(new byte[] { 1 }), "mp4");
        Path fichier = stockage.trouver(nom);
        TransactionSynchronizationManager.initSynchronization();
        try {
            stockage.supprimerApresCommit(nom);
            assertThat(fichier).exists();
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            assertThat(fichier).doesNotExist();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void conserveLeFichierSiLaTransactionEstAnnulee() throws IOException {
        StockageVideos stockage = new StockageVideos(racine.toString(), DataSize.ofBytes(10));
        String nom = stockage.enregistrer(new ByteArrayInputStream(new byte[] { 1 }), "mp4");
        Path fichier = stockage.trouver(nom);
        TransactionSynchronizationManager.initSynchronization();
        try {
            stockage.supprimerApresCommit(nom);
            TransactionSynchronizationManager.getSynchronizations().forEach(synchronisation ->
                    synchronisation.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
            assertThat(fichier).exists();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
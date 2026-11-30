package com.alexgit95.ludalex.videos;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.unit.DataSize;

@Service
public class StockageVideos {
    private static final Pattern NOM_VALIDE = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(mp4|webm)$");
    private static final int TAILLE_TAMPON = 64 * 1024;
    private final Path racine;
    private final long tailleMax;

    @Autowired
    public StockageVideos(@Value("${ludalex.videos.repertoire:./data/videos}") String repertoire,
            @Value("${ludalex.videos.taille-max:4GB}") DataSize tailleMax) {
        this.racine = Path.of(repertoire).toAbsolutePath().normalize();
        this.tailleMax = tailleMax.toBytes();
        if (this.tailleMax <= 0) {
            throw new IllegalArgumentException("La taille maximale vidéo doit être positive");
        }
    }

    public String enregistrer(InputStream flux, String format) throws IOException {
        String extension = format == null ? "" : format.toLowerCase(Locale.ROOT);
        if (!extension.equals("mp4") && !extension.equals("webm")) {
            throw new IllegalArgumentException("Format vidéo non autorisé");
        }
        Files.createDirectories(racine);
        Path temporaire = Files.createTempFile(racine, "upload-", ".tmp");
        try {
            long total = 0;
            try (OutputStream sortie = Files.newOutputStream(temporaire)) {
                byte[] tampon = new byte[TAILLE_TAMPON];
                int taille;
                while ((taille = flux.read(tampon)) != -1) {
                    if (taille > tailleMax - total) {
                        throw new IOException("La vidéo dépasse la taille maximale");
                    }
                    if (Files.getFileStore(racine).getUsableSpace() < taille) {
                        throw new IOException("Espace disque insuffisant");
                    }
                    sortie.write(tampon, 0, taille);
                    total += taille;
                }
            }
            String nom = UUID.randomUUID() + "." + extension;
            Files.move(temporaire, racine.resolve(nom), StandardCopyOption.ATOMIC_MOVE);
            return nom;
        } finally {
            Files.deleteIfExists(temporaire);
        }
    }

    public Path trouver(String nom) {
        if (nom == null || !NOM_VALIDE.matcher(nom).matches()) {
            throw new IllegalArgumentException("Nom de vidéo invalide");
        }
        Path chemin = racine.resolve(nom);
        if (!Files.isRegularFile(chemin, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Vidéo introuvable");
        }
        return chemin;
    }

    public Path racine() {
        return racine;
    }

    public static boolean estNomValide(String nom) {
        return nom != null && NOM_VALIDE.matcher(nom).matches();
    }

    public void supprimerApresCommit(String nom) {
        if (nom == null || !NOM_VALIDE.matcher(nom).matches()) {
            throw new IllegalArgumentException("Nom de vidéo invalide");
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Transaction requise pour supprimer une vidéo");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    Files.deleteIfExists(racine.resolve(nom));
                } catch (IOException exception) {
                    org.slf4j.LoggerFactory.getLogger(StockageVideos.class)
                            .error("Suppression du fichier vidéo impossible", exception);
                }
            }
        });
    }

    public void supprimerImmediat(String nom) throws IOException {
        if (nom == null || !NOM_VALIDE.matcher(nom).matches()) {
            throw new IllegalArgumentException("Nom de vidéo invalide");
        }
        Files.deleteIfExists(racine.resolve(nom));
    }

    @EventListener(ApplicationStartedEvent.class)
    public void nettoyerTemporaires() throws IOException {
        if (!Files.isDirectory(racine)) {
            return;
        }
        try (var fichiers = Files.newDirectoryStream(racine, "upload-*.tmp")) {
            for (Path fichier : fichiers) {
                if (Files.isRegularFile(fichier, LinkOption.NOFOLLOW_LINKS)) {
                    Files.deleteIfExists(fichier);
                }
            }
        }
    }
}
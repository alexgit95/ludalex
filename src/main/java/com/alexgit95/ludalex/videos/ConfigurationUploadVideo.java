package com.alexgit95.ludalex.videos;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.Properties;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ConfigurationUploadVideo {
    public record Adresse(String ip, int port) {
        public Adresse {
            if (!adressePrivee(ip) || port < 1 || port > 65535) {
                throw new IllegalArgumentException("Adresse IPv4 privée ou port invalide");
            }
        }
    }

    private final Path fichier;

    public ConfigurationUploadVideo(@Value("${ludalex.videos.repertoire:./data/videos}") String repertoire) {
        fichier = Path.of(repertoire).toAbsolutePath().normalize().resolve("upload.properties");
    }

    public synchronized Optional<Adresse> lire() {
        if (!Files.exists(fichier)) {
            return Optional.empty();
        }
        Properties proprietes = new Properties();
        try (InputStream entree = Files.newInputStream(fichier)) {
            proprietes.load(entree);
            return Optional.of(new Adresse(proprietes.getProperty("ip"),
                    Integer.parseInt(proprietes.getProperty("port", ""))));
        } catch (IOException exception) {
            throw new UncheckedIOException("Impossible de lire la configuration locale", exception);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Configuration locale d'upload invalide", exception);
        }
    }

    public synchronized void enregistrer(String ip, int port) {
        Adresse adresse = new Adresse(ip, port);
        Path temporaire = null;
        try {
            Files.createDirectories(fichier.getParent());
            temporaire = Files.createTempFile(fichier.getParent(), "configuration-", ".tmp");
            Properties proprietes = new Properties();
            proprietes.setProperty("ip", adresse.ip());
            proprietes.setProperty("port", Integer.toString(adresse.port()));
            try (OutputStream sortie = Files.newOutputStream(temporaire)) {
                proprietes.store(sortie, null);
            }
            try {
                Files.move(temporaire, fichier, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaire, fichier, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Impossible d'enregistrer la configuration locale", exception);
        } finally {
            if (temporaire != null) {
                try {
                    Files.deleteIfExists(temporaire);
                } catch (IOException exception) {
                    org.slf4j.LoggerFactory.getLogger(ConfigurationUploadVideo.class)
                            .warn("Suppression de la configuration temporaire impossible", exception);
                }
            }
        }
    }

    private static boolean adressePrivee(String ip) {
        if (ip == null) {
            return false;
        }
        String[] segments = ip.split("\\.", -1);
        if (segments.length != 4) {
            return false;
        }
        int[] valeurs = new int[4];
        for (int indice = 0; indice < segments.length; indice++) {
            String segment = segments[indice];
            if (!segment.matches("0|[1-9][0-9]{0,2}")) {
                return false;
            }
            valeurs[indice] = Integer.parseInt(segment);
            if (valeurs[indice] > 255) {
                return false;
            }
        }
        return valeurs[0] == 10 || (valeurs[0] == 172 && valeurs[1] >= 16 && valeurs[1] <= 31)
                || (valeurs[0] == 192 && valeurs[1] == 168);
    }
}
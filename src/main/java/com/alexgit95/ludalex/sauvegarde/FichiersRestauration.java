package com.alexgit95.ludalex.sauvegarde;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alexgit95.ludalex.images.StockageImages;
import com.alexgit95.ludalex.videos.StockageVideos;

@Component
public class FichiersRestauration {
    static final String PREFIXE = ".restauration-atomique-";
    private final Path images;
    private final Path videos;

    @Autowired
    public FichiersRestauration(StockageImages images, StockageVideos videos) {
        this(images.racine(), videos.racine());
    }

    FichiersRestauration(Path images, Path videos) {
        this.images = images.toAbsolutePath().normalize();
        this.videos = videos.toAbsolutePath().normalize();
    }

    public void preparer(String id, Set<String> nouvellesImages) throws IOException {
        verifierIdentifiant(id);
        Files.createDirectories(images);
        Files.createDirectories(videos);
        Path imagesReelles = images.toRealPath();
        Path videosReelles = videos.toRealPath();
        if (imagesReelles.startsWith(videosReelles) || videosReelles.startsWith(imagesReelles)) {
            throw new IOException("Les volumes d'images et de vidéos doivent être distincts");
        }
        Path journalImages = journalImages(id);
        Files.createDirectory(journalImages);
        Files.createDirectories(journalImages.resolve("ancien"));
        Files.createDirectories(journalImages.resolve("nouveau"));
        Files.createDirectory(journalVideos(id));
        Files.createDirectories(journalVideos(id).resolve("ancien"));
        ecrireManifeste(journalImages.resolve("nouvelles.properties"), nouvellesImages);
    }

    public Path destinationImage(String id, String nom) {
        verifierIdentifiant(id);
        if (!StockageImages.estNomValide(nom)) {
            throw new IllegalArgumentException("Nom d'image invalide");
        }
        return journalImages(id).resolve("nouveau").resolve(nom);
    }

    public void mettreDeCote(String id) throws IOException {
        Path ancienImages = journalImages(id).resolve("ancien");
        Path ancienVideos = journalVideos(id).resolve("ancien");
        deplacerAnciens(images, ancienImages, true);
        deplacerAnciens(videos, ancienVideos, false);
        Properties anciennes = new Properties();
        try (DirectoryStream<Path> fichiers = Files.newDirectoryStream(ancienImages)) {
            for (Path fichier : fichiers) {
                anciennes.setProperty(fichier.getFileName().toString(), "1");
            }
        }
        ecrireProprietes(journalImages(id).resolve("anciennes.properties"), anciennes);
        Files.createFile(journalImages(id).resolve("pret"));
    }

    public void installer(String id) throws IOException {
        for (String nom : lireManifeste(journalImages(id).resolve("nouvelles.properties"))) {
            deplacer(journalImages(id).resolve("nouveau").resolve(nom), images.resolve(nom));
        }
    }

    public void annuler(String id) throws IOException {
        Path journal = journalImages(id);
        if (Files.exists(journal.resolve("annule"), LinkOption.NOFOLLOW_LINKS)) {
            nettoyer(id);
            return;
        }
        if (Files.exists(journal.resolve("pret"), LinkOption.NOFOLLOW_LINKS)) {
            Set<String> nouvelles = lireManifeste(journal.resolve("nouvelles.properties"));
            Set<String> anciennes = lireManifeste(journal.resolve("anciennes.properties"));
            for (String nom : nouvelles) {
                if (!anciennes.contains(nom) || Files.exists(journal.resolve("ancien").resolve(nom),
                        LinkOption.NOFOLLOW_LINKS)) {
                    Files.deleteIfExists(images.resolve(nom));
                }
            }
        }
        retablir(journal.resolve("ancien"), images);
        retablir(journalVideos(id).resolve("ancien"), videos);
        if (Files.isDirectory(journal, LinkOption.NOFOLLOW_LINKS)) {
            Files.createFile(journal.resolve("annule"));
        }
        nettoyer(id);
    }

    public void nettoyer(String id) throws IOException {
        supprimerArbre(journalVideos(id));
        Path journal = journalImages(id);
        Path annule = journal.resolve("annule");
        if (Files.exists(annule, LinkOption.NOFOLLOW_LINKS)) {
            try (DirectoryStream<Path> fichiers = Files.newDirectoryStream(journal)) {
                for (Path fichier : fichiers) {
                    if (!fichier.equals(annule)) {
                        supprimerArbre(fichier);
                    }
                }
            }
            Files.delete(annule);
            Files.delete(journal);
        } else {
            supprimerArbre(journal);
        }
    }

    public Path journalImages(String id) {
        verifierIdentifiant(id);
        return images.resolve(PREFIXE + id);
    }

    public Path journalVideos(String id) {
        verifierIdentifiant(id);
        return videos.resolve(PREFIXE + id);
    }

    public Path racineImages() {
        return images;
    }

    private static void deplacerAnciens(Path racine, Path ancien, boolean images) throws IOException {
        try (DirectoryStream<Path> fichiers = Files.newDirectoryStream(racine)) {
            for (Path fichier : fichiers) {
                String nom = fichier.getFileName().toString();
                boolean valide = images ? StockageImages.estNomValide(nom) : StockageVideos.estNomValide(nom);
                if (valide && Files.isRegularFile(fichier, LinkOption.NOFOLLOW_LINKS)) {
                    deplacer(fichier, ancien.resolve(nom));
                }
            }
        }
    }

    private static void retablir(Path ancien, Path racine) throws IOException {
        if (!Files.isDirectory(ancien, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        try (DirectoryStream<Path> fichiers = Files.newDirectoryStream(ancien)) {
            for (Path fichier : fichiers) {
                Path destination = racine.resolve(fichier.getFileName().toString());
                if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Impossible de rétablir un fichier existant : " + destination.getFileName());
                }
                deplacer(fichier, destination);
            }
        }
    }

    private static void deplacer(Path source, Path destination) throws IOException {
        Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
    }

    private static void ecrireManifeste(Path fichier, Set<String> noms) throws IOException {
        Properties proprietes = new Properties();
        for (String nom : noms) {
            if (!StockageImages.estNomValide(nom)) {
                throw new IOException("Nom d'image invalide dans le journal");
            }
            proprietes.setProperty(nom, "1");
        }
        ecrireProprietes(fichier, proprietes);
    }

    private static void ecrireProprietes(Path fichier, Properties proprietes) throws IOException {
        try (OutputStream sortie = Files.newOutputStream(fichier)) {
            proprietes.store(sortie, null);
        }
        try (var canal = java.nio.channels.FileChannel.open(fichier, java.nio.file.StandardOpenOption.WRITE)) {
            canal.force(true);
        }
    }

    private static Set<String> lireManifeste(Path fichier) throws IOException {
        Properties proprietes = new Properties();
        try (InputStream entree = Files.newInputStream(fichier)) {
            proprietes.load(entree);
        }
        Set<String> noms = proprietes.stringPropertyNames();
        if (noms.stream().anyMatch(nom -> !StockageImages.estNomValide(nom))) {
            throw new IOException("Nom d'image invalide dans le journal");
        }
        return noms;
    }

    private static void supprimerArbre(Path dossier) throws IOException {
        if (!Files.exists(dossier, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        Files.walkFileTree(dossier, new SimpleFileVisitor<>() {
            @Override
            public java.nio.file.FileVisitResult visitFile(Path fichier, BasicFileAttributes attributs) throws IOException {
                Files.delete(fichier);
                return java.nio.file.FileVisitResult.CONTINUE;
            }

            @Override
            public java.nio.file.FileVisitResult postVisitDirectory(Path repertoire, IOException erreur) throws IOException {
                if (erreur != null) {
                    throw erreur;
                }
                Files.delete(repertoire);
                return java.nio.file.FileVisitResult.CONTINUE;
            }
        });
    }

    private static void verifierIdentifiant(String id) {
        try {
            if (!UUID.fromString(id).toString().equals(id)) {
                throw new IllegalArgumentException("Identifiant de restauration invalide");
            }
        } catch (NullPointerException | IllegalArgumentException exception) {
            throw new IllegalArgumentException("Identifiant de restauration invalide", exception);
        }
    }
}
package com.alexgit95.ludalex.sauvegarde;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.alexgit95.ludalex.images.StockageImages;
import com.alexgit95.ludalex.images.CoordinationImages;
import com.alexgit95.ludalex.images.CopiesImages;
import com.alexgit95.ludalex.videos.CoordinationVideos;
import org.springframework.beans.factory.annotation.Autowired;
import com.alexgit95.ludalex.sauvegarde.DonneesSauvegarde.Manifeste;

/**
 * Restauration complète : réception en fichier temporaire, validation intégrale, puis remplacement des données
 * (une transaction) et des images. Les images sont préparées sur le volume avant le commit et installées après :
 * un échec avant le commit laisse données et images intactes.
 */
@Service
public class RestaurationSauvegarde {

    static final String PREFIXE_PREPARATION = ".restauration-";

    private static final Logger LOG = LoggerFactory.getLogger(RestaurationSauvegarde.class);
    private static final long MARGE_DISQUE = 10L * 1024 * 1024;
    private static final int TAMPON = 64 * 1024;

    private final SauvegardeProperties proprietes;
    private final ValidateurSauvegarde validateur;
    private final ImportDonnees importDonnees;
    private final StockageImages stockage;
    private final FichiersRestauration fichiers;
    private final JournalRestaurationRepository journaux;
    private final CoordinationVideos videos;
    private final AccesRestauration acces;
    private final ReentrantLock verrou = new ReentrantLock();
    private CoordinationImages coordination = new CoordinationImages();
    private CopiesImages copies;

    @Autowired
    void copies(CoordinationImages coordination, CopiesImages copies) {
        this.coordination = coordination;
        this.copies = copies;
    }

    public RestaurationSauvegarde(SauvegardeProperties proprietes, ValidateurSauvegarde validateur,
            ImportDonnees importDonnees, StockageImages stockage, FichiersRestauration fichiers,
            JournalRestaurationRepository journaux, CoordinationVideos videos, AccesRestauration acces) {
        this.proprietes = proprietes;
        this.validateur = validateur;
        this.importDonnees = importDonnees;
        this.stockage = stockage;
        this.fichiers = fichiers;
        this.journaux = journaux;
        this.videos = videos;
        this.acces = acces;
    }

    public long tailleMax() {
        return proprietes.tailleMax().toBytes();
    }

    /** @throws RestaurationEnCoursException si une autre restauration est en cours */
    public Manifeste restaurer(InputStream flux) {
        if (!verrou.tryLock()) {
            throw new RestaurationEnCoursException();
        }
        Path temporaire = null;
        try {
            temporaire = recevoir(flux);
            ValidateurSauvegarde.Resultat resultat = validateur.valider(temporaire);
            acces.exclusif().lock();
            try {
                if (!acces.estDisponible()) {
                    throw new IllegalStateException("Restauration indisponible : redémarrage nécessaire");
                }
                coordination.verrou().lock();
                videos.restauration().lock();
                try {
                    coordination.invalider();
                    appliquer(temporaire, resultat);
                } finally {
                    try {
                        if (copies != null) {
                            copies.apresRestauration();
                        }
                    } catch (RuntimeException exception) {
                        LOG.error("Relance des copies après restauration impossible", exception);
                    } finally {
                        videos.restauration().unlock();
                        coordination.verrou().unlock();
                    }
                }
            } finally {
                acces.exclusif().unlock();
            }
            return resultat.manifeste();
        } catch (IOException e) {
            throw new UncheckedIOException("Restauration impossible", e);
        } finally {
            supprimerSansErreur(temporaire);
            verrou.unlock();
        }
    }

    private Path recevoir(InputStream flux) throws IOException {
        String dossier = proprietes.repertoireTemporaire();
        Path fichier;
        if (dossier == null || dossier.isBlank()) {
            fichier = Files.createTempFile("ludalex-restauration-", ".zip");
        } else {
            Files.createDirectories(Path.of(dossier));
            fichier = Files.createTempFile(Path.of(dossier), "ludalex-restauration-", ".zip");
        }
        try (OutputStream sortie = Files.newOutputStream(fichier)) {
            byte[] tampon = new byte[TAMPON];
            long total = 0;
            int lu;
            while ((lu = flux.read(tampon)) >= 0) {
                total += lu;
                if (total > tailleMax()) {
                    throw new SauvegardeTropGrosseException(tailleMax());
                }
                sortie.write(tampon, 0, lu);
            }
        } catch (IOException | RuntimeException e) {
            supprimerSansErreur(fichier);
            throw e;
        }
        return fichier;
    }

    private void appliquer(Path archive, ValidateurSauvegarde.Resultat resultat) throws IOException {
        Path racine = stockage.racine();
        Files.createDirectories(racine);
        if (Files.getFileStore(racine).getUsableSpace() < resultat.octetsImages() + MARGE_DISQUE) {
            throw new SauvegardeInvalideException("Espace disque insuffisant pour restaurer les images");
        }
        String id = UUID.randomUUID().toString();
        boolean importCommence = false;
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            fichiers.preparer(id, resultat.images());
            for (String nom : resultat.images()) {
                extraire(zip, nom, fichiers.destinationImage(id, nom));
            }
            fichiers.mettreDeCote(id);
            fichiers.installer(id);
            importCommence = true;
            importDonnees.remplacer(zip, id);
        } catch (IOException | RuntimeException exception) {
            boolean commis;
            try {
                commis = importCommence && journaux.existsById(id);
            } catch (RuntimeException incertitude) {
                exception.addSuppressed(incertitude);
                acces.fermer();
                throw new IllegalStateException("État de restauration incertain ; redémarrage nécessaire", exception);
            }
            if (!commis) {
                try {
                    fichiers.annuler(id);
                } catch (IOException annulation) {
                    exception.addSuppressed(annulation);
                    acces.fermer();
                    throw new IllegalStateException("Récupération incomplète ; redémarrage nécessaire", exception);
                }
                throw exception;
            }
            LOG.warn("Restauration validée malgré une erreur après commit : {}", exception.getClass().getSimpleName());
        }
        try {
            fichiers.nettoyer(id);
            journaux.deleteById(id);
        } catch (IOException | RuntimeException exception) {
            LOG.warn("Nettoyage de restauration différé : {}", exception.getClass().getSimpleName());
        }
    }

    private static void extraire(ZipFile zip, String nom, Path destination) throws IOException {
        ZipEntry entree = zip.getEntry(FormatSauvegarde.DOSSIER_IMAGES + nom);
        try (InputStream flux = zip.getInputStream(entree)) {
            Files.copy(flux, destination);
        }
    }

    @EventListener(ApplicationStartedEvent.class)
    public void recupererRestaurations() throws IOException {
        Path racine = fichiers.racineImages();
        if (!Files.isDirectory(racine)) {
            acces.ouvrir();
            return;
        }
        acces.ouvrir();
        try (DirectoryStream<Path> restes = Files.newDirectoryStream(racine, FichiersRestauration.PREFIXE + "*")) {
            for (Path reste : restes) {
                if (!Files.isDirectory(reste, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Journal de restauration invalide : " + reste.getFileName());
                }
                String nom = reste.getFileName().toString();
                String id = nom.substring(FichiersRestauration.PREFIXE.length());
                try {
                    if (!UUID.fromString(id).toString().equals(id)) {
                        continue;
                    }
                } catch (IllegalArgumentException exception) {
                    continue;
                }
                if (journaux.existsById(id)) {
                    fichiers.nettoyer(id);
                    journaux.deleteById(id);
                } else {
                    fichiers.annuler(id);
                }
            }
        }
    }

    /** Supprime les répertoires de préparation laissés par un arrêt brutal pendant une restauration. */
    @EventListener(ApplicationReadyEvent.class)
    void nettoyerRestes() {
        Path racine = stockage.racine();
        if (!Files.isDirectory(racine)) {
            return;
        }
        try (DirectoryStream<Path> restes = Files.newDirectoryStream(racine, PREFIXE_PREPARATION + "*")) {
            for (Path reste : restes) {
                if (!reste.getFileName().toString().startsWith(FichiersRestauration.PREFIXE)) {
                    supprimerArborescence(reste);
                }
            }
        } catch (IOException e) {
            LOG.warn("Nettoyage des restes de restauration impossible : {}", e.toString());
        }
    }

    private static void supprimerArborescence(Path dossier) {
        if (dossier == null || !Files.exists(dossier)) {
            return;
        }
        try (Stream<Path> arbre = Files.walk(dossier)) {
            arbre.sorted(Comparator.reverseOrder()).forEach(RestaurationSauvegarde::supprimerSansErreur);
        } catch (IOException e) {
            LOG.warn("Nettoyage impossible d'un répertoire temporaire : {}", e.toString());
        }
    }

    private static void supprimerSansErreur(Path chemin) {
        if (chemin == null) {
            return;
        }
        try {
            Files.deleteIfExists(chemin);
        } catch (IOException e) {
            LOG.warn("Suppression impossible d'un fichier temporaire : {}", e.toString());
        }
    }
}

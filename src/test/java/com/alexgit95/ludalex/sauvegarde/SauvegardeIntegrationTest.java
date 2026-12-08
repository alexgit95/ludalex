package com.alexgit95.ludalex.sauvegarde;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipFile;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.alexgit95.ludalex.images.ImageSource;
import com.alexgit95.ludalex.images.StockageImages;
import com.alexgit95.ludalex.images.CopieImage;
import com.alexgit95.ludalex.images.CopieImageRepository;
import com.alexgit95.ludalex.images.CoordinationImages;
import com.alexgit95.ludalex.jeux.Jeu;
import com.alexgit95.ludalex.jeux.EmpruntRecu;
import com.alexgit95.ludalex.jeux.Pret;
import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.parties.Equipe;
import com.alexgit95.ludalex.parties.Participation;
import com.alexgit95.ludalex.parties.Partie;
import com.alexgit95.ludalex.parties.ResultatCooperatif;
import com.alexgit95.ludalex.parties.StatutPartie;
import com.alexgit95.ludalex.parties.TokenFinPartie;
import com.alexgit95.ludalex.reglages.Reglage;
import com.alexgit95.ludalex.sauvegarde.DonneesSauvegarde.Manifeste;
import com.alexgit95.ludalex.videos.EntreePlaylist;
import com.alexgit95.ludalex.videos.JetonUploadVideo;
import com.alexgit95.ludalex.videos.Playlist;
import com.alexgit95.ludalex.videos.Video;
import com.alexgit95.ludalex.videos.StockageVideos;
import com.alexgit95.ludalex.videos.ConfigurationUploadVideo;
import com.alexgit95.ludalex.videos.JetonUploadVideoService;

import jakarta.persistence.EntityManager;

/** Export puis restauration sur une base réelle (H2) : contenu, relations, images, tokens, atomicité, volume. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:sauvegarde;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "ludalex.images.repertoire=target/test-sauvegarde/volume"
})
class SauvegardeIntegrationTest {

    private static final Path VOLUME = Path.of("target/test-sauvegarde/volume").toAbsolutePath();
    private static final Path VOLUME_VIDEO = creerVolumeVideo();

    @DynamicPropertySource
    static void volumeVideo(DynamicPropertyRegistry registre) {
        registre.add("ludalex.videos.repertoire", VOLUME_VIDEO::toString);
    }

    private static Path creerVolumeVideo() {
        try {
            return Files.createTempDirectory("ludalex-sauvegarde-videos-");
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    @Autowired
    private EntityManager em;

    @Autowired
    private PlatformTransactionManager gestionnaire;

    @Autowired
    private StockageImages stockage;

    @Autowired
    private SauvegardeExport export;

    @Autowired
    private RestaurationSauvegarde restauration;

    @Autowired
    private ImportDonnees importDonnees;
    @Autowired private CopieImageRepository copies;
    @Autowired private CoordinationImages coordination;
    @Autowired private StockageVideos stockageVideos;
    @Autowired private ConfigurationUploadVideo configurationVideo;
    @Autowired private JetonUploadVideoService jetonsVideo;

    @TempDir
    Path dossier;

    private TransactionTemplate tx;

    @BeforeEach
    void vider() throws IOException {
        tx = new TransactionTemplate(gestionnaire);
        viderBase();
        if (Files.exists(VOLUME)) {
            try (Stream<Path> fichiers = Files.list(VOLUME)) {
                for (Path fichier : fichiers.toList()) {
                    Files.deleteIfExists(fichier);
                }
            }
        }
    }

    // ---- Données de test ----

    private byte[] octetsPng(int cote) {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(cote, cote,
                java.awt.image.BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        try {
            javax.imageio.ImageIO.write(image, "png", sortie);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return sortie.toByteArray();
    }

    private record Jeux(ImageSource imageCatan, ImageSource avatarAlice) {
    }

    /** Un jeu de données qui exerce chaque champ et chaque relation. */
    private Jeux creerDonnees() {
        ImageSource imageCatan = stockage.enregistrer(octetsPng(3));
        ImageSource avatarAlice = stockage.enregistrer(octetsPng(5));
        tx.executeWithoutResult(s -> {
            Jeu catan = new Jeu("Catan");
            catan.setImage(imageCatan);
            catan.setCouleurFond("#112233");
            catan.setPrix(new java.math.BigDecimal("39.90"));
            catan.setDateAchat(LocalDate.of(2024, 5, 1));
            catan.setPlusieursVariantes(true);
            Jeu pandemic = new Jeu("Pandemic");
            pandemic.setImage(ImageSource.url("https://exemple.org/p.png"));
            pandemic.setCooperatif(true);
            em.persist(catan);
            em.persist(pandemic);

            Joueur alice = new Joueur("Alice");
            alice.setAvatar(avatarAlice);
            Joueur bruno = new Joueur("Bruno");
            bruno.setImageVictoire(ImageSource.url("https://exemple.org/v.png"));
            Joueur ancien = new Joueur("Ancien");
            ancien.anonymiser();
            em.persist(alice);
            em.persist(bruno);
            em.persist(ancien);

            Partie terminee = new Partie(catan, LocalDate.of(2025, 3, 1));
            terminee.setLieu("Salon");
            terminee.setVariante("Tournoi des colons");
            em.persist(terminee);
            Equipe rouge = new Equipe(terminee, "Rouge");
            Equipe bleue = new Equipe(terminee, "Bleue");
            em.persist(rouge);
            em.persist(bleue);
            Participation pa = new Participation(terminee, alice);
            pa.setScore(10);
            pa.setGagnant(true);
            pa.setEquipe(rouge);
            Participation pb = new Participation(terminee, bruno);
            pb.setScore(5);
            pb.setEquipe(bleue);
            em.persist(pa);
            em.persist(pb);

            Partie enPause = new Partie(pandemic, LocalDate.of(2026, 11, 1));
            enPause.setStatut(StatutPartie.EN_PAUSE);
            enPause.setJoueurSuivant(bruno);
            enPause.setVariante("Campagne Legacy");
            em.persist(enPause);
            em.persist(new Participation(enPause, alice));
            em.persist(new Participation(enPause, bruno));
            em.persist(new TokenFinPartie(enPause, "empreinte-secrete-a-ne-jamais-exporter",
                    Instant.parse("2030-01-01T00:00:00Z")));

            Partie perdue = new Partie(pandemic, LocalDate.of(2026, 1, 1));
            perdue.setResultatCooperatif(ResultatCooperatif.DEFAITE);
            perdue.setTermineeLe(Instant.parse("2026-01-01T10:00:00Z"));
            em.persist(perdue);
            em.persist(new Participation(perdue, ancien));

            Pret enCours = new Pret(catan, "Voisin", LocalDate.of(2025, 2, 1));
            Pret clos = new Pret(pandemic, "Cousine", LocalDate.of(2025, 1, 1));
            clos.clore(LocalDate.of(2025, 1, 15));
            em.persist(enCours);
            em.persist(clos);
            EmpruntRecu recuEnCours = new EmpruntRecu(pandemic, "Marie", LocalDate.of(2026, 3, 4));
            em.persist(recuEnCours);
            EmpruntRecu recuClos = new EmpruntRecu(catan, "Paul", LocalDate.of(2024, 12, 1));
            recuClos.clore(LocalDate.of(2024, 12, 20));
            em.persist(recuClos);
            em.persist(new Reglage("statistiques.jeu-dormant-mois", "12"));
            em.persist(new Reglage("statistiques.pret-long-jours", "45"));
        });
        return new Jeux(imageCatan, avatarAlice);
    }

    /** Description des données sans aucun identifiant technique : comparable avant et après restauration. */
    private List<String> instantane() {
        return tx.execute(s -> {
            List<String> r = new ArrayList<>();
            lignes(r, "joueur", "select j.nom, j.anonymise, j.avatar.type, j.avatar.reference, j.imageVictoire.type, "
                    + "j.imageVictoire.reference from Joueur j");
                lignes(r, "jeu", "select j.nom, j.couleurFond, j.prix, j.dateAchat, j.cooperatif, j.plusieursVariantes, j.image.type, "
                    + "j.image.reference from Jeu j");
            lignes(r, "partie", "select p.jeu.nom, p.datePartie, p.lieu, p.statut, p.resultatCooperatif, s.nom, "
                    + "p.termineeLe, p.variante from Partie p left join p.joueurSuivant s");
            lignes(r, "equipe", "select e.partie.jeu.nom, e.partie.datePartie, e.nom from Equipe e");
            lignes(r, "participation", "select a.partie.jeu.nom, a.partie.datePartie, a.joueur.nom, a.score, "
                    + "a.gagnant, e.nom from Participation a left join a.equipe e");
            lignes(r, "pret", "select p.jeu.nom, p.emprunteur, p.datePret, p.dateRetour from Pret p");
            lignes(r, "emprunt-recu", "select e.jeu.nom, e.preteur, e.datePret, e.dateRetour from EmpruntRecu e");
            lignes(r, "token", "select t.partie.jeu.nom from TokenFinPartie t");
            lignes(r, "reglage", "select r.cle, r.valeur from Reglage r");
            Collections.sort(r);
            return r;
        });
    }

    private void lignes(List<String> sortie, String type, String jpql) {
        for (Object[] ligne : em.createQuery(jpql, Object[].class).getResultList()) {
            sortie.add(type + "|" + Arrays.toString(ligne));
        }
    }

    private byte[] exporter() throws IOException {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        export.ecrire(sortie);
        return sortie.toByteArray();
    }

    private static Map<String, byte[]> lireZip(byte[] zip) throws IOException {
        Map<String, byte[]> entrees = new LinkedHashMap<>();
        try (ZipInputStream flux = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entree = flux.getNextEntry(); entree != null; entree = flux.getNextEntry()) {
                entrees.put(entree.getName(), flux.readAllBytes());
            }
        }
        return entrees;
    }

    private long compter(String entite) {
        return tx.execute(s -> em.createQuery("select count(x) from " + entite + " x", Long.class).getSingleResult());
    }

    // ---- Export ----

    @Test
    void exporteUnZipCompletSansTokensNiImagesParUrl() throws IOException {
        Jeux images = creerDonnees();
        Files.write(VOLUME.resolve("99999999-9999-4999-8999-999999999999.png"), octetsPng(2));

        Map<String, byte[]> zip = lireZip(exporter());

        assertThat(zip.keySet()).containsExactlyInAnyOrder("manifest.json", "donnees/joueurs.json",
                "donnees/jeux.json", "donnees/parties.json", "donnees/equipes.json", "donnees/participations.json",
                "donnees/prets.json", "donnees/emprunts_recus.json", "donnees/reglages.json",
                "images/" + images.imageCatan().getReference(),
                "images/" + images.avatarAlice().getReference());
        String tout = zip.entrySet().stream().filter(e -> e.getKey().endsWith(".json"))
                .map(e -> new String(e.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining("\n"));
        assertThat(tout).doesNotContain("empreinte").doesNotContain("empreinte-secrete").contains("https://exemple.org/p.png")
                .contains("\"anonymise\":true").contains("Joueur supprimé");
        assertThat(new String(zip.get("manifest.json"), StandardCharsets.UTF_8)).contains("\"formatVersion\":5")
                .contains("\"joueurs\":3").contains("\"jeux\":2").contains("\"parties\":3").contains("\"equipes\":2")
            .contains("\"participations\":5").contains("\"prets\":2").contains("\"empruntsRecus\":2")
            .contains("\"reglages\":2").contains("\"images\":2");
        assertThat(new String(zip.get("donnees/reglages.json"), StandardCharsets.UTF_8))
                .contains("statistiques.jeu-dormant-mois").contains("\"valeur\":\"45\"");
        assertThat(new String(zip.get("donnees/jeux.json"), StandardCharsets.UTF_8))
            .contains("\"plusieursVariantes\":true");
        assertThat(new String(zip.get("donnees/parties.json"), StandardCharsets.UTF_8))
            .contains("\"variante\":\"Tournoi des colons\"");
        assertThat(zip.get("images/" + images.avatarAlice().getReference())).isEqualTo(octetsPng(5));
    }

    @Test
    void exporteUneImageManquanteSurLeVolumeSansImage() throws IOException {
        tx.executeWithoutResult(s -> {
            Joueur joueur = new Joueur("Sans fichier");
            joueur.setAvatar(ImageSource.upload(UUID.randomUUID() + ".png"));
            em.persist(joueur);
        });

        Map<String, byte[]> zip = lireZip(exporter());

        assertThat(zip.keySet()).noneMatch(nom -> nom.startsWith("images/"));
        assertThat(new String(zip.get("donnees/joueurs.json"), StandardCharsets.UTF_8)).contains("\"avatar\":null");
        assertThat(new String(zip.get("manifest.json"), StandardCharsets.UTF_8)).contains("\"images\":0");
    }

    @Test
    void exporteUneBaseVideEnUnZipRestaurable() throws IOException {
        byte[] zip = exporter();

        assertThat(lireZip(zip)).containsKey("manifest.json");
        restauration.restaurer(new ByteArrayInputStream(zip));
        assertThat(instantane()).isEmpty();
    }

    @Test
    void chaqueEntiteJpaEstExporteeOuExplicitementExclue() {
        Set<Class<?>> entites = em.getMetamodel().getEntities().stream().map(e -> (Class<?>) e.getJavaType())
                .collect(Collectors.toSet());
        Set<Class<?>> couvertes = new HashSet<>(FormatSauvegarde.ENTITES_EXPORTEES);
        couvertes.addAll(FormatSauvegarde.ENTITES_EXCLUES);

        assertThat(entites).isEqualTo(couvertes);
        assertThat(FormatSauvegarde.ENTITES_EXPORTEES).doesNotContainAnyElementsOf(FormatSauvegarde.ENTITES_EXCLUES);
        assertThat(FormatSauvegarde.FICHIERS_DONNEES).hasSize(FormatSauvegarde.ENTITES_EXPORTEES.size() - 2);
    }

    // ---- Aller-retour ----

    private static final String ORPHELINE = "99999999-9999-4999-8999-999999999999.png";

    private void viderBase() {
        tx.executeWithoutResult(s -> {
                for (String entite : List.of("EntreePlaylist", "Playlist", "Video", "JetonUploadVideo", "JournalRestauration",
                    "CopieImage", "TokenFinPartie", "Participation", "Equipe", "Partie", "Pret", "EmpruntRecu",
                    "Jeu", "Joueur", "Reglage")) {
                em.createQuery("delete from " + entite).executeUpdate();
            }
        });
    }

    private static List<String> sansTokens(List<String> instantane) {
        return instantane.stream().filter(ligne -> !ligne.startsWith("token|")).toList();
    }

    private List<String> nomsDuVolume() throws IOException {
        try (Stream<Path> fichiers = Files.list(VOLUME)) {
            return fichiers.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void restaureExactementLesDonneesExporteesApresUnRemplacementComplet() throws IOException {
        Jeux images = creerDonnees();
        List<String> avant = instantane();
        byte[] sauvegarde = exporter();
        assertThat(avant).anyMatch(ligne -> ligne.startsWith("token|"));

        viderBase();
        tx.executeWithoutResult(s -> em.persist(new Jeu("Intrus")));
        Files.delete(VOLUME.resolve(images.imageCatan().getReference()));
        Files.write(VOLUME.resolve(ORPHELINE), octetsPng(2));

        Manifeste manifeste = restauration.restaurer(new ByteArrayInputStream(sauvegarde));

        assertThat(sansTokens(instantane())).containsExactlyElementsOf(sansTokens(avant));
        assertThat(compter("TokenFinPartie")).isZero();
        assertThat(manifeste.compteurs()).containsEntry("joueurs", 3L).containsEntry("participations", 5L);
        assertThat(nomsDuVolume()).containsExactlyInAnyOrder(images.imageCatan().getReference(),
                images.avatarAlice().getReference());
        assertThat(Files.readAllBytes(VOLUME.resolve(images.imageCatan().getReference()))).isEqualTo(octetsPng(3));
        assertThat(Files.readAllBytes(VOLUME.resolve(images.avatarAlice().getReference()))).isEqualTo(octetsPng(5));
        assertThat(stockage.charger(images.avatarAlice().getReference())).isPresent();
    }

    @Test
    void uneSecondeSauvegardeApresRestaurationRedonneLesMemesDonnees() throws IOException {
        creerDonnees();
        restauration.restaurer(new ByteArrayInputStream(exporter()));
        List<String> premiere = sansTokens(instantane());

        restauration.restaurer(new ByteArrayInputStream(exporter()));

        assertThat(sansTokens(instantane())).containsExactlyElementsOf(premiere);
    }

    @Test
    void exporteEtRestaureUneCopiePartageeSansHistoriqueTechnique() throws IOException {
        String url = "https://example.org/partage.png";
        ImageSource fichier = stockage.enregistrer(octetsPng(6));
        tx.executeWithoutResult(statut -> {
            Jeu jeu = new Jeu("Copie partagee");
            jeu.setImage(ImageSource.url(url));
            em.persist(jeu);
            Joueur joueur = new Joueur("Copie partagee");
            joueur.setAvatar(ImageSource.url(url));
            em.persist(joueur);
            CopieImage copie = new CopieImage(url);
            copie.commencer(Instant.now());
            copie.disponible(fichier.getReference(), octetsPng(6).length);
            em.persist(copie);
        });
        long generation = coordination.generation();
        byte[] archive = exporter();
        Files.write(Path.of("target/test-sauvegarde-copies.zip"), archive);
        Map<String, byte[]> entrees = lireZip(archive);
        assertThat(entrees.keySet().stream().filter(nom -> nom.startsWith("images/"))).hasSize(1);
        assertThat(new String(entrees.get("donnees/jeux.json"), StandardCharsets.UTF_8))
                .contains("\"copie\":\"" + fichier.getReference()).doesNotContain("tentatives", "derniereTentative");
        restauration.restaurer(new ByteArrayInputStream(archive));
        assertThat(coordination.generation()).isGreaterThan(generation);
        CopieImage relue = copies.findById(CopieImage.cle(url)).orElseThrow();
        assertThat(relue.getEtat()).isEqualTo(CopieImage.Etat.DISPONIBLE);
        assertThat(relue.getFichier()).isEqualTo(fichier.getReference());
        assertThat(relue.getTaille()).isEqualTo(octetsPng(6).length);
        assertThat(relue.getTentatives()).isZero();
        assertThat(stockage.charger(relue.getFichier())).isPresent();
    }

    @Test
    void restaureLesAnciensFormatsAvecCollecteEnAttente() {
        for (int version : List.of(1, 2, 3)) {
            restauration.restaurer(new ByteArrayInputStream(ArchiveDeTest.valide()
                    .modifier("manifest.json", "\"formatVersion\":1", "\"formatVersion\":" + version).octets()));
            CopieImage copie = copies.findById(CopieImage.cle("https://exemple.org/b.png")).orElseThrow();
            assertThat(copie.getEtat()).isEqualTo(CopieImage.Etat.EN_ATTENTE);
            assertThat(copie.getFichier()).isNull();
        }
    }

    @Test
    void restaurerUnAncienFormatRetabliLesReglagesParDefaut() {
        creerDonnees();
        assertThat(compter("Reglage")).isEqualTo(2);

        restauration.restaurer(new ByteArrayInputStream(ArchiveDeTest.valide().octets()));

        assertThat(compter("Reglage")).isZero();
    }

    @Test
    void restaureLesReglagesDUneArchiveV4SansEnConserverDAutres() {
        tx.executeWithoutResult(s -> em.persist(new Reglage("statistiques.pret-long-jours", "99")));
        ArchiveDeTest archive = ArchiveDeTest.valide()
                .modifier("manifest.json", "\"formatVersion\":1", "\"formatVersion\":4")
                .modifier("manifest.json", "\"images\":1", "\"images\":1,\"reglages\":1")
                .avec("donnees/reglages.json", "[{\"cle\":\"statistiques.jeu-dormant-mois\",\"valeur\":\"24\"}]");

        restauration.restaurer(new ByteArrayInputStream(archive.octets()));

        assertThat(instantane()).contains("reglage|[statistiques.jeu-dormant-mois, 24]")
                .noneMatch(ligne -> ligne.contains("pret-long-jours"));
    }

    @Test
    void unReglageInvalideRefuseLaRestaurationSansToucherAuxDonnees() {
        creerDonnees();
        List<String> avant = instantane();
        ArchiveDeTest archive = ArchiveDeTest.valide()
                .modifier("manifest.json", "\"formatVersion\":1", "\"formatVersion\":4")
                .modifier("manifest.json", "\"images\":1", "\"images\":1,\"reglages\":1")
                .avec("donnees/reglages.json", "[{\"cle\":\"inconnue\",\"valeur\":\"1\"}]");

        assertThatThrownBy(() -> restauration.restaurer(new ByteArrayInputStream(archive.octets())))
                .isInstanceOf(SauvegardeInvalideException.class);
        assertThat(instantane()).containsExactlyElementsOf(avant);
    }

    @Test
    void exportAttendLaFinDunePublicationSansAttendreUnTelechargementReseau() throws Exception {
        creerDonnees();
        var demarre = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Future<byte[]> resultat;
        try (var execution = java.util.concurrent.Executors.newSingleThreadExecutor()) {
            coordination.verrou().lock();
            try {
                resultat = execution.submit(() -> { demarre.countDown(); return exporter(); });
                assertThat(demarre.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
                org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5))
                        .until(() -> coordination.verrou().hasQueuedThreads());
                assertThat(resultat.isDone()).isFalse();
            } finally { coordination.verrou().unlock(); }
            Map<String, byte[]> archive = lireZip(resultat.get(5, java.util.concurrent.TimeUnit.SECONDS));
            assertThat(archive).containsKey("manifest.json");
            Path fichier = Files.write(dossier.resolve("export-coherent.zip"), resultat.get());
            new ValidateurSauvegarde(new SauvegardeProperties(org.springframework.util.unit.DataSize.ofMegabytes(512),
                    org.springframework.util.unit.DataSize.ofGigabytes(1), 10000, 200, ""),
                    new com.alexgit95.ludalex.images.ImagesProperties("inutile", org.springframework.util.unit.DataSize.ofMegabytes(2),
                            50_000_000, java.time.Duration.ofSeconds(5), 5)).valider(fichier);
        }
    }

    @Test
    void restaureUneArchiveIndependanteDuMoteurAvecDesIdentifiantsQuelconques() throws IOException {
        creerDonnees();

        restauration.restaurer(new ByteArrayInputStream(ArchiveDeTest.valide().octets()));

        assertThat(instantane()).containsExactlyInAnyOrder(
                "joueur|[Alice, false, UPLOAD, " + ArchiveDeTest.IMAGE + ", null, null]",
                "joueur|[Bruno, false, URL, https://exemple.org/b.png, null, null]",
                "jeu|[Catan, #112233, 39.90, 2024-05-01, false, false, null, null]",
                "partie|[Catan, 2025-01-02, Salon, TERMINEE, null, null, null, null]",
                "equipe|[Catan, 2025-01-02, Rouge]",
                "participation|[Catan, 2025-01-02, Alice, 10, true, Rouge]",
                "participation|[Catan, 2025-01-02, Bruno, null, false, null]",
                "pret|[Catan, Voisin, 2025-02-01, null]");
        assertThat(nomsDuVolume()).containsExactly(ArchiveDeTest.IMAGE);
        assertThat(Files.readAllBytes(VOLUME.resolve(ArchiveDeTest.IMAGE))).isEqualTo(ArchiveDeTest.png());
    }

    @Test
    void uneArchiveInvalideNeModifieNiLesDonneesNiLesImages() throws IOException {
        creerDonnees();
        List<String> avant = instantane();
        List<String> volumeAvant = nomsDuVolume();

        assertThatThrownBy(() -> restauration
                .restaurer(new ByteArrayInputStream(ArchiveDeTest.valide().avec("../evil", "x").octets())))
                .isInstanceOf(SauvegardeInvalideException.class);

        assertThat(instantane()).isEqualTo(avant);
        assertThat(nomsDuVolume()).isEqualTo(volumeAvant);
    }

    @Test
    void unEchecEnCoursDImportAnnuleToutLeRemplacement() throws IOException {
        creerDonnees();
        List<String> avant = instantane();
        Path invalide = ArchiveDeTest.valide()
                .modifier("donnees/participations.json", "\"joueurId\":9002", "\"joueurId\":9999").ecrire(dossier);

        try (ZipFile zip = new ZipFile(invalide.toFile())) {
            assertThatThrownBy(() -> importDonnees.remplacer(zip)).isInstanceOf(IllegalStateException.class);
        }

        assertThat(instantane()).isEqualTo(avant);
    }

    @Test
    void importeAvecMarqueurEtSupprimeLesDonneesVideoDansLaMemeTransaction() throws IOException {
        creerDonnees();
        Path archive = dossier.resolve("archive.zip");
        Files.write(archive, exporter());
        tx.executeWithoutResult(statut -> {
            Playlist playlist = new Playlist("Veille", true, 0);
            Video video = new Video("Vidéo", Video.Type.YOUTUBE, "abcdefghijk");
            em.persist(playlist);
            em.persist(video);
            em.persist(new EntreePlaylist(playlist, video, 0));
            em.persist(new JetonUploadVideo("f".repeat(64), "Film", "mp4", Instant.now().plusSeconds(60)));
        });
        String id = UUID.randomUUID().toString();
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            importDonnees.remplacer(zip, id);
        }
        assertThat(compter("Playlist")).isZero();
        assertThat(compter("Video")).isZero();
        assertThat(compter("EntreePlaylist")).isZero();
        assertThat(compter("JetonUploadVideo")).isZero();
        JournalRestauration journal = tx.execute(statut -> em.find(JournalRestauration.class, id));
        assertThat(journal).isNotNull();
    }

    @Test
    void annuleLaSuppressionVideoEtLeMarqueurSiLImportEchoue() throws IOException {
        creerDonnees();
        tx.executeWithoutResult(statut -> em.persist(new Playlist("Conservée", true, 0)));
        Path archive = ArchiveDeTest.valide()
                .modifier("donnees/participations.json", "\"joueurId\":9002", "\"joueurId\":9999").ecrire(dossier);
        String id = UUID.randomUUID().toString();
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            assertThatThrownBy(() -> importDonnees.remplacer(zip, id)).isInstanceOf(IllegalStateException.class);
        }
        assertThat(compter("Playlist")).isEqualTo(1);
        JournalRestauration journal = tx.execute(statut -> em.find(JournalRestauration.class, id));
        assertThat(journal).isNull();
    }

    @Test
    void exclutLesVideosDuZipEtLesSupprimeLorsDUneRestaurationReussie() throws IOException {
        creerDonnees();
        String fichier = stockageVideos.enregistrer(new ByteArrayInputStream("contenu vidéo".getBytes(StandardCharsets.UTF_8)), "mp4");
        configurationVideo.enregistrer("192.168.1.20", 8182);
        String jeton = jetonsVideo.generer("Jeton privé", "mp4");
        tx.executeWithoutResult(statut -> {
            Playlist playlist = new Playlist("Playlist privée", true, 0);
            Video video = new Video("Vidéo privée", Video.Type.LOCALE, fichier);
            em.persist(playlist);
            em.persist(video);
            em.persist(new EntreePlaylist(playlist, video, 0));
        });
        byte[] archive = exporter();
        Map<String, byte[]> contenu = lireZip(archive);
        assertThat(contenu.keySet()).noneMatch(nom -> nom.contains("video") || nom.contains("playlist"));
        String json = contenu.entrySet().stream().filter(entree -> entree.getKey().endsWith(".json"))
                .map(entree -> new String(entree.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining());
        assertThat(json).doesNotContain("Playlist privée", "Vidéo privée", jeton, fichier, "192.168.1.20");

        restauration.restaurer(new ByteArrayInputStream(archive));

        assertThat(compter("Playlist")).isZero();
        assertThat(compter("Video")).isZero();
        assertThat(compter("EntreePlaylist")).isZero();
        assertThat(compter("JetonUploadVideo")).isZero();
        assertThat(compter("JournalRestauration")).isZero();
        assertThat(VOLUME_VIDEO.resolve(fichier)).doesNotExist();
        assertThat(configurationVideo.lire()).contains(new ConfigurationUploadVideo.Adresse("192.168.1.20", 8182));
    }

    @Test
    void conserveLesVideosSiLaValidationDuZipEchoue() throws IOException {
        String fichier = stockageVideos.enregistrer(new ByteArrayInputStream(new byte[] { 1, 2, 3 }), "webm");
        tx.executeWithoutResult(statut -> {
            Playlist playlist = new Playlist("Conservée", true, 0);
            Video video = new Video("Conservée", Video.Type.LOCALE, fichier);
            em.persist(playlist);
            em.persist(video);
            em.persist(new EntreePlaylist(playlist, video, 0));
        });
        assertThatThrownBy(() -> restauration.restaurer(new ByteArrayInputStream(new byte[] { 1, 2, 3 })))
                .isInstanceOf(SauvegardeInvalideException.class);
        assertThat(compter("Playlist")).isEqualTo(1);
        assertThat(compter("Video")).isEqualTo(1);
        assertThat(VOLUME_VIDEO.resolve(fichier)).exists();
    }

    @Test
    void exporteEtRestaureParLotsUnGrandNombreDEnregistrements() throws IOException {
        int total = 1100;
        tx.executeWithoutResult(s -> {
            Jeu jeu = new Jeu("Jeu");
            em.persist(jeu);
            for (int i = 0; i < total; i++) {
                Joueur joueur = new Joueur(String.format("J%04d", i));
                em.persist(joueur);
                Partie partie = new Partie(jeu, LocalDate.of(2025, 1, 1).plusDays(i % 300));
                em.persist(partie);
                em.persist(new Participation(partie, joueur));
            }
        });
        byte[] sauvegarde = exporter();
        Map<String, byte[]> zip = lireZip(sauvegarde);
        assertThat(new String(zip.get("manifest.json"), StandardCharsets.UTF_8)).contains("\"joueurs\":1100")
                .contains("\"parties\":1100").contains("\"participations\":1100");

        viderBase();
        restauration.restaurer(new ByteArrayInputStream(sauvegarde));

        assertThat(compter("Joueur")).isEqualTo(total);
        assertThat(compter("Partie")).isEqualTo(total);
        assertThat(compter("Participation")).isEqualTo(total);
        Long liens = tx.execute(s -> em.createQuery("select count(p) from Participation p "
                + "where p.joueur.nom = 'J1099' and p.partie.datePartie = :date", Long.class)
                .setParameter("date", LocalDate.of(2025, 1, 1).plusDays(1099 % 300)).getSingleResult());
        assertThat(liens).isEqualTo(1);
    }
}

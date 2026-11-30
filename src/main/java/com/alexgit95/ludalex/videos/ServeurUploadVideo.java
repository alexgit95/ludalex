package com.alexgit95.ludalex.videos;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ArrayBlockingQueue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import jakarta.annotation.PreDestroy;

@Component
public class ServeurUploadVideo {
    private static final Logger LOG = LoggerFactory.getLogger(ServeurUploadVideo.class);
    private static final int MAX_TENTATIVES = 30;
    private static final long FENETRE_NANOS = Duration.ofMinutes(1).toNanos();
    private static final int MAX_CLIENTS = 4096;
    private final DepotVideoService depots;
    private final boolean actif;
    private final String liaison;
    private final int port;
    private final long delaiInactivite;
    private final Semaphore transferts = new Semaphore(2);
    private final Map<String, Fenetre> clients = new LinkedHashMap<>(16, 0.75f, true);
    private HttpServer serveur;
    private ThreadPoolExecutor executeur;
    private ScheduledExecutorService minuteur;

    private static final class Fenetre {
        private final long debut;
        private int tentatives;

        private Fenetre(long debut) {
            this.debut = debut;
        }
    }

    public ServeurUploadVideo(DepotVideoService depots,
            @Value("${ludalex.videos.upload.actif:false}") boolean actif,
            @Value("${ludalex.videos.upload.liaison:127.0.0.1}") String liaison,
            @Value("${ludalex.videos.upload.port:8182}") int port,
            @Value("${ludalex.videos.upload.inactivite:60s}") Duration inactivite) {
        if (port < 0 || port > 65535 || inactivite.isZero() || inactivite.isNegative()) {
            throw new IllegalArgumentException("Configuration du port d'upload invalide");
        }
        this.depots = depots;
        this.actif = actif;
        this.liaison = liaison;
        this.port = port;
        this.delaiInactivite = inactivite.toMillis();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void demarrer() throws IOException {
        if (!actif) {
            return;
        }
        serveur = HttpServer.create(new InetSocketAddress(liaison, port), 16);
        executeur = new ThreadPoolExecutor(2, 2, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(16), new ThreadPoolExecutor.AbortPolicy());
        ScheduledThreadPoolExecutor planificateur = new ScheduledThreadPoolExecutor(1);
        planificateur.setRemoveOnCancelPolicy(true);
        minuteur = planificateur;
        serveur.setExecutor(executeur);
        serveur.createContext("/", this::traiter);
        serveur.start();
        LOG.info("Entrée d'upload vidéo locale démarrée sur le port {}", serveur.getAddress().getPort());
    }

    public int portEffectif() {
        return serveur == null ? -1 : serveur.getAddress().getPort();
    }

    private void traiter(HttpExchange echange) throws IOException {
        if (!"/upload-video".equals(echange.getRequestURI().getRawPath())
                || echange.getRequestURI().getRawQuery() != null || !"PUT".equals(echange.getRequestMethod())) {
            repondre(echange, 404, "Introuvable");
            return;
        }
        if (!autoriserTentative(echange.getRemoteAddress().getAddress().getHostAddress())) {
            repondre(echange, 429, "Trop de tentatives");
            return;
        }
        List<String> autorisations = echange.getRequestHeaders().get("Authorization");
        if (autorisations == null || autorisations.size() != 1 || !autorisations.getFirst().startsWith("Bearer ")) {
            repondre(echange, 401, "Dépôt refusé");
            return;
        }
        if (!transferts.tryAcquire()) {
            repondre(echange, 429, "Trop de transferts");
            return;
        }
        try {
            String jeton = autorisations.getFirst().substring("Bearer ".length());
            try (FluxSurveille flux = new FluxSurveille(echange)) {
                if (!depots.deposer(jeton, flux)) {
                    repondre(echange, 401, "Dépôt refusé");
                    return;
                }
            }
            repondre(echange, 201, "Vidéo enregistrée");
        } catch (IOException | RuntimeException exception) {
            LOG.warn("Échec d'un dépôt vidéo local : {}", exception.getClass().getSimpleName());
            try {
                repondre(echange, 400, "Dépôt impossible");
            } catch (IOException reponseImpossible) {
                echange.close();
            }
        } finally {
            transferts.release();
        }
    }

    private synchronized boolean autoriserTentative(String client) {
        long maintenant = System.nanoTime();
        Fenetre fenetre = clients.get(client);
        if (fenetre == null || maintenant - fenetre.debut >= FENETRE_NANOS) {
            if (fenetre == null && clients.size() >= MAX_CLIENTS) {
                clients.remove(clients.keySet().iterator().next());
            }
            fenetre = new Fenetre(maintenant);
            clients.put(client, fenetre);
        }
        return ++fenetre.tentatives <= MAX_TENTATIVES;
    }

    private static void repondre(HttpExchange echange, int statut, String texte) throws IOException {
        byte[] corps = texte.getBytes(StandardCharsets.UTF_8);
        echange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        echange.getResponseHeaders().set("Cache-Control", "no-store");
        echange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        echange.sendResponseHeaders(statut, corps.length);
        try (var sortie = echange.getResponseBody()) {
            sortie.write(corps);
        } finally {
            echange.close();
        }
    }

    @PreDestroy
    public void arreter() {
        if (serveur != null) {
            serveur.stop(0);
        }
        if (executeur != null) {
            executeur.shutdownNow();
        }
        if (minuteur != null) {
            minuteur.shutdownNow();
        }
    }

    private final class FluxSurveille extends java.io.FilterInputStream {
        private final HttpExchange echange;
        private ScheduledFuture<?> expiration;

        private FluxSurveille(HttpExchange echange) {
            super(echange.getRequestBody());
            this.echange = echange;
            renouveler();
        }

        @Override
        public int read(byte[] tampon, int debut, int longueur) throws IOException {
            int lu = in.read(tampon, debut, longueur);
            if (lu > 0) {
                renouveler();
            }
            return lu;
        }

        @Override
        public int read() throws IOException {
            int lu = in.read();
            if (lu >= 0) {
                renouveler();
            }
            return lu;
        }

        private void renouveler() {
            if (expiration != null) {
                expiration.cancel(false);
            }
            expiration = minuteur.schedule(echange::close, delaiInactivite, TimeUnit.MILLISECONDS);
        }

        @Override
        public void close() throws IOException {
            if (expiration != null) {
                expiration.cancel(false);
            }
            super.close();
        }
    }
}
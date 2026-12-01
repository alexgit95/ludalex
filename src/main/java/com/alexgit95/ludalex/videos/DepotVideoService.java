package com.alexgit95.ludalex.videos;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.stereotype.Service;
import com.alexgit95.ludalex.sauvegarde.AccesRestauration;

@Service
public class DepotVideoService {
    private final JetonUploadVideoService jetons;
    private final StockageVideos stockage;
    private final PlaylistService playlists;
        private final CoordinationVideos coordination;
        private final AccesRestauration acces;

        public DepotVideoService(JetonUploadVideoService jetons, StockageVideos stockage, PlaylistService playlists,
            CoordinationVideos coordination, AccesRestauration acces) {
        this.jetons = jetons;
        this.stockage = stockage;
        this.playlists = playlists;
        this.coordination = coordination;
        this.acces = acces;
    }

    public boolean deposer(String jeton, InputStream flux) throws IOException {
        coordination.lecture().lock();
        try {
            if (!acces.estDisponible()) {
                throw new IllegalStateException("Restauration en attente de récupération");
            }
            return deposerSousVerrou(jeton, flux);
        } finally {
            coordination.lecture().unlock();
        }
    }

    private boolean deposerSousVerrou(String jeton, InputStream flux) throws IOException {
        var depot = jetons.reserver(jeton);
        if (depot.isEmpty()) {
            return false;
        }
        String fichier = stockage.enregistrer(flux, depot.get().format());
        try {
            playlists.ajouterLocale(depot.get().nom(), fichier);
        } catch (RuntimeException exception) {
            try {
                stockage.supprimerImmediat(fichier);
            } catch (IOException suppression) {
                exception.addSuppressed(suppression);
            }
            throw exception;
        }
        return true;
    }
}
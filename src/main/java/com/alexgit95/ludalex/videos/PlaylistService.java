package com.alexgit95.ludalex.videos;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PlaylistService {
    private final PlaylistRepository playlists;
    private final VideoRepository videos;
    private final EntreePlaylistRepository entrees;
    private final StockageVideos stockage;

    public PlaylistService(PlaylistRepository playlists, VideoRepository videos, EntreePlaylistRepository entrees,
            StockageVideos stockage) {
        this.playlists = playlists;
        this.videos = videos;
        this.entrees = entrees;
        this.stockage = stockage;
    }

    public Playlist creerPlaylist(String nom) {
        String nomValide = validerNom(nom);
        int position = playlists.findTopByOrderByPositionDesc().map(Playlist::getPosition).orElse(-1);
        return playlists.save(new Playlist(nomValide, false, Math.addExact(position, 1)));
    }

    public Video ajouterYoutube(String nom, String url) {
        return videos.save(new Video(validerNom(nom), Video.Type.YOUTUBE, LienYoutube.identifiant(url)));
    }

    public Video ajouterLocale(String nom, String fichier) {
        String nomValide = validerNom(nom);
        stockage.trouver(fichier);
        return videos.save(new Video(nomValide, Video.Type.LOCALE, fichier));
    }

    public void supprimerVideo(Long id, boolean confirmation) {
        if (!confirmation) {
            throw new IllegalArgumentException("La suppression doit être confirmée");
        }
        Video video = videos.findById(id).orElseThrow(() -> new NoSuchElementException("Vidéo introuvable"));
        String fichier = video.getType() == Video.Type.LOCALE ? video.getReference() : null;
        entrees.supprimerParVideo(id);
        videos.delete(video);
        if (fichier != null) {
            stockage.supprimerApresCommit(fichier);
        }
    }

    public void modifierPlaylist(Long id, String nom, boolean active) {
        Playlist playlist = trouverPlaylist(id);
        playlist.setNom(validerNom(nom));
        playlist.setActive(active);
    }

    public void supprimerPlaylist(Long id) {
        Playlist playlist = trouverPlaylist(id);
        entrees.supprimerParPlaylist(id);
        playlists.delete(playlist);
    }

    public void reordonnerPlaylists(List<Long> ordre) {
        if (ordre == null || ordre.size() != playlists.count() || ordre.stream().anyMatch(java.util.Objects::isNull)
                || ordre.stream().distinct().count() != ordre.size()) {
            throw new IllegalArgumentException("Ordre des playlists invalide");
        }
        for (Long id : ordre) {
            if (!playlists.existsById(id)) {
                throw new IllegalArgumentException("Ordre des playlists invalide");
            }
        }
        for (int position = 0; position < ordre.size(); position++) {
            trouverPlaylist(ordre.get(position)).setPosition(position);
        }
    }

    public void deplacerPlaylist(Long id, int direction) {
        verifierDirection(direction);
        Playlist playlist = trouverPlaylist(id);
        var voisine = direction < 0
                ? playlists.findFirstByPositionLessThanOrderByPositionDescIdDesc(playlist.getPosition())
                : playlists.findFirstByPositionGreaterThanOrderByPositionAscIdAsc(playlist.getPosition());
        voisine.ifPresent(element -> {
            int position = playlist.getPosition();
            playlist.setPosition(element.getPosition());
            element.setPosition(position);
        });
    }

    public EntreePlaylist ajouterVideo(Long playlistId, Long videoId) {
        Playlist playlist = trouverPlaylist(playlistId);
        Video video = videos.findById(videoId).orElseThrow(() -> new NoSuchElementException("Vidéo introuvable"));
        int position = entrees.findTopByPlaylistIdOrderByPositionDesc(playlistId)
                .map(EntreePlaylist::getPosition).orElse(-1);
        return entrees.save(new EntreePlaylist(playlist, video, Math.addExact(position, 1)));
    }

    public void retirerVideo(Long playlistId, Long entreeId) {
        EntreePlaylist entree = entrees.findById(entreeId)
                .orElseThrow(() -> new NoSuchElementException("Entrée introuvable"));
        if (!entree.getPlaylist().getId().equals(playlistId)) {
            throw new IllegalArgumentException("Entrée d'une autre playlist");
        }
        entrees.delete(entree);
    }

    public void deplacerVideo(Long playlistId, Long entreeId, int direction) {
        verifierDirection(direction);
        EntreePlaylist entree = entrees.findById(entreeId)
                .orElseThrow(() -> new NoSuchElementException("Entrée introuvable"));
        if (!entree.getPlaylist().getId().equals(playlistId)) {
            throw new IllegalArgumentException("Entrée d'une autre playlist");
        }
        var voisine = direction < 0
                ? entrees.findFirstByPlaylistIdAndPositionLessThanOrderByPositionDescIdDesc(playlistId, entree.getPosition())
                : entrees.findFirstByPlaylistIdAndPositionGreaterThanOrderByPositionAscIdAsc(playlistId, entree.getPosition());
        voisine.ifPresent(element -> {
            int position = entree.getPosition();
            entree.setPosition(element.getPosition());
            element.setPosition(position);
        });
    }

    public void reordonnerVideos(Long playlistId, List<Long> ordre) {
        trouverPlaylist(playlistId);
        List<EntreePlaylist> existantes = entrees.findByPlaylistIdOrderByPositionAscIdAsc(playlistId);
        java.util.Set<Long> identifiants = existantes.stream().map(EntreePlaylist::getId)
                .collect(java.util.stream.Collectors.toSet());
        if (ordre == null || ordre.size() != existantes.size()
                || ordre.stream().distinct().count() != existantes.size()
                || !identifiants.containsAll(ordre)) {
            throw new IllegalArgumentException("Ordre des vidéos invalide");
        }
        java.util.Map<Long, EntreePlaylist> parId = existantes.stream()
                .collect(java.util.stream.Collectors.toMap(EntreePlaylist::getId, entree -> entree));
        for (int position = 0; position < ordre.size(); position++) {
            parId.get(ordre.get(position)).setPosition(position);
        }
    }

    private Playlist trouverPlaylist(Long id) {
        return playlists.findById(id).orElseThrow(() -> new NoSuchElementException("Playlist introuvable"));
    }

    private static void verifierDirection(int direction) {
        if (direction != -1 && direction != 1) {
            throw new IllegalArgumentException("Direction invalide");
        }
    }

    private static String validerNom(String nom) {
        String propre = nom == null ? "" : nom.trim();
        if (propre.isEmpty() || propre.length() > 200) {
            throw new IllegalArgumentException("Le nom doit contenir entre 1 et 200 caractères");
        }
        return propre;
    }
}
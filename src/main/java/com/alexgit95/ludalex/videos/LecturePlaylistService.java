package com.alexgit95.ludalex.videos;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LecturePlaylistService {
    public record VideoSuivante(Long entreeId, Video.Type type, String source) { }
    private final EntreePlaylistRepository entrees;

    public LecturePlaylistService(EntreePlaylistRepository entrees) {
        this.entrees = entrees;
    }

    /** Vrai si une playlist active contient au moins une vidéo. */
    public boolean videosDisponibles() {
        return !entrees.premiereActive(PageRequest.of(0, 1)).isEmpty();
    }

    public Optional<VideoSuivante> prochaine(Long apres) {
        List<EntreePlaylist> resultat = List.of();
        if (apres != null) {
            Optional<EntreePlaylist> precedente = entrees.trouverPourLecture(apres);
            if (precedente.isPresent()) {
                EntreePlaylist entree = precedente.get();
                resultat = entrees.suivanteActive(entree.getPlaylist().getPosition(), entree.getPlaylist().getId(),
                        entree.getPosition(), entree.getId(), PageRequest.of(0, 1));
            }
        }
        if (resultat.isEmpty()) {
            resultat = entrees.premiereActive(PageRequest.of(0, 1));
        }
        return resultat.stream().findFirst().map(entree -> {
            Video video = entree.getVideo();
            String source = video.getType() == Video.Type.LOCALE
                    ? "/videos/" + video.getId() + "/lecture" : video.getReference();
            return new VideoSuivante(entree.getId(), video.getType(), source);
        });
    }
}
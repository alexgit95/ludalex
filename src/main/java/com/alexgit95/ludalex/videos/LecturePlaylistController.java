package com.alexgit95.ludalex.videos;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Playlists vidéo", description = "Diffusion des playlists actives en veille")
public class LecturePlaylistController {
    private final LecturePlaylistService lecture;
    private final CoordinationVideos coordination;

    public LecturePlaylistController(LecturePlaylistService lecture, CoordinationVideos coordination) {
        this.lecture = lecture;
        this.coordination = coordination;
    }

    @GetMapping("/affichage/video-suivante")
    @Operation(summary = "Obtenir la prochaine vidéo active", responses = {
            @ApiResponse(responseCode = "200", description = "Vidéo suivante",
                    content = @Content(schema = @Schema(implementation = LecturePlaylistService.VideoSuivante.class))),
            @ApiResponse(responseCode = "204", description = "Aucune vidéo active"),
            @ApiResponse(responseCode = "401", description = "Authentification requise") })
    public ResponseEntity<LecturePlaylistService.VideoSuivante> suivante(@RequestParam(required = false) Long apres) {
        coordination.lecture().lock();
        try {
            return lecture.prochaine(apres).map(video -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(video))
                    .orElseGet(() -> ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build());
        } finally {
            coordination.lecture().unlock();
        }
    }
}
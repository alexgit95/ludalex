package com.alexgit95.ludalex.videos;

import java.nio.file.Path;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Controller
@Tag(name = "Vidéos", description = "Lecture et téléchargement des vidéos locales")
public class VideoController {
    private final VideoRepository videos;
    private final StockageVideos stockage;
    private final CoordinationVideos coordination;

    public VideoController(VideoRepository videos, StockageVideos stockage, CoordinationVideos coordination) {
        this.videos = videos;
        this.stockage = stockage;
        this.coordination = coordination;
    }

    @GetMapping("/videos/{id}/lecture")
    @Operation(summary = "Lire une vidéo locale", responses = {
            @ApiResponse(responseCode = "200", description = "Fichier vidéo",
                    content = @Content(schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "206", description = "Plage de la vidéo"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "404", description = "Vidéo indisponible") })
    public ResponseEntity<Resource> lecture(@PathVariable Long id) {
        return servir(id, false);
    }

    @GetMapping("/videos/{id}/telecharger")
    @Operation(summary = "Télécharger une vidéo locale", responses = {
            @ApiResponse(responseCode = "200", description = "Fichier vidéo",
                    content = @Content(schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "404", description = "Vidéo indisponible") })
    public ResponseEntity<Resource> telecharger(@PathVariable Long id) {
        return servir(id, true);
    }

    private ResponseEntity<Resource> servir(Long id, boolean telechargement) {
        Video video = videos.findById(id).filter(element -> element.getType() == Video.Type.LOCALE).orElse(null);
        if (video == null) {
            return ResponseEntity.notFound().build();
        }
        Path fichier;
        try {
            fichier = stockage.trouver(video.getReference());
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.notFound().build();
        }
        MediaType type = video.getReference().endsWith(".webm")
                ? MediaType.parseMediaType("video/webm") : MediaType.parseMediaType("video/mp4");
        ResponseEntity.BodyBuilder reponse = ResponseEntity.ok().contentType(type)
                .header("X-Content-Type-Options", "nosniff").cacheControl(CacheControl.noStore());
        if (telechargement) {
            reponse.header(HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment().filename(video.getReference()).build().toString());
        }
        return reponse.body(new FileSystemResource(fichier) {
            @Override
            public java.io.InputStream getInputStream() throws java.io.IOException {
                coordination.lecture().lock();
                try {
                    return new java.io.FilterInputStream(super.getInputStream()) {
                        private boolean ferme;

                        @Override
                        public void close() throws java.io.IOException {
                            if (ferme) {
                                return;
                            }
                            ferme = true;
                            try {
                                super.close();
                            } finally {
                                coordination.lecture().unlock();
                            }
                        }
                    };
                } catch (java.io.IOException | RuntimeException exception) {
                    coordination.lecture().unlock();
                    throw exception;
                }
            }
        });
    }
}
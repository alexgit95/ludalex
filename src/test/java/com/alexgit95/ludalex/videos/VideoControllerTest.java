package com.alexgit95.ludalex.videos;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:videos;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@AutoConfigureMockMvc
class VideoControllerTest {
    private static final Path VOLUME = volume();
    @Autowired private MockMvc mvc;
    @Autowired private VideoRepository videos;
    @Autowired private StockageVideos stockage;
    @Autowired private PlaylistRepository playlists;
    @Autowired private EntreePlaylistRepository entrees;

    @DynamicPropertySource
    static void volume(DynamicPropertyRegistry registre) {
        registre.add("ludalex.videos.repertoire", VOLUME::toString);
    }

    @Test
    void litUnePlageEtTelechargeSansDetectionDeContenu() throws Exception {
        String nom = stockage.enregistrer(new ByteArrayInputStream("abcdef".getBytes()), "mp4");
        Video video = videos.save(new Video("Vidéo", Video.Type.LOCALE, nom));
        mvc.perform(get("/videos/" + video.getId() + "/lecture").header("Range", "bytes=1-3"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Range", "bytes 1-3/6"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().string("bcd"));
        mvc.perform(get("/videos/" + video.getId() + "/telecharger"))
                .andExpect(status().isOk()).andExpect(header().string("Content-Type", "video/mp4"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")))
                .andExpect(content().string("abcdef"));
    }

    @Test
    void refuseLesFichiersAbsentsEtLesVideosYoutube() throws Exception {
        Video youtube = videos.save(new Video("YouTube", Video.Type.YOUTUBE, "abcdefghijk"));
        mvc.perform(get("/videos/" + youtube.getId() + "/lecture")).andExpect(status().isNotFound());
        mvc.perform(get("/videos/999999999/telecharger")).andExpect(status().isNotFound());
        videos.save(new Video("Vidéo manquante", Video.Type.LOCALE,
            "00000000-0000-0000-0000-000000000000.mp4"));
        mvc.perform(get("/admin/videos")).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Fichier manquant")));
    }

        @Test
        void gereUnePlaylistDepuisLAdministrationAvecCsrf() throws Exception {
        Playlist playlist = playlists.save(new Playlist("Jeux de plateau", false, 0));
        Video video = videos.save(new Video("Vidéo test", Video.Type.YOUTUBE, "abcdefghijk"));
        mvc.perform(get("/admin/videos")).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Jeux de plateau")));
        mvc.perform(get("/admin/videos/playlists/" + playlist.getId())).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Vidéo test")));
        mvc.perform(post("/admin/videos/playlists/" + playlist.getId() + "/videos")
            .param("videoId", video.getId().toString())).andExpect(status().isForbidden());
        mvc.perform(post("/admin/videos/playlists/" + playlist.getId() + "/videos")
            .with(csrf()).param("videoId", video.getId().toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/videos/playlists/" + playlist.getId()));
        org.assertj.core.api.Assertions.assertThat(entrees.findByPlaylistIdOrderByPositionAscIdAsc(playlist.getId()))
            .hasSize(1);
        mvc.perform(get("/admin/videos/playlists/" + playlist.getId())).andExpect(status().isOk());
        }

        @Test
        void ajouteUnLienYoutubeEtDemandeConfirmationPourLeSupprimer() throws Exception {
        mvc.perform(post("/admin/videos/youtube").with(csrf()).param("nom", "Chaîne")
            .param("url", "https://youtu.be/abcdefghijk")).andExpect(status().is3xxRedirection());
        Video video = videos.findAll().stream().filter(element -> element.getNom().equals("Chaîne"))
            .findFirst().orElseThrow();
        mvc.perform(post("/admin/videos/" + video.getId() + "/supprimer").with(csrf()))
            .andExpect(status().is3xxRedirection());
        org.assertj.core.api.Assertions.assertThat(videos.existsById(video.getId())).isTrue();
        mvc.perform(post("/admin/videos/" + video.getId() + "/supprimer").with(csrf())
            .param("confirmation", "true")).andExpect(status().is3xxRedirection());
        org.assertj.core.api.Assertions.assertThat(videos.existsById(video.getId())).isFalse();
        }

        @Test
        void configureLAdresseEtGenereUneCommandeProtegeeParCsrf() throws Exception {
        mvc.perform(post("/admin/videos/upload/configuration").param("ip", "192.168.1.20").param("port", "8182"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/admin/videos/upload/configuration").with(csrf())
            .param("ip", "192.168.1.20").param("port", "8182"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/videos/upload")).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("192.168.1.20")));
        mvc.perform(post("/admin/videos/upload/commande").with(csrf()).param("nom", "Film").param("format", "mp4"))
            .andExpect(status().isOk())
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("http://192.168.1.20:8182/upload-video")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Authorization: Bearer")));
        }

    @Test
    void fournitLaVideoActiveSansCache() throws Exception {
        Playlist playlist = playlists.save(new Playlist("Lecture", true, 0));
        Video video = videos.save(new Video("Vidéo", Video.Type.YOUTUBE, "abcdefghijk"));
        EntreePlaylist entree = entrees.save(new EntreePlaylist(playlist, video, 0));
        mvc.perform(get("/affichage/video-suivante"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.entreeId").value(entree.getId()))
                .andExpect(jsonPath("$.type").value("YOUTUBE"))
                .andExpect(jsonPath("$.source").value("abcdefghijk"));
    }

    private static Path volume() {
        try {
            return Files.createTempDirectory("ludalex-videos-test");
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
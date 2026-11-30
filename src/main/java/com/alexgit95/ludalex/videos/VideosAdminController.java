package com.alexgit95.ludalex.videos;

import java.util.NoSuchElementException;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/admin/videos")
public class VideosAdminController {
    private static final String RETOUR = "redirect:/admin/videos";
    private static final int TAILLE_PAGE = 20;
    private final PlaylistService service;
    private final PlaylistRepository playlists;
    private final VideoRepository videos;
    private final EntreePlaylistRepository entrees;
        private final StockageVideos stockage;
        private final ConfigurationUploadVideo configuration;
        private final JetonUploadVideoService jetons;
        private final CoordinationVideos coordination;

    public VideosAdminController(PlaylistService service, PlaylistRepository playlists, VideoRepository videos,
            EntreePlaylistRepository entrees, StockageVideos stockage, ConfigurationUploadVideo configuration,
            JetonUploadVideoService jetons, CoordinationVideos coordination) {
        this.service = service;
        this.playlists = playlists;
        this.videos = videos;
        this.entrees = entrees;
        this.stockage = stockage;
        this.configuration = configuration;
        this.jetons = jetons;
        this.coordination = coordination;
    }

    @GetMapping
    public String index(@RequestParam(defaultValue = "0") int pagePlaylists,
            @RequestParam(defaultValue = "0") int pageVideos, Model model) {
        model.addAttribute("playlists", playlists.findAll(PageRequest.of(Math.max(0, pagePlaylists), TAILLE_PAGE,
                Sort.by("position", "id"))));
        Page<Video> page = videos.findAll(PageRequest.of(Math.max(0, pageVideos), TAILLE_PAGE,
            Sort.by("nom", "id")));
        model.addAttribute("videos", page);
        model.addAttribute("disponibilites", page.getContent().stream()
            .filter(video -> video.getType() == Video.Type.LOCALE)
            .collect(java.util.stream.Collectors.toMap(Video::getId, this::disponible)));
        return "admin/videos/index";
    }

    @GetMapping("/playlists/{id}")
    public String detail(@PathVariable Long id, @RequestParam(defaultValue = "0") int pageEntrees,
            @RequestParam(defaultValue = "0") int pageVideos, Model model) {
        Playlist playlist = playlists.findById(id).orElseThrow(() -> new NoSuchElementException("Playlist introuvable"));
        model.addAttribute("playlist", playlist);
        model.addAttribute("entrees", entrees.findByPlaylistIdOrderByPositionAscIdAsc(id,
                PageRequest.of(Math.max(0, pageEntrees), TAILLE_PAGE)));
        model.addAttribute("videos", videos.findAll(PageRequest.of(Math.max(0, pageVideos), TAILLE_PAGE,
                Sort.by("nom", "id"))));
        return "admin/videos/playlist";
    }

    @GetMapping("/upload")
    public String upload(Model model, HttpServletResponse reponse) {
        reponse.setHeader("Cache-Control", "no-store");
        model.addAttribute("adresse", configuration.lire().orElse(null));
        return "admin/videos/upload";
    }

    @PostMapping("/upload/configuration")
    public String configurerUpload(@RequestParam String ip, @RequestParam int port, RedirectAttributes redirection) {
        executer(() -> configuration.enregistrer(ip, port), redirection);
        return "redirect:/admin/videos/upload";
    }

    @PostMapping("/upload/commande")
    public String creerCommande(@RequestParam String nom, @RequestParam String format, Model model,
            HttpServletResponse reponse) {
        reponse.setHeader("Cache-Control", "no-store");
        var adresse = configuration.lire().orElse(null);
        model.addAttribute("adresse", adresse);
        try {
            if (adresse == null) {
                throw new IllegalArgumentException("Configurez l'adresse locale avant de créer une commande");
            }
            String jeton;
            coordination.lecture().lock();
            try {
                jeton = jetons.generer(nom, format);
            } finally {
                coordination.lecture().unlock();
            }
            String commande = "curl.exe --upload-file \"CHEMIN_DU_FICHIER\" --header \"Authorization: Bearer "
                    + jeton + "\" \"http://" + adresse.ip() + ":" + adresse.port() + "/upload-video\"";
            model.addAttribute("commande", commande);
        } catch (IllegalArgumentException exception) {
            model.addAttribute("erreur", exception.getMessage());
        }
        return "admin/videos/upload";
    }

    @PostMapping("/playlists")
    public String creerPlaylist(@RequestParam String nom, RedirectAttributes redirection) {
        executer(() -> service.creerPlaylist(nom), redirection);
        return RETOUR;
    }

    @PostMapping("/youtube")
    public String ajouterYoutube(@RequestParam String nom, @RequestParam String url, RedirectAttributes redirection) {
        executer(() -> service.ajouterYoutube(nom, url), redirection);
        return RETOUR;
    }

    @PostMapping("/playlists/{id}/modifier")
    public String modifierPlaylist(@PathVariable Long id, @RequestParam String nom,
            @RequestParam(defaultValue = "false") boolean active, RedirectAttributes redirection) {
        executer(() -> service.modifierPlaylist(id, nom, active), redirection);
        return "redirect:/admin/videos/playlists/" + id;
    }

    @PostMapping("/playlists/{id}/deplacer")
    public String deplacerPlaylist(@PathVariable Long id, @RequestParam int direction, RedirectAttributes redirection) {
        executer(() -> service.deplacerPlaylist(id, direction), redirection);
        return RETOUR;
    }

    @PostMapping("/playlists/{id}/supprimer")
    public String supprimerPlaylist(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean confirmation,
            RedirectAttributes redirection) {
        executer(() -> {
            if (!confirmation) {
                throw new IllegalArgumentException("Confirmez la suppression de la playlist");
            }
            service.supprimerPlaylist(id);
        }, redirection);
        return RETOUR;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimerVideo(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean confirmation,
            RedirectAttributes redirection) {
        executer(() -> service.supprimerVideo(id, confirmation), redirection);
        return RETOUR;
    }

    @PostMapping("/playlists/{id}/videos")
    public String ajouterVideo(@PathVariable Long id, @RequestParam Long videoId, RedirectAttributes redirection) {
        executer(() -> service.ajouterVideo(id, videoId), redirection);
        return "redirect:/admin/videos/playlists/" + id;
    }

    @PostMapping("/playlists/{id}/entrees/{entreeId}/deplacer")
    public String deplacerVideo(@PathVariable Long id, @PathVariable Long entreeId, @RequestParam int direction,
            RedirectAttributes redirection) {
        executer(() -> service.deplacerVideo(id, entreeId, direction), redirection);
        return "redirect:/admin/videos/playlists/" + id;
    }

    @PostMapping("/playlists/{id}/entrees/{entreeId}/retirer")
    public String retirerVideo(@PathVariable Long id, @PathVariable Long entreeId, RedirectAttributes redirection) {
        executer(() -> service.retirerVideo(id, entreeId), redirection);
        return "redirect:/admin/videos/playlists/" + id;
    }

    private void executer(Runnable operation, RedirectAttributes redirection) {
        coordination.lecture().lock();
        try {
            operation.run();
            redirection.addFlashAttribute("message", "Modification enregistrée");
        } catch (IllegalArgumentException | NoSuchElementException exception) {
            redirection.addFlashAttribute("erreur", exception.getMessage());
        } finally {
            coordination.lecture().unlock();
        }
    }

    private boolean disponible(Video video) {
        try {
            stockage.trouver(video.getReference());
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
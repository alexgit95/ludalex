package com.alexgit95.ludalex.parties;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Écrans d'administration des lieux : liste, aperçu de fusion, fusion confirmée. */
@Controller
@RequestMapping("/admin/lieux")
public class LieuxAdminController {

    private static final String PAGE = "admin/lieux";
    private static final String CONFIRMATION = "admin/lieux-confirmation";

    private final LieuxService lieux;

    public LieuxAdminController(LieuxService lieux) {
        this.lieux = lieux;
    }

    @GetMapping
    public String afficher(Model model) {
        remplir(model, "");
        return PAGE;
    }

    @PostMapping("/apercu")
    public String apercu(@RequestParam(required = false) List<String> sources,
            @RequestParam(required = false) String canonique, Model model) {
        try {
            model.addAttribute("apercu", lieux.apercu(sources, canonique));
            return CONFIRMATION;
        } catch (LieuInvalideException e) {
            model.addAttribute("erreur", e.getMessage());
            remplir(model, canonique == null ? "" : canonique);
            return PAGE;
        }
    }

    @PostMapping("/fusionner")
    public String fusionner(@RequestParam(required = false) List<String> sources,
            @RequestParam(required = false) String canonique, Model model, RedirectAttributes redirection) {
        try {
            int modifiees = lieux.fusionner(sources, canonique);
            redirection.addFlashAttribute("message", "Lieux fusionnés : " + modifiees + " partie(s) mise(s) à jour");
            return "redirect:/admin/lieux";
        } catch (LieuInvalideException e) {
            model.addAttribute("erreur", e.getMessage());
            remplir(model, canonique == null ? "" : canonique);
            return PAGE;
        }
    }

    private void remplir(Model model, String canonique) {
        model.addAttribute("lieux", lieux.lieux());
        model.addAttribute("sansLieu", lieux.partiesSansLieu());
        model.addAttribute("canonique", canonique);
    }
}

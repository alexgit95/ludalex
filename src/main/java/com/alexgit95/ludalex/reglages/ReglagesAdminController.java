package com.alexgit95.ludalex.reglages;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/reglages")
public class ReglagesAdminController {

    private static final String PAGE = "admin/reglages";

    /** Une ligne du formulaire ; {@code valeur} est la saisie à réafficher en cas d'erreur. */
    public record LigneReglage(String nom, String libelle, String description, String unite, boolean booleen,
            String valeur, int defaut, int min, int max, String erreur, List<ReglageCle.Choix> choix) {

        public boolean aChoix() {
            return !choix.isEmpty();
        }

        /** Vrai si la case d'un réglage booléen doit être cochée. */
        public boolean coche() {
            return "1".equals(valeur);
        }
    }

    /** Un thème de réglages avec ses lignes. */
    public record GroupeReglages(String titre, List<LigneReglage> lignes) {
    }

    private final ReglagesService service;

    public ReglagesAdminController(ReglagesService service) {
        this.service = service;
    }

    @GetMapping
    public String afficher(Model model) {
        Map<ReglageCle, Integer> valeurs = service.tous();
        Map<ReglageCle, String> saisies = new EnumMap<>(ReglageCle.class);
        valeurs.forEach((cle, valeur) -> saisies.put(cle, Integer.toString(valeur)));
        model.addAttribute("groupes", groupes(saisies, Map.of()));
        return PAGE;
    }

    @PostMapping
    public String enregistrer(@RequestParam Map<String, String> parametres, Model model,
            RedirectAttributes redirection) {
        Map<ReglageCle, String> saisies = new EnumMap<>(ReglageCle.class);
        for (ReglageCle cle : ReglageCle.values()) {
            String saisie = parametres.getOrDefault(cle.name(), "");
            // Une case décochée n'envoie aucun paramètre
            saisies.put(cle, cle.booleen() ? ("1".equals(saisie) || "on".equals(saisie) ? "1" : "0") : saisie);
        }
        try {
            service.enregistrer(saisies);
        } catch (ReglageInvalideException e) {
            model.addAttribute("groupes", groupes(saisies, e.erreurs()));
            return PAGE;
        }
        redirection.addFlashAttribute("message", "Réglages enregistrés");
        return "redirect:/admin/reglages";
    }

    @PostMapping("/{cle}/retablir")
    public String retablir(@PathVariable ReglageCle cle, RedirectAttributes redirection) {
        service.retablir(cle);
        redirection.addFlashAttribute("message", "Valeur par défaut rétablie");
        return "redirect:/admin/reglages";
    }

    private static List<GroupeReglages> groupes(Map<ReglageCle, String> saisies, Map<ReglageCle, String> erreurs) {
        List<GroupeReglages> groupes = new ArrayList<>();
        for (ReglageCle.Groupe groupe : ReglageCle.Groupe.values()) {
            List<LigneReglage> lignes = new ArrayList<>();
            for (ReglageCle cle : ReglageCle.values()) {
                if (cle.groupe() == groupe) {
                    lignes.add(new LigneReglage(cle.name(), cle.libelle(), cle.description(), cle.unite(),
                            cle.booleen(), saisies.get(cle), cle.defaut(), cle.min(), cle.max(), erreurs.get(cle),
                            cle.choix()));
                }
            }
            groupes.add(new GroupeReglages(groupe.titre(), lignes));
        }
        return groupes;
    }
}
